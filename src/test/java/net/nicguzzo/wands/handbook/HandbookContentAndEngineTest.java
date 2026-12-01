package net.nicguzzo.wands.handbook;

import net.nicguzzo.wands.client.handbook.HandbookData;
import net.nicguzzo.wands.client.handbook.HandbookModel.*;
import net.nicguzzo.wands.client.handbook.HandbookPaginator;
import net.nicguzzo.wands.client.handbook.HandbookParser;
import net.nicguzzo.wands.client.handbook.media.WebPDecoder;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class HandbookContentAndEngineTest {

    private static final HandbookPaginator.TextMeasurer MOCK_MEASURER = new HandbookPaginator.TextMeasurer() {
        @Override
        public int width(String text, boolean bold) {
            if (text == null || text.isEmpty()) return 0;
            return text.length() * (bold ? 6 : 5);
        }

        @Override
        public int lineHeight() {
            return 9;
        }
    };

    private static final HandbookParser.TokenResolver MOCK_RESOLVER = new HandbookParser.TokenResolver() {
        @Override
        public String resolveKey(String keyId) {
            String canonical = HandbookData.resolveCanonicalKeyName(keyId);
            assertNotNull(canonical, "Unknown {key:...} token in handbook Markdown: " + keyId);
            return canonical;
        }

        @Override
        public String resolveItemName(String itemId) {
            assertTrue(itemId.contains(":"), "Expected namespaced item ID: " + itemId);
            return itemId.substring(itemId.indexOf(':') + 1);
        }

        @Override
        public String resolveConfig(String configKey) {
            return "64";
        }
    };

    private String readTextResource(String path) throws IOException {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(path)) {
            assertNotNull(in, "Missing handbook resource: " + path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private boolean resourceExists(String path) {
        return getClass().getClassLoader().getResource(path) != null;
    }

    private String texIdToClasspath(String texId) {
        int colon = texId.indexOf(':');
        String ns = colon >= 0 ? texId.substring(0, colon) : "wands";
        String p = colon >= 0 ? texId.substring(colon + 1) : texId;
        return "assets/" + ns + "/" + p;
    }

    @Test
    void validatesEntireShippedBookContentLinksRecipesImagesAndModes() throws IOException {
        String bookJson = readTextResource("assets/wands/handbook/book.json");
        String recipesJson = readTextResource("assets/wands/handbook/recipes.json");

        List<ChapterDef> chapterDefs = HandbookData.parseBookJsonString(bookJson);
        Map<String, RecipeDef> recipes = HandbookData.parseRecipesJsonString(recipesJson);

        assertEquals(6, chapterDefs.size(), "Expected 6 bookmark chapters");
        assertTrue(recipes.size() >= 11, "Expected all wand, palette, blueprint, and bag recipes");

        List<String> titles = new ArrayList<>();
        List<List<Block>> allBlocks = new ArrayList<>();

        for (ChapterDef ch : chapterDefs) {
            assertTrue(resourceExists(texIdToClasspath(ch.iconTexture)),
                    "Missing chapter icon texture: " + ch.iconTexture);
            titles.add(ch.fallbackTitle);

            List<Block> blocks = new ArrayList<>();
            for (int fi = 0; fi < ch.files.size(); fi++) {
                String md = readTextResource("assets/wands/handbook/en_us/" + ch.files.get(fi));
                if (fi > 0 && !blocks.isEmpty()) {
                    blocks.add(PageBreakBlock.INSTANCE);
                }
                blocks.addAll(HandbookParser.parseMarkdown(md, MOCK_RESOLVER));
            }
            assertFalse(blocks.isEmpty(), "Chapter produced no blocks: " + ch.id);
            allBlocks.add(blocks);
        }

        HandbookPaginator.ImageDimProber prober = texId -> {
            String cp = texIdToClasspath(texId);
            assertTrue(resourceExists(cp), "Missing handbook image resource: " + texId + " (" + cp + ")");
            try (InputStream in = getClass().getClassLoader().getResourceAsStream(cp)) {
                byte[] header = in.readNBytes(64);
                WebPDecoder.ImageHeaderInfo d = WebPDecoder.probeHeaderBytes(header);
                assertNotNull(d, "Could not probe header for " + texId);
                return new int[]{d.width, d.height};
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        };

        CompiledBook book = HandbookPaginator.paginateBook(
                chapterDefs, titles, allBlocks, recipes, MOCK_MEASURER, prober);

        // Verify all 14 modes map to valid Mode chapter spreads
        for (String modeName : HandbookData.CANONICAL_MODE_NAMES) {
            AnchorTarget target = book.modeTargets.get(modeName);
            assertNotNull(target, "Missing mode_anchors entry for mode " + modeName);
            PaginatedChapter targetCh = book.chapters.get(target.chapterIndex);
            assertTrue(targetCh.anchorToSpread.containsKey(target.anchorId),
                    "Mode anchor #" + target.anchorId + " not found in chapter " + targetCh.def.id);
        }

        // Verify all links, recipe IDs, and mode grid icons across all chapters
        for (int ci = 0; ci < allBlocks.size(); ci++) {
            for (Block b : allBlocks.get(ci)) {
                if (b instanceof RecipeBlock rb) {
                    assertTrue(recipes.containsKey(rb.recipeId), "Unknown recipe ID: " + rb.recipeId);
                } else if (b instanceof ModeGridBlock mgb) {
                    assertEquals(14, mgb.entries.size(), "Mode grid should list all 14 modes");
                    for (ModeGridEntry e : mgb.entries) {
                        assertTrue(resourceExists(texIdToClasspath(e.iconTexture)),
                                "Missing mode grid icon: " + e.iconTexture);
                        AnchorTarget resolved = book.resolveLink(ci, e.targetLink);
                        assertNotNull(resolved, "Broken mode grid link: " + e.targetLink);
                    }
                } else if (b instanceof ParagraphBlock pb) {
                    for (Span s : pb.spans) {
                        if (s.kind == Span.Kind.LINK) {
                            AnchorTarget resolved = book.resolveLink(ci, s.target);
                            assertNotNull(resolved, "Broken Markdown link in chapter "
                                    + chapterDefs.get(ci).id + ": " + s.target);
                            if (s.target.contains("#")) {
                                String anchor = s.target.substring(s.target.indexOf('#') + 1).toLowerCase(Locale.ROOT);
                                PaginatedChapter destCh = book.chapters.get(resolved.chapterIndex);
                                assertTrue(destCh.anchorToSpread.containsKey(anchor),
                                        "Broken anchor #" + anchor + " in link " + s.target);
                            }
                        }
                    }
                }
            }
        }

        // Verify search returns high-signal matches
        List<SearchEntry> circleHits = book.search("circle", 5);
        assertFalse(circleHits.isEmpty(), "Expected search results for 'circle'");
        assertTrue(circleHits.get(0).title.toLowerCase(Locale.ROOT).contains("circle"));

        List<SearchEntry> shaderHits = book.search("shaders", 5);
        assertFalse(shaderHits.isEmpty(), "Expected search results for 'shaders'");
        assertEquals("config", book.chapters.get(shaderHits.get(0).chapterIndex).def.id);

        List<SearchEntry> bpHits = book.search("blueprint", 5);
        assertFalse(bpHits.isEmpty(), "Expected search results for 'blueprint'");
    }

    @Test
    void preventsOrphanHeadingsAndRepeatsTableHeadersAcrossPages() {
        StringBuilder md = new StringBuilder();
        md.append("# Top\n\n");
        // Fill ~140px with short paragraphs so only ~25px remains before heading
        for (int i = 0; i < 8; i++) {
            md.append("Paragraph line number ").append(i).append(" with enough text.\n\n");
        }
        md.append("## Moved Heading {#moved}\n\n");
        md.append("Body paragraph right after the heading.\n\n");

        // Tall table that must split across pages
        md.append("| Col A | Col B |\n|---|---|\n");
        for (int r = 0; r < 20; r++) {
            md.append("| Row ").append(r).append(" | Value ").append(r).append(" |\n");
        }

        List<Block> blocks = HandbookParser.parseMarkdown(md.toString(), MOCK_RESOLVER);
        ChapterDef def = new ChapterDef("test", "test", "Test", "wands:textures/item/diamond_wand.png",
                0, List.of("test.md"), Map.of());
        CompiledBook book = HandbookPaginator.paginateBook(
                List.of(def), List.of("Test"), List.of(blocks), Map.of(), MOCK_MEASURER, id -> new int[]{64, 64});

        PaginatedChapter ch = book.chapters.get(0);
        assertTrue(ch.totalPages >= 3, "Expected multi-page pagination");

        // Check that Heading '#moved' is NOT the last element of any page
        for (BookSpread sp : ch.spreads) {
            for (BookPage pg : new BookPage[]{sp.left, sp.right}) {
                if (pg == null || pg.elements.isEmpty()) continue;
                LayoutElement last = pg.elements.get(pg.elements.size() - 1);
                if (last instanceof HeadingElement he) {
                    assertNotEquals("moved", he.anchorId, "Heading should not be orphaned at bottom of page");
                }
            }
        }

        // Verify repeated table header row on continuation TableElement
        int tableElementsWithHeader = 0;
        for (BookSpread sp : ch.spreads) {
            for (BookPage pg : new BookPage[]{sp.left, sp.right}) {
                if (pg == null) continue;
                for (LayoutElement el : pg.elements) {
                    if (el instanceof TableElement te && !te.rows.isEmpty() && te.rows.get(0).isHeader) {
                        tableElementsWithHeader++;
                    }
                }
            }
        }
        assertTrue(tableElementsWithHeader >= 2, "Expected split table to repeat header row across pages");
    }
}
