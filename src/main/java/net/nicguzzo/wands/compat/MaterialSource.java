package net.nicguzzo.wands.compat;

import net.minecraft.world.item.ItemStack;

/** Access to one material source for a server-side wand action. */
@FunctionalInterface
public interface MaterialSource {
    MaterialSource UNAVAILABLE = (material, limit, simulate) -> 0;

    /** Returns the number of matching items the source can extract or actually extracted. */
    int extract(ItemStack material, int limit, boolean simulate);

    /** Returns only items actually restored to storage. Decline if retention cannot be guaranteed. */
    default int restore(ItemStack material, int limit) {
        return 0;
    }
}
