package net.nicguzzo.wands.compat;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;

public final class Ae2Storage {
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

    public static void addTooltip(ItemStack wand, Consumer<Component> tooltip) {
        //?if has_ae2 {
        /*if (enabled && Ae2Wireless.linkedPosition(wand) != null) {
            tooltip.accept(Compat.translatable("wands.tooltip.ae2_linked").withStyle(ChatFormatting.GRAY));
        }
        *///?}
    }

    static MaterialSource open(ServerPlayer player, ItemStack wand) {
        //?if has_ae2 {
        /*if (enabled) {
            return Ae2Wireless.open(player, wand);
        }
        *///?}
        return MaterialSource.UNAVAILABLE;
    }
}
