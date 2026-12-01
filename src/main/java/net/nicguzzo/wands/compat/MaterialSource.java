package net.nicguzzo.wands.compat;

import net.minecraft.world.item.ItemStack;

/** Access to one material source for a server-side wand action. */
@FunctionalInterface
public interface MaterialSource {
    MaterialSource UNAVAILABLE = (material, limit, operation) -> 0;

    enum Operation { SIMULATE_EXTRACT, EXTRACT, SIMULATE_INSERT, INSERT }

    /** Returns the number of matching items the source can move or actually moved. */
    int transfer(ItemStack material, int limit, Operation operation);
}
