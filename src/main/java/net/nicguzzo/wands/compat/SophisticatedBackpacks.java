package net.nicguzzo.wands.compat;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.List;

//? if has_sophisticated_backpacks {
/*import net.minecraft.server.level.ServerPlayer;
*///? }
//? if has_sophisticated_backpacks && forge {
/*import net.minecraftforge.fml.ModList;
*///? } else if has_sophisticated_backpacks {
/*import net.neoforged.fml.ModList;
*///? }

/**
 * Sophisticated Backpacks material sources. The adapter for each storage API generation lives in its own class:
 * {@code SophisticatedBackpacksForge} (1.20.1 Forge), {@code SophisticatedBackpacksItemHandler} (NeoForge item handlers)
 * and {@code SophisticatedBackpacksTransfer} (NeoForge transfer API, 1.21.11 and later).
 */
public final class SophisticatedBackpacks {
    private SophisticatedBackpacks() {}

    public interface Source extends MaterialSource {
        /** Returns the number of loot items accepted by the backpack. */
        int deposit(ItemStack material, int limit);
    }

    /** @param magicBags also take materials from magic bags stored in the backpacks */
    public static List<Source> open(Player player, boolean magicBags) {
        //? if has_sophisticated_backpacks {
        /*if (player instanceof ServerPlayer serverPlayer && ModList.get().isLoaded("sophisticatedbackpacks")) {
            //? if forge {
            /^return SophisticatedBackpacksForge.open(serverPlayer, magicBags);
            ^///? } else if <1.21.11 {
            /^return SophisticatedBackpacksItemHandler.open(serverPlayer, magicBags);
            ^///? } else {
            return SophisticatedBackpacksTransfer.open(serverPlayer, magicBags);
            //? }
        }
        *///? }
        return List.of();
    }
}
