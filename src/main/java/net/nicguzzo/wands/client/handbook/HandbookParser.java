package net.nicguzzo.wands.client.handbook;

import net.nicguzzo.wands.client.handbook.HandbookModel.*;
import org.commonmark.ext.gfm.tables.TableBody;
import org.commonmark.ext.gfm.tables.TableCell;
import org.commonmark.ext.gfm.tables.TableHead;
import org.commonmark.ext.gfm.tables.TableRow;
import org.commonmark.ext.gfm.tables.TablesExtension;
import org.commonmark.node.BlockQuote;
import org.commonmark.node.BulletList;
import org.commonmark.node.Code;
import org.commonmark.node.Emphasis;
import org.commonmark.node.FencedCodeBlock;
import org.commonmark.node.HardLineBreak;
import org.commonmark.node.Heading;
import org.commonmark.node.Image;
import org.commonmark.node.Link;
import org.commonmark.node.ListItem;
import org.commonmark.node.Node;
import org.commonmark.node.OrderedList;
import org.commonmark.node.Paragraph;
import org.commonmark.node.SoftLineBreak;
import org.commonmark.node.StrongEmphasis;
import org.commonmark.node.Text;
import org.commonmark.node.ThematicBreak;
import org.commonmark.parser.Parser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses handbook Markdown documents into structured HandbookModel.Block lists using commonmark-java
 * plus GFM tables and custom inline/block directives ({key:...}, {item:...}, {config:...}, recipe, mode-grid, spotlight).
 */
public final class HandbookParser {

    public interface TokenResolver {
        String resolveKey(String keyId);
        String resolveItemName(String itemId);
        String resolveConfig(String configKey);
    }

    private static final Parser PARSER = Parser.builder()
            .extensions(Collections.singletonList(TablesExtension.create()))
            .build();

    private static final Pattern INLINE_TOKEN = Pattern.compile("\\{(key|item|config):([^}]+)}");
    private static final Pattern HEADING_ANCHOR = Pattern.compile("^(.*?)\\s*\\{#([a-zA-Z0-9_\\-]+)}\\s*$");
    private static final Pattern IMAGE_SIZE_SUFFIX = Pattern.compile("^(.+?)\\s*=\\s*(\\d+)x(\\d+)\\s*$");

    private HandbookParser() {}

    public static List<Block> parseMarkdown(String markdown, TokenResolver resolver) {
        if (markdown == null || markdown.isEmpty()) {
            return Collections.emptyList();
        }
        Node doc = PARSER.parse(markdown);
        List<Block> out = new ArrayList<>();
        visitChildren(doc, out, resolver, false, 0);
        return out;
    }

    private static void visitChildren(Node parent, List<Block> out, TokenResolver resolver,
                                      boolean inCallout, int indentPx) {
        for (Node node = parent.getFirstChild(); node != null; node = node.getNext()) {
            if (node instanceof Heading heading) {
                String rawTitle = collectPlainText(heading).trim();
                String title = rawTitle;
                String anchorId;
                Matcher m = HEADING_ANCHOR.matcher(rawTitle);
                if (m.matches()) {
                    title = m.group(1).trim();
                    anchorId = m.group(2).toLowerCase(Locale.ROOT);
                } else {
                    anchorId = slugify(title);
                }
                out.add(new HeadingBlock(heading.getLevel(), title, anchorId));
            } else if (node instanceof Paragraph p) {
                Image standaloneImg = getStandaloneImage(p);
                if (standaloneImg != null) {
                    out.add(parseImage(standaloneImg));
                } else {
                    List<Span> spans = new ArrayList<>();
                    collectSpans(p, spans, resolver, false, false, null);
                    if (!spans.isEmpty()) {
                        out.add(new ParagraphBlock(spans, inCallout, "", indentPx));
                    }
                }
            } else if (node instanceof BulletList bl) {
                for (Node li = bl.getFirstChild(); li != null; li = li.getNext()) {
                    if (li instanceof ListItem) {
                        visitListItem(li, out, resolver, inCallout, "\u2022", indentPx + 2);
                    }
                }
            } else if (node instanceof OrderedList ol) {
                int num = ol.getMarkerStartNumber() != null ? ol.getMarkerStartNumber() : 1;
                for (Node li = ol.getFirstChild(); li != null; li = li.getNext()) {
                    if (li instanceof ListItem) {
                        visitListItem(li, out, resolver, inCallout, num + ".", indentPx + 2);
                        num++;
                    }
                }
            } else if (node instanceof BlockQuote bq) {
                visitChildren(bq, out, resolver, true, indentPx + 4);
            } else if (node instanceof ThematicBreak) {
                out.add(PageBreakBlock.INSTANCE);
            } else if (node instanceof org.commonmark.ext.gfm.tables.TableBlock tb) {
                HandbookModel.TableBlock parsed = parseTable(tb, resolver);
                if (parsed != null) {
                    out.add(parsed);
                }
            } else if (node instanceof FencedCodeBlock fcb) {
                parseFencedBlock(fcb, out);
            }
        }
    }

    private static void visitListItem(Node listItem, List<Block> out, TokenResolver resolver,
                                      boolean inCallout, String bullet, int indentPx) {
        boolean firstParagraph = true;
        for (Node child = listItem.getFirstChild(); child != null; child = child.getNext()) {
            if (child instanceof Paragraph p) {
                List<Span> spans = new ArrayList<>();
                collectSpans(p, spans, resolver, false, false, null);
                if (!spans.isEmpty()) {
                    out.add(new ParagraphBlock(spans, inCallout, firstParagraph ? bullet : "", indentPx));
                    firstParagraph = false;
                }
            } else if (child instanceof BulletList || child instanceof OrderedList) {
                visitChildren(listItem, out, resolver, inCallout, indentPx + 6);
                break;
            }
        }
    }

    private static Image getStandaloneImage(Paragraph p) {
        Node first = p.getFirstChild();
        if (first instanceof Image img && first.getNext() == null) {
            return img;
        }
        return null;
    }

    private static ImageBlock parseImage(Image img) {
        String caption = collectPlainText(img).trim();
        String dest = img.getDestination() != null ? img.getDestination().trim() : "";
        int maxW = 126;
        int maxH = 84;

        // Optional size hint in image title ("120x70") or destination suffix
        String title = img.getTitle();
        if (title != null && title.matches("\\d+x\\d+")) {
            String[] parts = title.split("x");
            maxW = Integer.parseInt(parts[0]);
            maxH = Integer.parseInt(parts[1]);
        } else {
            Matcher m = IMAGE_SIZE_SUFFIX.matcher(dest);
            if (m.matches()) {
                dest = m.group(1).trim();
                maxW = Integer.parseInt(m.group(2));
                maxH = Integer.parseInt(m.group(3));
            }
        }

        String resolvedTex = resolveTextureId(dest);
        return new ImageBlock(resolvedTex, caption, maxW, maxH);
    }

    public static String resolveTextureId(String dest) {
        if (dest == null || dest.isEmpty()) return "";
        if (dest.contains(":")) {
            return dest;
        }
        if (dest.startsWith("textures/")) {
            return "wands:" + dest;
        }
        return "wands:textures/handbook/" + dest;
    }

    private static HandbookModel.TableBlock parseTable(org.commonmark.ext.gfm.tables.TableBlock tb,
                                                       TokenResolver resolver) {
        List<List<Span>> headers = new ArrayList<>();
        List<List<List<Span>>> rows = new ArrayList<>();

        for (Node section = tb.getFirstChild(); section != null; section = section.getNext()) {
            if (section instanceof TableHead) {
                for (Node rowNode = section.getFirstChild(); rowNode != null; rowNode = rowNode.getNext()) {
                    if (rowNode instanceof TableRow) {
                        for (Node cell = rowNode.getFirstChild(); cell != null; cell = cell.getNext()) {
                            if (cell instanceof TableCell) {
                                List<Span> cellSpans = new ArrayList<>();
                                collectSpans(cell, cellSpans, resolver, true, false, null);
                                headers.add(cellSpans);
                            }
                        }
                    }
                }
            } else if (section instanceof TableBody) {
                for (Node rowNode = section.getFirstChild(); rowNode != null; rowNode = rowNode.getNext()) {
                    if (rowNode instanceof TableRow) {
                        List<List<Span>> rowCells = new ArrayList<>();
                        for (Node cell = rowNode.getFirstChild(); cell != null; cell = cell.getNext()) {
                            if (cell instanceof TableCell) {
                                List<Span> cellSpans = new ArrayList<>();
                                collectSpans(cell, cellSpans, resolver, false, false, null);
                                rowCells.add(cellSpans);
                            }
                        }
                        if (!rowCells.isEmpty()) {
                            rows.add(rowCells);
                        }
                    }
                }
            }
        }

        if (headers.isEmpty() && rows.isEmpty()) return null;
        return new HandbookModel.TableBlock(headers, rows);
    }

    private static void parseFencedBlock(FencedCodeBlock fcb, List<Block> out) {
        String info = fcb.getInfo() != null ? fcb.getInfo().trim().toLowerCase(Locale.ROOT) : "";
        String literal = fcb.getLiteral() != null ? fcb.getLiteral().trim() : "";

        if ("recipe".equals(info)) {
            String recipeId = "";
            String title = "";
            for (String rawLine : literal.split("\\r?\\n")) {
                String line = rawLine.trim();
                if (line.isEmpty()) continue;
                if (line.startsWith("id:")) {
                    recipeId = line.substring(3).trim();
                } else if (line.startsWith("title:")) {
                    title = line.substring(6).trim();
                } else if (recipeId.isEmpty()) {
                    recipeId = line;
                }
            }
            if (!recipeId.isEmpty()) {
                out.add(new RecipeBlock(recipeId, title));
            }
        } else if ("mode-grid".equals(info)) {
            List<ModeGridEntry> entries = new ArrayList<>();
            for (String rawLine : literal.split("\\r?\\n")) {
                String line = rawLine.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] parts = line.split("\\|");
                if (parts.length >= 4) {
                    entries.add(new ModeGridEntry(
                            parts[0].trim(),
                            parts[1].trim(),
                            resolveTextureId(parts[2].trim()),
                            parts[3].trim()
                    ));
                }
            }
            if (!entries.isEmpty()) {
                out.add(new ModeGridBlock(entries));
            }
        } else if ("spotlight".equals(info)) {
            String itemId = "";
            String title = "";
            String subtitle = "";
            for (String rawLine : literal.split("\\r?\\n")) {
                String line = rawLine.trim();
                if (line.startsWith("item:")) itemId = line.substring(5).trim();
                else if (line.startsWith("title:")) title = line.substring(6).trim();
                else if (line.startsWith("subtitle:")) subtitle = line.substring(9).trim();
            }
            if (!itemId.isEmpty()) {
                out.add(new SpotlightBlock(itemId, title, subtitle));
            }
        } else if (!literal.isEmpty()) {
            List<Span> spans = Collections.singletonList(Span.code(literal.replace('\n', ' ')));
            out.add(new ParagraphBlock(spans, true, "", 2));
        }
    }

    private static void collectSpans(Node parent, List<Span> out, TokenResolver resolver,
                                     boolean bold, boolean italic, String linkTarget) {
        for (Node n = parent.getFirstChild(); n != null; n = n.getNext()) {
            if (n instanceof Text text) {
                expandInlineTokens(text.getLiteral(), out, resolver, bold, italic, linkTarget);
            } else if (n instanceof StrongEmphasis) {
                collectSpans(n, out, resolver, true, italic, linkTarget);
            } else if (n instanceof Emphasis) {
                collectSpans(n, out, resolver, bold, true, linkTarget);
            } else if (n instanceof Code code) {
                out.add(Span.code(code.getLiteral()));
            } else if (n instanceof Link link) {
                String dest = link.getDestination() != null ? link.getDestination().trim() : "";
                collectSpans(link, out, resolver, bold, italic, dest);
            } else if (n instanceof SoftLineBreak) {
                out.add(linkTarget != null
                        ? Span.link(" ", linkTarget, bold, italic)
                        : Span.text(" ", bold, italic));
            } else if (n instanceof HardLineBreak) {
                out.add(Span.text("\n", bold, italic));
            } else if (n instanceof Image img) {
                // Inline image fallback as text caption
                String cap = collectPlainText(img).trim();
                if (!cap.isEmpty()) {
                    out.add(Span.text(cap, bold, italic));
                }
            }
        }
    }

    private static void expandInlineTokens(String text, List<Span> out, TokenResolver resolver,
                                           boolean bold, boolean italic, String linkTarget) {
        if (text == null || text.isEmpty()) return;
        Matcher m = INLINE_TOKEN.matcher(text);
        int last = 0;
        while (m.find()) {
            if (m.start() > last) {
                String prefix = text.substring(last, m.start());
                out.add(linkTarget != null
                        ? Span.link(prefix, linkTarget, bold, italic)
                        : Span.text(prefix, bold, italic));
            }
            String kind = m.group(1);
            String arg = m.group(2).trim();
            switch (kind) {
                case "key": {
                    String resolved = resolver != null ? resolver.resolveKey(arg) : arg;
                    out.add(Span.keyBadge(arg, resolved));
                    break;
                }
                case "item": {
                    String resolved = resolver != null ? resolver.resolveItemName(arg) : arg;
                    out.add(Span.inlineItem(arg, resolved));
                    break;
                }
                case "config": {
                    String resolved = resolver != null ? resolver.resolveConfig(arg) : arg;
                    out.add(linkTarget != null
                            ? Span.link(resolved, linkTarget, bold, italic)
                            : Span.text(resolved, bold, italic));
                    break;
                }
                default:
                    out.add(Span.text(m.group(0), bold, italic));
                    break;
            }
            last = m.end();
        }
        if (last < text.length()) {
            String tail = text.substring(last);
            out.add(linkTarget != null
                    ? Span.link(tail, linkTarget, bold, italic)
                    : Span.text(tail, bold, italic));
        }
    }

    private static String collectPlainText(Node node) {
        StringBuilder sb = new StringBuilder();
        collectPlainTextRec(node, sb);
        return sb.toString();
    }

    private static void collectPlainTextRec(Node node, StringBuilder sb) {
        for (Node n = node.getFirstChild(); n != null; n = n.getNext()) {
            if (n instanceof Text t) {
                sb.append(t.getLiteral());
            } else if (n instanceof Code c) {
                sb.append(c.getLiteral());
            } else if (n instanceof SoftLineBreak || n instanceof HardLineBreak) {
                sb.append(' ');
            } else {
                collectPlainTextRec(n, sb);
            }
        }
    }

    public static String slugify(String title) {
        if (title == null) return "";
        String s = title.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9\\s\\-_]", "")
                .trim()
                .replaceAll("\\s+", "-");
        return s;
    }
}
