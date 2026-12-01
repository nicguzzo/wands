package net.nicguzzo.wands.client.handbook;

import net.nicguzzo.wands.client.handbook.HandbookModel.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Pure-Java auto-pagination and layout engine for the two-page parchment handbook.
 * Measures Markdown blocks into exact (y, height) page elements, prevents orphan headings,
 * splits long paragraphs/tables across pages (repeating table headers), builds anchor maps,
 * and constructs the full-text search index.
 */
public final class HandbookPaginator {

    public static final int PAGE_CONTENT_W = 132;
    public static final int PAGE_CONTENT_H = 166;
    public static final int LINE_GAP = 2;
    public static final int BLOCK_GAP = 5;
    public static final int HEADING_TOP_GAP = 4;
    public static final int HEADING_BOTTOM_GAP = 4;
    public static final int RECIPE_CARD_HEIGHT = 68;
    public static final int SPOTLIGHT_HEIGHT = 28;
    public static final int KEY_BADGE_PAD_X = 3;
    public static final int CODE_PAD_X = 2;
    public static final int INLINE_ITEM_ICON_W = 12;

    public interface TextMeasurer {
        int width(String text, boolean bold);
        int lineHeight();
    }

    public interface ImageDimProber {
        /** Returns int[]{width, height} of the image texture. */
        int[] probe(String textureId);
    }

    private HandbookPaginator() {}

    public static CompiledBook paginateBook(List<ChapterDef> chapterDefs,
                                            List<String> resolvedTitles,
                                            List<List<Block>> chapterBlocks,
                                            Map<String, RecipeDef> recipes,
                                            TextMeasurer measurer,
                                            ImageDimProber dimProber) {
        List<PaginatedChapter> chapters = new ArrayList<>(chapterDefs.size());
        Map<String, AnchorTarget> modeTargets = new HashMap<>();
        List<SearchEntry> searchIndex = new ArrayList<>();

        for (int ci = 0; ci < chapterDefs.size(); ci++) {
            ChapterDef def = chapterDefs.get(ci);
            String title = resolvedTitles.get(ci);
            List<Block> blocks = chapterBlocks.get(ci);

            PaginatedChapter ch = paginateChapter(ci, def, title, blocks, measurer, dimProber, searchIndex);
            chapters.add(ch);

            for (Map.Entry<String, String> ma : def.modeAnchors.entrySet()) {
                String modeKey = ma.getKey().toUpperCase(Locale.ROOT);
                String anchor = ma.getValue().toLowerCase(Locale.ROOT);
                Integer spread = ch.anchorToSpread.get(anchor);
                modeTargets.put(modeKey, new AnchorTarget(ci, spread != null ? spread : 0, anchor));
            }
        }

        return new CompiledBook(chapters, recipes, modeTargets, searchIndex);
    }

    private static PaginatedChapter paginateChapter(int chapterIndex, ChapterDef def, String chapterTitle,
                                                    List<Block> blocks, TextMeasurer measurer,
                                                    ImageDimProber dimProber, List<SearchEntry> searchIndex) {
        List<List<LayoutElement>> rawPages = new ArrayList<>();
        List<LayoutElement> curPage = new ArrayList<>();
        int curY = 0;

        // Track anchor -> 0-based page index
        Map<String, Integer> anchorToPage = new LinkedHashMap<>();

        // Track section text for search entries
        String curSectionTitle = chapterTitle;
        String curSectionAnchor = "";
        int curSectionPage = 0;
        StringBuilder curSectionBody = new StringBuilder();

        int lineH = measurer.lineHeight();
        int stepH = lineH + LINE_GAP;

        for (int bi = 0; bi < blocks.size(); bi++) {
            Block block = blocks.get(bi);

            if (block instanceof PageBreakBlock) {
                if (!curPage.isEmpty()) {
                    rawPages.add(curPage);
                    curPage = new ArrayList<>();
                    curY = 0;
                }
                continue;
            }

            if (block instanceof HeadingBlock hb) {
                // Flush previous search section
                flushSearchSection(searchIndex, chapterIndex, chapterTitle, curSectionAnchor,
                        curSectionPage / 2, curSectionTitle, curSectionBody);

                List<String> lines = wrapPlainText(hb.text, PAGE_CONTENT_W, true, measurer);
                int headingH = lines.size() * stepH + (hb.level == 1 ? 4 : 2);
                int topGap = curY > 0 ? HEADING_TOP_GAP : 0;

                // Estimate minimum following block height for orphan-heading prevention
                int minFollowH = estimateMinFollowHeight(blocks, bi + 1, stepH);
                if (curY > 0 && curY + topGap + headingH + HEADING_BOTTOM_GAP + minFollowH > PAGE_CONTENT_H) {
                    rawPages.add(curPage);
                    curPage = new ArrayList<>();
                    curY = 0;
                    topGap = 0;
                }

                curY += topGap;
                int pageIdx = rawPages.size();
                if (hb.anchorId != null && !hb.anchorId.isEmpty()) {
                    anchorToPage.putIfAbsent(hb.anchorId.toLowerCase(Locale.ROOT), pageIdx);
                }

                curPage.add(new HeadingElement(curY, headingH, hb.level, lines, hb.anchorId));
                curY += headingH + HEADING_BOTTOM_GAP;

                curSectionTitle = hb.text;
                curSectionAnchor = hb.anchorId != null ? hb.anchorId.toLowerCase(Locale.ROOT) : "";
                curSectionPage = pageIdx;
                curSectionBody.setLength(0);
                continue;
            }

            if (block instanceof ParagraphBlock pb) {
                int bulletW = pb.bulletPrefix.isEmpty() ? 0 : (measurer.width(pb.bulletPrefix + " ", false) + 1);
                int calloutPad = pb.isCallout ? 7 : 0;
                int availW = Math.max(40, PAGE_CONTENT_W - pb.indentPx - bulletW - calloutPad);

                List<MeasuredLine> allLines = wrapSpans(pb.spans, availW, measurer);
                appendPlainSpans(curSectionBody, pb.spans);

                int lineIdx = 0;
                boolean firstChunk = true;
                while (lineIdx < allLines.size()) {
                    int extraCalloutY = pb.isCallout ? 4 : 0;
                    int remaining = PAGE_CONTENT_H - curY - extraCalloutY;
                    int maxFitLines = remaining / stepH;
                    if (maxFitLines <= 0) {
                        if (!curPage.isEmpty()) {
                            rawPages.add(curPage);
                            curPage = new ArrayList<>();
                            curY = 0;
                            continue;
                        } else {
                            maxFitLines = 1;
                        }
                    }

                    int take = Math.min(maxFitLines, allLines.size() - lineIdx);
                    List<MeasuredLine> slice = allLines.subList(lineIdx, lineIdx + take);
                    int elemH = slice.size() * stepH + extraCalloutY;
                    curPage.add(new RichLinesElement(
                            curY, elemH, slice, pb.isCallout,
                            firstChunk ? pb.bulletPrefix : "",
                            pb.indentPx
                    ));
                    curY += elemH + (lineIdx + take >= allLines.size() ? BLOCK_GAP : 0);
                    lineIdx += take;
                    firstChunk = false;

                    if (lineIdx < allLines.size()) {
                        rawPages.add(curPage);
                        curPage = new ArrayList<>();
                        curY = 0;
                    }
                }
                continue;
            }

            if (block instanceof ImageBlock ib) {
                int[] dims = dimProber != null ? dimProber.probe(ib.textureId) : new int[]{120, 72};
                int srcW = Math.max(1, dims[0]);
                int srcH = Math.max(1, dims[1]);
                int maxW = Math.min(ib.maxWidthPx, PAGE_CONTENT_W - 4);
                int maxH = Math.min(ib.maxHeightPx, PAGE_CONTENT_H - 24);
                float scale = Math.min(1.0f, Math.min((float) maxW / srcW, (float) maxH / srcH));
                int drawW = Math.max(16, Math.round(srcW * scale));
                int drawH = Math.max(16, Math.round(srcH * scale));
                int drawX = (PAGE_CONTENT_W - drawW) / 2;

                List<String> capLines = ib.caption.isEmpty()
                        ? Collections.emptyList()
                        : wrapPlainText(ib.caption, PAGE_CONTENT_W - 4, false, measurer);
                int capH = capLines.isEmpty() ? 0 : (3 + capLines.size() * stepH);
                int elemH = drawH + 4 + capH; // 2px border top/bottom

                if (curY > 0 && curY + elemH > PAGE_CONTENT_H) {
                    rawPages.add(curPage);
                    curPage = new ArrayList<>();
                    curY = 0;
                }

                curPage.add(new ImageElement(curY, elemH, ib.textureId, capLines, drawX, drawW, drawH));
                curY += elemH + BLOCK_GAP;
                if (!ib.caption.isEmpty()) {
                    curSectionBody.append(' ').append(ib.caption);
                }
                continue;
            }

            if (block instanceof RecipeBlock rb) {
                int titleH = rb.title.isEmpty() ? 0 : (stepH + 1);
                int elemH = RECIPE_CARD_HEIGHT + titleH;
                if (curY > 0 && curY + elemH > PAGE_CONTENT_H) {
                    rawPages.add(curPage);
                    curPage = new ArrayList<>();
                    curY = 0;
                }
                curPage.add(new RecipeElement(curY, elemH, rb.recipeId, rb.title));
                curY += elemH + BLOCK_GAP;
                if (!rb.title.isEmpty()) {
                    curSectionBody.append(' ').append(rb.title);
                }
                continue;
            }

            if (block instanceof SpotlightBlock sb) {
                List<String> subLines = sb.subtitle.isEmpty()
                        ? Collections.emptyList()
                        : wrapPlainText(sb.subtitle, PAGE_CONTENT_W - 30, false, measurer);
                int elemH = Math.max(SPOTLIGHT_HEIGHT, 6 + stepH + subLines.size() * stepH);
                if (curY > 0 && curY + elemH > PAGE_CONTENT_H) {
                    rawPages.add(curPage);
                    curPage = new ArrayList<>();
                    curY = 0;
                }
                curPage.add(new SpotlightElement(curY, elemH, sb.itemId, sb.title, subLines));
                curY += elemH + BLOCK_GAP;
                curSectionBody.append(' ').append(sb.title).append(' ').append(sb.subtitle);
                continue;
            }

            if (block instanceof ModeGridBlock mgb) {
                int cols = 3;
                int gap = 3;
                int tileW = (PAGE_CONTENT_W - gap * (cols - 1)) / cols;
                int tileH = 29;
                int totalRows = (mgb.entries.size() + cols - 1) / cols;

                int rowIdx = 0;
                while (rowIdx < totalRows) {
                    int remaining = PAGE_CONTENT_H - curY;
                    int rowsFit = (remaining + gap) / (tileH + gap);
                    if (rowsFit <= 0) {
                        if (!curPage.isEmpty()) {
                            rawPages.add(curPage);
                            curPage = new ArrayList<>();
                            curY = 0;
                            continue;
                        } else {
                            rowsFit = 1;
                        }
                    }
                    int takeRows = Math.min(rowsFit, totalRows - rowIdx);
                    int startEntry = rowIdx * cols;
                    int endEntry = Math.min(mgb.entries.size(), (rowIdx + takeRows) * cols);
                    List<ModeGridEntry> slice = mgb.entries.subList(startEntry, endEntry);
                    int elemH = takeRows * tileH + Math.max(0, takeRows - 1) * gap;
                    curPage.add(new ModeGridElement(curY, elemH, slice, cols, tileW, tileH, gap));
                    curY += elemH + BLOCK_GAP;
                    rowIdx += takeRows;
                    if (rowIdx < totalRows) {
                        rawPages.add(curPage);
                        curPage = new ArrayList<>();
                        curY = 0;
                    }
                }
                for (ModeGridEntry e : mgb.entries) {
                    curSectionBody.append(' ').append(e.label);
                }
                continue;
            }

            if (block instanceof TableBlock tb) {
                curY = layoutTable(tb, rawPages, curPage, curY, measurer, curSectionBody);
                if (!rawPages.isEmpty() && curPage != rawPages.get(rawPages.size() - 1) && curY == 0) {
                    // curPage already freshly reset inside layoutTable via returned page list
                }
                // layoutTable returns updated curPage through helper below
            }
        }

        flushSearchSection(searchIndex, chapterIndex, chapterTitle, curSectionAnchor,
                curSectionPage / 2, curSectionTitle, curSectionBody);

        if (!curPage.isEmpty() || rawPages.isEmpty()) {
            rawPages.add(curPage);
        }

        List<BookSpread> spreads = new ArrayList<>();
        for (int p = 0; p < rawPages.size(); p += 2) {
            BookPage left = new BookPage(p + 1, rawPages.get(p));
            BookPage right = (p + 1 < rawPages.size()) ? new BookPage(p + 2, rawPages.get(p + 1)) : null;
            spreads.add(new BookSpread(p / 2, left, right));
        }

        Map<String, Integer> anchorToSpread = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> e : anchorToPage.entrySet()) {
            anchorToSpread.put(e.getKey(), e.getValue() / 2);
        }

        return new PaginatedChapter(def, chapterTitle, spreads, rawPages.size(), anchorToSpread);
    }

    private static int layoutTable(TableBlock tb, List<List<LayoutElement>> rawPages,
                                   List<LayoutElement> curPage, int curY,
                                   TextMeasurer measurer, StringBuilder searchBody) {
        int colCount = tb.headers.size();
        for (List<List<Span>> row : tb.rows) {
            colCount = Math.max(colCount, row.size());
        }
        if (colCount == 0) return curY;

        int[] colWidths = computeColumnWidths(tb, colCount, measurer);
        int cellPadX = 3;
        int cellPadY = 2;

        TableRowLayout headerLayout = tb.headers.isEmpty()
                ? null
                : measureTableRow(tb.headers, colWidths, cellPadX, cellPadY, true, measurer);

        List<TableRowLayout> bodyLayouts = new ArrayList<>(tb.rows.size());
        for (List<List<Span>> row : tb.rows) {
            bodyLayouts.add(measureTableRow(row, colWidths, cellPadX, cellPadY, false, measurer));
            for (List<Span> cell : row) {
                appendPlainSpans(searchBody, cell);
            }
        }
        for (List<Span> h : tb.headers) {
            appendPlainSpans(searchBody, h);
        }

        int rowIdx = 0;
        while (rowIdx < bodyLayouts.size() || (rowIdx == 0 && bodyLayouts.isEmpty() && headerLayout != null)) {
            List<TableRowLayout> chunk = new ArrayList<>();
            int chunkH = 0;
            if (headerLayout != null) {
                int minFirstBody = rowIdx < bodyLayouts.size() ? bodyLayouts.get(rowIdx).height : 0;
                if (curY > 0 && curY + headerLayout.height + minFirstBody + 2 > PAGE_CONTENT_H) {
                    rawPages.add(new ArrayList<>(curPage));
                    curPage.clear();
                    curY = 0;
                }
                chunk.add(headerLayout);
                chunkH += headerLayout.height;
            }

            while (rowIdx < bodyLayouts.size()) {
                TableRowLayout row = bodyLayouts.get(rowIdx);
                if (curY + chunkH + row.height + 2 > PAGE_CONTENT_H) {
                    if (chunk.size() > (headerLayout != null ? 1 : 0)) {
                        break;
                    }
                    if (curY > 0) {
                        rawPages.add(new ArrayList<>(curPage));
                        curPage.clear();
                        curY = 0;
                        continue;
                    }
                }
                chunk.add(row);
                chunkH += row.height;
                rowIdx++;
            }

            if (!chunk.isEmpty()) {
                curPage.add(new TableElement(curY, chunkH + 1, chunk, colWidths));
                curY += chunkH + 1 + (rowIdx >= bodyLayouts.size() ? BLOCK_GAP : 0);
            }
            if (rowIdx < bodyLayouts.size()) {
                rawPages.add(new ArrayList<>(curPage));
                curPage.clear();
                curY = 0;
            } else {
                break;
            }
        }
        return curY;
    }

    private static int[] computeColumnWidths(TableBlock tb, int colCount, TextMeasurer measurer) {
        int[] maxPref = new int[colCount];
        for (int c = 0; c < tb.headers.size(); c++) {
            maxPref[c] = Math.max(maxPref[c], measureSpansSingleLine(tb.headers.get(c), measurer) + 6);
        }
        for (List<List<Span>> row : tb.rows) {
            for (int c = 0; c < row.size(); c++) {
                maxPref[c] = Math.max(maxPref[c], measureSpansSingleLine(row.get(c), measurer) + 6);
            }
        }

        int sum = 0;
        for (int w : maxPref) sum += Math.max(22, w);

        int[] widths = new int[colCount];
        int assigned = 0;
        int minCol = Math.min(26, PAGE_CONTENT_W / colCount);
        for (int c = 0; c < colCount; c++) {
            int pref = Math.max(22, maxPref[c]);
            int w = (c == colCount - 1)
                    ? (PAGE_CONTENT_W - assigned)
                    : Math.max(minCol, (pref * PAGE_CONTENT_W) / Math.max(1, sum));
            widths[c] = w;
            assigned += w;
        }
        // Normalize if last column went too narrow
        int total = 0;
        for (int w : widths) total += w;
        if (total != PAGE_CONTENT_W || widths[colCount - 1] < minCol) {
            int even = PAGE_CONTENT_W / colCount;
            int rem = PAGE_CONTENT_W - even * colCount;
            for (int c = 0; c < colCount; c++) {
                widths[c] = even + (c == colCount - 1 ? rem : 0);
            }
        }
        return widths;
    }

    private static TableRowLayout measureTableRow(List<List<Span>> cells, int[] colWidths,
                                                  int padX, int padY, boolean isHeader,
                                                  TextMeasurer measurer) {
        int stepH = measurer.lineHeight() + LINE_GAP;
        List<List<MeasuredLine>> measuredCells = new ArrayList<>(colWidths.length);
        int maxH = stepH + padY * 2;
        for (int c = 0; c < colWidths.length; c++) {
            List<Span> cellSpans = c < cells.size() ? cells.get(c) : Collections.emptyList();
            int avail = Math.max(16, colWidths[c] - padX * 2);
            List<MeasuredLine> lines = wrapSpans(cellSpans, avail, measurer);
            measuredCells.add(lines);
            int cellH = Math.max(1, lines.size()) * stepH + padY * 2;
            if (cellH > maxH) maxH = cellH;
        }
        return new TableRowLayout(measuredCells, maxH, isHeader);
    }

    private static int estimateMinFollowHeight(List<Block> blocks, int nextIndex, int stepH) {
        if (nextIndex >= blocks.size()) return 0;
        Block next = blocks.get(nextIndex);
        if (next instanceof PageBreakBlock) return 0;
        if (next instanceof RecipeBlock) return RECIPE_CARD_HEIGHT;
        if (next instanceof SpotlightBlock) return SPOTLIGHT_HEIGHT;
        if (next instanceof ImageBlock) return 44;
        return stepH * 2;
    }

    private static void flushSearchSection(List<SearchEntry> searchIndex, int chapterIndex,
                                           String chapterTitle, String anchorId, int spreadIndex,
                                           String sectionTitle, StringBuilder body) {
        String text = body.toString().replaceAll("\\s+", " ").trim();
        if (sectionTitle.isEmpty() && text.isEmpty()) return;
        String snippet = text.length() > 72 ? text.substring(0, 69).trim() + "..." : text;
        searchIndex.add(new SearchEntry(chapterIndex, chapterTitle, anchorId, spreadIndex,
                sectionTitle, snippet, text));
    }

    private static void appendPlainSpans(StringBuilder sb, List<Span> spans) {
        for (Span s : spans) {
            if (!s.text.isEmpty()) {
                sb.append(' ').append(s.text);
            }
        }
    }

    // ===== Span & text wrapping =====

    public static int measureSpanWidth(Span span, TextMeasurer measurer) {
        switch (span.kind) {
            case KEY_BADGE:
                return measurer.width(span.text, false) + KEY_BADGE_PAD_X * 2 + 2;
            case CODE:
                return measurer.width(span.text, false) + CODE_PAD_X * 2;
            case INLINE_ITEM:
                return INLINE_ITEM_ICON_W + measurer.width(span.text, false);
            default:
                return measurer.width(span.text, span.bold);
        }
    }

    private static int measureSpansSingleLine(List<Span> spans, TextMeasurer measurer) {
        int w = 0;
        for (Span s : spans) {
            w += measureSpanWidth(s, measurer);
        }
        return w;
    }

    public static List<MeasuredLine> wrapSpans(List<Span> spans, int maxWidth, TextMeasurer measurer) {
        int stepH = measurer.lineHeight() + LINE_GAP;
        List<MeasuredLine> lines = new ArrayList<>();
        List<PositionedSpan> curLine = new ArrayList<>();
        int curX = 0;

        for (Span span : spans) {
            if (span.kind == Span.Kind.KEY_BADGE || span.kind == Span.Kind.INLINE_ITEM || span.kind == Span.Kind.CODE) {
                int w = measureSpanWidth(span, measurer);
                if (curX > 0 && curX + w > maxWidth) {
                    lines.add(new MeasuredLine(curLine, stepH));
                    curLine = new ArrayList<>();
                    curX = 0;
                }
                curLine.add(new PositionedSpan(curX, w, span));
                curX += w;
                continue;
            }

            // Split TEXT / LINK spans into tokens preserving spaces and hard newlines
            String text = span.text;
            int i = 0;
            while (i < text.length()) {
                char c = text.charAt(i);
                if (c == '\n') {
                    lines.add(new MeasuredLine(curLine, stepH));
                    curLine = new ArrayList<>();
                    curX = 0;
                    i++;
                    continue;
                }
                if (c == ' ') {
                    int start = i;
                    while (i < text.length() && text.charAt(i) == ' ') i++;
                    if (curX > 0) {
                        String spaces = text.substring(start, i);
                        int sw = measurer.width(spaces, span.bold);
                        if (curX + sw <= maxWidth) {
                            Span sp = new Span(span.kind, spaces, span.bold, span.italic, span.target);
                            curLine.add(new PositionedSpan(curX, sw, sp));
                            curX += sw;
                        } else {
                            lines.add(new MeasuredLine(curLine, stepH));
                            curLine = new ArrayList<>();
                            curX = 0;
                        }
                    }
                    continue;
                }
                int start = i;
                while (i < text.length() && text.charAt(i) != ' ' && text.charAt(i) != '\n') i++;
                String word = text.substring(start, i);
                int ww = measurer.width(word, span.bold);

                if (curX > 0 && curX + ww > maxWidth) {
                    trimTrailingSpace(curLine);
                    lines.add(new MeasuredLine(curLine, stepH));
                    curLine = new ArrayList<>();
                    curX = 0;
                }

                // If a single word is still wider than maxWidth, break by characters
                if (ww > maxWidth) {
                    int ci = 0;
                    while (ci < word.length()) {
                        int end = ci + 1;
                        while (end <= word.length() && measurer.width(word.substring(ci, end), span.bold) <= maxWidth) {
                            end++;
                        }
                        if (end > ci + 1) end--;
                        String part = word.substring(ci, end);
                        int pw = measurer.width(part, span.bold);
                        if (curX > 0 && curX + pw > maxWidth) {
                            lines.add(new MeasuredLine(curLine, stepH));
                            curLine = new ArrayList<>();
                            curX = 0;
                        }
                        curLine.add(new PositionedSpan(curX, pw,
                                new Span(span.kind, part, span.bold, span.italic, span.target)));
                        curX += pw;
                        ci = end;
                        if (ci < word.length()) {
                            lines.add(new MeasuredLine(curLine, stepH));
                            curLine = new ArrayList<>();
                            curX = 0;
                        }
                    }
                } else {
                    curLine.add(new PositionedSpan(curX, ww,
                            new Span(span.kind, word, span.bold, span.italic, span.target)));
                    curX += ww;
                }
            }
        }

        if (!curLine.isEmpty()) {
            trimTrailingSpace(curLine);
            lines.add(new MeasuredLine(curLine, stepH));
        }
        return lines;
    }

    private static void trimTrailingSpace(List<PositionedSpan> line) {
        while (!line.isEmpty()) {
            PositionedSpan last = line.get(line.size() - 1);
            if ((last.span.kind == Span.Kind.TEXT || last.span.kind == Span.Kind.LINK)
                    && last.span.text.trim().isEmpty()) {
                line.remove(line.size() - 1);
            } else {
                break;
            }
        }
    }

    public static List<String> wrapPlainText(String text, int maxWidth, boolean bold, TextMeasurer measurer) {
        if (text == null || text.isEmpty()) return Collections.emptyList();
        List<String> lines = new ArrayList<>();
        String[] words = text.trim().split("\\s+");
        StringBuilder cur = new StringBuilder();
        for (String w : words) {
            if (cur.length() == 0) {
                cur.append(w);
            } else {
                String candidate = cur + " " + w;
                if (measurer.width(candidate, bold) <= maxWidth) {
                    cur.append(' ').append(w);
                } else {
                    lines.add(cur.toString());
                    cur.setLength(0);
                    cur.append(w);
                }
            }
        }
        if (cur.length() > 0) {
            lines.add(cur.toString());
        }
        return lines;
    }
}
