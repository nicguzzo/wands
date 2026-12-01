//?if has_refined_storage {
/*package net.nicguzzo.wands.compat;

import com.refinedmods.refinedstorage.api.core.Action;
import com.refinedmods.refinedstorage.api.network.storage.StorageNetworkComponent;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.security.SecurityHelper;
import com.refinedmods.refinedstorage.common.api.storage.PlayerActor;
import com.refinedmods.refinedstorage.common.api.support.network.item.NetworkItemTargetBlockEntity;
import java.util.ArrayList;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;

final class RefinedWireless {
    private static final RefinedStorageApi API = RefinedStorageApi.INSTANCE;

    static boolean isBound(ItemStack stack) {
        return API.getNetworkItemHelper().isBound(stack);
    }

    static void addTooltip(ItemStack stack, Consumer<Component> addLine) {
        var lines = new ArrayList<Component>();
        API.getNetworkItemHelper().addTooltip(stack, lines);
        lines.forEach(addLine);
    }

    static boolean bind(UseOnContext context) {
        var player = context.getPlayer();
        if (player == null || !player.isShiftKeyDown() || context.getHand() != InteractionHand.MAIN_HAND) return false;
        if (!(context.getLevel().getBlockEntity(context.getClickedPos()) instanceof NetworkItemTargetBlockEntity)) return false;
        if (context.getLevel().isClientSide()) return true;
        if (!API.getNetworkItemHelper().bind(context).consumesAction()) return false;
        addTooltip(context.getItemInHand(), line -> player.displayClientMessage(line, true));
        return true;
    }

    static MaterialSource open(ServerPlayer player, ItemStack wand) {
        var slot = API.createInventorySlotReference(player, InteractionHand.MAIN_HAND);
        var context = API.getNetworkItemHelper().createContext(wand, player, slot);
        var startingNetwork = context.resolveNetwork().orElse(null);
        var actor = new PlayerActor(player);
        var permissions = API.getPermissionRegistry();
        var open = permissions.get(ResourceLocation.fromNamespaceAndPath("refinedstorage", "open"));
        var extract = permissions.get(ResourceLocation.fromNamespaceAndPath("refinedstorage", "extract"));
        var insert = permissions.get(ResourceLocation.fromNamespaceAndPath("refinedstorage", "insert"));
        return new MaterialSource() {
            private boolean reported;

            private int unavailable(String key) {
                if (!reported) player.displayClientMessage(Component.translatable(key), true);
                reported = true;
                return 0;
            }

            @Override
            public int transfer(ItemStack material, int limit, Operation operation) {
                if (limit <= 0 || material.isEmpty() || player.getMainHandItem() != wand) return 0;
                // RS snapshots the link and player position. Recheck the live wand because
                // world callbacks can rebind it, move the player or disconnect the source.
                var current = API.getNetworkItemHelper().createContext(wand, player, slot);
                if (startingNetwork == null || !current.isActive()
                        || current.resolveNetwork().orElse(null) != startingNetwork) {
                    return unavailable("wands.message.rs_unavailable");
                }
                boolean inserting = operation == Operation.INSERT || operation == Operation.SIMULATE_INSERT;
                var permission = inserting ? insert : extract;
                if (open.isEmpty() || permission.isEmpty() || !SecurityHelper.isAllowed(player, open.get(), startingNetwork)
                        || !SecurityHelper.isAllowed(player, permission.get(), startingNetwork)) {
                    return unavailable(inserting ? "misc.refinedstorage.no_permission.insert" : "misc.refinedstorage.no_permission.extract");
                }
                var resource = API.getItemResourceFactory().create(material);
                if (resource.isEmpty()) return 0;
                var storage = startingNetwork.getComponent(StorageNetworkComponent.class);
                var action = operation == Operation.INSERT || operation == Operation.EXTRACT ? Action.EXECUTE : Action.SIMULATE;
                return (int) (inserting ? storage.insert(resource.get().resource(), limit, action, actor)
                        : storage.extract(resource.get().resource(), limit, action, actor));
            }
        };
    }

    private RefinedWireless() {}
}
*///?}
