package net.nicguzzo.wands.client.handbook;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.nicguzzo.wands.WandsMod;
import net.nicguzzo.wands.client.WandsModClient;
import net.nicguzzo.wands.client.handbook.HandbookModel.*;
import net.nicguzzo.wands.client.handbook.media.HandbookImageCache;
import net.nicguzzo.wands.compat.Compat;
import net.nicguzzo.wands.compat.RcId;
import net.nicguzzo.wands.config.WandsConfig;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Loads book.json, recipes.json, and locale-resolved Markdown files from Minecraft's ResourceManager,
 * resolves live keybinds/items/config values, and compiles the paginated HandbookModel.CompiledBook.
 */
public final class HandbookLoader {

    private static final RcId BOOK_JSON_ID = RcId.fromNamespaceAndPath(WandsMod.MOD_ID, "handbook/book.json");
    private static final RcId RECIPES_JSON_ID = RcId.fromNamespaceAndPath(WandsMod.MOD_ID, "handbook/recipes.json");

    private HandbookLoader() {}

    public static CompiledBook loadFromClient(Font font, HandbookImageCache imageCache) {
        Minecraft mc = Minecraft.getInstance();
        ResourceManager rm = mc.getResourceManager();
        String lang = HandbookCompat.getSelectedLanguageCode();

        List<ChapterDef> chapterDefs = loadBookJson(rm);
        Map<String, RecipeDef> recipes = loadRecipesJson(rm);

        HandbookParser.TokenResolver resolver = createClientTokenResolver();
        List<String> resolvedTitles = new ArrayList<>(chapterDefs.size());
        List<List<Block>> allChapterBlocks = new ArrayList<>(chapterDefs.size());

        for (ChapterDef def : chapterDefs) {
            Component titleComp = Compat.translatable(def.titleKey);
            String titleStr = titleComp.getString();
            if (titleStr.equals(def.titleKey) && !def.fallbackTitle.isEmpty()) {
                titleStr = def.fallbackTitle;
            }
            resolvedTitles.add(titleStr);

            List<Block> combined = new ArrayList<>();
            for (int fi = 0; fi < def.files.size(); fi++) {
                String relFile = def.files.get(fi);
                String md = readLocalizedMarkdown(rm, lang, relFile);
                if (fi > 0 && !combined.isEmpty() && !md.isEmpty()) {
                    combined.add(PageBreakBlock.INSTANCE);
                }
                if (!md.isEmpty()) {
                    combined.addAll(HandbookParser.parseMarkdown(md, resolver));
                }
            }
            allChapterBlocks.add(combined);
        }

        HandbookPaginator.TextMeasurer measurer = new HandbookPaginator.TextMeasurer() {
            @Override
            public int width(String text, boolean bold) {
                if (text == null || text.isEmpty()) return 0;
                if (bold) {
                    return font.width(Compat.literal(text).withStyle(ChatFormatting.BOLD));
                }
                return font.width(text);
            }

            @Override
            public int lineHeight() {
                return font.lineHeight;
            }
        };

        HandbookPaginator.ImageDimProber prober = texId -> {
            RcId id = RcId.tryParse(texId);
            HandbookImageCache.ImageDimensions d = imageCache.probeDimensions(id);
            return new int[]{d.width, d.height};
        };

        return HandbookPaginator.paginateBook(chapterDefs, resolvedTitles, allChapterBlocks, recipes, measurer, prober);
    }

    public static List<ChapterDef> parseBookJsonString(String json) {
        return HandbookData.parseBookJsonString(json);
    }

    public static Map<String, RecipeDef> parseRecipesJsonString(String json) {
        return HandbookData.parseRecipesJsonString(json);
    }

    private static List<ChapterDef> loadBookJson(ResourceManager rm) {
        String json = readResourceText(rm, BOOK_JSON_ID);
        if (json == null) {
            WandsMod.LOGGER.warn("Missing handbook/book.json resource");
            return Collections.emptyList();
        }
        return parseBookJsonString(json);
    }

    private static Map<String, RecipeDef> loadRecipesJson(ResourceManager rm) {
        String json = readResourceText(rm, RECIPES_JSON_ID);
        if (json == null) {
            return Collections.emptyMap();
        }
        return parseRecipesJsonString(json);
    }

    private static String readLocalizedMarkdown(ResourceManager rm, String lang, String relFile) {
        // 1. Exact selected locale (e.g. es_ar)
        if (lang != null && !lang.isEmpty() && !"en_us".equals(lang)) {
            String exact = readResourceText(rm, RcId.fromNamespaceAndPath(WandsMod.MOD_ID, "handbook/" + lang + "/" + relFile));
            if (exact != null) return exact;

            // 2. Language-prefix fallback (e.g. es_ar -> es_es)
            int sep = lang.indexOf('_');
            if (sep > 0) {
                String prefix = lang.substring(0, sep);
                String fallbackLocale = prefix + "_" + prefix;
                if (!fallbackLocale.equals(lang)) {
                    String regional = readResourceText(rm, RcId.fromNamespaceAndPath(WandsMod.MOD_ID, "handbook/" + fallbackLocale + "/" + relFile));
                    if (regional != null) return regional;
                }
            }
        }
        // 3. Default English fallback
        String en = readResourceText(rm, RcId.fromNamespaceAndPath(WandsMod.MOD_ID, "handbook/en_us/" + relFile));
        return en != null ? en : "";
    }

    private static String readResourceText(ResourceManager rm, RcId id) {
        if (rm == null || id == null || id.id() == null) return null;
        try {
            Optional<Resource> res = rm.getResource(id.id());
            if (res.isEmpty()) return null;
            try (InputStream in = res.get().open()) {
                return new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            WandsMod.LOGGER.warn("Failed to read handbook resource {}: {}", id, e.getMessage());
            return null;
        }
    }

    private static HandbookParser.TokenResolver createClientTokenResolver() {
        return new HandbookParser.TokenResolver() {
            @Override
            public String resolveKey(String keyId) {
                if (keyId == null || keyId.isEmpty()) return "?";
                String upper = keyId.trim().toUpperCase(Locale.ROOT);
                // Convenience aliases matching README / lang names
                WandsMod.WandKeys wk = mapKeyName(upper);
                if (wk != null) {
                    String name = WandsModClient.getKeyName(wk);
                    if (name == null || name.isEmpty() || "key.keyboard.unknown".equalsIgnoreCase(name) || "Not Bound".equalsIgnoreCase(name)) {
                        return Compat.translatable("handbook.wands.unbound").getString();
                    }
                    return name;
                }
                return keyId;
            }

            @Override
            public String resolveItemName(String itemId) {
                Item item = Compat.getItemById(itemId);
                if (item != null && item != Items.AIR) {
                    return new ItemStack(item).getHoverName().getString();
                }
                return itemId;
            }

            @Override
            public String resolveConfig(String configKey) {
                if (WandsMod.config == null || configKey == null) return "?";
                switch (configKey.trim().toLowerCase(Locale.ROOT)) {
                    case "wooden_wand_limit": return String.valueOf(WandsMod.config.wooden_wand_limit);
                    case "stone_wand_limit": return String.valueOf(WandsMod.config.stone_wand_limit);
                    case "copper_wand_limit": return String.valueOf(WandsMod.config.copper_wand_limit);
                    case "iron_wand_limit": return String.valueOf(WandsMod.config.iron_wand_limit);
                    case "gold_wand_limit": return String.valueOf(WandsMod.config.gold_wand_limit);
                    case "diamond_wand_limit": return String.valueOf(WandsMod.config.diamond_wand_limit);
                    case "netherite_wand_limit": return String.valueOf(WandsMod.config.netherite_wand_limit);
                    case "creative_wand_limit": return String.valueOf(WandsMod.config.creative_wand_limit);
                    case "wooden_wand_durability": return String.valueOf(WandsMod.config.wooden_wand_durability);
                    case "stone_wand_durability": return String.valueOf(WandsMod.config.stone_wand_durability);
                    case "copper_wand_durability": return String.valueOf(WandsMod.config.copper_wand_durability);
                    case "iron_wand_durability": return String.valueOf(WandsMod.config.iron_wand_durability);
                    case "gold_wand_durability": return String.valueOf(WandsMod.config.gold_wand_durability);
                    case "diamond_wand_durability": return String.valueOf(WandsMod.config.diamond_wand_durability);
                    case "netherite_wand_durability": return String.valueOf(WandsMod.config.netherite_wand_durability);
                    case "blocks_per_xp": return String.valueOf(WandsConfig.getBlocksPerXp());
                    default: return configKey;
                }
            }
        };
    }

    public static WandsMod.WandKeys mapKeyName(String upper) {
        String canonical = HandbookData.resolveCanonicalKeyName(upper);
        if (canonical == null) {
            canonical = upper;
        }
        try {
            return WandsMod.WandKeys.valueOf(canonical);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }
}
