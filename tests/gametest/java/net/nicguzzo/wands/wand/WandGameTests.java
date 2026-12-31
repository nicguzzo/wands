package net.nicguzzo.wands.wand;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.GameProtocols;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.PinkPetalsBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.TurtleEggBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.nicguzzo.wands.WandsMod;
import net.nicguzzo.wands.compat.Compat;
import net.nicguzzo.wands.config.WandsConfig;
import net.nicguzzo.wands.config.WandsConfig.ExtraTool_def;
import net.nicguzzo.wands.items.MagicBagItem;
import net.nicguzzo.wands.items.WandItem;
import net.nicguzzo.wands.menues.MagicBagMenu;
import net.nicguzzo.wands.menues.MagicBagMenuData;
import net.nicguzzo.wands.networking.Networking;
import net.nicguzzo.wands.utils.WandUtils;

public class WandGameTests implements FabricGameTest {
    private static final BlockState DOUBLE_SLAB = Blocks.STONE_SLAB.defaultBlockState()
            .setValue(SlabBlock.TYPE, SlabType.DOUBLE);
    private final BlockPos target = new BlockPos(1, 2, 1);

    private ServerPlayer player(GameTestHelper test, GameType mode) {
        ServerPlayer player = test.makeMockServerPlayerInLevel();
        player.setGameMode(mode);
        player.setItemInHand(InteractionHand.MAIN_HAND,
                new ItemStack(BuiltInRegistries.ITEM.get(WandsMod.diamond_wand_id.id())));
        player.getInventory().setItem(1, new ItemStack(Items.DIAMOND_PICKAXE));
        return player;
    }

    private void fill(GameTestHelper test, ServerPlayer player, Wand wand, WandProps.Action action) {
        fill(test, player, wand, action, target);
    }

    private void fill(GameTestHelper test, ServerPlayer player, Wand wand, WandProps.Action action, BlockPos end) {
        var pos = test.absolutePos(target);
        var stack = player.getMainHandItem();
        WandProps.setMode(stack, WandProps.Mode.FILL);
        WandProps.setAction(stack, action);
        wand.player_data = new CompoundTag();
        wand.player_data.putIntArray("Tools", new int[]{1});
        wand.setP1(pos);
        wand.setP2(test.absolutePos(end));
        wand.do_or_preview(player, test.getLevel(), test.getLevel().getBlockState(pos), pos, Direction.UP,
                Vec3.atCenterOf(pos), stack, (WandItem) stack.getItem(), false);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void creativeReplaceHistory(GameTestHelper test) {
        var player = player(test, GameType.CREATIVE);
        var wand = new Wand();
        test.setBlock(target, Blocks.STONE);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.GLASS));
        fill(test, player, wand, WandProps.Action.REPLACE);
        test.assertBlockPresent(Blocks.GLASS, target);
        var other = test.getLevel().getServer().getLevel(Level.NETHER);
        wand.undoManager.replay(1, other, player, false);
        test.assertBlockPresent(Blocks.GLASS, target);
        wand.undoManager.replay(1, test.getLevel(), player, false);
        test.assertBlockPresent(Blocks.STONE, target);
        wand.undoManager.replay(1, test.getLevel(), player, true);
        test.assertBlockPresent(Blocks.GLASS, target);
        test.setBlock(target, Blocks.GOLD_BLOCK);
        wand.undoManager.replay(1, test.getLevel(), player, false);
        wand.undoManager.replay(1, test.getLevel(), player, true);
        test.assertBlockPresent(Blocks.GOLD_BLOCK, target);
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void partialUndoKeepsIndependentEditOnRedo(GameTestHelper test) {
        var player = player(test, GameType.CREATIVE);
        var wand = new Wand();
        var middle = target.east();
        var end = target.east(2);
        test.setBlock(target, Blocks.STONE);
        test.setBlock(middle, Blocks.GOLD_BLOCK);
        test.setBlock(end, Blocks.STONE);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.GLASS));
        fill(test, player, wand, WandProps.Action.REPLACE, end);
        test.assertBlockPresent(Blocks.GLASS, target);
        test.assertBlockPresent(Blocks.GLASS, middle);
        test.assertBlockPresent(Blocks.GLASS, end);

        test.setBlock(middle, Blocks.EMERALD_BLOCK);
        wand.undoManager.replay(1, test.getLevel(), player, false);
        test.assertBlockPresent(Blocks.STONE, target);
        test.assertBlockPresent(Blocks.EMERALD_BLOCK, middle);
        test.assertBlockPresent(Blocks.STONE, end);
        // A stale redo entry would now match the original block and overwrite it.
        test.setBlock(middle, Blocks.GOLD_BLOCK);
        wand.undoManager.replay(1, test.getLevel(), player, true);
        test.assertBlockPresent(Blocks.GLASS, target);
        test.assertBlockPresent(Blocks.GOLD_BLOCK, middle);
        test.assertBlockPresent(Blocks.GLASS, end);
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void containerHistory(GameTestHelper test) {
        var player = player(test, GameType.CREATIVE);
        var wand = new Wand();
        test.setBlock(target, Blocks.BARREL);
        var pos = test.absolutePos(target);
        var level = test.getLevel();
        ((net.minecraft.world.Container) level.getBlockEntity(pos)).setItem(7, new ItemStack(Items.DIAMOND, 3));
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.GLASS));
        fill(test, player, wand, WandProps.Action.REPLACE);
        test.assertBlockPresent(Blocks.GLASS, target);
        test.assertItemEntityNotPresent(Items.DIAMOND);
        wand.undoManager.replay(1, level, player, false);
        test.assertBlockPresent(Blocks.BARREL, target);
        var barrel = (net.minecraft.world.Container) level.getBlockEntity(pos);
        test.assertTrue(barrel.getItem(7).is(Items.DIAMOND) && barrel.getItem(7).getCount() == 3,
                "Undo lost the original barrel contents");
        barrel.setItem(7, new ItemStack(Items.EMERALD));
        wand.undoManager.replay(1, level, player, true);
        test.assertBlockPresent(Blocks.BARREL, target);
        test.assertTrue(barrel.getItem(7).is(Items.EMERALD), "Redo overwrote a changed inventory");
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void placedDoorUndoRedo(GameTestHelper test) {
        DoorHistoryGameTests.placedDoorUndoRedo(test);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void destroyedLowerHalfUndoRedo(GameTestHelper test) {
        DoorHistoryGameTests.destroyedLowerHalfUndoRedo(test);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void destroyedUpperHalfUndoRedo(GameTestHelper test) {
        DoorHistoryGameTests.destroyedUpperHalfUndoRedo(test);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void redoPlacementSkipsDoorWhenUpperSpaceChanged(GameTestHelper test) {
        DoorHistoryGameTests.redoPlacementSkipsDoorWhenUpperSpaceChanged(test);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void replacedDoorRestoresBothHalvesAndSkipsConflictingUndo(GameTestHelper test) {
        DoorHistoryGameTests.replacedDoorRestoresBothHalvesAndSkipsConflictingUndo(test);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void survivalReplaceAndDestroy(GameTestHelper test) {
        var player = player(test, GameType.SURVIVAL);
        var wand = new Wand();
        var flower = new ItemStack(Items.POPPY);
        player.setItemInHand(InteractionHand.OFF_HAND, flower);
        test.setBlock(target, Blocks.STONE);
        test.setBlock(target.below(), Blocks.AIR);
        fill(test, player, wand, WandProps.Action.REPLACE);
        test.assertBlockPresent(Blocks.STONE, target);
        test.assertTrue(flower.getCount() == 1 && player.getMainHandItem().getDamageValue() == 0
                && player.getInventory().getItem(1).getDamageValue() == 0, "Failed replace spent resources");
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        boolean previous = WandsMod.config.destroy_in_survival_drop;
        try {
            WandsMod.config.destroy_in_survival_drop = false;
            fill(test, player, wand, WandProps.Action.DESTROY);
            test.assertBlockPresent(Blocks.AIR, target);
            test.assertItemEntityNotPresent(Items.COBBLESTONE);
            test.assertTrue(player.getMainHandItem().getDamageValue() == 1
                    && player.getInventory().getItem(1).getDamageValue() == 1, "Destroy should charge once");
        } finally {
            WandsMod.config.destroy_in_survival_drop = previous;
        }
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void successfulSurvivalReplace(GameTestHelper test) {
        var player = player(test, GameType.SURVIVAL);
        var wand = new Wand();
        wand.drop_on_player = false;
        var glass = new ItemStack(Items.GLASS, 2);
        player.setItemInHand(InteractionHand.OFF_HAND, glass);
        test.setBlock(target, Blocks.STONE);
        boolean previous = WandsMod.config.destroy_in_survival_drop;
        try {
            WandsMod.config.destroy_in_survival_drop = true;
            fill(test, player, wand, WandProps.Action.REPLACE);
            test.assertBlockPresent(Blocks.GLASS, target);
            test.assertTrue(glass.getCount() == 1, "Replace should use one glass");
            test.assertTrue(player.getMainHandItem().getDamageValue() == 1
                    && player.getInventory().getItem(1).getDamageValue() == 1, "Replace should charge once");
            var dropped = test.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    new net.minecraft.world.phys.AABB(test.absolutePos(target)).inflate(1), item -> item.getItem().is(Items.COBBLESTONE));
            test.assertTrue(dropped.stream().mapToInt(item -> item.getItem().getCount()).sum() == 1,
                    "Replace should drop one cobblestone");
        } finally {
            WandsMod.config.destroy_in_survival_drop = previous;
        }
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void miningIntoNearlyFullShulker(GameTestHelper test) {
        var player = player(test, GameType.SURVIVAL);
        var wand = new Wand();
        wand.drop_on_player = false;
        var shulker = new ItemStack(Items.SHULKER_BOX);
        List<ItemStack> slots = new ArrayList<>();
        for (int i = 0; i < 26; i++) slots.add(new ItemStack(Items.DIRT, 64));
        slots.add(new ItemStack(Items.STONE_SLAB, 63));
        var initialContents = ItemContainerContents.fromItems(slots);
        shulker.set(DataComponents.CONTAINER, initialContents);
        player.setItemInHand(InteractionHand.OFF_HAND, shulker);
        test.setBlock(target, DOUBLE_SLAB);
        var pos = test.absolutePos(target);
        var level = test.getLevel();
        var pickaxe = player.getInventory().getItem(1);
        player.giveExperiencePoints(2);
        boolean previousDrops = WandsMod.config.destroy_in_survival_drop;
        float previousRate = WandsMod.config.blocks_per_xp;
        try {
            WandsMod.config.destroy_in_survival_drop = true;
            WandsMod.config.blocks_per_xp = 1;
            wand.stop_on_full_inventory = true;
            fill(test, player, wand, WandProps.Action.DESTROY);
            test.assertTrue(level.getBlockState(pos).equals(DOUBLE_SLAB), "Rejected mining changed the double slab");
            test.assertTrue(initialContents.equals(shulker.get(DataComponents.CONTAINER)), "Rejected mining changed the shulker");
            test.assertItemEntityNotPresent(Items.STONE_SLAB);
            test.assertTrue(player.totalExperience == 2 && player.getMainHandItem().getDamageValue() == 0
                    && pickaxe.getDamageValue() == 0, "Rejected mining charged XP or durability");

            wand.stop_on_full_inventory = false;
            fill(test, player, wand, WandProps.Action.DESTROY);
            test.assertBlockPresent(Blocks.AIR, target);
            slots.set(26, new ItemStack(Items.STONE_SLAB, 64));
            test.assertTrue(ItemContainerContents.fromItems(slots).equals(shulker.get(DataComponents.CONTAINER)),
                    "The shulker should receive exactly one slab");
            var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1),
                    entity -> entity.getItem().is(Items.STONE_SLAB));
            test.assertTrue(drops.stream().mapToInt(entity -> entity.getItem().getCount()).sum() == 1,
                    "Exactly one overflow slab should drop");
            test.assertTrue(player.totalExperience == 1 && player.getMainHandItem().getDamageValue() == 1
                    && pickaxe.getDamageValue() == 1, "Mining should charge once for the block");
        } finally {
            WandsMod.config.destroy_in_survival_drop = previousDrops;
            WandsMod.config.blocks_per_xp = previousRate;
        }
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void doubleSlabFillWithThreeItems(GameTestHelper test) {
        var player = player(test, GameType.SURVIVAL);
        var wand = new Wand();
        var end = target.east();
        test.setBlock(target, Blocks.AIR);
        test.setBlock(end, Blocks.AIR);
        player.getInventory().setItem(2, new ItemStack(Items.STONE_SLAB, 3));
        player.giveExperiencePoints(2);
        WandProps.setStateMode(player.getMainHandItem(), WandProps.StateMode.CLONE);
        wand.p1_state = DOUBLE_SLAB;
        float previousRate = WandsMod.config.blocks_per_xp;
        try {
            WandsMod.config.blocks_per_xp = 1;
            fill(test, player, wand, WandProps.Action.PLACE, end);
            var states = List.of(test.getLevel().getBlockState(test.absolutePos(target)),
                    test.getLevel().getBlockState(test.absolutePos(end)));
            test.assertTrue(states.contains(DOUBLE_SLAB) && states.stream().anyMatch(BlockState::isAir),
                    "Exactly one double slab should be placed across the two air blocks");
            var left = player.getInventory().getItem(2);
            test.assertTrue(left.is(Items.STONE_SLAB) && left.getCount() == 1, "The unspent slab should remain");
            test.assertTrue(player.totalExperience == 1 && player.getMainHandItem().getDamageValue() == 1,
                    "Only the completed placement should cost XP and durability");
        } finally {
            WandsMod.config.blocks_per_xp = previousRate;
        }
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void shulkerMaterialPriority(GameTestHelper test) {
        var player = player(test, GameType.SURVIVAL);
        var wand = new Wand();
        var shulker = new ItemStack(Items.SHULKER_BOX);
        List<ItemStack> slots = new ArrayList<>(java.util.Collections.nCopies(27, ItemStack.EMPTY));
        slots.set(5, new ItemStack(Items.GOLD_INGOT));
        slots.set(26, new ItemStack(Items.STONE, 2));
        shulker.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(slots));
        player.setItemInHand(InteractionHand.OFF_HAND, shulker);
        player.getInventory().setItem(2, new ItemStack(Items.STONE, 7));
        var stack = player.getMainHandItem();
        WandProps.setMode(stack, WandProps.Mode.FILL);
        WandProps.setAction(stack, WandProps.Action.PLACE);
        var pos = test.absolutePos(target);
        test.setBlock(target, Blocks.AIR);
        wand.setP1(pos);
        wand.setP2(pos);
        wand.p1_state = Blocks.STONE.defaultBlockState();
        wand.do_or_preview(player, test.getLevel(), Blocks.STONE.defaultBlockState(), pos, Direction.UP,
                Vec3.atCenterOf(pos), stack, (WandItem) stack.getItem(), false);
        test.assertBlockPresent(Blocks.STONE, target);
        var actual = Compat.get_shulker_contents(shulker);
        test.assertTrue(actual.get(0).isEmpty() && actual.get(5).is(Items.GOLD_INGOT)
                && actual.get(26).getCount() == 1 && actual.get(26).is(Items.STONE), "Wrong shulker slot");
        test.assertTrue(player.getInventory().getItem(2).getCount() == 7, "Loose stone was consumed first");
        var count = wand.block_accounting.get(Items.STONE);
        test.assertTrue(count.needed == 1 && count.in_player == 9, "Incorrect material availability");
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void historyEvictionAndBranching(GameTestHelper test) {
        var h = new ActionHistory<String, Integer>(3);
        h.add("world", List.of(1, 2));
        h.add("world", List.of(3));
        h.add("world", List.of(4));
        var seen = new ArrayList<Integer>();
        h.replay("world", 3, false, seen::add);
        test.assertTrue(seen.equals(List.of(4, 3)), "An evicted action was partially retained");
        seen.clear();
        h.replay("world", 2, true, seen::add);
        test.assertTrue(seen.equals(List.of(3, 4)), "Redo lost an action after reaching capacity");
        h.replay("world", 2, false, ignored -> true);
        h.add("world", List.of(5));
        test.assertTrue(h.replay("world", 2, true, ignored -> true).applied() == 0, "Stale redo after new edit");
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void emptyPasteAfterFill(GameTestHelper test) {
        var player = player(test, GameType.CREATIVE);
        var stack = player.getMainHandItem();
        var first = test.absolutePos(target);
        var next = first.east();
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.GLASS));
        WandProps.switchMode(stack, WandProps.Mode.FILL);
        WandProps.setAction(stack, WandProps.Action.REPLACE);
        test.setBlock(target, Blocks.STONE);
        Networking.ReceivePosPacket(player, Direction.UP, true, true, first, first, Vec3.atCenterOf(first), 0);
        test.assertBlockPresent(Blocks.GLASS, target);

        test.setBlock(target, Blocks.STONE);
        test.setBlock(target.east(), Blocks.DIRT);
        WandProps.switchMode(stack, WandProps.Mode.PASTE);
        Networking.ReceivePosPacket(player, Direction.UP, true, false, next, null, Vec3.atCenterOf(next), 0);
        test.assertBlockPresent(Blocks.STONE, target);
        test.assertBlockPresent(Blocks.DIRT, target.east());
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void shulkerAndBagPreserveItemNames(GameTestHelper test) {
        var player = player(test, GameType.SURVIVAL);
        var wand = new Wand();
        wand.player = player;
        wand.level = test.getLevel();
        var inventory = new InventoryManager(player.getInventory());
        var named = new ItemStack(Items.COBBLESTONE);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Named stone"));
        var shulker = new ItemStack(Items.SHULKER_BOX);
        player.setItemInHand(InteractionHand.OFF_HAND, shulker);
        inventory.place_into(wand, named.copy());
        inventory.place_into(wand, new ItemStack(Items.COBBLESTONE));
        inventory.place_into(wand, named.copy());
        var slots = Compat.get_shulker_contents(shulker);
        test.assertTrue(Compat.is_same_with_components(slots.get(0), named) && slots.get(0).getCount() == 2,
                "Shulker should merge only matching names");
        test.assertTrue(slots.get(1).is(Items.COBBLESTONE) && !slots.get(1).has(DataComponents.CUSTOM_NAME)
                && slots.get(1).getCount() == 1, "Shulker lost the plain cobblestone");

        var bag = new ItemStack(BuiltInRegistries.ITEM.get(WandsMod.magic_bag_1_id.id()));
        player.setItemInHand(InteractionHand.OFF_HAND, bag);
        inventory.place_into(wand, named.copy());
        test.assertFalse(inventory.place_into(wand, new ItemStack(Items.COBBLESTONE)), "Bag accepted different components");
        var menu = new MagicBagMenu(1, player.getInventory(), new MagicBagMenuData(bag));
        player.getInventory().setItem(2, new ItemStack(Items.COBBLESTONE));
        menu.clicked(2, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, player);
        test.assertTrue(MagicBagItem.getTotal(bag) == 1 && player.getInventory().getItem(2).getCount() == 1,
                "Shift-click merged different components");
        player.getInventory().setItem(2, named.copy());
        menu.clicked(2, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, player);
        test.assertTrue(MagicBagItem.getTotal(bag) == 2 && player.getInventory().getItem(2).isEmpty(),
                "Shift-click failed to merge matching components");
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void survivalBlastChargesTntByRadius(GameTestHelper test) {
        var player = player(test, GameType.SURVIVAL);
        var stack = new ItemStack(BuiltInRegistries.ITEM.get(WandsMod.gold_wand_id.id()));
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        WandProps.switchMode(stack, WandProps.Mode.BLAST);
        var blastTarget = target.above(10);
        var pos = test.absolutePos(blastTarget);
        player.setPos(pos.getX() + 20.5, pos.getY(), pos.getZ() + 0.5);

        WandProps.setVal(stack, WandProps.Value.BLASTRAD, 5);
        player.getInventory().setItem(2, new ItemStack(Items.TNT));
        test.setBlock(blastTarget, Blocks.DIRT);
        Networking.ReceivePosPacket(player, Direction.UP, true, false, pos, null, Vec3.atCenterOf(pos), 0);
        test.assertBlockPresent(Blocks.DIRT, blastTarget);
        test.assertTrue(player.getInventory().getItem(2).getCount() == 1, "A shortfall spent TNT");

        var shulker = new ItemStack(Items.SHULKER_BOX);
        var supplies = new ArrayList<>(java.util.Collections.nCopies(27, ItemStack.EMPTY));
        supplies.set(0, new ItemStack(Items.TNT, 2));
        shulker.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(supplies));
        player.setItemInHand(InteractionHand.OFF_HAND, shulker);
        Networking.ReceivePosPacket(player, Direction.UP, true, false, pos, null, Vec3.atCenterOf(pos), 0);
        test.assertBlockPresent(Blocks.AIR, blastTarget);
        test.assertTrue(Compat.get_shulker_contents(shulker).get(0).isEmpty()
                && player.getInventory().getItem(2).getCount() == 1,
                "Radius five should spend two TNT from the offhand shulker first");

        WandProps.setVal(stack, WandProps.Value.BLASTRAD, 4);
        test.setBlock(blastTarget, Blocks.DIRT);
        Networking.ReceivePosPacket(player, Direction.UP, true, false, pos, null, Vec3.atCenterOf(pos), 0);
        test.assertBlockPresent(Blocks.AIR, blastTarget);
        test.assertTrue(player.getInventory().getItem(2).isEmpty(), "Radius four should spend one TNT");
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void survivalMudRequiresTwoWaterBuckets(GameTestHelper test) {
        var player = player(test, GameType.SURVIVAL);
        var wand = new Wand();
        var potion = PotionContents.createItemStack(Items.POTION, Potions.WATER);
        var originalPotion = potion.copy();
        player.setItemInHand(InteractionHand.OFF_HAND, potion);
        player.getInventory().setItem(2, new ItemStack(Items.WATER_BUCKET));
        var dirt = target.east();
        test.setBlock(target, Blocks.STONE);
        test.setBlock(dirt, Blocks.DIRT);

        fill(test, player, wand, WandProps.Action.USE, dirt);
        test.assertBlockPresent(Blocks.DIRT, dirt);
        test.assertTrue(player.getMainHandItem().getDamageValue() == 0, "Rejected mud conversion charged durability");

        player.getInventory().setItem(3, new ItemStack(Items.WATER_BUCKET));
        fill(test, player, wand, WandProps.Action.USE, dirt);
        test.assertBlockPresent(Blocks.STONE, target);
        test.assertBlockPresent(Blocks.MUD, dirt);
        test.assertTrue(player.getMainHandItem().getDamageValue() == 1, "Mud conversion should charge once");
        test.assertTrue(player.getInventory().getItem(2).is(Items.WATER_BUCKET)
                && player.getInventory().getItem(3).is(Items.WATER_BUCKET)
                && ItemStack.matches(originalPotion, player.getOffhandItem()), "Mud conversion spent its renewable supplies");
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void survivalXpCharges(GameTestHelper test) {
        var player = player(test, GameType.SURVIVAL);
        var wand = new Wand();
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.GLASS, 8));
        float previous = WandsMod.config.blocks_per_xp;
        try {
            WandsMod.config.blocks_per_xp = 2;
            player.giveExperiencePoints(1);
            test.setBlock(target, Blocks.STONE);
            fill(test, player, wand, WandProps.Action.REPLACE);
            test.assertBlockPresent(Blocks.GLASS, target);
            test.assertTrue(Math.abs(player.experienceProgress * 7 - 0.5f) < 0.00001f, "Lost fractional XP");
            test.setBlock(target, Blocks.STONE);
            fill(test, player, wand, WandProps.Action.REPLACE);
            test.assertBlockPresent(Blocks.GLASS, target);
            test.assertTrue(player.experienceLevel == 0 && player.experienceProgress == 0 && player.totalExperience == 0,
                    "Spending the last point must empty the bar");
            test.setBlock(target, Blocks.STONE);
            fill(test, player, wand, WandProps.Action.REPLACE);
            test.assertBlockPresent(Blocks.STONE, target);

            WandsMod.config.blocks_per_xp = 0.05f;
            player.giveExperiencePoints(27);
            fill(test, player, wand, WandProps.Action.REPLACE);
            test.assertBlockPresent(Blocks.GLASS, target);
            test.assertTrue(player.experienceLevel == 1 && player.experienceProgress < 0.00001f
                    && player.totalExperience == 7, "Multi-level debit used the wrong XP cost");
        } finally {
            WandsMod.config.blocks_per_xp = previous;
        }
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void rotatedGridKeepsIndependentSpacing(GameTestHelper test) {
        var player = player(test, GameType.CREATIVE);
        var stack = player.getMainHandItem();
        player.setYRot(180);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.GLASS));
        WandProps.setMode(stack, WandProps.Mode.GRID);
        WandProps.setAction(stack, WandProps.Action.PLACE);
        WandProps.setVal(stack, WandProps.Value.GRIDM, 4);
        WandProps.setVal(stack, WandProps.Value.GRIDN, 2);
        WandProps.setVal(stack, WandProps.Value.GRIDMS, 1);
        WandProps.setVal(stack, WandProps.Value.GRIDNS, 2);

        var wand = new Wand();
        for (Direction side : List.of(Direction.UP, Direction.DOWN)) {
            checkGrid(test, player, wand, side, Rotation.CLOCKWISE_90, Direction.SOUTH, Direction.EAST);
            checkGrid(test, player, wand, side, Rotation.COUNTERCLOCKWISE_90, Direction.NORTH, Direction.WEST);
            checkGrid(test, player, wand, side, Rotation.NONE, Direction.EAST, Direction.NORTH);
            checkGrid(test, player, wand, side, Rotation.CLOCKWISE_180, Direction.WEST, Direction.SOUTH);
        }
        test.succeed();
    }

    private void checkGrid(GameTestHelper test, ServerPlayer player, Wand wand, Direction side,
                           Rotation rotation, Direction mAxis, Direction nAxis) {
        int x = mAxis == Direction.WEST ? 7 : nAxis == Direction.WEST ? 4 : 1;
        int z = mAxis == Direction.NORTH ? 7 : nAxis == Direction.NORTH ? 4 : 1;
        var anchor = new BlockPos(x, 4, z);
        int gridY = anchor.getY() + side.getStepY();
        Set<BlockPos> expected = new HashSet<>();
        for (int m = 0; m < 4; m++) {
            for (int n = 0; n < 2; n++) {
                expected.add(anchor.relative(side).relative(mAxis, 2 * m).relative(nAxis, 3 * n));
            }
        }

        for (int gridX = 1; gridX <= 7; gridX++) {
            for (int gridZ = 1; gridZ <= 7; gridZ++) {
                test.setBlock(new BlockPos(gridX, gridY, gridZ), Blocks.AIR);
            }
        }
        test.setBlock(anchor, Blocks.STONE);
        var pos = test.absolutePos(anchor);
        var stack = player.getMainHandItem();
        WandProps.setRotation(stack, rotation);
        wand.do_or_preview(player, test.getLevel(), Blocks.STONE.defaultBlockState(), pos, side,
                Vec3.atCenterOf(pos), stack, (WandItem) stack.getItem(), false);

        Set<BlockPos> actual = new HashSet<>();
        for (int gridX = 1; gridX <= 7; gridX++) {
            for (int gridZ = 1; gridZ <= 7; gridZ++) {
                var cell = new BlockPos(gridX, gridY, gridZ);
                if (test.getLevel().getBlockState(test.absolutePos(cell)).is(Blocks.GLASS)) {
                    actual.add(cell);
                }
            }
        }
        test.assertTrue(actual.equals(expected), side + " " + rotation + " expected " + expected.size()
                + " grid placements at " + expected + " but got " + actual.size() + " at " + actual);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void veinLimitIncludesSeedAndStopsWithinFirstLayer(GameTestHelper test) {
        var player = player(test, GameType.CREATIVE);
        var stack = player.getMainHandItem();
        WandProps.setMode(stack, WandProps.Mode.VEIN);
        WandProps.setAction(stack, WandProps.Action.DESTROY);
        WandProps.setVal(stack, WandProps.Value.AREALIM, 2);
        var seed = new BlockPos(2, 2, 2);
        var vein = List.of(seed, seed.north(), seed.east());
        for (BlockPos ore : vein) {
            test.setBlock(ore, Blocks.IRON_ORE);
        }

        var pos = test.absolutePos(seed);
        var wand = new Wand();
        wand.do_or_preview(player, test.getLevel(), Blocks.IRON_ORE.defaultBlockState(), pos, Direction.UP,
                Vec3.atCenterOf(pos), stack, (WandItem) stack.getItem(), false);

        long remaining = vein.stream().filter(ore ->
                test.getLevel().getBlockState(test.absolutePos(ore)).is(Blocks.IRON_ORE)).count();
        test.assertTrue(remaining == 1, "Expected two ores to break but got " + (vein.size() - remaining));
        test.assertBlockPresent(Blocks.AIR, seed);
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void wandPacketIgnoresNonWandAndPreservesItemData(GameTestHelper test) {
        var player = player(test, GameType.SURVIVAL);

        // 1. Main hand holds an enchanted, damaged pickaxe with repair cost and custom data (e.g. after hotbar switch)
        var pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
        var efficiency = test.getLevel().registryAccess()
                .registryOrThrow(Registries.ENCHANTMENT)
                .getHolderOrThrow(Enchantments.EFFICIENCY);
        pickaxe.enchant(efficiency, 5);
        pickaxe.setDamageValue(12);
        pickaxe.set(DataComponents.REPAIR_COST, 7);
        var pickaxeExtra = new CompoundTag();
        pickaxeExtra.putString("other_mod", "keep_me");
        CustomData.set(DataComponents.CUSTOM_DATA, pickaxe, pickaxeExtra);
        player.setItemInHand(InteractionHand.MAIN_HAND, pickaxe);

        var diamondWandPayload = new ItemStack(BuiltInRegistries.ITEM.get(WandsMod.diamond_wand_id.id()));
        WandProps.setMode(diamondWandPayload, WandProps.Mode.FILL);
        WandProps.setVal(diamondWandPayload, WandProps.Value.MULTIPLIER, 8);

        Networking.ReceiveWandPacket(player, diamondWandPayload);

        test.assertTrue(pickaxe.getEnchantments().getLevel(efficiency) == 5,
                "WandPacket wiped pickaxe enchantments");
        test.assertTrue(pickaxe.getDamageValue() == 12,
                "WandPacket overwrote pickaxe durability");
        test.assertTrue(Integer.valueOf(7).equals(pickaxe.get(DataComponents.REPAIR_COST)),
                "WandPacket overwrote pickaxe repair cost");
        var afterPickData = pickaxe.get(DataComponents.CUSTOM_DATA);
        test.assertTrue(afterPickData != null
                        && "keep_me".equals(afterPickData.copyTag().getString("other_mod"))
                        && !afterPickData.copyTag().contains("mode"),
                "WandPacket overwrote pickaxe custom data");

        // 2. Main hand holds a wooden wand, client sends a diamond wand payload -> ignored
        var woodenWand = new ItemStack(BuiltInRegistries.ITEM.get(WandsMod.wooden_wand_id.id()));
        woodenWand.setDamageValue(3);
        woodenWand.set(DataComponents.CUSTOM_NAME, Component.literal("My Wand"));
        var wandExtra = new CompoundTag();
        wandExtra.putString("other_mod", "preserve_me");
        CustomData.set(DataComponents.CUSTOM_DATA, woodenWand, wandExtra);
        player.setItemInHand(InteractionHand.MAIN_HAND, woodenWand);

        Networking.ReceiveWandPacket(player, diamondWandPayload);
        test.assertTrue(WandProps.getMode(woodenWand) == WandProps.Mode.DIRECTION,
                "Mismatched wand tier payload should be ignored");

        // 3. Matching wooden wand payload applies only allowlisted & validated wand props
        var woodenPayload = new ItemStack(BuiltInRegistries.ITEM.get(WandsMod.wooden_wand_id.id()));
        var payloadTag = new CompoundTag();
        payloadTag.putInt("mode", WandProps.Mode.FILL.ordinal());
        payloadTag.putInt(WandProps.Value.MULTIPLIER.toString(), 999);
        payloadTag.putBoolean(WandProps.Flag.RFILLED.toString(), false);
        payloadTag.putString("injected", "nope");
        CustomData.set(DataComponents.CUSTOM_DATA, woodenPayload, payloadTag);

        Networking.ReceiveWandPacket(player, woodenPayload);
        test.assertTrue(WandProps.getMode(woodenWand) == WandProps.Mode.FILL,
                "Valid mode was not synced");
        test.assertTrue(WandProps.getVal(woodenWand, WandProps.Value.MULTIPLIER) == WandProps.Value.MULTIPLIER.max,
                "Out-of-range value was not clamped");
        test.assertFalse(WandProps.getFlag(woodenWand, WandProps.Flag.RFILLED),
                "Valid flag was not synced");
        test.assertTrue(woodenWand.getDamageValue() == 3,
                "WandPacket overwrote wand durability");
        test.assertTrue(Component.literal("My Wand").equals(woodenWand.get(DataComponents.CUSTOM_NAME)),
                "WandPacket overwrote wand custom name");
        var syncedTag = woodenWand.get(DataComponents.CUSTOM_DATA).copyTag();
        test.assertTrue("preserve_me".equals(syncedTag.getString("other_mod")) && !syncedTag.contains("injected"),
                "WandPacket failed to preserve unrelated custom data or allowed injected keys");

        // 4. Disallowed BLAST mode on a wooden wand is rejected
        var blastPayload = new ItemStack(BuiltInRegistries.ITEM.get(WandsMod.wooden_wand_id.id()));
        var blastTag = new CompoundTag();
        blastTag.putInt("mode", WandProps.Mode.BLAST.ordinal());
        CustomData.set(DataComponents.CUSTOM_DATA, blastPayload, blastTag);
        Networking.ReceiveWandPacket(player, blastPayload);
        test.assertTrue(WandProps.getMode(woodenWand) == WandProps.Mode.FILL,
                "Wooden wand should not accept BLAST mode");

        test.succeed();
    }

    private void fillWithSide(GameTestHelper test, ServerPlayer player, Wand wand, WandProps.Action action,
                              BlockPos start, BlockPos end, Direction side, Vec3 hit, int[] toolSlots) {
        var pos = test.absolutePos(start);
        var stack = player.getMainHandItem();
        WandProps.setMode(stack, WandProps.Mode.FILL);
        WandProps.setAction(stack, action);
        wand.player_data = new CompoundTag();
        wand.player_data.putIntArray("Tools", toolSlots);
        wand.setP1(pos);
        wand.setP2(test.absolutePos(end));
        wand.do_or_preview(player, test.getLevel(), test.getLevel().getBlockState(pos), pos, side,
                hit, stack, (WandItem) stack.getItem(), false);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void targetModeSlabReplaceDoesNotCascadeDoubleSlabs(GameTestHelper test) {
        var player = player(test, GameType.SURVIVAL);
        var wand = new Wand();
        wand.drop_on_player = false;
        player.getInventory().setItem(3, new ItemStack(Items.DIAMOND_SHOVEL));
        var slabs = new ItemStack(Items.OAK_SLAB, 4);
        player.setItemInHand(InteractionHand.OFF_HAND, slabs);
        WandProps.setStateMode(player.getMainHandItem(), WandProps.StateMode.TARGET);

        var start = new BlockPos(2, 2, 2);
        var end = start.east(3);
        test.setBlock(start.west(), Blocks.AIR);
        for (int i = 0; i < 4; i++) {
            test.setBlock(start.east(i), Blocks.DIRT);
        }

        var absStart = test.absolutePos(start);
        var hit = new Vec3(absStart.getX(), absStart.getY() + 0.2, absStart.getZ() + 0.5);
        fillWithSide(test, player, wand, WandProps.Action.REPLACE, start, end, Direction.WEST, hit, new int[]{3});

        BlockState bottomOak = Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        for (int i = 0; i < 4; i++) {
            BlockState placed = test.getLevel().getBlockState(test.absolutePos(start.east(i)));
            test.assertTrue(placed.equals(bottomOak),
                    "Expected single bottom oak slab at offset " + i + ", got " + placed);
        }
        test.assertTrue(slabs.isEmpty(), "Expected all 4 oak slabs to be consumed, left: " + slabs.getCount());
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void targetModeSlabPlaceOverFlowersDoesNotDuplicateDoubleSlabs(GameTestHelper test) {
        var player = player(test, GameType.SURVIVAL);
        var wand = new Wand();
        player.getInventory().setItem(2, new ItemStack(Items.STONE_SLAB, 3));
        WandProps.setStateMode(player.getMainHandItem(), WandProps.StateMode.TARGET);

        var start = new BlockPos(2, 2, 2);
        var end = start.east(3);
        test.setBlock(start.west(), Blocks.AIR);
        test.setBlock(start.below(), Blocks.DIRT);
        test.setBlock(start, DOUBLE_SLAB);
        for (int i = 1; i <= 3; i++) {
            test.setBlock(start.east(i).below(), Blocks.DIRT);
            test.setBlock(start.east(i), Blocks.POPPY);
        }

        var absStart = test.absolutePos(start);
        var hit = new Vec3(absStart.getX(), absStart.getY() + 0.2, absStart.getZ() + 0.5);
        fillWithSide(test, player, wand, WandProps.Action.PLACE, start, end, Direction.WEST, hit, new int[]{1});

        BlockState bottomStone = Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        for (int i = 1; i <= 3; i++) {
            BlockState placed = test.getLevel().getBlockState(test.absolutePos(start.east(i)));
            test.assertTrue(placed.equals(bottomStone),
                    "Expected single bottom stone slab over flower at offset " + i + ", got " + placed);
        }
        test.assertTrue(player.getInventory().getItem(2).isEmpty(), "Expected 3 stone slabs to be consumed");
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void targetModeSlabReplaceOverSingleSlabsChargesDoubleCost(GameTestHelper test) {
        var player = player(test, GameType.SURVIVAL);
        var wand = new Wand();
        wand.drop_on_player = false;
        var slabs = new ItemStack(Items.STONE_SLAB, 3);
        player.setItemInHand(InteractionHand.OFF_HAND, slabs);
        WandProps.setStateMode(player.getMainHandItem(), WandProps.StateMode.TARGET);

        BlockState bottomStone = Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        var start = new BlockPos(2, 2, 2);
        var end = start.east();
        test.setBlock(start, bottomStone);
        test.setBlock(end, bottomStone);

        boolean previousDrops = WandsMod.config.destroy_in_survival_drop;
        try {
            WandsMod.config.destroy_in_survival_drop = true;
            var absStart = test.absolutePos(start);
            var hit = new Vec3(absStart.getX() + 0.5, absStart.getY() + 0.5, absStart.getZ() + 0.5);
            fillWithSide(test, player, wand, WandProps.Action.REPLACE, start, end, Direction.UP, hit, new int[]{1});

            var states = List.of(
                    test.getLevel().getBlockState(test.absolutePos(start)),
                    test.getLevel().getBlockState(test.absolutePos(end)));
            test.assertTrue(states.contains(DOUBLE_SLAB) && states.contains(bottomStone),
                    "With 3 slabs, only one single slab should upgrade to a double slab, got " + states);
            test.assertTrue(slabs.getCount() == 1,
                    "Upgrading one slab to double during replace should spend 2 slabs and leave 1, left " + slabs.getCount());
        } finally {
            WandsMod.config.destroy_in_survival_drop = previousDrops;
        }
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void targetModeSingleSlabClickOnTopDoesNotOverchargeAirFill(GameTestHelper test) {
        var player = player(test, GameType.SURVIVAL);
        var wand = new Wand();
        player.getInventory().setItem(2, new ItemStack(Items.STONE_SLAB, 2));
        WandProps.setStateMode(player.getMainHandItem(), WandProps.StateMode.TARGET);

        BlockState bottomStone = Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        var start = new BlockPos(2, 2, 2);
        var end = start.east(2);
        test.setBlock(start, bottomStone);
        test.setBlock(start.east(), Blocks.AIR);
        test.setBlock(end, Blocks.AIR);

        var absStart = test.absolutePos(start);
        var hit = new Vec3(absStart.getX() + 0.5, absStart.getY() + 0.5, absStart.getZ() + 0.5);
        fillWithSide(test, player, wand, WandProps.Action.PLACE, start, end, Direction.UP, hit, new int[]{1});

        test.assertTrue(test.getLevel().getBlockState(test.absolutePos(start.east())).equals(bottomStone)
                        && test.getLevel().getBlockState(test.absolutePos(end)).equals(bottomStone),
                "Both air blocks should receive single bottom slabs");
        test.assertTrue(player.getInventory().getItem(2).isEmpty(), "Two single slabs should spend 2 items");
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void targetModeSnowReplaceDoesNotCascadeLayers(GameTestHelper test) {
        var player = player(test, GameType.SURVIVAL);
        var wand = new Wand();
        wand.drop_on_player = false;
        player.getInventory().setItem(3, new ItemStack(Items.DIAMOND_SHOVEL));
        var snow = new ItemStack(Items.SNOW, 4);
        player.setItemInHand(InteractionHand.OFF_HAND, snow);
        WandProps.setStateMode(player.getMainHandItem(), WandProps.StateMode.TARGET);

        var start = new BlockPos(2, 2, 2);
        var end = start.east(3);
        test.setBlock(start.west(), Blocks.AIR);
        for (int i = 0; i < 4; i++) {
            test.setBlock(start.east(i).below(), Blocks.STONE);
            test.setBlock(start.east(i), Blocks.DIRT);
        }

        var absStart = test.absolutePos(start);
        var hit = new Vec3(absStart.getX(), absStart.getY() + 0.2, absStart.getZ() + 0.5);
        fillWithSide(test, player, wand, WandProps.Action.REPLACE, start, end, Direction.WEST, hit, new int[]{3});

        BlockState singleSnow = Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1);
        for (int i = 0; i < 4; i++) {
            BlockState placed = test.getLevel().getBlockState(test.absolutePos(start.east(i)));
            test.assertTrue(placed.equals(singleSnow),
                    "Expected 1-layer snow at offset " + i + ", got " + placed);
        }
        test.assertTrue(snow.isEmpty(), "Expected all 4 snow layers to be consumed");
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void multiItemCloneBlocksChargeFullItemCount(GameTestHelper test) {
        // 1. Candles (4 per block): 6 items across 2 air spots -> places 1, leaves 2
        {
            var player = player(test, GameType.SURVIVAL);
            var wand = new Wand();
            WandProps.setStateMode(player.getMainHandItem(), WandProps.StateMode.CLONE);
            BlockState fourCandles = Blocks.WHITE_CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 4);
            var start = new BlockPos(1, 2, 1);
            var end = start.east();
            test.setBlock(start.below(), Blocks.STONE);
            test.setBlock(end.below(), Blocks.STONE);
            test.setBlock(start, Blocks.AIR);
            test.setBlock(end, Blocks.AIR);
            player.getInventory().setItem(2, new ItemStack(Items.WHITE_CANDLE, 6));
            wand.p1_state = fourCandles;
            fillWithSide(test, player, wand, WandProps.Action.PLACE, start, end, Direction.UP,
                    Vec3.atCenterOf(test.absolutePos(start)), new int[]{1});
            var states = List.of(test.getLevel().getBlockState(test.absolutePos(start)),
                    test.getLevel().getBlockState(test.absolutePos(end)));
            test.assertTrue(states.contains(fourCandles) && states.stream().anyMatch(BlockState::isAir),
                    "Expected 1 four-candle block placed, got " + states);
            test.assertTrue(player.getInventory().getItem(2).getCount() == 2,
                    "Expected 2 candles left, got " + player.getInventory().getItem(2).getCount());
        }

        // 2. Sea pickles (3 per block): 5 items across 2 air spots -> places 1, leaves 2
        {
            var player = player(test, GameType.SURVIVAL);
            var wand = new Wand();
            WandProps.setStateMode(player.getMainHandItem(), WandProps.StateMode.CLONE);
            BlockState threePickles = Blocks.SEA_PICKLE.defaultBlockState()
                    .setValue(SeaPickleBlock.PICKLES, 3)
                    .setValue(SeaPickleBlock.WATERLOGGED, false);
            var start = new BlockPos(1, 2, 2);
            var end = start.east();
            test.setBlock(start.below(), Blocks.STONE);
            test.setBlock(end.below(), Blocks.STONE);
            test.setBlock(start, Blocks.AIR);
            test.setBlock(end, Blocks.AIR);
            player.getInventory().setItem(2, new ItemStack(Items.SEA_PICKLE, 5));
            wand.p1_state = threePickles;
            fillWithSide(test, player, wand, WandProps.Action.PLACE, start, end, Direction.UP,
                    Vec3.atCenterOf(test.absolutePos(start)), new int[]{1});
            var states = List.of(test.getLevel().getBlockState(test.absolutePos(start)),
                    test.getLevel().getBlockState(test.absolutePos(end)));
            test.assertTrue(states.contains(threePickles) && states.stream().anyMatch(BlockState::isAir),
                    "Expected 1 three-pickle block placed, got " + states);
            test.assertTrue(player.getInventory().getItem(2).getCount() == 2,
                    "Expected 2 sea pickles left, got " + player.getInventory().getItem(2).getCount());
        }

        // 3. Turtle eggs (3 per block): 5 items across 2 air spots -> places 1, leaves 2
        {
            var player = player(test, GameType.SURVIVAL);
            var wand = new Wand();
            WandProps.setStateMode(player.getMainHandItem(), WandProps.StateMode.CLONE);
            BlockState threeEggs = Blocks.TURTLE_EGG.defaultBlockState().setValue(TurtleEggBlock.EGGS, 3);
            var start = new BlockPos(1, 2, 3);
            var end = start.east();
            test.setBlock(start.below(), Blocks.SAND);
            test.setBlock(end.below(), Blocks.SAND);
            test.setBlock(start, Blocks.AIR);
            test.setBlock(end, Blocks.AIR);
            player.getInventory().setItem(2, new ItemStack(Items.TURTLE_EGG, 5));
            wand.p1_state = threeEggs;
            fillWithSide(test, player, wand, WandProps.Action.PLACE, start, end, Direction.UP,
                    Vec3.atCenterOf(test.absolutePos(start)), new int[]{1});
            var states = List.of(test.getLevel().getBlockState(test.absolutePos(start)),
                    test.getLevel().getBlockState(test.absolutePos(end)));
            test.assertTrue(states.contains(threeEggs) && states.stream().anyMatch(BlockState::isAir),
                    "Expected 1 three-egg block placed, got " + states);
            test.assertTrue(player.getInventory().getItem(2).getCount() == 2,
                    "Expected 2 turtle eggs left, got " + player.getInventory().getItem(2).getCount());
        }

        // 4. Pink petals (4 per block): 5 items across 2 air spots -> places 1, leaves 1
        {
            var player = player(test, GameType.SURVIVAL);
            var wand = new Wand();
            WandProps.setStateMode(player.getMainHandItem(), WandProps.StateMode.CLONE);
            BlockState fourPetals = Blocks.PINK_PETALS.defaultBlockState().setValue(PinkPetalsBlock.AMOUNT, 4);
            var start = new BlockPos(4, 2, 1);
            var end = start.east();
            test.setBlock(start.below(), Blocks.GRASS_BLOCK);
            test.setBlock(end.below(), Blocks.GRASS_BLOCK);
            test.setBlock(start, Blocks.AIR);
            test.setBlock(end, Blocks.AIR);
            player.getInventory().setItem(2, new ItemStack(Items.PINK_PETALS, 5));
            wand.p1_state = fourPetals;
            fillWithSide(test, player, wand, WandProps.Action.PLACE, start, end, Direction.UP,
                    Vec3.atCenterOf(test.absolutePos(start)), new int[]{1});
            var states = List.of(test.getLevel().getBlockState(test.absolutePos(start)),
                    test.getLevel().getBlockState(test.absolutePos(end)));
            test.assertTrue(states.contains(fourPetals) && states.stream().anyMatch(BlockState::isAir),
                    "Expected 1 four-petal block placed, got " + states);
            test.assertTrue(player.getInventory().getItem(2).getCount() == 1,
                    "Expected 1 pink petal left, got " + player.getInventory().getItem(2).getCount());
        }

        // 5. Glow lichen (3 faces per block): 5 items across 2 air spots -> places 1, leaves 2
        {
            var player = player(test, GameType.SURVIVAL);
            var wand = new Wand();
            WandProps.setStateMode(player.getMainHandItem(), WandProps.StateMode.CLONE);
            BlockState threeFaceLichen = Blocks.GLOW_LICHEN.defaultBlockState()
                    .setValue(MultifaceBlock.getFaceProperty(Direction.DOWN), true)
                    .setValue(MultifaceBlock.getFaceProperty(Direction.NORTH), true)
                    .setValue(MultifaceBlock.getFaceProperty(Direction.SOUTH), true);
            var start = new BlockPos(4, 2, 4);
            var end = start.east();
            for (BlockPos p : List.of(start, end)) {
                test.setBlock(p.below(), Blocks.STONE);
                test.setBlock(p.north(), Blocks.STONE);
                test.setBlock(p.south(), Blocks.STONE);
                test.setBlock(p, Blocks.AIR);
            }
            player.getInventory().setItem(2, new ItemStack(Items.GLOW_LICHEN, 5));
            wand.p1_state = threeFaceLichen;
            fillWithSide(test, player, wand, WandProps.Action.PLACE, start, end, Direction.UP,
                    Vec3.atCenterOf(test.absolutePos(start)), new int[]{1});
            var states = List.of(test.getLevel().getBlockState(test.absolutePos(start)),
                    test.getLevel().getBlockState(test.absolutePos(end)));
            test.assertTrue(states.contains(threeFaceLichen) && states.stream().anyMatch(BlockState::isAir),
                    "Expected 1 three-face glow lichen block placed, got " + states);
            test.assertTrue(player.getInventory().getItem(2).getCount() == 2,
                    "Expected 2 glow lichen left, got " + player.getInventory().getItem(2).getCount());
        }

        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void copyRejectsOverflowAndUnloadedSelectionsWithoutLoadingChunks(GameTestHelper test) {
        test.assertFalse(WandUtils.withinVolumeLimit(5000, 86, 5000, 8192),
                "5001 * 87 * 5001 overflows 32-bit int and must be rejected");
        test.assertFalse(WandUtils.withinVolumeLimit(16_000_000, 6, 16_000_000, 8192),
                "Extreme cross-plot span must be rejected");
        test.assertFalse(WandUtils.withinVolumeLimit(Integer.MAX_VALUE, 1, 1, 8192),
                "Max-int span must be rejected");
        test.assertTrue(WandUtils.withinVolumeLimit(15, 31, 15, 8192),
                "Exact max volume (16 * 32 * 16 = 8192) should be allowed");
        test.assertFalse(WandUtils.withinVolumeLimit(15, 31, 16, 8192),
                "Volume exceeding max by one slice should be rejected");

        var player = player(test, GameType.CREATIVE);
        if (PlayerWand.get(player) == null) {
            PlayerWand.add_player(player);
        }
        var stack = player.getMainHandItem();
        var level = test.getLevel();
        var origin = test.absolutePos(target);
        test.setBlock(target, Blocks.GOLD_BLOCK);
        WandProps.switchMode(stack, WandProps.Mode.COPY);

        // 1. Seed a valid 1-block copy buffer first.
        Networking.ReceivePosPacket(player, Direction.UP, true, true, origin, origin, Vec3.atCenterOf(origin), 0);
        var wand = PlayerWand.get(player);
        test.assertTrue(wand.copy_paste_buffer.size() == 1
                        && wand.copy_paste_buffer.get(0).state.is(Blocks.GOLD_BLOCK),
                "Initial valid copy should capture the gold block");

        // 2. Volume that overflows 32-bit signed int to negative (5001 * 87 * 5001 < 0 in int32).
        var overflowEnd = origin.offset(5000, 86, 5000);
        var overflowMid = origin.offset(2500, 0, 2500);
        test.assertFalse(WandUtils.isChunkLoaded(level, overflowEnd), "Precondition: far chunk must start unloaded");
        test.assertFalse(WandUtils.isChunkLoaded(level, overflowMid), "Precondition: midpoint chunk must start unloaded");
        wand.setP1(origin);
        wand.setP2(overflowEnd);
        wand.do_or_preview(player, level, level.getBlockState(origin), origin, Direction.UP,
                Vec3.atCenterOf(origin), stack, (WandItem) stack.getItem(), false);
        test.assertFalse(WandUtils.isChunkLoaded(level, overflowEnd), "Overflow copy must not load far chunk");
        test.assertFalse(WandUtils.isChunkLoaded(level, overflowMid), "Overflow copy must not load midpoint chunk");
        test.assertTrue(wand.copy_paste_buffer.size() == 1
                        && wand.copy_paste_buffer.get(0).state.is(Blocks.GOLD_BLOCK),
                "Rejected overflow copy must preserve existing copy buffer");

        // 3. Non-overflowing thin strip (volume 1001 <= 8192) spanning unloaded chunks.
        var stripEnd = origin.offset(1000, 0, 0);
        var stripMid = origin.offset(500, 0, 0);
        test.assertFalse(WandUtils.isChunkLoaded(level, stripEnd), "Precondition: strip end chunk must start unloaded");
        test.assertFalse(WandUtils.isChunkLoaded(level, stripMid), "Precondition: strip mid chunk must start unloaded");
        wand.setP1(origin);
        wand.setP2(stripEnd);
        wand.do_or_preview(player, level, level.getBlockState(origin), origin, Direction.UP,
                Vec3.atCenterOf(origin), stack, (WandItem) stack.getItem(), false);
        test.assertTrue(wand.unloadedChunkDenied, "Copy into unloaded chunks should flag unloadedChunkDenied");
        test.assertFalse(WandUtils.isChunkLoaded(level, stripEnd), "Thin strip copy must not load end chunk");
        test.assertFalse(WandUtils.isChunkLoaded(level, stripMid), "Thin strip copy must not load mid chunk");
        test.assertTrue(wand.copy_paste_buffer.size() == 1
                        && wand.copy_paste_buffer.get(0).state.is(Blocks.GOLD_BLOCK),
                "Rejected unloaded copy must preserve existing copy buffer");

        // 4. Packet with unloaded P2 must also be rejected without loading chunks.
        Networking.ReceivePosPacket(player, Direction.UP, true, true, origin, stripEnd, Vec3.atCenterOf(origin), 0);
        test.assertFalse(WandUtils.isChunkLoaded(level, stripEnd), "ReceivePosPacket must not load unloaded P2");
        test.assertFalse(WandUtils.isChunkLoaded(level, stripMid), "ReceivePosPacket must not load intermediate chunks");

        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void geometryModesRejectOversizedAndUnloadedSelectionsWithoutLoadingChunks(GameTestHelper test) {
        var player = player(test, GameType.CREATIVE);
        if (PlayerWand.get(player) == null) {
            PlayerWand.add_player(player);
        }
        var stack = player.getMainHandItem();
        var level = test.getLevel();
        var origin = test.absolutePos(target);
        test.setBlock(target, Blocks.STONE);

        // Unloaded P1 in ReceivePosPacket must not load that chunk.
        var farP1 = origin.offset(1200, 0, 1200);
        test.assertFalse(WandUtils.isChunkLoaded(level, farP1), "Precondition: farP1 must start unloaded");
        WandProps.switchMode(stack, WandProps.Mode.FILL);
        WandProps.setAction(stack, WandProps.Action.DESTROY);
        Networking.ReceivePosPacket(player, Direction.UP, true, true, farP1, farP1, Vec3.atCenterOf(farP1), 0);
        test.assertFalse(WandUtils.isChunkLoaded(level, farP1), "ReceivePosPacket must not load unloaded P1");

        // Oversized cross-plot spans (e.g. Sable sublevel distance) must return immediately without loading or modifying blocks.
        var extremeEnd = origin.offset(16_000_000, 6, 16_000_000);
        var midChunk = origin.offset(800, 0, 800);
        var wand = PlayerWand.get(player);
        for (WandProps.Mode mode : List.of(WandProps.Mode.FILL, WandProps.Mode.LINE, WandProps.Mode.CIRCLE, WandProps.Mode.SPHERE)) {
            WandProps.switchMode(stack, mode);
            WandProps.setAction(stack, WandProps.Action.DESTROY);
            wand.prevMode = mode;
            wand.setP1(origin);
            wand.setP2(extremeEnd);
            wand.do_or_preview(player, level, level.getBlockState(origin), origin, Direction.UP,
                    Vec3.atCenterOf(origin), stack, (WandItem) stack.getItem(), false);
            test.assertTrue(wand.limit_reached, mode + " should reject extreme span with limit_reached");
            test.assertBlockPresent(Blocks.STONE, target);
            test.assertFalse(WandUtils.isChunkLoaded(level, extremeEnd), mode + " must not load extreme endpoint chunk");
            test.assertFalse(WandUtils.isChunkLoaded(level, midChunk), mode + " must not load intermediate chunk");
        }

        // Fill across unloaded chunks within axis limit must also abort without destroying blocks at origin.
        var unloadedFillEnd = origin.offset(1000, 0, 1000);
        WandProps.switchMode(stack, WandProps.Mode.FILL);
        WandProps.setAction(stack, WandProps.Action.DESTROY);
        wand.prevMode = WandProps.Mode.FILL;
        wand.setP1(origin);
        wand.setP2(unloadedFillEnd);
        wand.do_or_preview(player, level, level.getBlockState(origin), origin, Direction.UP,
                Vec3.atCenterOf(origin), stack, (WandItem) stack.getItem(), false);
        test.assertTrue(wand.unloadedChunkDenied, "Fill across unloaded chunks should flag unloadedChunkDenied");
        test.assertBlockPresent(Blocks.STONE, target);
        test.assertFalse(WandUtils.isChunkLoaded(level, unloadedFillEnd), "Fill must not load unloaded endpoint chunk");

        test.succeed();
    }

    private record ConfigSnapshot(
            ExtraTool_def[] pickaxes,
            ExtraTool_def[] axes,
            ExtraTool_def[] shovels,
            ExtraTool_def[] hoes,
            ExtraTool_def[] shears,
            String[] denied,
            boolean allowDiamondBreak
    ) {
        static ConfigSnapshot capture(WandsConfig cfg) {
            return new ConfigSnapshot(
                    cfg.extra_pickaxes, cfg.extra_axes, cfg.extra_shovels, cfg.extra_hoes, cfg.extra_shears,
                    cfg.str_denied, cfg.allow_diamond_tools_to_break);
        }

        void restore(WandsConfig cfg) {
            cfg.extra_pickaxes = pickaxes;
            cfg.extra_axes = axes;
            cfg.extra_shovels = shovels;
            cfg.extra_hoes = hoes;
            cfg.extra_shears = shears;
            cfg.str_denied = denied;
            cfg.allow_diamond_tools_to_break = allowDiamondBreak;
            cfg.generate_lists();
        }
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void extraToolsItemIdsTagsAndReloadDoNotDuplicate(GameTestHelper test) {
        WandsConfig cfg = WandsMod.config;
        ConfigSnapshot snapshot = ConfigSnapshot.capture(cfg);
        try {
            cfg.extra_pickaxes = new ExtraTool_def[]{
                    new ExtraTool_def("minecraft:blaze_rod", false),
                    new ExtraTool_def("#minecraft:swords", true)
            };
            cfg.extra_shears = new ExtraTool_def[]{
                    new ExtraTool_def("minecraft:stick", false)
            };
            cfg.str_denied = new String[]{"#minecraft:wool"};
            cfg.generate_lists();
            cfg.generate_lists(); // Second rebuild must clear old entries cleanly

            test.assertTrue(WandsConfig.extra_pickaxes_list.size() == 2,
                    "Expected 2 extra_pickaxes entries after reload, got " + WandsConfig.extra_pickaxes_list.size());
            test.assertTrue(WandsConfig.extra_shears_list.size() == 1,
                    "Expected 1 extra_shears entry after reload, got " + WandsConfig.extra_shears_list.size());
            test.assertTrue(WandsConfig.denied_tags.size() == 1,
                    "Expected 1 denied block tag after reload, got " + WandsConfig.denied_tags.size());
            test.assertFalse(new WandsConfig.ExtraTool(null, null, true).matches(ItemStack.EMPTY),
                    "Empty ExtraTool should not match empty stack");
            test.assertTrue(WandsConfig.canExtraToolBreak(null) == null,
                    "Null stack should return null for canExtraToolBreak");
            test.assertFalse(WandsConfig.matchesExtraTool(WandsConfig.extra_pickaxes_list, ItemStack.EMPTY),
                    "Empty stack should not match extra_pickaxes_list");
            test.assertFalse(WandsConfig.isDenied(null),
                    "Null BlockState should not be denied");
            test.assertTrue(WandsConfig.matchesExtraTool(WandsConfig.extra_pickaxes_list, new ItemStack(Items.BLAZE_ROD)),
                    "Blaze rod should match extra_pickaxes by item ID");
            test.assertTrue(WandsConfig.matchesExtraTool(WandsConfig.extra_pickaxes_list, new ItemStack(Items.IRON_SWORD)),
                    "Iron sword should match extra_pickaxes via #minecraft:swords tag");

            var player = player(test, GameType.SURVIVAL);
            var wand = new Wand();
            wand.drop_on_player = false;
            player.getInventory().setItem(1, new ItemStack(Items.BLAZE_ROD));
            player.getInventory().setItem(2, new ItemStack(Items.STICK));

            // Blaze rod configured as extra_pickaxe mines stone, but does not mine dirt
            BlockPos stoneStart = new BlockPos(1, 2, 1);
            BlockPos stoneEnd = stoneStart.east();
            test.setBlock(stoneStart, Blocks.STONE);
            test.setBlock(stoneEnd, Blocks.STONE);
            fillWithSide(test, player, wand, WandProps.Action.DESTROY, stoneStart, stoneEnd, Direction.UP,
                    Vec3.atCenterOf(test.absolutePos(stoneStart)), new int[]{1});
            test.assertBlockPresent(Blocks.AIR, stoneStart);
            test.assertBlockPresent(Blocks.AIR, stoneEnd);

            BlockPos dirtPos = new BlockPos(1, 2, 3);
            test.setBlock(dirtPos, Blocks.DIRT);
            fillWithSide(test, player, wand, WandProps.Action.DESTROY, dirtPos, dirtPos, Direction.UP,
                    Vec3.atCenterOf(test.absolutePos(dirtPos)), new int[]{1});
            test.assertBlockPresent(Blocks.DIRT, dirtPos);

            // Stick configured as extra_shears destroys leaves, while #minecraft:wool tag denylist protects wool
            BlockPos leavesPos = new BlockPos(3, 2, 1);
            BlockPos woolPos = new BlockPos(4, 2, 1);
            test.setBlock(leavesPos, Blocks.OAK_LEAVES);
            test.setBlock(woolPos, Blocks.WHITE_WOOL);
            fillWithSide(test, player, wand, WandProps.Action.DESTROY, leavesPos, woolPos, Direction.UP,
                    Vec3.atCenterOf(test.absolutePos(leavesPos)), new int[]{2});
            test.assertBlockPresent(Blocks.AIR, leavesPos);
            test.assertBlockPresent(Blocks.WHITE_WOOL, woolPos);
        } finally {
            snapshot.restore(cfg);
        }
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void extraToolCanBreakAndUnbreakableToolsWorkDownToZero(GameTestHelper test) {
        WandsConfig cfg = WandsMod.config;
        ConfigSnapshot snapshot = ConfigSnapshot.capture(cfg);
        try {
            cfg.allow_diamond_tools_to_break = false;

            // 1. Unbreakable pickaxe with low remaining durability (3 <= TOOL_DAMAGE_STOP=5) must keep mining undamaged
            var player = player(test, GameType.SURVIVAL);
            var wand = new Wand();
            wand.drop_on_player = false;
            ItemStack unbreakablePick = new ItemStack(Items.DIAMOND_PICKAXE);
            unbreakablePick.setDamageValue(unbreakablePick.getMaxDamage() - 3);
            unbreakablePick.set(DataComponents.UNBREAKABLE, new Unbreakable(true));
            player.getInventory().setItem(1, unbreakablePick);

            BlockPos uStart = new BlockPos(1, 2, 1);
            BlockPos uEnd = uStart.east(2);
            for (int i = 0; i < 3; i++) {
                test.setBlock(uStart.east(i), Blocks.STONE);
            }
            fillWithSide(test, player, wand, WandProps.Action.DESTROY, uStart, uEnd, Direction.UP,
                    Vec3.atCenterOf(test.absolutePos(uStart)), new int[]{1});
            for (int i = 0; i < 3; i++) {
                test.assertBlockPresent(Blocks.AIR, uStart.east(i));
            }
            test.assertTrue(player.getInventory().getItem(1).getDamageValue() == unbreakablePick.getMaxDamage() - 3,
                    "Unbreakable tool must not take durability damage");

            // 2. ExtraTool.can_break = false stops at <= 5 remaining durability; can_break = true allows breaking
            cfg.extra_pickaxes = new ExtraTool_def[]{new ExtraTool_def("minecraft:diamond_pickaxe", false)};
            cfg.generate_lists();

            ItemStack fragilePick = new ItemStack(Items.DIAMOND_PICKAXE);
            fragilePick.setDamageValue(fragilePick.getMaxDamage() - 2);
            player.getInventory().setItem(1, fragilePick);

            BlockPos bStart = new BlockPos(1, 2, 3);
            BlockPos bEnd = bStart.east();
            test.setBlock(bStart, Blocks.STONE);
            test.setBlock(bEnd, Blocks.STONE);
            fillWithSide(test, player, wand, WandProps.Action.DESTROY, bStart, bEnd, Direction.UP,
                    Vec3.atCenterOf(test.absolutePos(bStart)), new int[]{1});
            test.assertBlockPresent(Blocks.STONE, bStart);
            test.assertBlockPresent(Blocks.STONE, bEnd);

            cfg.extra_pickaxes = new ExtraTool_def[]{new ExtraTool_def("minecraft:diamond_pickaxe", true)};
            cfg.generate_lists();
            fillWithSide(test, player, wand, WandProps.Action.DESTROY, bStart, bEnd, Direction.UP,
                    Vec3.atCenterOf(test.absolutePos(bStart)), new int[]{1});
            test.assertBlockPresent(Blocks.AIR, bStart);
            test.assertBlockPresent(Blocks.AIR, bEnd);
            test.assertTrue(player.getInventory().getItem(1).isEmpty(),
                    "Pickaxe with can_break=true and 2 durability should break after 2 stone blocks");
        } finally {
            snapshot.restore(cfg);
        }
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void multitoolAndCustomComponentToolsWorkInDestroyAndUseModes(GameTestHelper test) {
        WandsConfig cfg = WandsMod.config;
        ConfigSnapshot snapshot = ConfigSnapshot.capture(cfg);
        try {
            // 1. Arbitrary ItemStack carrying DataComponents.TOOL multi-rules mines stone, log, and dirt with 1 item
            var player = player(test, GameType.SURVIVAL);
            var wand = new Wand();
            wand.drop_on_player = false;
            ItemStack omniComponentTool = new ItemStack(Items.CLOCK);
            omniComponentTool.set(DataComponents.TOOL, new Tool(List.of(
                    Tool.Rule.minesAndDrops(BlockTags.MINEABLE_WITH_PICKAXE, 8.0f),
                    Tool.Rule.minesAndDrops(BlockTags.MINEABLE_WITH_AXE, 8.0f),
                    Tool.Rule.minesAndDrops(BlockTags.MINEABLE_WITH_SHOVEL, 8.0f)
            ), 1.0f, 1));
            player.getInventory().setItem(1, omniComponentTool);

            BlockPos m1 = new BlockPos(1, 2, 1);
            BlockPos m2 = new BlockPos(2, 2, 1);
            BlockPos m3 = new BlockPos(3, 2, 1);
            test.setBlock(m1, Blocks.STONE);
            test.setBlock(m2, Blocks.OAK_LOG);
            test.setBlock(m3, Blocks.DIRT);
            for (BlockPos p : List.of(m1, m2, m3)) {
                fillWithSide(test, player, wand, WandProps.Action.DESTROY, p, p, Direction.UP,
                        Vec3.atCenterOf(test.absolutePos(p)), new int[]{1});
                test.assertBlockPresent(Blocks.AIR, p);
            }

            // 2. Single item configured across multiple extra_* categories gains all capabilities and Use actions
            cfg.extra_pickaxes = new ExtraTool_def[]{new ExtraTool_def("minecraft:netherite_hoe", false)};
            cfg.extra_axes = new ExtraTool_def[]{new ExtraTool_def("minecraft:netherite_hoe", false)};
            cfg.generate_lists();

            player.getInventory().setItem(1, new ItemStack(Items.NETHERITE_HOE));
            BlockPos mossPos = new BlockPos(1, 2, 3);
            BlockPos glowPos = new BlockPos(2, 2, 3);
            test.setBlock(mossPos, Blocks.MOSS_BLOCK);
            test.setBlock(glowPos, Blocks.GLOWSTONE);

            // Both hoe_allowed (moss_block) and pickaxe_allowed (glowstone) work with the same tool
            fillWithSide(test, player, wand, WandProps.Action.DESTROY, mossPos, mossPos, Direction.UP,
                    Vec3.atCenterOf(test.absolutePos(mossPos)), new int[]{1});
            test.assertBlockPresent(Blocks.AIR, mossPos);
            fillWithSide(test, player, wand, WandProps.Action.DESTROY, glowPos, glowPos, Direction.UP,
                    Vec3.atCenterOf(test.absolutePos(glowPos)), new int[]{1});
            test.assertBlockPresent(Blocks.AIR, glowPos);

            test.assertTrue(wand.has_pickaxe && wand.has_axe && wand.has_hoe,
                    "Multi-classified netherite_hoe should expose pickaxe, axe, and hoe capabilities");
            test.assertTrue(wand.tools[1].toolTypes.containsAll(Set.of(
                    ToolHelper.ToolType.PICKAXE, ToolHelper.ToolType.AXE, ToolHelper.ToolType.HOE)),
                    "WandTool.toolTypes should retain all capabilities for slot 1");

            // Use mode tills dirt even though has_axe is also true on the same tool
            BlockPos dirt1 = new BlockPos(1, 2, 5);
            BlockPos dirt2 = new BlockPos(2, 2, 5);
            test.setBlock(dirt1, Blocks.DIRT);
            test.setBlock(dirt2, Blocks.DIRT);
            test.setBlock(dirt1.above(), Blocks.AIR);
            test.setBlock(dirt2.above(), Blocks.AIR);
            fillWithSide(test, player, wand, WandProps.Action.USE, dirt1, dirt2, Direction.UP,
                    Vec3.atCenterOf(test.absolutePos(dirt1)), new int[]{1});
            test.assertBlockPresent(Blocks.FARMLAND, dirt1);
            test.assertBlockPresent(Blocks.FARMLAND, dirt2);

            // Use mode with axe+hoe+pickaxe (DIAMOND_AXE tagged in extra_hoes) strips logs too
            BlockPos log1 = new BlockPos(4, 2, 5);
            BlockPos log2 = new BlockPos(5, 2, 5);
            test.setBlock(log1, Blocks.OAK_LOG);
            test.setBlock(log2, Blocks.OAK_LOG);
            player.getInventory().setItem(1, new ItemStack(Items.DIAMOND_AXE));
            fillWithSide(test, player, wand, WandProps.Action.USE, log1, log2, Direction.UP,
                    Vec3.atCenterOf(test.absolutePos(log1)), new int[]{1});
            test.assertBlockPresent(Blocks.STRIPPED_OAK_LOG, log1);
            test.assertBlockPresent(Blocks.STRIPPED_OAK_LOG, log2);
        } finally {
            snapshot.restore(cfg);
        }
        test.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void globalSettingsPacketIsRegisteredC2SAndUpdatesServerWand(GameTestHelper test) {
        var player = player(test, GameType.SURVIVAL);
        Wand wand = PlayerWand.get(player);
        test.assertTrue(wand != null, "PlayerWand should be initialized on join");
        test.assertTrue(wand.drop_on_player, "drop_on_player should default to true");

        var serverboundCodec = GameProtocols.SERVERBOUND_TEMPLATE
                .bind(buf -> new RegistryFriendlyByteBuf(buf, test.getLevel().registryAccess()))
                .codec();
        ByteBuf wire = Unpooled.buffer();
        try {
            serverboundCodec.encode(wire, new ServerboundCustomPayloadPacket(new Networking.GlobalSettingsPacket(false)));
            var decoded = serverboundCodec.decode(wire);
            test.assertTrue(decoded instanceof ServerboundCustomPayloadPacket,
                    "Expected ServerboundCustomPayloadPacket");
            var payload = ((ServerboundCustomPayloadPacket) decoded).payload();
            test.assertTrue(payload instanceof Networking.GlobalSettingsPacket,
                    "GlobalSettingsPacket decoded as " + payload.getClass().getName() + " instead of GlobalSettingsPacket");
            Networking.GlobalSettingsPacket gs = (Networking.GlobalSettingsPacket) payload;
            test.assertFalse(gs.drop_pos(), "Decoded drop_pos should be false");

            Networking.ReceiveGlobalSettings(player, gs.drop_pos());
            test.assertFalse(wand.drop_on_player, "ReceiveGlobalSettings(false) should set drop_on_player to false");

            Networking.ReceiveGlobalSettings(player, true);
            test.assertTrue(wand.drop_on_player, "ReceiveGlobalSettings(true) should set drop_on_player to true");
        } finally {
            wire.release();
        }
        test.succeed();
    }
}
