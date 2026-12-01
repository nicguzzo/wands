package net.nicguzzo.wands.compat;

import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;

public final class RefinedStorage {
    private static boolean enabled;

    private RefinedStorage() {}

    public static void initialize(boolean loaded) {
        enabled = loaded;
    }

    public static boolean bind(UseOnContext context) {
        //?if has_refined_storage {
        /*if (enabled) return RefinedWireless.bind(context);
        *///?}
        return false;
    }

    public static void addTooltip(ItemStack stack, Consumer<Component> addLine) {
        //?if has_refined_storage {
        /*if (isBound(stack)) RefinedWireless.addTooltip(stack, addLine);
        *///?}
    }

    static boolean isBound(ItemStack stack) {
        //?if has_refined_storage {
        /*if (enabled) return RefinedWireless.isBound(stack);
        *///?}
        return false;
    }

    static MaterialSource open(ServerPlayer player, ItemStack wand) {
        //?if has_refined_storage {
        /*if (isBound(wand)) return RefinedWireless.open(player, wand);
        *///?}
        return MaterialSource.UNAVAILABLE;
    }
}
