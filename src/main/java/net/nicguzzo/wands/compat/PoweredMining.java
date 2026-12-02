package net.nicguzzo.wands.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Prepares the resource cost of exactly one block, without changing the stack or world. */
public final class PoweredMining {
    private PoweredMining() {}

    public enum Status {
        UNRECOGNIZED, INELIGIBLE, INSUFFICIENT_ENERGY, READY
    }

    public record Check(Status status, Runnable charge) {
        static final Check UNRECOGNIZED = new Check(Status.UNRECOGNIZED, null);
        static final Check INELIGIBLE = new Check(Status.INELIGIBLE, null);
        static final Check INSUFFICIENT_ENERGY = new Check(Status.INSUFFICIENT_ENERGY, null);

        static Check ready(Runnable charge) {
            return new Check(Status.READY, charge);
        }
    }

    public static Check prepare(ItemStack stack, Level level, BlockPos pos, BlockState state, Player player) {
        return prepare(stack, level, pos, state, player, -1, true);
    }

    public static Check prepare(ItemStack stack, Level level, BlockPos pos, BlockState state, Player player,
            int slotIndex, boolean canDig) {
        BlockPos immutablePos = pos.immutable();
        Check mek = MekanismMining.prepare(stack, level, immutablePos, state, player);
        if (mek.status() != Status.UNRECOGNIZED) {
            return mek;
        }
        return EnergyMining.prepare(stack, level, immutablePos, state, player, slotIndex, canDig);
    }
}
