package net.nicguzzo.wands.menues;

import net.minecraft.CrashReport;
import net.minecraft.CrashReportCategory;
import net.minecraft.ReportedException;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.nicguzzo.wands.compat.Compat;
import net.nicguzzo.wands.items.WandItem;

import net.nicguzzo.wands.networking.Networking;
import net.nicguzzo.wands.utils.WandUtils;
import net.nicguzzo.wands.wand.PlayerWand;
import net.nicguzzo.wands.wand.Wand;
import org.apache.commons.lang3.ArrayUtils;

import java.util.Arrays;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.IntStream;
//?if neoforge{
/*import static net.nicguzzo.wands.loaders.neoforge.NeoforgeEntrypoint.WAND_TOOLS_MENU_TYPE;
*///?}
//?if forge{
/*import static net.nicguzzo.wands.loaders.forge.ForgeEntrypoint.WAND_TOOLS_MENU_TYPE;
*///?}
//?if fabric{
import net.nicguzzo.wands.loaders.fabric.FabricEntrypoint;
//?}
//?if fabric && > 1.21{
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
//?}
// In MyMenuExtra, an AbstractContainerMenu subclass

public class WandToolsMenu extends AbstractContainerMenu {
    private static final int CUSTOM_SLOT_COUNT = 1;
    public ItemStack wand;
    public final Inventory playerInventory;

//?if neoforge{
    /*//? if >= 1.21 {
    public WandToolsMenu(int containerId, Inventory playerInventory, net.minecraft.network.RegistryFriendlyByteBuf extraData) {
            this(containerId, playerInventory, Compat.readItemStackFromBuf(extraData, playerInventory));
    }
    //?} else {
    /^public WandToolsMenu(int containerId, Inventory playerInventory, FriendlyByteBuf extraData) {
            this(containerId, playerInventory, Compat.readItemStackFromBuf(extraData, playerInventory));
    }
    ^///?}
    public WandToolsMenu(int containerId, Inventory playerInventory, ItemStack _wand) {
        super(WAND_TOOLS_MENU_TYPE.get(), containerId);
        this.wand=_wand;
 *///?}else{
    //?if forge{
    /*public WandToolsMenu(int containerId, Inventory playerInventory, FriendlyByteBuf buf) {
        this(containerId, playerInventory, buf.readItem());
    }
    public WandToolsMenu(int containerId, Inventory playerInventory, ItemStack _wand) {
        super(WAND_TOOLS_MENU_TYPE.get(), containerId);
        this.wand=_wand;

    *///?}else{
        //?if> 1.21{
        public WandToolsMenu(int containerId,Inventory playerInventory, WandToolsMenuData extraData) {
            super(FabricEntrypoint.WAND_TOOLS_MENU_TYPE, containerId);
            this.wand = extraData.item();
        //?}else{
        /*public WandToolsMenu(int syncId, Inventory playerInventory, FriendlyByteBuf buf) {
            this(syncId, playerInventory, buf.readItem());
        }
        public WandToolsMenu(int syncId, Inventory playerInventory, ItemStack _wand) {
            super(FabricEntrypoint.WAND_TOOLS_MENU_TYPE, syncId);
            this.wand=_wand;
        *///?}
    //?}
//?}
        this.playerInventory=playerInventory;

        int o;
        int n;
        int k=0;
        for(o = 0; o < 9; ++o) {
            this.addSlot(new WandSlot(playerInventory, k++, 8 + o * 18, 142));
        }
        for(o = 0; o < 3; ++o) {
            for(n = 0; n < 9; ++n) {
                this.addSlot(new WandSlot(playerInventory, k++, 8 + n * 18, 84 + o * 18));
            }
        }
    }

    //public WandMenu(int syncId, Inventory playerInventory, FriendlyByteBuf packetByteBuf) {
    //    this(syncId, playerInventory, Compat.readItemStackFromBuf(packetByteBuf, playerInventory));
    //}

    /*public WandMenu(int syncId, Inventory playerInventory, ItemStack _wand) {
        super(WandsMod.WAND_CONTAINER.get(), syncId);
        this.wand=_wand;
        this.playerInventory=playerInventory;

        int o;
        int n;
        int k=0;
        for(o = 0; o < 9; ++o) {
            this.addSlot(new Slot(playerInventory, k++, 8 + o * 18, 142));
        }
        for(o = 0; o < 3; ++o) {
            for(n = 0; n < 9; ++n) {
                this.addSlot(new Slot(playerInventory, k++, 8 + n * 18, 84 + o * 18));
            }
        }
    }*/

    @Override
    public boolean stillValid(Player player) {
        return WandUtils.is_wand(wand);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public void clicked(int slotIndex, int button, ContainerInput actionType, Player player)
    {
        try {
            if(player.level().isClientSide()) {
                return;
            }
            if(actionType == ContainerInput.PICKUP && slotIndex>=0 && slotIndex<36 && WandUtils.is_wand(this.wand)){
                Wand wnd= PlayerWand.get(player);
                if(wnd!=null && wnd.player_data!=null){
                    if(button==0) {
                        //ListTag tools;
                        IntArrayTag tools;
                        if(wnd.player_data.get("Tools")==null){
                            int[] i ={};
                            wnd.player_data.putIntArray("Tools",i);
                        }
                        if(wnd.player_data.get("Tools")!=null) {

                            //?if >= 1.21.2{
                            Optional<int[]> tools_array = wnd.player_data.getIntArray("Tools");
                            //?}else{
                            /*Optional<int[]> tools_array = Optional.of(wnd.player_data.getIntArray("Tools"));
                            *///?}

                            if (tools_array.isPresent()) {
                                tools = new IntArrayTag(tools_array.get());
                                //WandsMod.LOGGER.info("tools "+tools.toString());
                                IntTag it = IntTag.valueOf(slotIndex);
                                //?if >= 1.21.2{
                                int value=it.value();
                                //?}else{
                                /*int value=it.getAsInt();
                                *///?}
                                IntStream oi= Arrays.stream(tools_array.get()).filter(aa-> aa==value);
                                OptionalInt tool_slot=oi.findFirst();
                                if(tool_slot.isPresent()) {
                                    int idx=ArrayUtils.indexOf(tools_array.get(),tool_slot.getAsInt());
                                    //WandsMod.LOGGER.info("index "+idx);
                                    if(idx>=0 && idx< tools.size()) {
                                        tools.remove(idx);
                                    }
                                } else {
                                    tools.addTag(tools.size(),it);
                                    //tools.addLast(it);
                                }
                                wnd.player_data.put("Tools", tools);
                            }
                        }
                    }
                    if(button==1) {
                        //ListTag tools=wnd.player_data.getList("Tools",Tag.TAG_INT);
                        //tools.clear();
                        //wnd.player_data.put("Tools",tools);
                        //wnd.player_data.remove("Tools");
                    }
                    //System.out.println("player data  "+wnd.player_data.toString());
                    //NetworkManager.sendToPlayer((ServerPlayer) player,new Networking.PlayerDataPacket(wnd.player_data));
                    Networking.SendPlayerData((ServerPlayer)player,wnd.player_data);
                }
            }
         } catch (Exception var8) {
            CrashReport crashReport = CrashReport.forThrowable(var8, "Container click");
            CrashReportCategory crashReportCategory = crashReport.addCategory("Click info");
            crashReportCategory.setDetail("Menu Type", () -> {
                    return this.getType() != null ? BuiltInRegistries.MENU.getKey(this.getType()).toString() : "<no type>";
            });
            crashReportCategory.setDetail("Menu Class", () -> {
                return this.getClass().getCanonicalName();
            });
            crashReportCategory.setDetail("Slot Count", (Object)this.slots.size());
            crashReportCategory.setDetail("Slot", (Object)slotIndex);
            crashReportCategory.setDetail("Button", (Object)button);
            crashReportCategory.setDetail("Type", (Object)actionType);
            throw new ReportedException(crashReport);
         }
    }
}
