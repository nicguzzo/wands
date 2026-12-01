package net.nicguzzo.wands.wand;
import java.util.HashMap;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.nicguzzo.wands.WandsMod;

import net.nicguzzo.wands.utils.IEntityDataSaver;

public class PlayerWand{

    public static HashMap<String,Wand> player_wand= new HashMap<String, Wand>();

    private static CompoundTag getPersistentData(Player player) {
        //?if fabric {
            return ((IEntityDataSaver) player).getPersistentData();
        //?}
        //?if neoforge {
            /*return net.nicguzzo.wands.loaders.neoforge.NeoforgeEntrypoint.getPlayerData(player);
        *///?}
        //?if forge {
            /*return net.nicguzzo.wands.loaders.forge.ForgeEntrypoint.getPlayerData(player);
        *///?}
    }

    static public void add_player(Player player){
        WandsMod.log("add_player wand",true);
        Wand wand=new Wand();
        wand.player=player;
        wand.player_data = getPersistentData(player);
        WandsMod.log("player_data "+wand.player_data.toString(),true);

        player_wand.put(player.getStringUUID(), wand) ;
    }
    static public void remove_player(Player player){
        WandsMod.log("remove player wand",true);
        player_wand.remove(player.getStringUUID());
    }
    static public Wand get(Player player){
        Wand wand=player_wand.get(player.getStringUUID());
        if(wand!=null) {
            if (wand.player != player) {
                wand.player = player;
                if (player instanceof ServerPlayer) {
                    CompoundTag newData = getPersistentData(player);
                    if (wand.player_data != null && newData != null && newData != wand.player_data) {
                        newData.merge(wand.player_data);
                    }
                    if (newData != null) {
                        wand.player_data = newData;
                    }
                }
            }
        }
        return wand;
    }
}
