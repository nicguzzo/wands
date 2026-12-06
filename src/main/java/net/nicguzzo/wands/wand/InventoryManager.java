package net.nicguzzo.wands.wand;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.material.Fluids;
import net.nicguzzo.wands.compat.Compat;
import net.nicguzzo.wands.compat.LinkedMaterialStorage;
import net.nicguzzo.wands.compat.MaterialSource;
import net.nicguzzo.wands.compat.SophisticatedBackpacks;
import net.nicguzzo.wands.items.BlueprintItem;
import net.nicguzzo.wands.items.MagicBagItem;
import net.nicguzzo.wands.items.PaletteItem;
import net.nicguzzo.wands.utils.WandUtils;
import net.nicguzzo.wands.wand.WandProps.Mode;

import java.util.*;

public class InventoryManager {

    private Inventory player_inv;
    private int[] inv_aux = new int[36];
    private int inv_aux_last = 0;
    private int blocks_sent_to_inv = 0;
    private List<SophisticatedBackpacks.Source> backpacks;
    public int n_water_buckets_in_inventory = 0;
    public InventoryManager(Inventory playerInv) {
        this.player_inv = playerInv;
    }

    public ItemStack getItem(int slot) {
        return player_inv.getItem(slot);
    }

    public int getBlocksSentToInv() {
        return blocks_sent_to_inv;
    }

    public void resetBlocksSentToInv() {
        blocks_sent_to_inv = 0;
    }

    public void update_inv_aux() {
        inv_aux_last = 0;
        for (int s = 0; s < 36; s++) {
            ItemStack stack = player_inv.getItem(s);
            if (WandUtils.is_shulker(stack) || WandUtils.is_magicbag(stack)) {
                inv_aux[inv_aux_last++] = s;
            }
        }
    }

    ItemStack consume_item(BlockAccounting pa, ItemStack stack_item) {
        if (pa != null && pa.placed > 0) {
            if (WandUtils.is_magicbag(stack_item)) {
                int total = MagicBagItem.getTotal(stack_item);
                if (pa.placed <= total) {
                    MagicBagItem.dec(stack_item, pa.placed);
                    pa.placed = 0;
                } else {
                    MagicBagItem.dec(stack_item, total);
                    pa.placed -= total;
                }
            } else {
                Item item = stack_item.getItem();
                if (item == Fluids.LAVA.getBucket() || item == Items.POWDER_SNOW_BUCKET) {
                    pa.placed--;
                    return Items.BUCKET.getDefaultInstance();
                } else {
                    if (pa.placed <= stack_item.getCount()) {
                        stack_item.setCount(stack_item.getCount() - pa.placed);
                        pa.placed = 0;
                    } else {
                        pa.placed -= stack_item.getCount();
                        stack_item.setCount(0);
                    }
                }
            }
            return ItemStack.EMPTY;
        }
        return null;
    }

    boolean place_into(Wand wand, ItemStack item_to_place) {
        if (placeInExistingContainers(wand, item_to_place) || item_to_place.isEmpty()) return true;
        if (wand.stop) return false;
        for (var backpack : backpacks(wand)) {
            int inserted = backpack.deposit(item_to_place, item_to_place.getCount());
            item_to_place.shrink(inserted);
            blocks_sent_to_inv += inserted;
            if (item_to_place.isEmpty()) return true;
        }
        return false;
    }

    private boolean placeInExistingContainers(Wand wand, ItemStack item_to_place) {
        ItemStack oh = wand.player.getOffhandItem();
        if (!oh.isEmpty()) {
            if (WandUtils.is_shulker(oh)) {
                return place_into_shulker(wand, oh, item_to_place, false);
            } else if (WandUtils.is_magicbag(oh)) {
                return place_into_bag(wand, oh, item_to_place);
            }
        }
        //look for bags and shulkers
        for (int pi = 0; pi < inv_aux_last; ++pi) {
            ItemStack stack = player_inv.getItem(inv_aux[pi]);
            if (WandUtils.is_shulker(stack)) {
                if (place_into_shulker(wand, stack, item_to_place, true)) {
                    return true;
                }
            }
            if (WandUtils.is_magicbag(stack)) {
                if (place_into_bag(wand, stack, item_to_place)) {
                    return true;
                }
            }
        }
        return false;
    }

    boolean canCollectDrops(Wand wand, ItemStack offhand, List<ItemStack> drops) {
        if (!wand.stop_on_full_inventory || !WandUtils.is_shulker(offhand)) return true;

        // Try the entire loot roll against a copy before removing the block.
        ItemStack trialShulker = offhand.copy();
        InventoryManager trial = new InventoryManager(player_inv);
        for (ItemStack stack : drops) {
            if (!trial.place_into_shulker(wand, trialShulker, stack.copy(), false)) return false;
        }
        return true;
    }

    boolean place_into_bag(Wand wand, ItemStack bag, ItemStack item_to_place) {
        ItemStack mb_item = MagicBagItem.getItem(bag, wand.level);
        int total = MagicBagItem.getTotal(bag);
        if (mb_item.isEmpty() && total == 0) {
            MagicBagItem.setItem(bag, item_to_place, wand.level);
            mb_item = item_to_place;
        }
        if (Compat.is_same_with_components(mb_item, item_to_place)) {
            if (MagicBagItem.inc(bag, item_to_place.getCount())) {
                blocks_sent_to_inv += item_to_place.getCount();
                return true;
            }
        }
        return false;
    }

    boolean place_into_shulker(Wand wand, ItemStack shulker, ItemStack item_to_place, boolean bag_only) {
        List<ItemStack> contents = Compat.get_shulker_contents(shulker);
        boolean modified = false;
        //look for bags with same item first
        for (ItemStack slot_item : contents) {
            if (WandUtils.is_magicbag(slot_item)) {
                ItemStack bag_with_same_item = MagicBagItem.getItem(slot_item, wand.level);
                if (Compat.is_same_with_components(bag_with_same_item, item_to_place)) {
                    if (place_into_bag(wand, slot_item, item_to_place)) {
                        Compat.set_shulker_contents(shulker, contents);
                        return true;
                    }
                    break;
                }
            }
        }
        if (!bag_only) {
            int item_count = item_to_place.getCount();
            //look for stack that already has the item
            for (ItemStack slot_item : contents) {
                if (slot_item != null) {
                    if (Compat.is_same_with_components(item_to_place, slot_item)) {
                        int total = item_count + slot_item.getCount();
                        if (total <= slot_item.getMaxStackSize()) {
                            slot_item.setCount(total);
                            blocks_sent_to_inv += item_count;
                            Compat.set_shulker_contents(shulker, contents);
                            return true;
                        } else {
                            //slot full
                            int added = slot_item.getMaxStackSize() - slot_item.getCount();
                            blocks_sent_to_inv += added;
                            slot_item.setCount(slot_item.getMaxStackSize());
                            item_count = total - slot_item.getMaxStackSize();
                            item_to_place.setCount(item_count);
                            modified = true;
                        }
                    } else {
                        if (WandUtils.is_magicbag(slot_item)) {
                            if (place_into_bag(wand, slot_item, item_to_place)) {
                                Compat.set_shulker_contents(shulker, contents);
                                return true;
                            }
                        }
                    }
                }
            }
            item_to_place.setCount(item_count);
            if (item_count > 0) {
                int emptySlot = contents.indexOf(ItemStack.EMPTY);
                if (emptySlot >= 0) {
                    contents.set(emptySlot, item_to_place);
                    blocks_sent_to_inv += item_count;
                    Compat.set_shulker_contents(shulker, contents);
                    return true;
                }
                //if we get here the shulker is full
                if (wand.stop_on_full_inventory) {
                    wand.stop = true;
                }
            }
            if (modified) {
                Compat.set_shulker_contents(shulker, contents);
            }
        }
        return false;
    }
    int countWaterBuckets() {
        int count = 0;
        for (int i = 0; i < 36 && count < 2; i++) {
            if (player_inv.getItem(i).is(Items.WATER_BUCKET)) {
                count++;
            }
        }
        return count;
    }
    // Counting and consuming walk the same slots, ending with the offhand: the offhand is spent
    // only after the inventory and external storage, so the selected block stays in hand.
    void accountMaterials(Wand wand, boolean consume) {
        for (int i = 0; i < 36; i++) {
            int slot = i;
            visitStorage(wand, player_inv.getItem(slot), consume, false,
                    replacement -> player_inv.setItem(slot, replacement));
        }
        visitStorage(wand, wand.player.getOffhandItem(), consume, true,
                replacement -> wand.player.setItemInHand(InteractionHand.OFF_HAND, replacement));
    }

    private List<SophisticatedBackpacks.Source> backpacks(Wand wand) {
        if (backpacks == null) {
            backpacks = SophisticatedBackpacks.open(wand.player,
                    WandProps.getFlag(wand.wand_stack, WandProps.Flag.BACKPACK_MAGIC_BAGS));
        }
        return backpacks;
    }

    void countExternalMaterials(Wand wand) {
        MaterialSource linkedStorage = null;
        for (var entry : wand.block_accounting.entrySet()) {
            var count = entry.getValue();
            // The offhand is spent last, so external storage covers what the rest of the inventory cannot.
            long inventory = count.in_player - count.in_offhand;
            if (count.needed <= inventory) continue;
            var material = entry.getKey().getDefaultInstance();
            int shortfall = (int) (count.needed - inventory);
            for (var backpack : backpacks(wand)) {
                shortfall -= countSource(count, backpack, material, shortfall);
                if (shortfall == 0) break;
            }
            if (shortfall == 0) continue;
            if (linkedStorage == null) {
                linkedStorage = LinkedMaterialStorage.open(wand.player, wand.wand_stack);
            }
            countSource(count, linkedStorage, material, shortfall);
        }
    }

    private int countSource(BlockAccounting count, MaterialSource source, ItemStack material, int limit) {
        int available = source.extract(material, limit, true);
        if (available > 0) {
            count.sources.add(new BlockAccounting.SourceBalance(source, available));
            count.in_external += available;
        }
        return available;
    }

    record Withdrawal(BlockAccounting.SourceBalance balance, int amount) {}

    List<Withdrawal> reserveExternalMaterials(Item item, BlockAccounting count, int needed) {
        var material = item.getDefaultInstance();
        List<Withdrawal> withdrawals = new ArrayList<>();
        for (var balance : count.sources) {
            int request = Math.min(needed, balance.remaining);
            if (request == 0) continue;
            int extracted = balance.source.extract(material, request, false);
            int remaining = extracted < request ? 0 : balance.remaining - extracted;
            count.in_external -= balance.remaining - remaining;
            balance.remaining = remaining;
            if (extracted > 0) withdrawals.add(new Withdrawal(balance, extracted));
            needed -= extracted;
            if (needed == 0) return withdrawals;
        }
        returnExternalMaterials(item, count, withdrawals);
        return null;
    }

    void returnExternalMaterials(Item item, BlockAccounting count, List<Withdrawal> withdrawals) {
        for (var withdrawal : withdrawals) {
            var material = item.getDefaultInstance();
            var balance = withdrawal.balance();
            int returned = balance.source.restore(material, withdrawal.amount());
            balance.remaining += returned;
            count.in_external += returned;
            if (returned == withdrawal.amount()) continue;
            material.setCount(withdrawal.amount() - returned);
            //? if >=26.3 {
            /*player_inv.placeItemBackInInventory(material, net.minecraft.util.Prediction.SERVER_ONLY);
            *///? } else {
            player_inv.placeItemBackInInventory(material);
            //? }
        }
    }

    private void visitStorage(Wand wand, ItemStack stack, boolean consume, boolean offhand,
                              java.util.function.Consumer<ItemStack> replace) {
        if (WandUtils.is_shulker(stack)) {
            List<ItemStack> slots = Compat.get_shulker_contents(stack);
            boolean changed = false;
            for (int i = 0; i < slots.size(); i++) {
                ItemStack result = accountStack(wand, slots.get(i), consume, offhand);
                if (result != null) {
                    slots.set(i, result);
                    changed = true;
                }
            }
            if (changed) Compat.set_shulker_contents(stack, slots);
        } else {
            ItemStack result = accountStack(wand, stack, consume, offhand);
            if (result != null && result != stack) replace.accept(result);
        }
    }

    private ItemStack accountStack(Wand wand, ItemStack stack, boolean consume, boolean offhand) {
        if (stack.isEmpty()) return null;
        boolean bag = WandUtils.is_magicbag(stack);
        if (!bag && !Compat.has_no_custom_data(stack)) return null;
        Item item = bag ? MagicBagItem.getItem(stack, wand.level).getItem() : stack.getItem();
        BlockAccounting count = wand.block_accounting.get(item);
        if (count == null) return null;
        if (!consume) {
            long amount = bag ? MagicBagItem.getTotal(stack) : stack.getCount();
            count.in_player += amount;
            if (offhand) count.in_offhand += amount;
            return null;
        }
        ItemStack replacement = consume_item(count, stack);
        if (replacement == null) return null;
        return replacement.isEmpty() ? stack : replacement;
    }

    private record PaletteLocation(int inventorySlot, int shulkerSlot) {}

    private static List<PaletteLocation> findPalettes(Inventory inv) {
        List<PaletteLocation> result = new ArrayList<>();
        for (int s = 0; s < 36; s++) {
            ItemStack stack = inv.getItem(s);
            if (WandUtils.is_shulker(stack)) {
                List<ItemStack> slots = Compat.get_shulker_contents(stack);
                for (int i = 0; i < slots.size(); i++) {
                    if (slots.get(i).getItem() instanceof PaletteItem) result.add(new PaletteLocation(s, i));
                }
            }
        }
        for (int s = 0; s < 36; s++) {
            if (inv.getItem(s).getItem() instanceof PaletteItem) result.add(new PaletteLocation(s, -1));
        }
        return result;
    }

    /** Main cycle method — called from process_keys.
     *  Stateless atomic swap: fresh-scan palettes each press, take next palette,
     *  put current offhand into the vacated slot. No stale state between presses. */
    public static void cyclePalette(net.minecraft.world.entity.player.Player player, Wand wand) {
        Inventory inv = player.getInventory();
        ItemStack offhand = player.getOffhandItem();

        List<PaletteLocation> palettes = findPalettes(inv);
        if (palettes.isEmpty()) {
            wand.paletteCycleActive = false;
            return;
        }

        int nextIdx = wand.paletteCycleActive
            ? (wand.paletteCycleIndex + 1) % palettes.size()
            : 0;

        PaletteLocation nextLoc = palettes.get(nextIdx);
        ItemStack source = inv.getItem(nextLoc.inventorySlot());
        ItemStack nextPalette;
        if (nextLoc.shulkerSlot() >= 0) {
            if (!offhand.isEmpty() && !offhand.getItem().canFitInsideContainerItems()) return;
            List<ItemStack> slots = Compat.get_shulker_contents(source);
            nextPalette = slots.set(nextLoc.shulkerSlot(), offhand);
            Compat.set_shulker_contents(source, slots);
        } else {
            nextPalette = source;
            inv.setItem(nextLoc.inventorySlot(), offhand);
        }
        player.setItemInHand(InteractionHand.OFF_HAND, nextPalette);
        wand.paletteCycleActive = true;
        wand.paletteCycleIndex = nextIdx;
    }

    public static class BlueprintEntry {
        public final String id;
        public final ItemStack stack;
        public final int invSlot; // 0..35, or -1 if offhand
        public final boolean inShulker;
        public final int shulkerIndex; // index in shulker contents if inShulker

        public BlueprintEntry(String id, ItemStack stack, int invSlot, boolean inShulker, int shulkerIndex) {
            this.id = id;
            this.stack = stack;
            this.invSlot = invSlot;
            this.inShulker = inShulker;
            this.shulkerIndex = shulkerIndex;
        }
    }

    /**
     * Scans player inventory (0..35), shulker boxes in inventory, and offhand for BlueprintItem stacks.
     */
    public static List<BlueprintEntry> findBlueprints(Player player) {
        return scanBlueprints(player, false);
    }

    public static void initializeBlueprintIds(ServerPlayer player) {
        scanBlueprints(player, true);
    }

    private static List<BlueprintEntry> scanBlueprints(Player player, boolean initializeIds) {
        List<BlueprintEntry> result = new ArrayList<>();
        if (player == null) return result;
        Inventory inv = Compat.get_inventory(player);

        // Direct inventory slots first (0..35)
        for (int s = 0; s < 36; s++) {
            ItemStack stack = inv.getItem(s);
            if (stack.getItem() instanceof BlueprintItem) {
                String id = initializeIds ? BlueprintItem.getOrCreateId(stack) : BlueprintItem.getId(stack);
                result.add(new BlueprintEntry(id, stack, s, false, -1));
            }
        }
        // Offhand
        ItemStack offhand = player.getOffhandItem();
        if (offhand.getItem() instanceof BlueprintItem) {
            String id = initializeIds ? BlueprintItem.getOrCreateId(offhand) : BlueprintItem.getId(offhand);
            result.add(new BlueprintEntry(id, offhand, -1, false, -1));
        }
        // Shulker boxes in inventory
        for (int s = 0; s < 36; s++) {
            ItemStack stack = inv.getItem(s);
            if (WandUtils.is_shulker(stack)) {
                List<ItemStack> contents = Compat.get_shulker_contents(stack);
                boolean modified = false;
                for (int i = 0; i < contents.size(); i++) {
                    ItemStack item = contents.get(i);
                    if (item.getItem() instanceof BlueprintItem) {
                        String id = BlueprintItem.getId(item);
                        if (initializeIds && id.isEmpty()) {
                            id = BlueprintItem.getOrCreateId(item);
                            modified = true;
                        }
                        result.add(new BlueprintEntry(id, item, s, true, i));
                    }
                }
                if (modified) {
                    Compat.set_shulker_contents(stack, contents);
                }
            }
        }
        return result;
    }

    public static BlueprintEntry findBlueprintById(Player player, String id) {
        if (id == null || id.isEmpty()) return null;
        for (BlueprintEntry entry : findBlueprints(player)) {
            if (id.equals(entry.id)) {
                return entry;
            }
        }
        return null;
    }

    public static boolean updateBlueprintEntry(Player player, BlueprintEntry entry, java.util.function.Consumer<ItemStack> mutator) {
        if (player == null || entry == null || entry.id.isEmpty()) return false;
        Inventory inv = Compat.get_inventory(player);
        if (!entry.inShulker) {
            ItemStack target = entry.invSlot == -1 ? player.getOffhandItem() : inv.getItem(entry.invSlot);
            if (entry.id.equals(BlueprintItem.getId(target))) {
                mutator.accept(target);
                return true;
            }
        } else {
            ItemStack shulker = inv.getItem(entry.invSlot);
            if (WandUtils.is_shulker(shulker)) {
                List<ItemStack> contents = Compat.get_shulker_contents(shulker);
                if (entry.shulkerIndex >= 0 && entry.shulkerIndex < contents.size()) {
                    ItemStack target = contents.get(entry.shulkerIndex);
                    if (entry.id.equals(BlueprintItem.getId(target))) {
                        mutator.accept(target);
                        Compat.set_shulker_contents(shulker, contents);
                        return true;
                    }
                }
            }
        }
        return false;
    }

    void remove_from_inventory(Wand wand, int placed) {
        if (!wand.creative && ((!wand.destroy && placed > 0) || wand.mode == Mode.BLAST)) {
            accountMaterials(wand, true);
        }
    }
}
