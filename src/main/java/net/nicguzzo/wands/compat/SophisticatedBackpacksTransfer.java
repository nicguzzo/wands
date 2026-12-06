//? if has_sophisticated_backpacks && neoforge && >=1.21.11 {
/*package net.nicguzzo.wands.compat;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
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
import net.p3pp3rf1y.sophisticatedcore.inventory.ITrackedContentsItemResourceHandler;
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

// Sophisticated Backpacks adapter for NeoForge versions that expose storage through the transfer API (1.21.11 and later).
final class SophisticatedBackpacksTransfer {
    private SophisticatedBackpacksTransfer() {}

    private static final Identifier LINKED_STORAGE_ENDPOINT =
            Identifier.fromNamespaceAndPath("sophisticatedcore", "linked_storage_endpoint");

    static List<SophisticatedBackpacks.Source> open(ServerPlayer player, boolean magicBags) {
        var level = magicBags ? player.level() : null;
        var linkedType = BuiltInRegistries.DATA_COMPONENT_TYPE.getValue(LINKED_STORAGE_ENDPOINT);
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
        for (int index = 0; index < Inventory.INVENTORY_SIZE; index++) {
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

            var wrapper = BackpackWrapper.fromStack(backpack);
            var storage = openTopLevelStorage(wrapper);
            var resource = ItemResource.of(material);
            int extracted;
            // A simulation runs the real extraction in a transaction that is never committed,
            // so upgraded slot capacities and filters are counted exactly.
            try (var transaction = Transaction.openRoot()) {
                extracted = extractFromSlots(storage, resource, limit, transaction);
                if (!simulate) transaction.commit();
            }
            if (level != null && extracted < limit) {
                extracted += takeFromMagicBags(wrapper.getInventoryHandler(), material.getItem(), limit - extracted, simulate);
            }
            return extracted;
        }

        @Override
        public int deposit(ItemStack material, int limit) {
            if (!canTransfer(material, limit)) return 0;

            if (contents == null) return depositIntoNewBackpack(material, limit);
            return insert(openTopLevelStorage(BackpackWrapper.fromStack(backpack)), material, limit);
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
            var resource = ItemResource.of(material);
            var remainder = material.copyWithCount(limit);
            for (int index = 0; index < inventory.size() && !remainder.isEmpty(); index++) {
                if (inventory.getInventoryPartitioner().getPartBySlot(index).getClass()
                        == IInventoryPartHandler.Default.class && filtered.isValid(index, resource)) {
                    remainder = inventory.insertItemOnlyToSlot(index, remainder);
                }
            }
            return limit - remainder.getCount();
        }

        private boolean canTransfer(ItemStack material, int limit) {
            return limit > 0 && !material.isEmpty() && !(material.getItem() instanceof BackpackItem)
                    && slot.get() == backpack && !backpack.isEmpty() && !isLinked(backpack, linkedType)
                    && Objects.equals(contents, backpack.get(ModCoreDataComponents.STORAGE_UUID));
        }

        private static ITrackedContentsItemResourceHandler openTopLevelStorage(IBackpackWrapper wrapper) {
            var upgrades = wrapper.getUpgradeHandler();
            // Same handler the backpack registers as its item capability.
            if (upgrades.getWrappersThatImplementFromMainStorage(InceptionUpgradeWrapper.class).isEmpty()) {
                return wrapper.getInventoryForInputOutput();
            }

            // The Inception wrapper can expose nested bags. Apply the provider's filters
            // to the primary handler so a nested inventory is never another source.
            return topLevelWithEffectiveFilters(wrapper, true);
        }

        private static ITrackedContentsItemResourceHandler topLevelWithEffectiveFilters(IBackpackWrapper wrapper, boolean includeOutput) {
            var input = new ArrayList<FilterLogic>();
            var output = new ArrayList<FilterLogic>();
            for (var filter : wrapper.getUpgradeHandler().getWrappersThatImplement(IIOFilterUpgrade.class)) {
                filter.getInputFilter().ifPresent(input::add);
                if (includeOutput) filter.getOutputFilter().ifPresent(output::add);
            }
            var inventory = wrapper.getInventoryHandler();
            return input.isEmpty() && output.isEmpty() ? inventory : new FilteredItemHandler.Modifiable(inventory, input, output);
        }

        private static int extractFromSlots(ResourceHandler<ItemResource> storage, ItemResource resource, int limit,
                                            TransactionContext transaction) {
            int remaining = limit;
            for (int index = 0; index < storage.size() && remaining > 0; index++) {
                while (remaining > 0 && resource.equals(storage.getResource(index))) {
                    int extracted = storage.extract(index, resource, remaining, transaction);
                    if (extracted <= 0) break;
                    remaining -= extracted;
                }
            }
            return limit - remaining;
        }

        private static int insert(ResourceHandler<ItemResource> storage, ItemStack material, int limit) {
            try (var transaction = Transaction.openRoot()) {
                int inserted = storage.insert(ItemResource.of(material), limit, transaction);
                transaction.commit();
                return inserted;
            }
        }

        // Magic bags in the backpack's own slots. Each bag keeps one count, so a stack of several bags is skipped.
        private int takeFromMagicBags(InventoryHandler inventory, Item item, int limit, boolean simulate) {
            int remaining = limit;
            for (int index = 0; index < inventory.size() && remaining > 0; index++) {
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

        private int depositIntoNewBackpack(ItemStack material, int limit) {
            if (Config.SERVER.disallowedItems.isItemDisallowed(material.getItem())) return 0;
            int inserted = insert(BackpackWrapper.fromStack(backpack).getInventoryForInputOutput(), material, limit);
            contents = backpack.get(ModCoreDataComponents.STORAGE_UUID);
            return inserted;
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
