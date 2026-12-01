package net.nicguzzo.wands.compat;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class Ae2Storage {
    enum Operation { COUNT, EXTRACT, INSERT }

    private static boolean enabled;

    private Ae2Storage() {}

    public static void initialize(boolean loaded) {
        //?if has_ae2 {
        /*if (loaded) {
            Ae2Wireless.registerWands();
            enabled = true;
        }
        *///?}
    }

    public static int available(Player player, ItemStack wand, ItemStack material, int limit) {
        return transfer(player, wand, material, limit, Operation.COUNT);
    }

    public static int extract(Player player, ItemStack wand, ItemStack material, int limit) {
        return transfer(player, wand, material, limit, Operation.EXTRACT);
    }

    public static int insert(Player player, ItemStack wand, ItemStack material, int limit) {
        return transfer(player, wand, material, limit, Operation.INSERT);
    }

    private static int transfer(Player player, ItemStack wand, ItemStack material, int limit, Operation operation) {
        //?if has_ae2 {
        /*if (enabled && player instanceof ServerPlayer serverPlayer && limit > 0 && !material.isEmpty()) {
            return Ae2Wireless.transfer(serverPlayer, wand, material, limit, operation);
        }
        *///?}
        return 0;
    }
}
