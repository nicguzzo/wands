package net.nicguzzo.wands.compat;

import net.minecraft.server.level.ServerPlayer;

/** Reports the first wireless access failure in a wand action. */
final class WirelessNotice {
    private final ServerPlayer player;
    private boolean reported;

    WirelessNotice(ServerPlayer player) {
        this.player = player;
    }

    void report(String key) {
        if (reported) return;
        reported = true;
        Compat.displayClientMessage(player, Compat.translatable(key), true);
    }
}
