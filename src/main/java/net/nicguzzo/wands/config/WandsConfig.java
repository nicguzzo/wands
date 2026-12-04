package net.nicguzzo.wands.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import me.shedaniel.math.Color;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.nicguzzo.wands.WandsMod;
import net.nicguzzo.wands.compat.Compat;
import net.nicguzzo.wands.compat.RcId;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class WandsConfig {
    static public String configDir="";
    public enum HudMode {
        OFF, MINIMAL, FULL;

        @Override
        public String toString() {
            return name().substring(0, 1) + name().substring(1).toLowerCase();
        }
    }

    public static class ExtraTool_def{
        public String item;
        public boolean can_break;

        public ExtraTool_def() {}

        public ExtraTool_def(String item, boolean can_break) {
            this.item = item;
            this.can_break = can_break;
        }
    }
    public static class ExtraTool{
        public Item item;
        public TagKey<Item> tag;
        public boolean can_break;

        public ExtraTool() {}

        public ExtraTool(Item item, TagKey<Item> tag, boolean can_break) {
            this.item = item;
            this.tag = tag;
            this.can_break = can_break;
        }

        public boolean matches(ItemStack stack) {
            if (stack == null || stack.isEmpty()) {
                return false;
            }
            if (item != null && stack.is(item)) {
                return true;
            }
            return tag != null && stack.is(tag);
        }
    }

    private static WandsConfig INSTANCE = null;

    // Transient server-synced overrides (static fields are ignored by Gson and never saved to wands.json)
    private static volatile boolean hasServerOverrides = false;
    private static volatile float server_blocks_per_xp = 0.0f;
    private static volatile boolean server_destroy_in_survival_drop = true;
    private static volatile boolean server_survival_unenchanted_drops = true;
    private static volatile boolean server_mend_tools = true;

    public static void applyServerOverrides(float blocks_per_xp, boolean destroy_in_survival_drop,
                                            boolean survival_unenchanted_drops, boolean mend_tools) {
        server_blocks_per_xp = blocks_per_xp;
        server_destroy_in_survival_drop = destroy_in_survival_drop;
        server_survival_unenchanted_drops = survival_unenchanted_drops;
        server_mend_tools = mend_tools;
        hasServerOverrides = true;
    }

    public static void clearServerOverrides() {
        hasServerOverrides = false;
    }

    public static boolean hasServerOverrides() {
        return hasServerOverrides;
    }

    public static float getBlocksPerXp() {
        if (hasServerOverrides) {
            return server_blocks_per_xp;
        }
        return WandsMod.config != null ? WandsMod.config.blocks_per_xp : def_blocks_per_xp;
    }

    public static boolean isDestroyInSurvivalDrop() {
        if (hasServerOverrides) {
            return server_destroy_in_survival_drop;
        }
        return WandsMod.config == null || WandsMod.config.destroy_in_survival_drop;
    }

    public static boolean isSurvivalUnenchantedDrops() {
        if (hasServerOverrides) {
            return server_survival_unenchanted_drops;
        }
        return WandsMod.config == null || WandsMod.config.survival_unenchanted_drops;
    }

    public static boolean isMendTools() {
        if (hasServerOverrides) {
            return server_mend_tools;
        }
        return WandsMod.config == null || WandsMod.config.mend_tools;
    }

    //Server options
    final public static String[] default_pickaxe_allowed = {"minecraft:sea_lantern", "minecraft:glowstone"};
    final public static String[] default_axe_allowed = {};
    final public static String[] default_shovel_allowed = {};
    final public static String[] default_hoe_allowed = {"minecraft:moss_block"};
    final public static String[] default_shears_allowed = {};
    final public static String[] default_denied = {};
    static public float def_blocks_per_xp = 0.0f;
    static public int def_wooden_wand_limit = 32;
    static public int def_stone_wand_limit = 64;
    static public int def_copper_wand_limit = 128;
    static public int def_iron_wand_limit = 256;
    static public int def_gold_wand_limit = 512;
    static public int def_diamond_wand_limit = 512;
    static public int def_netherite_wand_limit = 1024;
    static public int def_creative_wand_limit = 8192;
    static public int def_wooden_wand_durability = 128;
    static public int def_stone_wand_durability = 256;
    static public int def_copper_wand_durability = 480;
    static public int def_iron_wand_durability = 640;
    static public int def_gold_wand_durability = 16;
    static public int def_diamond_wand_durability = 2048;
    static public int def_netherite_wand_durability = 4096;
    public ExtraTool_def[] extra_pickaxes = {};
    public ExtraTool_def[] extra_axes = {};
    public ExtraTool_def[] extra_shovels = {};
    public ExtraTool_def[] extra_hoes = {};
    public ExtraTool_def[] extra_shears = {};
    public boolean enable_powered_tools = true;
    public int powered_tool_energy_per_block = 400;
    static public volatile boolean listsDirty = true;
    static public List<ExtraTool> extra_pickaxes_list = new CopyOnWriteArrayList<>();
    static public List<ExtraTool> extra_axes_list = new CopyOnWriteArrayList<>();
    static public List<ExtraTool> extra_shovels_list = new CopyOnWriteArrayList<>();
    static public List<ExtraTool> extra_hoes_list = new CopyOnWriteArrayList<>();
    static public List<ExtraTool> extra_shears_list = new CopyOnWriteArrayList<>();
    static public int max_limit = 8192;
    public int max_limit___increment_this_if_your_machine_can_handle_it = max_limit;
    public float blocks_per_xp = def_blocks_per_xp;
    public int wooden_wand_limit = def_wooden_wand_limit;
    public int stone_wand_limit = def_stone_wand_limit;
    public int iron_wand_limit = def_iron_wand_limit;
    public int gold_wand_limit = def_gold_wand_limit;
    public int copper_wand_limit = def_copper_wand_limit;
    public int diamond_wand_limit = def_diamond_wand_limit;
    public int netherite_wand_limit = def_netherite_wand_limit;
    public int creative_wand_limit = def_creative_wand_limit;
    public int wooden_wand_durability = def_wooden_wand_durability;
    public int stone_wand_durability = def_stone_wand_durability;
    public int copper_wand_durability = def_copper_wand_durability;
    public int iron_wand_durability = def_iron_wand_durability;
    public int gold_wand_durability = def_gold_wand_durability;
    public int diamond_wand_durability = def_diamond_wand_durability;
    public int netherite_wand_durability = def_netherite_wand_durability;
    public boolean destroy_in_survival_drop = true;
    public boolean survival_unenchanted_drops = true;
    public boolean allow_wand_to_break = false; //deprecated
    public boolean allow_offhand_to_break = false; //deprecated
    public boolean allow_wooden_wand_to_break = true;
    public boolean allow_stone_wand_to_break = true;
    public boolean allow_copper_wand_to_break = true;
    public boolean allow_iron_wand_to_break = true;
    public boolean allow_gold_wand_to_break = true;
    public boolean allow_diamond_wand_to_break = false;
    public boolean allow_netherite_wand_to_break = false;
    public boolean allow_wooden_tools_to_break = true;
    public boolean allow_stone_tools_to_break = true;
    public boolean allow_iron_tools_to_break = true;
    public boolean allow_copper_tools_to_break = true;
    public boolean allow_diamond_tools_to_break = false;
    public boolean allow_netherite_tools_to_break = false;
    public boolean mend_tools = true;
    public boolean enable_vein_mode = true;
    public boolean enable_blast_mode = true;
    public boolean disable_destroy_replace = false;
    static public int def_magic_bag_1_limit = 17280; //10 full inventories
    static public int def_magic_bag_2_limit = 172800; //100 full inventories
    public int magic_bag_1_limit = def_magic_bag_1_limit;
    public int magic_bag_2_limit = def_magic_bag_2_limit;

    //Client options
    public float wand_mode_display_x_pos = 100.0f;
    public float wand_mode_display_y_pos = 100.0f;
    public float wand_tools_display_x_pos = 0.0f;
    public float wand_tools_display_y_pos = 100.0f;
    public float preview_opacity = 0.8f;
    public int wand_screen_x_offset = 0;
    public int wand_screen_y_offset = 0;
    public boolean fancy_preview = true;
    public boolean block_outlines = true;
    public boolean fill_outlines = true;
    public boolean copy_outlines = true;
    public boolean paste_outlines = true;
    public boolean lines = true;
    public boolean fat_lines = true;
    public boolean render_last = false;
    public HudMode hud_mode = HudMode.MINIMAL;
    public boolean show_tools_info = true;
    public boolean toast_in_action_bar = false;
    public boolean disable_info_messages = false;
    public boolean check_advancements = false;
    public String advancement_allow_stone_wand = "";
    public String advancement_allow_iron_wand = "";
    //public String advancement_allow_diamond_wand="minecraft:mine_diamond";
    public String advancement_allow_diamond_wand = "";
    public String advancement_allow_netherite_wand = "";
    public float fat_lines_width = 0.025f;
    public String block_outline_color = "220,220,220,255";
    public String bounding_box_color = "0,0,200,255";
    public String destroy_color = "220,0,0,255";
    public String tool_use_color = "240,240,0,255";
    public String start_color = "0,200,200,255";
    public String end_color = "0,200,0,255";
    public String line_color = "200,0,200,200";
    public String paste_bb_color = "80,40,0,255";
    public String block_color = "255,255,255,255";

    public String[] str_pickaxe_allowed = default_pickaxe_allowed;
    public String[] str_axe_allowed = default_axe_allowed;
    public String[] str_shovel_allowed = default_shovel_allowed;
    public String[] str_hoe_allowed = default_hoe_allowed;
    public String[] str_shears_allowed = default_shears_allowed;
    public String[] str_denied = default_denied;
    static public List<Block> pickaxe_allowed = new CopyOnWriteArrayList<>();
    static public List<Block> axe_allowed = new CopyOnWriteArrayList<>();
    static public List<Block> shovel_allowed = new CopyOnWriteArrayList<>();
    static public List<Block> hoe_allowed = new CopyOnWriteArrayList<>();
    static public List<Block> shears_allowed = new CopyOnWriteArrayList<>();
    static public List<Block> denied = new CopyOnWriteArrayList<>();
    static public List<TagKey<Block>> pickaxe_allowed_tags = new CopyOnWriteArrayList<>();
    static public List<TagKey<Block>> axe_allowed_tags = new CopyOnWriteArrayList<>();
    static public List<TagKey<Block>> shovel_allowed_tags = new CopyOnWriteArrayList<>();
    static public List<TagKey<Block>> hoe_allowed_tags = new CopyOnWriteArrayList<>();
    static public List<TagKey<Block>> shears_allowed_tags = new CopyOnWriteArrayList<>();
    static public List<TagKey<Block>> denied_tags = new CopyOnWriteArrayList<>();
    static public Color c_block_outline;
    static public Color c_bounding_box;
    static public Color c_destroy;
    static public Color c_tool_use;
    static public Color c_start;
    static public Color c_end;
    static public Color c_line;
    static public Color c_paste_bb;
    static public Color c_block;
    //default colors
    static public Color def_c_block_outline = Color.ofRGBA(220, 220, 220, 255);
    static public Color def_c_bounding_box = Color.ofRGBA(0, 0, 200, 255);
    static public Color def_c_destroy = Color.ofRGBA(220, 0, 0, 255);
    static public Color def_c_tool_use = Color.ofRGBA(240, 240, 0, 255);
    static public Color def_c_start = Color.ofRGBA(0, 200, 200, 255);
    static public Color def_c_end = Color.ofRGBA(0, 200, 0, 255);
    static public Color def_c_line = Color.ofRGBA(200, 0, 200, 200);
    static public Color def_c_paste_bb = Color.ofRGBA(80, 40, 0, 255);
    static public Color def_c_block = Color.ofRGBA(255, 255, 255, 255);

    Color parse_color(String col) {
        int r = 255, g = 255, b = 255, a = 255;
        String[] temp = col.split(",");
        if (temp.length == 4) {
            try {
                r = Integer.parseInt(temp[0]);
                g = Integer.parseInt(temp[1]);
                b = Integer.parseInt(temp[2]);
                a = Integer.parseInt(temp[3]);
            } catch (NumberFormatException e) {
                System.out.printf("error parsing color, " + e.getMessage());
            }
        }
        return Color.ofRGBA(r, g, b, a);
    }

    public void generate_allow_list(List<Block> out, String[] str) {
        generate_allow_list(out, null, str);
    }

    public void generate_allow_list(List<Block> outBlocks, List<TagKey<Block>> outTags, String[] str) {
        outBlocks.clear();
        if (outTags != null) {
            outTags.clear();
        }
        if (str == null) {
            return;
        }
        for (String raw : str) {
            if (raw == null) {
                continue;
            }
            String spec = raw.trim();
            if (spec.isEmpty()) {
                continue;
            }
            if (spec.startsWith("#") && outTags != null) {
                RcId tagId = RcId.tryParse(spec.substring(1));
                if (tagId != null && tagId.id() != null) {
                    outTags.add(TagKey.create(Registries.BLOCK, tagId.id()));
                }
                continue;
            }
            Block blk = Compat.getBlockById(spec);
            if (blk == Blocks.AIR) {
                Item item = Compat.getItemById(spec);
                if (item != null && item != Items.AIR) {
                    blk = Block.byItem(item);
                }
            }
            if (blk != null && blk != Blocks.AIR) {
                outBlocks.add(blk);
            }
        }
    }

    public void generate_extra_tool(List<ExtraTool> out, ExtraTool_def[] tools) {
        out.clear();
        if (tools == null) {
            return;
        }
        for (ExtraTool_def tool : tools) {
            if (tool == null || tool.item == null) {
                continue;
            }
            String spec = tool.item.trim();
            if (spec.isEmpty()) {
                continue;
            }
            if (spec.startsWith("#")) {
                RcId tagId = RcId.tryParse(spec.substring(1));
                if (tagId != null && tagId.id() != null) {
                    out.add(new ExtraTool(null, TagKey.create(Registries.ITEM, tagId.id()), tool.can_break));
                }
            } else {
                Item item = Compat.getItemById(spec);
                if (item != null && item != Items.AIR) {
                    out.add(new ExtraTool(item, null, tool.can_break));
                }
            }
        }
    }

    public void parse_colors() {
        c_block_outline = parse_color(block_outline_color);
        c_bounding_box = parse_color(bounding_box_color);
        c_destroy = parse_color(destroy_color);
        c_tool_use = parse_color(tool_use_color);
        c_start = parse_color(start_color);
        c_end = parse_color(end_color);
        c_line = parse_color(line_color);
        c_paste_bb = parse_color(paste_bb_color);
        c_block = parse_color(block_color);
    }

    public synchronized void ensureListsGenerated() {
        if (listsDirty) {
            generate_lists();
        }
    }

    public synchronized void generate_lists() {
        System.out.println("generating Extra tools lists");
        generate_extra_tool(extra_pickaxes_list, extra_pickaxes);
        generate_extra_tool(extra_axes_list, extra_axes);
        generate_extra_tool(extra_shovels_list, extra_shovels);
        generate_extra_tool(extra_hoes_list, extra_hoes);
        generate_extra_tool(extra_shears_list, extra_shears);

        System.out.println("generating allow/deny lists");
        generate_allow_list(pickaxe_allowed, pickaxe_allowed_tags, str_pickaxe_allowed);
        generate_allow_list(axe_allowed, axe_allowed_tags, str_axe_allowed);
        generate_allow_list(shovel_allowed, shovel_allowed_tags, str_shovel_allowed);
        generate_allow_list(hoe_allowed, hoe_allowed_tags, str_hoe_allowed);
        generate_allow_list(shears_allowed, shears_allowed_tags, str_shears_allowed);
        generate_allow_list(denied, denied_tags, str_denied);
        System.out.println("denied " + denied.size() + " tags " + denied_tags.size());
        for (Block b : denied) {
            System.out.println("denied " + b);
        }
        parse_colors();
        listsDirty = false;
    }

    public static ExtraTool findExtraTool(List<ExtraTool> list, ItemStack stack) {
        if (stack == null || stack.isEmpty() || list == null) {
            return null;
        }
        if (WandsMod.config != null) {
            WandsMod.config.ensureListsGenerated();
        }
        for (ExtraTool entry : list) {
            if (entry != null && entry.matches(stack)) {
                return entry;
            }
        }
        return null;
    }

    public static boolean matchesExtraTool(List<ExtraTool> list, ItemStack stack) {
        return findExtraTool(list, stack) != null;
    }

    /**
     * Returns whether an item matched in any configured {@code extra_*} tool list is allowed to break
     * completely, or {@code null} if the item is not matched by any {@code extra_*} entry.
     */
    public static Boolean canExtraToolBreak(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        if (WandsMod.config != null) {
            WandsMod.config.ensureListsGenerated();
        }
        Boolean result = null;
        for (List<ExtraTool> list : List.of(
                extra_pickaxes_list, extra_axes_list, extra_shovels_list, extra_hoes_list, extra_shears_list)) {
            ExtraTool match = findExtraTool(list, stack);
            if (match != null) {
                if (match.can_break) {
                    return Boolean.TRUE;
                }
                result = Boolean.FALSE;
            }
        }
        return result;
    }

    public static boolean isBlockAllowed(BlockState state, List<Block> blocks, List<TagKey<Block>> tags) {
        if (state == null) {
            return false;
        }
        if (WandsMod.config != null) {
            WandsMod.config.ensureListsGenerated();
        }
        if (blocks != null && blocks.contains(state.getBlock())) {
            return true;
        }
        if (tags != null) {
            for (TagKey<Block> tag : tags) {
                if (state.is(tag)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean isDenied(BlockState state) {
        return isBlockAllowed(state, denied, denied_tags);
    }

    //TODO: catch json errors
    public static void load_config() {
        INSTANCE = new WandsConfig();
        Gson gson = new Gson();
        File configFile = new File(configDir, "wands.json");
        try (FileReader reader = new FileReader(configFile)) {
            try {
                WandsConfig ins = gson.fromJson(reader, WandsConfig.class);
                if (ins != null) {
                    INSTANCE = ins;
                    WandsConfig.max_limit = INSTANCE.max_limit___increment_this_if_your_machine_can_handle_it;
                    //System.out.println("Config: " + INSTANCE);
                    INSTANCE.parse_colors();
                }
            } catch (JsonSyntaxException e3) {
                System.out.println("Failed to parse config file!");
            }
            try (FileWriter writer = new FileWriter(configFile)) {
                writer.write(new GsonBuilder().setPrettyPrinting().create().toJson(INSTANCE));
                System.out.println("Config updated!");
            } catch (IOException e2) {
                System.out.println("Failed to update config file!");
            }
            System.out.println("Config loaded!");

        } catch (IOException e) {
            System.out.println("No config found, generating!");
            INSTANCE = new WandsConfig();
            INSTANCE.parse_colors();
            try (FileWriter writer = new FileWriter(configFile)) {
                writer.write(new GsonBuilder().setPrettyPrinting().create().toJson(INSTANCE));
            } catch (IOException e2) {
                System.out.println("Failed to generate config file!");
            }
        }
        listsDirty = true;
        if (WandsMod.config != null) {
            WandsMod.config = INSTANCE;
        }
    }

    public static String save_color(Color c) {
        return c.getRed() + "," + c.getGreen() + "," + c.getBlue() + "," + c.getAlpha();
    }

    public static void save_config() {
        File configFile = new File(configDir, "wands.json");
        if (INSTANCE == null)
            INSTANCE = new WandsConfig();

        INSTANCE.block_outline_color = save_color(c_block_outline);
        INSTANCE.bounding_box_color = save_color(c_bounding_box);
        INSTANCE.destroy_color = save_color(c_destroy);
        INSTANCE.tool_use_color = save_color(c_tool_use);
        INSTANCE.start_color = save_color(c_start);
        INSTANCE.end_color = save_color(c_end);
        INSTANCE.line_color = save_color(c_line);
        INSTANCE.paste_bb_color = save_color(c_paste_bb);
        INSTANCE.block_color = save_color(c_block);
        INSTANCE.generate_lists();

        try (FileWriter writer = new FileWriter(configFile)) {
            writer.write(new GsonBuilder().setPrettyPrinting().create().toJson(INSTANCE));
        } catch (IOException e2) {
            System.out.println("Failed to generate config file!");
        }
        if (WandsMod.config != null) {
            WandsMod.config = INSTANCE;
        }
    }

    public static WandsConfig get_instance() {
        if (INSTANCE == null) {
            load_config();
        }
        return INSTANCE;
    }
}
