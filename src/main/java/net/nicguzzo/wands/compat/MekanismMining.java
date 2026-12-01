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
import mekanism.common.item.gear.ItemMekaTool;
import mekanism.common.registries.MekanismModules;
import net.nicguzzo.wands.compat.PoweredMining.Check;
import mekanism.common.util.StorageUtils;
import net.nicguzzo.wands.WandsMod;
*///?}
//?if has_mekanism && >=1.21 {
/*import mekanism.api.math.MathUtils;
*///?} else if has_mekanism {
/*import mekanism.api.math.FloatingLong;
*///?}

final class MekanismMining {
    static PoweredMining.Check prepare(ItemStack stack, Level level, BlockPos pos, BlockState state, Player player) {
        //?if has_mekanism {
        /*if (WandsMod.has_mekanism) return Mekanism.prepare(stack, level, pos, state, player);
        *///?}
        return PoweredMining.Check.UNRECOGNIZED;
    }

    //?if has_mekanism {
    /*private static class Mekanism {
        private static Check prepare(ItemStack stack, Level level, BlockPos pos, BlockState state, Player player) {
            if (stack.isEmpty()) return Check.UNRECOGNIZED;
            if (stack.getItem() instanceof ItemAtomicDisassembler disassembler) {
                return prepareDisassembler(disassembler, stack, level, pos, state, player);
            }
            if (stack.getItem() instanceof ItemMekaTool tool) {
                return prepareMekaTool(tool, stack, level, pos, state);
            }
            return Check.UNRECOGNIZED;
        }

        private static Check prepareDisassembler(ItemAtomicDisassembler item, ItemStack stack, Level level, BlockPos pos, BlockState state, Player player) {
            var mode = item.getMode(stack);
            float hardness = state.getDestroySpeed(level, pos);
            if (state.isAir() || hardness < 0 || mode.getEfficiency() <= 1 || !stack.isCorrectToolForDrops(state)) {
                return Check.INELIGIBLE;
            }
            IEnergyContainer energy = StorageUtils.getEnergyContainer(stack, 0);
            if (energy == null) return Check.INELIGIBLE;

            // Match the native cost when checking whether the whole block is funded.
            //?if >=1.21 {
            long baseCost = MathUtils.multiplyClamped(MekanismConfig.gear.disassemblerEnergyUsage.get(), mode.getEfficiency());
            long cost = hardness == 0 ? Math.max(1, baseCost / 2) : baseCost;
            if (energy.extract(cost, Action.SIMULATE, AutomationType.MANUAL) != cost) return Check.INSUFFICIENT_ENERGY;
            if (mode == ItemAtomicDisassembler.DisassemblerMode.VEIN) {
                // The native hook in this version can mine connected ore as well.
                return Check.ready(() -> energy.extract(cost, Action.EXECUTE, AutomationType.MANUAL));
            }
            //?} else {
            /^FloatingLong baseCost = MekanismConfig.gear.disassemblerEnergyUsage.get().multiply(mode.getEfficiency());
            FloatingLong cost = hardness == 0 ? baseCost.divide(2) : baseCost;
            if (energy.extract(cost, Action.SIMULATE, AutomationType.MANUAL).smallerThan(cost)) return Check.INSUFFICIENT_ENERGY;
            ^///?}
            return Check.ready(() -> stack.mineBlock(level, state, pos, player));
        }

        private static Check prepareMekaTool(ItemMekaTool item, ItemStack stack, Level level, BlockPos pos, BlockState state) {
            float hardness = state.getDestroySpeed(level, pos);
            if (state.isAir() || hardness < 0 || !stack.isCorrectToolForDrops(state)) return Check.INELIGIBLE;
            //?if >=1.21 {
            var excavation = item.getEnabledModule(stack, MekanismModules.EXCAVATION_ESCALATION_UNIT);
            boolean excavationOff = excavation != null && excavation.getCustomInstance().getEfficiency() <= 0;
            //?} else {
            /^var excavation = item.getModule(stack, MekanismModules.EXCAVATION_ESCALATION_UNIT);
            boolean excavationOff = excavation != null && excavation.isEnabled() && excavation.getCustomInstance().getEfficiency() <= 0;
            ^///?}
            if (excavationOff) {
                return Check.INELIGIBLE;
            }
            IEnergyContainer energy = StorageUtils.getEnergyContainer(stack, 0);
            if (energy == null) return Check.INELIGIBLE;
            boolean silkTouch = item.isModuleEnabled(stack, MekanismModules.SILK_TOUCH_UNIT);
            //?if >=1.21 {
            long cost = ItemMekaTool.getDestroyEnergy(stack, hardness, silkTouch);
            if (energy.extract(cost, Action.SIMULATE, AutomationType.MANUAL) != cost) return Check.INSUFFICIENT_ENERGY;
            //?} else {
            /^FloatingLong cost = item.getDestroyEnergy(stack, hardness, silkTouch);
            if (energy.extract(cost, Action.SIMULATE, AutomationType.MANUAL).smallerThan(cost)) return Check.INSUFFICIENT_ENERGY;
            ^///?}
            // Debit only this block. Native break hooks can also process adjacent blocks.
            return Check.ready(() -> energy.extract(cost, Action.EXECUTE, AutomationType.MANUAL));
        }
    }
    *///?}
}
