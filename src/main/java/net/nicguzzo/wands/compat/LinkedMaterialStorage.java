package net.nicguzzo.wands.compat;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class LinkedMaterialStorage {
    private LinkedMaterialStorage() {}

    public static MaterialSource open(Player player, ItemStack wand) {
        if (!(player instanceof ServerPlayer serverPlayer)) return MaterialSource.UNAVAILABLE;
        //?if has_refined_storage {
        /*if (RefinedStorage.isBound(wand)) return RefinedStorage.open(serverPlayer, wand);
        *///?}
        return Ae2Storage.open(serverPlayer, wand);
    }
}
