//? if has_sophisticated_backpacks && neoforge && <1.21.11 {
/*package net.nicguzzo.wands.compat;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.nicguzzo.wands.items.MagicBagItem;
import net.p3pp3rf1y.sophisticatedbackpacks.Config;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.IBackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.inception.InceptionUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.api.IIOFilterUpgrade;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import net.p3pp3rf1y.sophisticatedcore.inventory.FilteredItemHandler;
import net.p3pp3rf1y.sophisticatedcore.inventory.IInventoryPartHandler;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;
import net.p3pp3rf1y.sophisticatedcore.inventory.ITrackedContentsItemHandler;
import net.p3pp3rf1y.sophisticatedcore.upgrades.FilterLogic;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IInsertResponseUpgrade;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IOverflowResponseUpgrade;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

// Sophisticated Backpacks adapter for NeoForge versions that expose storage through IItemHandler (1.21.1).
final class SophisticatedBackpacksItemHandler {
    private SophisticatedBackpacksItemHandler() {}

    private static final ResourceLocation LINKED_STORAGE_ENDPOINT =
            ResourceLocation.fromNamespaceAndPath("sophisticatedcore", "linked_storage_endpoint");

    static List<SophisticatedBackpacks.Source> open(ServerPlayer player, boolean magicBags) {
        var level = magicBags ? player.level() : null;
        var registry = BuiltInRegistries.DATA_COMPONENT_TYPE;
        var linkedType = registry.get(LINKED_STORAGE_ENDPOINT);
        var sources = new ArrayList<SophisticatedBackpacks.Source>();
        Set<ItemStack> seenStacks = Collections.newSetFromMap(new IdentityHashMap<>());
        var seenContents = new HashSet<UUID>();
        Consumer<Supplier<ItemStack>> discover = slot -> {
            var backpack = slot.get();
            if (!(backpack.getItem() instanceof BackpackItem) || !seenStacks.add(backpack)
                    || isLinked(backpack, linkedType)) return;
            var contents = backpack.get(ModCoreDataComponents.STORAGE_UUID);
            if (contents == null || seenContents.add(contents)) {
                sources.add(new BackpackSource(slot, backpack, contents, linkedType, level));
            }
        };

        discover.accept(player::getOffhandItem);
        var inventory = player.getInventory();
        for (int index = 0; index < inventory.items.size(); index++) {
            int slot = index;
            discover.accept(() -> inventory.getItem(slot));
        }
        discover.accept(() -> player.getItemBySlot(EquipmentSlot.CHEST));
        if (ModList.get().isLoaded("curios")) CuriosBackpacks.discover(player, discover);
        return sources;
    }

    private static boolean isLinked(ItemStack stack, DataComponentType<?> linkedType) {
        return linkedType != null && stack.has(linkedType);
    }

    private static final class BackpackSource implements SophisticatedBackpacks.Source {
        private final Supplier<ItemStack> slot;
        private final ItemStack backpack;
        private final DataComponentType<?> linkedType;
        // Level used to read magic bag contents; null when magic bags are not searched.
        private final Level level;
        private UUID contents;

        BackpackSource(Supplier<ItemStack> slot, ItemStack backpack, UUID contents, DataComponentType<?> linkedType, Level level) {
            this.slot = slot;
            this.backpack = backpack;
            this.contents = contents;
            this.level = level;
            this.linkedType = linkedType;
        }

        @Override
        public int extract(ItemStack material, int limit, boolean simulate) {
            if (contents == null || !canTransfer(material, limit)) return 0;

            var request = material.copyWithCount(limit);
            var wrapper = BackpackWrapper.fromStack(backpack);
            var storage = openTopLevelStorage(wrapper);
            if (storage == null) return 0;
            int extracted = simulate ? countExtractable(storage, wrapper.getInventoryHandler(), request)
                    : extractFromSlots(storage, request);
            if (level != null && extracted < limit) {
                extracted += takeFromMagicBags(wrapper.getInventoryHandler(), material.getItem(), limit - extracted, simulate);
            }
            return extracted;
        }

        @Override
        public int deposit(ItemStack material, int limit) {
            if (!canTransfer(material, limit)) return 0;

            var request = material.copyWithCount(limit);
            if (contents == null) return depositIntoNewBackpack(request);
            var storage = openTopLevelStorage(BackpackWrapper.fromStack(backpack));
            if (storage == null) return 0;
            return limit - storage.insertItem(request, false).getCount();
        }

        @Override
        public int restore(ItemStack material, int limit) {
            if (contents == null || !canTransfer(material, limit)) return 0;
            var wrapper = BackpackWrapper.fromStack(backpack);
            var upgrades = wrapper.getUpgradeHandler();
            // These hooks can discard or redirect accepted items. Leave the refund in Wands' custody.
            if (!upgrades.getWrappersThatImplement(IInsertResponseUpgrade.class).isEmpty()
                    || !upgrades.getWrappersThatImplement(IOverflowResponseUpgrade.class).isEmpty()) {
                return 0;
            }
            var inventory = wrapper.getInventoryHandler();
            var filtered = topLevelWithEffectiveFilters(wrapper, false);
            var remainder = material.copyWithCount(limit);
            for (int index = 0; index < inventory.getSlots() && !remainder.isEmpty(); index++) {
                if (inventory.getInventoryPartitioner().getPartBySlot(index).getClass()
                        == IInventoryPartHandler.Default.class && filtered.isItemValid(index, remainder)) {
                    remainder = inventory.insertItemOnlyToSlot(index, remainder, false);
                }
            }
            return limit - remainder.getCount();
        }

        private boolean canTransfer(ItemStack material, int limit) {
            return limit > 0 && !material.isEmpty() && !(material.getItem() instanceof BackpackItem)
                    && slot.get() == backpack && !backpack.isEmpty() && !isLinked(backpack, linkedType)
                    && Objects.equals(contents, backpack.get(ModCoreDataComponents.STORAGE_UUID));
        }

        private ITrackedContentsItemHandler openTopLevelStorage(IBackpackWrapper wrapper) {
            var upgrades = wrapper.getUpgradeHandler();
            if (upgrades.getWrappersThatImplementFromMainStorage(InceptionUpgradeWrapper.class).isEmpty()) {
                return backpack.getCapability(Capabilities.ItemHandler.ITEM) instanceof ITrackedContentsItemHandler storage
                        ? storage : null;
            }

            // The Inception wrapper can expose nested bags. Apply the provider's filters
            // to the primary handler so a nested inventory is never another source.
            return topLevelWithEffectiveFilters(wrapper, true);
        }

        private static ITrackedContentsItemHandler topLevelWithEffectiveFilters(IBackpackWrapper wrapper, boolean includeOutput) {
            var input = new ArrayList<FilterLogic>();
            var output = new ArrayList<FilterLogic>();
            for (var filter : wrapper.getUpgradeHandler().getWrappersThatImplement(IIOFilterUpgrade.class)) {
                filter.getInputFilter().ifPresent(input::add);
                if (includeOutput) filter.getOutputFilter().ifPresent(output::add);
            }
            var inventory = wrapper.getInventoryHandler();
            return input.isEmpty() && output.isEmpty() ? inventory : new FilteredItemHandler.Modifiable(inventory, input, output);
        }

        private static int countExtractable(ITrackedContentsItemHandler storage, InventoryHandler inventory, ItemStack request) {
            int remaining = request.getCount();
            for (int index = 0; index < inventory.getSlots() && remaining > 0; index++) {
                var available = storage.getStackInSlot(index);
                if (!ItemStack.isSameItemSameComponents(request, available)) continue;
                var extracted = storage.extractItem(index, remaining, true);
                int amount = extracted.getCount();
                // Normal slots cap each extraction to one vanilla stack. Extrapolate only
                // after the filtered handler confirmed that exact item can be extracted.
                if (amount == request.getMaxStackSize()
                        && inventory.getInventoryPartitioner().getPartBySlot(index).getClass()
                                == IInventoryPartHandler.Default.class) {
                    amount = Math.min(available.getCount(), remaining);
                }
                remaining -= amount;
            }
            return request.getCount() - remaining;
        }

        private static int extractFromSlots(ITrackedContentsItemHandler storage, ItemStack request) {
            int remaining = request.getCount();
            for (int index = 0; index < storage.getSlots() && remaining > 0; index++) {
                while (remaining > 0 && ItemStack.isSameItemSameComponents(request, storage.getStackInSlot(index))) {
                    int extracted = storage.extractItem(index, remaining, false).getCount();
                    if (extracted == 0) break;
                    remaining -= extracted;
                }
            }
            return request.getCount() - remaining;
        }

        // Magic bags in the backpack's own slots. Each bag keeps one count, so a stack of several bags is skipped.
        private int takeFromMagicBags(InventoryHandler inventory, Item item, int limit, boolean simulate) {
            int remaining = limit;
            for (int index = 0; index < inventory.getSlots() && remaining > 0; index++) {
                var bag = inventory.getStackInSlot(index);
                if (!(bag.getItem() instanceof MagicBagItem) || bag.getCount() != 1
                        || inventory.getInventoryPartitioner().getPartBySlot(index).getClass()
                                != IInventoryPartHandler.Default.class) continue;
                int total = MagicBagItem.getTotal(bag);
                if (total <= 0 || MagicBagItem.getItem(bag, level).getItem() != item) continue;
                int taken = Math.min(total, remaining);
                if (!simulate) {
                    var updated = bag.copy();
                    MagicBagItem.dec(updated, taken);
                    inventory.setStackInSlot(index, updated);
                }
                remaining -= taken;
            }
            return limit - remaining;
        }

        private int depositIntoNewBackpack(ItemStack request) {
            if (Config.SERVER.disallowedItems.isItemDisallowed(request.getItem())) return 0;
            int requested = request.getCount();
            var storage = BackpackWrapper.fromStack(backpack).getInventoryForInputOutput();
            var remainder = storage.insertItem(request, false);
            contents = backpack.get(ModCoreDataComponents.STORAGE_UUID);
            return requested - remainder.getCount();
        }
    }

    private static final class CuriosBackpacks {
        static void discover(ServerPlayer player, Consumer<Supplier<ItemStack>> discover) {
            CuriosApi.getCuriosInventory(player).ifPresent(inventory -> {
                for (var identifier : inventory.getCurios().keySet().stream().sorted().toList()) {
                    var stacks = inventory.getCurios().get(identifier).getStacks();
                    for (int index = 0; index < stacks.getSlots(); index++) {
                        int slot = index;
                        discover.accept(() -> inventory.getStacksHandler(identifier)
                                .map(handler -> handler.getStacks())
                                .filter(current -> slot < current.getSlots() && inventory.isSlotActive(identifier, slot))
                                .map(current -> current.getStackInSlot(slot))
                                .orElse(ItemStack.EMPTY));
                    }
                }
            });
        }
    }
}
*///? }
