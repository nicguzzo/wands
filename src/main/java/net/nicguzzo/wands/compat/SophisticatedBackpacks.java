package net.nicguzzo.wands.compat;

import net.minecraft.world.entity.player.Player;

import java.util.List;

//? if has_sophisticated_backpacks {
/*import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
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
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;
*///? }

public final class SophisticatedBackpacks {
    private SophisticatedBackpacks() {}

    public static List<MaterialSource> open(Player player) {
        //? if has_sophisticated_backpacks {
        /*if (player instanceof ServerPlayer serverPlayer && ModList.get().isLoaded("sophisticatedbackpacks")) {
            return BackpackSources.open(serverPlayer);
        }
        *///? }
        return List.of();
    }

    //? if has_sophisticated_backpacks {
    /*private static final class BackpackSources {
        private static final ResourceLocation LINKED_STORAGE_ENDPOINT =
                ResourceLocation.fromNamespaceAndPath("sophisticatedcore", "linked_storage_endpoint");

        static List<MaterialSource> open(ServerPlayer player) {
            var registry = BuiltInRegistries.DATA_COMPONENT_TYPE;
            var linkedType = registry.get(LINKED_STORAGE_ENDPOINT);
            var sources = new ArrayList<MaterialSource>();
            Set<ItemStack> seenStacks = Collections.newSetFromMap(new IdentityHashMap<>());
            var seenContents = new HashSet<UUID>();
            Consumer<Supplier<ItemStack>> discover = slot -> {
                var backpack = slot.get();
                if (!(backpack.getItem() instanceof BackpackItem) || !seenStacks.add(backpack)
                        || isLinked(backpack, linkedType)) return;
                var contents = backpack.get(ModCoreDataComponents.STORAGE_UUID);
                if (contents == null || seenContents.add(contents)) {
                    sources.add(new BackpackSource(slot, backpack, contents, linkedType));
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

        private static final class BackpackSource implements MaterialSource {
            private final Supplier<ItemStack> slot;
            private final ItemStack backpack;
            private final DataComponentType<?> linkedType;
            private UUID contents;

            BackpackSource(Supplier<ItemStack> slot, ItemStack backpack, UUID contents, DataComponentType<?> linkedType) {
                this.slot = slot;
                this.backpack = backpack;
                this.contents = contents;
                this.linkedType = linkedType;
            }

            @Override
            public int transfer(ItemStack material, int limit, Operation operation) {
                if (!canTransfer(material, limit)) return 0;

                var request = material.copyWithCount(limit);
                if (contents == null) return transferIntoNewBackpack(request, operation);
                var wrapper = BackpackWrapper.fromStack(backpack);
                var storage = openTopLevelStorage(wrapper);
                if (storage == null) return 0;
                return switch (operation) {
                    case SIMULATE_EXTRACT -> countExtractable(storage, wrapper.getInventoryHandler(), request);
                    case EXTRACT -> extract(storage, request);
                    case SIMULATE_INSERT -> limit - storage.insertItem(request, true).getCount();
                    case INSERT -> limit - storage.insertItem(request, false).getCount();
                };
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

            private static int extract(ITrackedContentsItemHandler storage, ItemStack request) {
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

            private int transferIntoNewBackpack(ItemStack request, Operation operation) {
                if (operation != Operation.INSERT && operation != Operation.SIMULATE_INSERT) return 0;
                if (Config.SERVER.disallowedItems.isItemDisallowed(request.getItem())) return 0;
                if (operation == Operation.SIMULATE_INSERT) {
                    // A pristine backpack has no upgrades, filters or occupied slots yet.
                    long capacity = (long) ((BackpackItem) backpack.getItem()).getNumberOfSlots() * request.getMaxStackSize();
                    return (int) Math.min(capacity, request.getCount());
                }
                int requested = request.getCount();
                var storage = BackpackWrapper.fromStack(backpack).getInventoryForInputOutput();
                var remainder = storage.insertItem(request, false);
                contents = backpack.get(ModCoreDataComponents.STORAGE_UUID);
                return requested - remainder.getCount();
            }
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
    *///? }
}
