package net.nicguzzo.wands.client.handbook;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.nicguzzo.wands.client.handbook.HandbookModel.ChapterDef;
import net.nicguzzo.wands.client.handbook.HandbookModel.RecipeDef;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Pure-Java JSON parsing and schema helpers for book.json and recipes.json.
 * Kept free of Minecraft imports so unit tests run identically across Fabric, Forge, and NeoForge.
 */
public final class HandbookData {

    private static final Gson GSON = new Gson();

    public static final Set<String> CANONICAL_MODE_NAMES = Set.of(
            "DIRECTION", "ROW_COL", "FILL", "AREA", "BOX", "GRID", "LINE",
            "CIRCLE", "SPHERE", "ROCK", "COPY", "PASTE", "VEIN", "BLAST"
    );

    private static final Map<String, String> KEY_ALIASES;

    static {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("MENU", "MENU");
        m.put("WAND_MENU", "MENU");
        m.put("MODE", "MODE");
        m.put("WAND_MODE", "MODE");
        m.put("ACTION", "ACTION");
        m.put("WAND_ACTION", "ACTION");
        m.put("ORIENTATION", "ORIENTATION");
        m.put("WAND_ORIENTATION", "ORIENTATION");
        m.put("UNDO", "UNDO");
        m.put("WAND_UNDO", "UNDO");
        m.put("INVERT", "INVERT");
        m.put("WAND_INVERT", "INVERT");
        m.put("FILL", "FILL");
        m.put("WAND_FILL_CIRCLE", "FILL");
        m.put("ROTATE", "ROTATE");
        m.put("WAND_ROTATE", "ROTATE");
        m.put("CONF", "CONF");
        m.put("WAND_CONF", "CONF");
        m.put("M_INC", "M_INC");
        m.put("M_DEC", "M_DEC");
        m.put("N_INC", "N_INC");
        m.put("N_DEC", "N_DEC");
        m.put("TOGGLE_STAIRSLAB", "TOGGLE_STAIRSLAB");
        m.put("TOGGLE_STAIR_SLAB", "TOGGLE_STAIRSLAB");
        m.put("DIAGONAL_SPREAD", "DIAGONAL_SPREAD");
        m.put("AREA_DIAGONAL_SPREAD", "DIAGONAL_SPREAD");
        m.put("INC_SEL_BLK", "INC_SEL_BLK");
        m.put("INC_SEL_BLOCK", "INC_SEL_BLK");
        m.put("PALETTE_MODE", "PALETTE_MODE");
        m.put("WAND_PALETTE_MODE", "PALETTE_MODE");
        m.put("PALETTE_MENU", "PALETTE_MENU");
        m.put("CLEAR", "CLEAR");
        m.put("CLEAR_WAND", "CLEAR");
        m.put("PIN", "PIN");
        m.put("CYCLE_PALETTE", "CYCLE_PALETTE");
        m.put("BLUEPRINT", "BLUEPRINT");
        m.put("HANDBOOK", "HANDBOOK");
        KEY_ALIASES = Collections.unmodifiableMap(m);
    }

    private HandbookData() {}

    /** Resolves a Markdown {key:...} token name to its canonical WandsMod.WandKeys enum name, or null. */
    public static String resolveCanonicalKeyName(String rawKeyId) {
        if (rawKeyId == null || rawKeyId.isEmpty()) return null;
        return KEY_ALIASES.get(rawKeyId.trim().toUpperCase(Locale.ROOT));
    }

    public static List<ChapterDef> parseBookJsonString(String json) {
        List<ChapterDef> out = new ArrayList<>();
        if (json == null || json.isEmpty()) return out;
        JsonObject root = GSON.fromJson(json, JsonObject.class);
        if (root == null || !root.has("chapters")) return out;

        JsonArray arr = root.getAsJsonArray("chapters");
        for (JsonElement el : arr) {
            JsonObject obj = el.getAsJsonObject();
            String id = getStr(obj, "id", "");
            String titleKey = getStr(obj, "title_key", "handbook.wands.chapter." + id);
            String fallbackTitle = getStr(obj, "title", id);
            String icon = HandbookParser.resolveTextureId(getStr(obj, "icon", "wands:textures/item/diamond_wand.png"));
            int tabColor = obj.has("tab_color") ? obj.get("tab_color").getAsInt() : out.size();

            List<String> files = new ArrayList<>();
            if (obj.has("files") && obj.get("files").isJsonArray()) {
                for (JsonElement f : obj.getAsJsonArray("files")) {
                    files.add(f.getAsString());
                }
            }

            Map<String, String> modeAnchors = new LinkedHashMap<>();
            if (obj.has("mode_anchors") && obj.get("mode_anchors").isJsonObject()) {
                JsonObject ma = obj.getAsJsonObject("mode_anchors");
                for (Map.Entry<String, JsonElement> entry : ma.entrySet()) {
                    modeAnchors.put(entry.getKey(), entry.getValue().getAsString());
                }
            }

            out.add(new ChapterDef(id, titleKey, fallbackTitle, icon, tabColor, files, modeAnchors));
        }
        return out;
    }

    public static Map<String, RecipeDef> parseRecipesJsonString(String json) {
        Map<String, RecipeDef> out = new LinkedHashMap<>();
        if (json == null || json.isEmpty()) return out;
        JsonObject root = GSON.fromJson(json, JsonObject.class);
        if (root == null || !root.has("recipes")) return out;

        JsonObject recipesObj = root.getAsJsonObject("recipes");
        for (Map.Entry<String, JsonElement> entry : recipesObj.entrySet()) {
            String recipeId = entry.getKey();
            JsonObject rObj = entry.getValue().getAsJsonObject();
            String output = getStr(rObj, "output", "");
            int count = rObj.has("count") ? rObj.get("count").getAsInt() : 1;

            List<List<String>> slots = new ArrayList<>(9);
            if (rObj.has("pattern") && rObj.has("key")) {
                JsonArray pattern = rObj.getAsJsonArray("pattern");
                JsonObject keyMap = rObj.getAsJsonObject("key");
                for (int row = 0; row < 3; row++) {
                    String rowStr = row < pattern.size() ? pattern.get(row).getAsString() : "   ";
                    for (int col = 0; col < 3; col++) {
                        char ch = col < rowStr.length() ? rowStr.charAt(col) : ' ';
                        if (ch == ' ' || !keyMap.has(String.valueOf(ch))) {
                            slots.add(Collections.emptyList());
                        } else {
                            slots.add(parseIngredientCandidates(keyMap.get(String.valueOf(ch))));
                        }
                    }
                }
            } else if (rObj.has("ingredients")) {
                JsonArray ingArr = rObj.getAsJsonArray("ingredients");
                for (int i = 0; i < 9; i++) {
                    if (i < ingArr.size()) {
                        slots.add(parseIngredientCandidates(ingArr.get(i)));
                    } else {
                        slots.add(Collections.emptyList());
                    }
                }
            } else {
                for (int i = 0; i < 9; i++) slots.add(Collections.emptyList());
            }

            out.put(recipeId, new RecipeDef(recipeId, output, count, slots));
        }
        return out;
    }

    private static List<String> parseIngredientCandidates(JsonElement el) {
        List<String> list = new ArrayList<>();
        if (el.isJsonPrimitive()) {
            String s = el.getAsString().trim();
            if (!s.isEmpty()) list.add(s);
        } else if (el.isJsonArray()) {
            for (JsonElement item : el.getAsJsonArray()) {
                String s = item.getAsString().trim();
                if (!s.isEmpty()) list.add(s);
            }
        }
        return Collections.unmodifiableList(list);
    }

    private static String getStr(JsonObject obj, String key, String def) {
        return obj.has(key) && !obj.get(key).isJsonNull() ? obj.get(key).getAsString() : def;
    }
}
