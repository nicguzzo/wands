package net.nicguzzo.wands.client.handbook;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Pure-Java data model for the Building Wands in-game handbook:
 * parsed Markdown blocks, measured paginated spreads, crafting recipes, and search entries.
 */
public final class HandbookModel {

    private HandbookModel() {}

    // ===== Book & Recipe definitions (from JSON) =====

    public static final class ChapterDef {
        public final String id;
        public final String titleKey;
        public final String fallbackTitle;
        public final String iconTexture;
        public final int tabColorIndex;
        public final List<String> files;
        public final Map<String, String> modeAnchors; // WandProps.Mode.name() -> anchorId

        public ChapterDef(String id, String titleKey, String fallbackTitle, String iconTexture,
                          int tabColorIndex, List<String> files, Map<String, String> modeAnchors) {
            this.id = id;
            this.titleKey = titleKey;
            this.fallbackTitle = fallbackTitle;
            this.iconTexture = iconTexture;
            this.tabColorIndex = tabColorIndex;
            this.files = Collections.unmodifiableList(files);
            this.modeAnchors = Collections.unmodifiableMap(modeAnchors);
        }
    }

    public static final class RecipeDef {
        public final String id;
        public final String outputItem;
        public final int outputCount;
        /** 9 slots (row-major 3x3). Each slot is a list of candidate item IDs (empty list = empty slot). */
        public final List<List<String>> slots;

        public RecipeDef(String id, String outputItem, int outputCount, List<List<String>> slots) {
            this.id = id;
            this.outputItem = outputItem;
            this.outputCount = Math.max(1, outputCount);
            this.slots = Collections.unmodifiableList(slots);
        }
    }

    // ===== Inline rich spans =====

    public static final class Span {
        public enum Kind {
            TEXT,
            CODE,
            KEY_BADGE,
            LINK,
            INLINE_ITEM
        }

        public final Kind kind;
        public final String text;
        public final boolean bold;
        public final boolean italic;
        /** Link destination (chapter#anchor), key name, or item ID. */
        public final String target;

        public Span(Kind kind, String text, boolean bold, boolean italic, String target) {
            this.kind = kind;
            this.text = text != null ? text : "";
            this.bold = bold;
            this.italic = italic;
            this.target = target != null ? target : "";
        }

        public static Span text(String text, boolean bold, boolean italic) {
            return new Span(Kind.TEXT, text, bold, italic, "");
        }

        public static Span code(String text) {
            return new Span(Kind.CODE, text, false, false, "");
        }

        public static Span keyBadge(String keyId, String displayLabel) {
            return new Span(Kind.KEY_BADGE, displayLabel, false, false, keyId);
        }

        public static Span link(String text, String target, boolean bold, boolean italic) {
            return new Span(Kind.LINK, text, bold, italic, target);
        }

        public static Span inlineItem(String itemId, String displayName) {
            return new Span(Kind.INLINE_ITEM, displayName, false, false, itemId);
        }
    }

    // ===== Parsed Markdown blocks (pre-pagination) =====

    public interface Block {}

    public static final class HeadingBlock implements Block {
        public final int level;
        public final String text;
        public final String anchorId;

        public HeadingBlock(int level, String text, String anchorId) {
            this.level = level;
            this.text = text;
            this.anchorId = anchorId;
        }
    }

    public static final class ParagraphBlock implements Block {
        public final List<Span> spans;
        public final boolean isCallout;
        public final String bulletPrefix; // "" for plain paragraph, "•" or "1." for list items
        public final int indentPx;

        public ParagraphBlock(List<Span> spans, boolean isCallout, String bulletPrefix, int indentPx) {
            this.spans = Collections.unmodifiableList(spans);
            this.isCallout = isCallout;
            this.bulletPrefix = bulletPrefix != null ? bulletPrefix : "";
            this.indentPx = indentPx;
        }
    }

    public static final class ImageBlock implements Block {
        public final String textureId;
        public final String caption;
        public final int maxWidthPx;
        public final int maxHeightPx;

        public ImageBlock(String textureId, String caption, int maxWidthPx, int maxHeightPx) {
            this.textureId = textureId;
            this.caption = caption != null ? caption : "";
            this.maxWidthPx = maxWidthPx;
            this.maxHeightPx = maxHeightPx;
        }
    }

    public static final class TableBlock implements Block {
        public final List<List<Span>> headers;
        public final List<List<List<Span>>> rows;

        public TableBlock(List<List<Span>> headers, List<List<List<Span>>> rows) {
            this.headers = Collections.unmodifiableList(headers);
            this.rows = Collections.unmodifiableList(rows);
        }
    }

    public static final class RecipeBlock implements Block {
        public final String recipeId;
        public final String title;

        public RecipeBlock(String recipeId, String title) {
            this.recipeId = recipeId;
            this.title = title != null ? title : "";
        }
    }

    public static final class ModeGridEntry {
        public final String modeName;
        public final String label;
        public final String iconTexture;
        public final String targetLink;

        public ModeGridEntry(String modeName, String label, String iconTexture, String targetLink) {
            this.modeName = modeName;
            this.label = label;
            this.iconTexture = iconTexture;
            this.targetLink = targetLink;
        }
    }

    public static final class ModeGridBlock implements Block {
        public final List<ModeGridEntry> entries;

        public ModeGridBlock(List<ModeGridEntry> entries) {
            this.entries = Collections.unmodifiableList(entries);
        }
    }

    public static final class SpotlightBlock implements Block {
        public final String itemId;
        public final String title;
        public final String subtitle;

        public SpotlightBlock(String itemId, String title, String subtitle) {
            this.itemId = itemId;
            this.title = title != null ? title : "";
            this.subtitle = subtitle != null ? subtitle : "";
        }
    }

    public static final class PageBreakBlock implements Block {
        public static final PageBreakBlock INSTANCE = new PageBreakBlock();
        private PageBreakBlock() {}
    }

    // ===== Measured layout elements (post-pagination) =====

    public static final class PositionedSpan {
        public final int x;
        public final int width;
        public final Span span;

        public PositionedSpan(int x, int width, Span span) {
            this.x = x;
            this.width = width;
            this.span = span;
        }
    }

    public static final class MeasuredLine {
        public final List<PositionedSpan> spans;
        public final int height;

        public MeasuredLine(List<PositionedSpan> spans, int height) {
            this.spans = Collections.unmodifiableList(spans);
            this.height = height;
        }
    }

    public interface LayoutElement {
        int y();
        int height();
    }

    public static final class HeadingElement implements LayoutElement {
        public final int y;
        public final int height;
        public final int level;
        public final List<String> lines;
        public final String anchorId;

        public HeadingElement(int y, int height, int level, List<String> lines, String anchorId) {
            this.y = y;
            this.height = height;
            this.level = level;
            this.lines = Collections.unmodifiableList(lines);
            this.anchorId = anchorId;
        }

        @Override public int y() { return y; }
        @Override public int height() { return height; }
    }

    public static final class RichLinesElement implements LayoutElement {
        public final int y;
        public final int height;
        public final List<MeasuredLine> lines;
        public final boolean isCallout;
        public final String bulletPrefix;
        public final int indentPx;

        public RichLinesElement(int y, int height, List<MeasuredLine> lines,
                                boolean isCallout, String bulletPrefix, int indentPx) {
            this.y = y;
            this.height = height;
            this.lines = Collections.unmodifiableList(lines);
            this.isCallout = isCallout;
            this.bulletPrefix = bulletPrefix;
            this.indentPx = indentPx;
        }

        @Override public int y() { return y; }
        @Override public int height() { return height; }
    }

    public static final class ImageElement implements LayoutElement {
        public final int y;
        public final int height;
        public final String textureId;
        public final List<String> captionLines;
        public final int drawX;
        public final int drawW;
        public final int drawH;

        public ImageElement(int y, int height, String textureId, List<String> captionLines,
                            int drawX, int drawW, int drawH) {
            this.y = y;
            this.height = height;
            this.textureId = textureId;
            this.captionLines = Collections.unmodifiableList(captionLines);
            this.drawX = drawX;
            this.drawW = drawW;
            this.drawH = drawH;
        }

        @Override public int y() { return y; }
        @Override public int height() { return height; }
    }

    public static final class TableRowLayout {
        public final List<List<MeasuredLine>> cells;
        public final int height;
        public final boolean isHeader;

        public TableRowLayout(List<List<MeasuredLine>> cells, int height, boolean isHeader) {
            this.cells = Collections.unmodifiableList(cells);
            this.height = height;
            this.isHeader = isHeader;
        }
    }

    public static final class TableElement implements LayoutElement {
        public final int y;
        public final int height;
        public final List<TableRowLayout> rows;
        public final int[] colWidths;

        public TableElement(int y, int height, List<TableRowLayout> rows, int[] colWidths) {
            this.y = y;
            this.height = height;
            this.rows = Collections.unmodifiableList(rows);
            this.colWidths = colWidths;
        }

        @Override public int y() { return y; }
        @Override public int height() { return height; }
    }

    public static final class RecipeElement implements LayoutElement {
        public final int y;
        public final int height;
        public final String recipeId;
        public final String title;

        public RecipeElement(int y, int height, String recipeId, String title) {
            this.y = y;
            this.height = height;
            this.recipeId = recipeId;
            this.title = title;
        }

        @Override public int y() { return y; }
        @Override public int height() { return height; }
    }

    public static final class ModeGridElement implements LayoutElement {
        public final int y;
        public final int height;
        public final List<ModeGridEntry> entries;
        public final int cols;
        public final int tileW;
        public final int tileH;
        public final int gap;

        public ModeGridElement(int y, int height, List<ModeGridEntry> entries,
                               int cols, int tileW, int tileH, int gap) {
            this.y = y;
            this.height = height;
            this.entries = Collections.unmodifiableList(entries);
            this.cols = cols;
            this.tileW = tileW;
            this.tileH = tileH;
            this.gap = gap;
        }

        @Override public int y() { return y; }
        @Override public int height() { return height; }
    }

    public static final class SpotlightElement implements LayoutElement {
        public final int y;
        public final int height;
        public final String itemId;
        public final String title;
        public final List<String> subtitleLines;

        public SpotlightElement(int y, int height, String itemId, String title, List<String> subtitleLines) {
            this.y = y;
            this.height = height;
            this.itemId = itemId;
            this.title = title;
            this.subtitleLines = Collections.unmodifiableList(subtitleLines);
        }

        @Override public int y() { return y; }
        @Override public int height() { return height; }
    }

    // ===== Pages, Spreads, Chapters & Search =====

    public static final class BookPage {
        public final int pageNumber; // 1-based within chapter
        public final List<LayoutElement> elements;

        public BookPage(int pageNumber, List<LayoutElement> elements) {
            this.pageNumber = pageNumber;
            this.elements = Collections.unmodifiableList(elements);
        }
    }

    public static final class BookSpread {
        public final int spreadIndex; // 0-based
        public final BookPage left;
        public final BookPage right; // may be null if chapter has an odd number of pages

        public BookSpread(int spreadIndex, BookPage left, BookPage right) {
            this.spreadIndex = spreadIndex;
            this.left = left;
            this.right = right;
        }
    }

    public static final class AnchorTarget {
        public final int chapterIndex;
        public final int spreadIndex;
        public final String anchorId;

        public AnchorTarget(int chapterIndex, int spreadIndex, String anchorId) {
            this.chapterIndex = chapterIndex;
            this.spreadIndex = spreadIndex;
            this.anchorId = anchorId;
        }
    }

    public static final class PaginatedChapter {
        public final ChapterDef def;
        public final String title;
        public final List<BookSpread> spreads;
        public final int totalPages;
        public final Map<String, Integer> anchorToSpread;

        public PaginatedChapter(ChapterDef def, String title, List<BookSpread> spreads,
                                int totalPages, Map<String, Integer> anchorToSpread) {
            this.def = def;
            this.title = title;
            this.spreads = Collections.unmodifiableList(spreads);
            this.totalPages = totalPages;
            this.anchorToSpread = Collections.unmodifiableMap(anchorToSpread);
        }
    }

    public static final class SearchEntry {
        public final int chapterIndex;
        public final String chapterTitle;
        public final String anchorId;
        public final int spreadIndex;
        public final String title;
        public final String snippet;
        public final String normalizedTitle;
        public final String normalizedBody;

        public SearchEntry(int chapterIndex, String chapterTitle, String anchorId, int spreadIndex,
                           String title, String snippet, String fullBodyText) {
            this.chapterIndex = chapterIndex;
            this.chapterTitle = chapterTitle;
            this.anchorId = anchorId;
            this.spreadIndex = spreadIndex;
            this.title = title;
            this.snippet = snippet;
            this.normalizedTitle = title.toLowerCase(Locale.ROOT);
            this.normalizedBody = fullBodyText.toLowerCase(Locale.ROOT);
        }
    }

    public static final class CompiledBook {
        public final List<PaginatedChapter> chapters;
        public final Map<String, RecipeDef> recipes;
        public final Map<String, AnchorTarget> modeTargets; // Mode enum name -> AnchorTarget
        public final List<SearchEntry> searchIndex;

        public CompiledBook(List<PaginatedChapter> chapters,
                            Map<String, RecipeDef> recipes,
                            Map<String, AnchorTarget> modeTargets,
                            List<SearchEntry> searchIndex) {
            this.chapters = Collections.unmodifiableList(chapters);
            this.recipes = Collections.unmodifiableMap(recipes);
            this.modeTargets = Collections.unmodifiableMap(modeTargets);
            this.searchIndex = Collections.unmodifiableList(searchIndex);
        }

        public AnchorTarget resolveLink(int currentChapterIndex, String rawLink) {
            if (rawLink == null || rawLink.isEmpty()) return null;
            String link = rawLink.trim();
            String chapterId;
            String anchorId = "";
            int hash = link.indexOf('#');
            if (hash == 0) {
                chapterId = chapters.get(currentChapterIndex).def.id;
                anchorId = link.substring(1).toLowerCase(Locale.ROOT);
            } else if (hash > 0) {
                chapterId = link.substring(0, hash).toLowerCase(Locale.ROOT);
                anchorId = link.substring(hash + 1).toLowerCase(Locale.ROOT);
            } else {
                chapterId = link.toLowerCase(Locale.ROOT);
            }

            for (int i = 0; i < chapters.size(); i++) {
                PaginatedChapter ch = chapters.get(i);
                if (ch.def.id.equalsIgnoreCase(chapterId)) {
                    if (anchorId.isEmpty()) {
                        return new AnchorTarget(i, 0, "");
                    }
                    Integer spread = ch.anchorToSpread.get(anchorId);
                    if (spread != null) {
                        return new AnchorTarget(i, spread, anchorId);
                    }
                    return new AnchorTarget(i, 0, anchorId);
                }
            }
            return null;
        }

        public List<SearchEntry> search(String query, int maxResults) {
            if (query == null || query.trim().isEmpty()) {
                return Collections.emptyList();
            }
            String q = query.trim().toLowerCase(Locale.ROOT);
            String[] terms = q.split("\\s+");

            List<ScoredEntry> scored = new ArrayList<>();
            for (SearchEntry e : searchIndex) {
                int score = scoreEntry(e, q, terms);
                if (score > 0) {
                    scored.add(new ScoredEntry(e, score));
                }
            }
            scored.sort((a, b) -> Integer.compare(b.score, a.score));
            List<SearchEntry> out = new ArrayList<>(Math.min(maxResults, scored.size()));
            for (int i = 0; i < scored.size() && out.size() < maxResults; i++) {
                out.add(scored.get(i).entry);
            }
            return out;
        }

        private static int scoreEntry(SearchEntry e, String fullQuery, String[] terms) {
            int score = 0;
            if (e.normalizedTitle.equals(fullQuery)) score += 100;
            else if (e.normalizedTitle.startsWith(fullQuery)) score += 70;
            else if (e.normalizedTitle.contains(fullQuery)) score += 45;

            if (e.normalizedBody.contains(fullQuery)) score += 20;

            int matchedTerms = 0;
            for (String term : terms) {
                if (term.isEmpty()) continue;
                boolean inTitle = e.normalizedTitle.contains(term);
                boolean inBody = e.normalizedBody.contains(term);
                if (inTitle) {
                    score += 15;
                    matchedTerms++;
                } else if (inBody) {
                    score += 5;
                    matchedTerms++;
                }
            }
            if (matchedTerms < terms.length && score < 45) {
                return 0;
            }
            return score;
        }

        private static final class ScoredEntry {
            final SearchEntry entry;
            final int score;

            ScoredEntry(SearchEntry entry, int score) {
                this.entry = entry;
                this.score = score;
            }
        }
    }
}
