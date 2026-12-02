package net.nicguzzo.wands.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.nicguzzo.wands.WandsMod;
import net.nicguzzo.wands.compat.PoweredMining.Check;
//?if forge {
/*import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
*///?} else if neoforge && <1.21.11 {
/*import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
*///?} else if neoforge {
/*import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
*///?}

/**
 * Generic Forge Energy / NeoForge Energy capability mining handler for non-damageable powered tools.
 */
public final class EnergyMining {
    private static final int DEFAULT_ENERGY_PER_BLOCK = 400;
    private static final int MAX_EXTRACT_STEPS = 64;

    private EnergyMining() {}

    public static boolean hasEnergyCapability(ItemStack stack, Player player, int slotIndex) {
        if (!isEligibleStack(stack)) {
            return false;
        }
        //?if forge {
        /*IEnergyStorage storage = getLegacyEnergy(stack);
        return storage != null && storage.getMaxEnergyStored() > 0;
        *///?} else if neoforge && <1.21.11 {
        /*IEnergyStorage storage = stack.getCapability(Capabilities.EnergyStorage.ITEM);
        return storage != null && storage.getMaxEnergyStored() > 0;
        *///?} else if neoforge {
        /*EnergyHandler handler = getTransferEnergy(stack, player, slotIndex);
        return handler != null && handler.getCapacityAsLong() > 0;
        *///?} else {
        return false;
        //?}
    }

    public static Check prepare(ItemStack stack, Level level, BlockPos pos, BlockState state, Player player,
            int slotIndex, boolean canDig) {
        if (!isEligibleStack(stack)) {
            return Check.UNRECOGNIZED;
        }
        BlockPos immutablePos = pos.immutable();
        //?if forge || (neoforge && <1.21.11) {
        /*IEnergyStorage storage = getLegacyEnergy(stack);
        if (storage == null || storage.getMaxEnergyStored() <= 0) {
            return Check.UNRECOGNIZED;
        }
        if (!canDig) {
            return Check.INELIGIBLE;
        }
        if (player != null && player.getAbilities().instabuild) {
            return Check.ready(() -> {});
        }
        int configured = configuredCost();
        int cost = configured == 0 ? 0 : Math.min(configured, storage.getMaxEnergyStored());
        if (cost > 0 && storage.getEnergyStored() < cost) {
            return Check.INSUFFICIENT_ENERGY;
        }
        if (cost == 0) {
            return Check.ready(() -> {});
        }
        boolean extractable = storage.canExtract() && storage.extractEnergy(cost, true) > 0;
        return Check.ready(() -> consumeLegacyEnergy(stack, level, immutablePos, state, player, slotIndex, cost, extractable));
        *///?} else if neoforge {
        /*EnergyHandler handler = getTransferEnergy(stack, player, slotIndex);
        if (handler == null || handler.getCapacityAsLong() <= 0) {
            return Check.UNRECOGNIZED;
        }
        if (!canDig) {
            return Check.INELIGIBLE;
        }
        if (player != null && player.getAbilities().instabuild) {
            return Check.ready(() -> {});
        }
        long configured = configuredCost();
        long capacity = handler.getCapacityAsLong();
        long cost = configured == 0 ? 0 : Math.min(configured, capacity);
        if (cost > 0 && handler.getAmountAsLong() < cost) {
            return Check.INSUFFICIENT_ENERGY;
        }
        if (cost == 0) {
            return Check.ready(() -> {});
        }
        int intCost = (int) Math.min(cost, Integer.MAX_VALUE);
        boolean extractable;
        try (Transaction tx = Transaction.openRoot()) {
            extractable = handler.extract(intCost, tx) > 0;
        }
        return Check.ready(() -> consumeTransferEnergy(stack, level, immutablePos, state, player, slotIndex, intCost, extractable));
        *///?} else {
        return Check.UNRECOGNIZED;
        //?}
    }

    private static boolean isEligibleStack(ItemStack stack) {
        if (stack == null || stack.isEmpty() || stack.isDamageableItem()) {
            return false;
        }
        return WandsMod.config == null || WandsMod.config.enable_powered_tools;
    }

    private static int configuredCost() {
        return WandsMod.config != null ? Math.max(0, WandsMod.config.powered_tool_energy_per_block) : DEFAULT_ENERGY_PER_BLOCK;
    }

    private static ItemStack resolveLiveStack(ItemStack fallback, Player player, int slotIndex) {
        if (player != null && slotIndex >= 0 && slotIndex < player.getInventory().getContainerSize()) {
            ItemStack inSlot = player.getInventory().getItem(slotIndex);
            if (!inSlot.isEmpty() && inSlot.getItem() == fallback.getItem()) {
                return inSlot;
            }
        }
        return fallback;
    }

    //?if forge || (neoforge && <1.21.11) {
    /*private static IEnergyStorage getLegacyEnergy(ItemStack stack) {
        //?if forge {
        return stack.getCapability(ForgeCapabilities.ENERGY).orElse(null);
        //?} else {
        return stack.getCapability(Capabilities.EnergyStorage.ITEM);
        //?}
    }

    private static void consumeLegacyEnergy(ItemStack stack, Level level, BlockPos pos, BlockState state,
            Player player, int slotIndex, int cost, boolean extractable) {
        ItemStack live = resolveLiveStack(stack, player, slotIndex);
        if (extractable) {
            IEnergyStorage storage = getLegacyEnergy(live);
            if (storage != null) {
                int remaining = cost;
                for (int step = 0; step < MAX_EXTRACT_STEPS && remaining > 0; step++) {
                    int extracted = storage.extractEnergy(remaining, false);
                    if (extracted <= 0) {
                        break;
                    }
                    remaining -= extracted;
                }
                return;
            }
        }
        if (level != null && player != null) {
            live.mineBlock(level, state, pos, player);
        }
    }
    *///?} else if neoforge {
    /*private static EnergyHandler getTransferEnergy(ItemStack stack, Player player, int slotIndex) {
        ItemAccess access;
        if (player != null && slotIndex >= 0 && slotIndex < player.getInventory().getContainerSize()
                && player.getInventory().getItem(slotIndex) == stack) {
            access = ItemAccess.forPlayerSlot(player, slotIndex);
        } else {
            access = ItemAccess.forStack(stack);
        }
        return access.getCapability(Capabilities.Energy.ITEM);
    }

    private static void consumeTransferEnergy(ItemStack stack, Level level, BlockPos pos, BlockState state,
            Player player, int slotIndex, int cost, boolean extractable) {
        ItemStack live = resolveLiveStack(stack, player, slotIndex);
        if (extractable) {
            EnergyHandler handler = getTransferEnergy(live, player, slotIndex);
            if (handler != null) {
                try (Transaction tx = Transaction.openRoot()) {
                    int remaining = cost;
                    for (int step = 0; step < MAX_EXTRACT_STEPS && remaining > 0; step++) {
                        int extracted = handler.extract(remaining, tx);
                        if (extracted <= 0) {
                            break;
                        }
                        remaining -= extracted;
                    }
                    tx.commit();
                    return;
                }
            }
        }
        if (level != null && player != null) {
            live.mineBlock(level, state, pos, player);
        }
    }
    *///?}
}
