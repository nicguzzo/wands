package net.nicguzzo.wands.wand;

//?if >=1.20.5 {
import net.minecraft.core.component.DataComponents;
//?} else {
/*import net.minecraft.world.item.DiggerItem;
*///?}
//?if <26.3 {
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.ShovelItem;
//?}
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.nicguzzo.wands.compat.EnergyMining;
import net.nicguzzo.wands.compat.RcId;
import net.nicguzzo.wands.config.WandsConfig;
import net.nicguzzo.wands.config.WandsConfig.ExtraTool;
//?if forge {
/*import net.minecraftforge.common.ToolActions;
*///?} else if neoforge {
/*import net.neoforged.neoforge.common.ItemAbilities;
*///?}

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;

/**
 * Classifies vanilla and modded tools uniformly using ItemTags, common loader tags,
 * Forge ToolActions / NeoForge ItemAbilities, config extra_* overrides, and ItemStack rules.
 */
public final class ToolHelper {
    public enum ToolType {
        PICKAXE,
        AXE,
        SHOVEL,
        HOE,
        SHEAR
    }

    private record ToolCategorySpec(
            List<TagKey<Item>> tags,
            TagKey<Block> mineableBlockTag
    ) {}

    private static final TagKey<Item> TAG_SWORDS = itemTag("minecraft", "swords");
    private static final List<TagKey<Item>> GENERIC_MINING_TAGS = List.of(
            itemTag("c", "tools/mining_tool"),
            itemTag("c", "tools/mining_tools")
    );

    private static final Map<ToolType, ToolCategorySpec> CATEGORY_SPECS = buildSpecs();

    private ToolHelper() {}

    private static Map<ToolType, ToolCategorySpec> buildSpecs() {
        List<TagKey<Item>> paxelTags = List.of(
                itemTag("c", "tools/paxel"),
                itemTag("c", "tools/paxels"),
                itemTag("c", "paxels"),
                itemTag("forge", "tools/paxels"),
                itemTag("c", "tools/aiots"),
                itemTag("c", "tools/aiot")
        );
        EnumMap<ToolType, ToolCategorySpec> specs = new EnumMap<>(ToolType.class);
        specs.put(ToolType.PICKAXE, new ToolCategorySpec(
                concat(List.of(
                        ItemTags.PICKAXES,
                        itemTag("c", "tools/pickaxe"),
                        itemTag("c", "tools/pickaxes"),
                        itemTag("c", "pickaxes"),
                        itemTag("forge", "tools/pickaxes"),
                        itemTag("c", "tools/mining_tool"),
                        itemTag("c", "tools/mining_tools")
                ), paxelTags),
                BlockTags.MINEABLE_WITH_PICKAXE
        ));
        specs.put(ToolType.AXE, new ToolCategorySpec(
                concat(List.of(
                        ItemTags.AXES,
                        itemTag("c", "tools/axe"),
                        itemTag("c", "tools/axes"),
                        itemTag("c", "axes"),
                        itemTag("forge", "tools/axes")
                ), paxelTags),
                BlockTags.MINEABLE_WITH_AXE
        ));
        specs.put(ToolType.SHOVEL, new ToolCategorySpec(
                concat(List.of(
                        ItemTags.SHOVELS,
                        itemTag("c", "tools/shovel"),
                        itemTag("c", "tools/shovels"),
                        itemTag("c", "shovels"),
                        itemTag("forge", "tools/shovels")
                ), paxelTags),
                BlockTags.MINEABLE_WITH_SHOVEL
        ));
        specs.put(ToolType.HOE, new ToolCategorySpec(
                List.of(
                        ItemTags.HOES,
                        itemTag("c", "tools/hoe"),
                        itemTag("c", "tools/hoes"),
                        itemTag("c", "hoes"),
                        itemTag("forge", "tools/hoes"),
                        itemTag("c", "tools/aiots"),
                        itemTag("c", "tools/aiot")
                ),
                BlockTags.MINEABLE_WITH_HOE
        ));
        specs.put(ToolType.SHEAR, new ToolCategorySpec(
                List.of(
                        itemTag("minecraft", "shears"),
                        itemTag("c", "tools/shear"),
                        itemTag("c", "tools/shears"),
                        itemTag("c", "shears"),
                        itemTag("forge", "tools/shears"),
                        itemTag("forge", "shears")
                ),
                null
        ));
        return specs;
    }

    private static TagKey<Item> itemTag(String namespace, String path) {
        return TagKey.create(Registries.ITEM, RcId.fromNamespaceAndPath(namespace, path).id());
    }

    private static List<TagKey<Item>> concat(List<TagKey<Item>> a, List<TagKey<Item>> b) {
        var out = new java.util.ArrayList<TagKey<Item>>(a.size() + b.size());
        out.addAll(a);
        out.addAll(b);
        return List.copyOf(out);
    }

    public static EnumSet<ToolType> classifyTool(ItemStack stack) {
        EnumSet<ToolType> types = EnumSet.noneOf(ToolType.class);
        if (stack == null || stack.isEmpty()) {
            return types;
        }
        Item item = stack.getItem();
        for (ToolType type : ToolType.values()) {
            if (matchesTags(stack, CATEGORY_SPECS.get(type).tags())
                    || WandsConfig.matchesExtraTool(extraListFor(type), stack)
                    || matchesLoaderOrClass(stack, item, type)) {
                types.add(type);
            }
        }
        return types;
    }

    private static boolean matchesTags(ItemStack stack, List<TagKey<Item>> tags) {
        for (TagKey<Item> tag : tags) {
            if (stack.is(tag)) {
                return true;
            }
        }
        return false;
    }

    private static boolean matchesLoaderOrClass(ItemStack stack, Item item, ToolType type) {
        return switch (type) {
            case PICKAXE -> matchesPickaxeAction(stack);
            case AXE -> {
                //?if <26.3 {
                if (item instanceof AxeItem) yield true;
                //?}
                yield matchesAxeAction(stack);
            }
            case SHOVEL -> {
                //?if <26.3 {
                if (item instanceof ShovelItem) yield true;
                //?}
                yield matchesShovelAction(stack);
            }
            case HOE -> {
                //?if <26.3 {
                if (item instanceof HoeItem) yield true;
                //?}
                yield matchesHoeAction(stack);
            }
            case SHEAR -> item instanceof ShearsItem || matchesShearAction(stack);
        };
    }

    private static boolean matchesPickaxeAction(ItemStack stack) {
        //?if forge {
        /*return stack.canPerformAction(ToolActions.PICKAXE_DIG);
        *///?} else if neoforge && <1.21.11 {
        /*return stack.canPerformAction(ItemAbilities.PICKAXE_DIG);
        *///?} else {
        return false;
        //?}
    }

    private static boolean matchesAxeAction(ItemStack stack) {
        //?if forge {
        /*return stack.canPerformAction(ToolActions.AXE_DIG)
                || stack.canPerformAction(ToolActions.AXE_STRIP)
                || stack.canPerformAction(ToolActions.AXE_SCRAPE)
                || stack.canPerformAction(ToolActions.AXE_WAX_OFF);
        *///?} else if neoforge && <1.21.11 {
        /*return stack.canPerformAction(ItemAbilities.AXE_DIG)
                || stack.canPerformAction(ItemAbilities.AXE_STRIP)
                || stack.canPerformAction(ItemAbilities.AXE_SCRAPE)
                || stack.canPerformAction(ItemAbilities.AXE_WAX_OFF);
        *///?} else if neoforge && <26.3 {
        /*return stack.canPerformAction(ItemAbilities.AXE_STRIP)
                || stack.canPerformAction(ItemAbilities.AXE_SCRAPE)
                || stack.canPerformAction(ItemAbilities.AXE_WAX_OFF);
        *///?} else {
        return false;
        //?}
    }

    private static boolean matchesShovelAction(ItemStack stack) {
        //?if forge {
        /*return stack.canPerformAction(ToolActions.SHOVEL_DIG)
                || stack.canPerformAction(ToolActions.SHOVEL_FLATTEN);
        *///?} else if neoforge && <1.21.11 {
        /*return stack.canPerformAction(ItemAbilities.SHOVEL_DIG)
                || stack.canPerformAction(ItemAbilities.SHOVEL_FLATTEN);
        *///?} else if neoforge && <26.3 {
        /*return stack.canPerformAction(ItemAbilities.SHOVEL_FLATTEN);
        *///?} else {
        return false;
        //?}
    }

    private static boolean matchesHoeAction(ItemStack stack) {
        //?if forge {
        /*return stack.canPerformAction(ToolActions.HOE_DIG)
                || stack.canPerformAction(ToolActions.HOE_TILL);
        *///?} else if neoforge && <1.21.11 {
        /*return stack.canPerformAction(ItemAbilities.HOE_DIG)
                || stack.canPerformAction(ItemAbilities.HOE_TILL);
        *///?} else if neoforge && <26.3 {
        /*return stack.canPerformAction(ItemAbilities.HOE_TILL);
        *///?} else {
        return false;
        //?}
    }

    private static boolean matchesShearAction(ItemStack stack) {
        //?if forge {
        /*return stack.canPerformAction(ToolActions.SHEARS_DIG)
                || stack.canPerformAction(ToolActions.SHEARS_HARVEST)
                || stack.canPerformAction(ToolActions.SHEARS_CARVE);
        *///?} else if neoforge {
        /*return stack.canPerformAction(ItemAbilities.SHEARS_DIG)
                || stack.canPerformAction(ItemAbilities.SHEARS_HARVEST)
                || stack.canPerformAction(ItemAbilities.SHEARS_CARVE);
        *///?} else {
        return false;
        //?}
    }

    public static List<ExtraTool> extraListFor(ToolType type) {
        return switch (type) {
            case PICKAXE -> WandsConfig.extra_pickaxes_list;
            case AXE -> WandsConfig.extra_axes_list;
            case SHOVEL -> WandsConfig.extra_shovels_list;
            case HOE -> WandsConfig.extra_hoes_list;
            case SHEAR -> WandsConfig.extra_shears_list;
        };
    }

    private static boolean isAllowedForType(ToolType type, BlockState state) {
        return switch (type) {
            case PICKAXE -> WandsConfig.isBlockAllowed(state, WandsConfig.pickaxe_allowed, WandsConfig.pickaxe_allowed_tags);
            case AXE -> WandsConfig.isBlockAllowed(state, WandsConfig.axe_allowed, WandsConfig.axe_allowed_tags);
            case SHOVEL -> WandsConfig.isBlockAllowed(state, WandsConfig.shovel_allowed, WandsConfig.shovel_allowed_tags);
            case HOE -> WandsConfig.isBlockAllowed(state, WandsConfig.hoe_allowed, WandsConfig.hoe_allowed_tags);
            case SHEAR -> WandsConfig.isBlockAllowed(state, WandsConfig.shears_allowed, WandsConfig.shears_allowed_tags);
        };
    }

    public static boolean hasNativeToolRules(ItemStack stack) {
        //?if >=1.20.5 {
        return stack.get(DataComponents.TOOL) != null;
        //?} else {
        /*return stack.getItem() instanceof DiggerItem;
        *///?}
    }

    private static boolean isSword(ItemStack stack) {
        return stack.is(TAG_SWORDS);
    }

    private static boolean isMiningTag(ItemStack stack) {
        return matchesTags(stack, GENERIC_MINING_TAGS);
    }

    public static boolean canDig(ItemStack digger, EnumSet<ToolType> knownTypes, BlockState state, boolean checkSpeed,
            boolean creative, boolean isGlass, boolean isSnowLayer, boolean canShearState, Player player, int slotIndex) {
        if (digger == null || digger.isEmpty() || state == null) {
            return false;
        }
        EnumSet<ToolType> types = (knownTypes != null) ? knownTypes : classifyTool(digger);
        boolean hasNativeRules = hasNativeToolRules(digger);
        boolean hasTyped = !types.isEmpty();
        boolean hasMiningTag = isMiningTag(digger);
        boolean isEnergy = EnergyMining.hasEnergyCapability(digger, player, slotIndex);

        if (!hasNativeRules && !hasTyped && !hasMiningTag && !isEnergy) {
            return false;
        }
        if (!checkSpeed || creative) {
            return true;
        }

        boolean isAllowed = false;
        for (ToolType type : types) {
            if (isAllowedForType(type, state)) {
                isAllowed = true;
                break;
            }
        }
        boolean genericDigger = (hasNativeRules && !isSword(digger)) || hasMiningTag;
        if (!hasTyped && genericDigger) {
            isAllowed = isAllowedForType(ToolType.PICKAXE, state);
        }

        boolean canShear = types.contains(ToolType.SHEAR) && canShearState;
        boolean specialBlock = (hasTyped || genericDigger) && (isGlass || isSnowLayer || isAllowed || canShear);
        if (specialBlock) {
            return true;
        }

        float destroySpeed = digger.getDestroySpeed(state);
        boolean correctTool = digger.isCorrectToolForDrops(state);
        if ((correctTool && destroySpeed >= 1.0f)
                || ((hasTyped || hasMiningTag || isEnergy)
                        && destroySpeed > 1.0f
                        && !state.requiresCorrectToolForDrops())) {
            return true;
        }

        // Fallback for configured extra_* tools that do not implement vanilla Tool/DiggerItem rules
        if (!hasNativeRules) {
            for (ToolType type : ToolType.values()) {
                TagKey<Block> mineableTag = CATEGORY_SPECS.get(type).mineableBlockTag();
                if (mineableTag != null
                        && WandsConfig.matchesExtraTool(extraListFor(type), digger)
                        && state.is(mineableTag)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean isVanillaToolAllowedToBreak(Item item, WandsConfig config) {
        if (config == null || item == null) {
            return false;
        }
        if (config.allow_wooden_tools_to_break && (item == Items.WOODEN_PICKAXE || item == Items.WOODEN_AXE
                || item == Items.WOODEN_SHOVEL || item == Items.WOODEN_HOE)) {
            return true;
        }
        if (config.allow_stone_tools_to_break && (item == Items.STONE_PICKAXE || item == Items.STONE_AXE
                || item == Items.STONE_SHOVEL || item == Items.STONE_HOE)) {
            return true;
        }
        //?if >=1.21.9 {
        if (config.allow_copper_tools_to_break && (item == Items.COPPER_PICKAXE || item == Items.COPPER_AXE
                || item == Items.COPPER_SHOVEL || item == Items.COPPER_HOE)) {
            return true;
        }
        //?}
        if (config.allow_iron_tools_to_break && (item == Items.IRON_PICKAXE || item == Items.IRON_AXE
                || item == Items.IRON_SHOVEL || item == Items.IRON_HOE)) {
            return true;
        }
        if (config.allow_diamond_tools_to_break && (item == Items.DIAMOND_PICKAXE || item == Items.DIAMOND_AXE
                || item == Items.DIAMOND_SHOVEL || item == Items.DIAMOND_HOE)) {
            return true;
        }
        return config.allow_netherite_tools_to_break && (item == Items.NETHERITE_PICKAXE || item == Items.NETHERITE_AXE
                || item == Items.NETHERITE_SHOVEL || item == Items.NETHERITE_HOE);
    }
}
