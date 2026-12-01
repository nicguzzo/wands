package net.nicguzzo.wands.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
//?if has_mekanism {
/*import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.energy.IEnergyContainer;
import mekanism.common.config.MekanismConfig;
import mekanism.common.item.gear.ItemAtomicDisassembler;
import mekanism.common.util.StorageUtils;
import net.nicguzzo.wands.WandsMod;
*///?}
//?if has_mekanism && >=1.21 {
/*import mekanism.api.math.MathUtils;
*///?} else if has_mekanism {
/*import mekanism.api.math.FloatingLong;
*///?}

public class MekanismDisassembler {
    public record MiningCheck(Runnable action, boolean needsEnergy) {
        private static final MiningCheck INELIGIBLE = new MiningCheck(null, false);
        private static final MiningCheck INSUFFICIENT_ENERGY = new MiningCheck(null, true);
    }

    public static boolean isDisassembler(ItemStack stack) {
        //?if has_mekanism {
        /*return WandsMod.has_mekanism && Mekanism.isDisassembler(stack);
        *///?} else {
        return false;
        //?}
    }

    /** Return the mining action for a fully funded block, to run after a successful edit. */
    public static MiningCheck prepareMining(ItemStack stack, Level level, BlockPos pos, BlockState state, Player player) {
        //?if has_mekanism {
        /*return Mekanism.prepareMining(stack, level, pos, state, player);
        *///?} else {
        return MiningCheck.INELIGIBLE;
        //?}
    }

    //?if has_mekanism {
    /*private static class Mekanism {
        private static boolean isDisassembler(ItemStack stack) {
            return !stack.isEmpty() && stack.getItem() instanceof ItemAtomicDisassembler;
        }

        private static MiningCheck prepareMining(ItemStack stack, Level level, BlockPos pos, BlockState state, Player player) {
            var item = (ItemAtomicDisassembler) stack.getItem();
            var mode = item.getMode(stack);
            float hardness = state.getDestroySpeed(level, pos);
            if (state.isAir() || hardness < 0 || mode.getEfficiency() <= 1 || !stack.isCorrectToolForDrops(state)) {
                return MiningCheck.INELIGIBLE;
            }
            IEnergyContainer energy = StorageUtils.getEnergyContainer(stack, 0);
            if (energy == null) return MiningCheck.INELIGIBLE;

            // Match the native cost when checking whether the whole block is funded.
            //?if >=1.21 {
            long baseCost = MathUtils.multiplyClamped(MekanismConfig.gear.disassemblerEnergyUsage.get(), mode.getEfficiency());
            long cost = hardness == 0 ? Math.max(1, baseCost / 2) : baseCost;
            if (energy.extract(cost, Action.SIMULATE, AutomationType.MANUAL) != cost) return MiningCheck.INSUFFICIENT_ENERGY;
            if (mode == ItemAtomicDisassembler.DisassemblerMode.VEIN) {
                // The native hook in this version can mine connected ore as well.
                return new MiningCheck(() -> energy.extract(cost, Action.EXECUTE, AutomationType.MANUAL), false);
            }
            //?} else {
            /^FloatingLong baseCost = MekanismConfig.gear.disassemblerEnergyUsage.get().multiply(mode.getEfficiency());
            FloatingLong cost = hardness == 0 ? baseCost.divide(2) : baseCost;
            if (energy.extract(cost, Action.SIMULATE, AutomationType.MANUAL).smallerThan(cost)) return MiningCheck.INSUFFICIENT_ENERGY;
            ^///?}
            return new MiningCheck(() -> stack.mineBlock(level, state, pos, player), false);
        }
    }
    *///?}
}
