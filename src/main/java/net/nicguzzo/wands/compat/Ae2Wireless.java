//?if has_ae2 {
/*package net.nicguzzo.wands.compat;

import appeng.api.config.Actionable;
import appeng.api.features.GridLinkables;
import appeng.api.features.IGridLinkableHandler;
import appeng.api.implementations.blockentities.IWirelessAccessPoint;
import appeng.api.networking.IGrid;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.storage.StorageHelper;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.nicguzzo.wands.WandsMod;
import net.nicguzzo.wands.items.WandItem;

//?if >=1.21 {
import appeng.api.ids.AEComponents;
//?}else{
/^import net.minecraft.nbt.NbtOps;
^///?}

final class Ae2Wireless implements IGridLinkableHandler {
    //?if <1.21 {
    /^private static final String LINK_TAG = "wands:wireless_link";
    ^///?}

    static void registerWands() {
        var handler = new Ae2Wireless();
        for (var item : BuiltInRegistries.ITEM) {
            if (item instanceof WandItem && WandsMod.MOD_ID.equals(BuiltInRegistries.ITEM.getKey(item).getNamespace())) {
                GridLinkables.register(item, handler);
            }
        }
    }

    @Override
    public boolean canLink(ItemStack stack) {
        return stack.getItem() instanceof WandItem;
    }

    @Override
    public void link(ItemStack wand, GlobalPos position) {
        //?if >=1.21 {
        wand.set(AEComponents.WIRELESS_LINK_TARGET, position);
        //?}else{
        /^GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, position).result()
                .ifPresent(tag -> wand.getOrCreateTag().put(LINK_TAG, tag));
        ^///?}
    }

    @Override
    public void unlink(ItemStack wand) {
        //?if >=1.21 {
        wand.remove(AEComponents.WIRELESS_LINK_TARGET);
        //?}else{
        /^wand.removeTagKey(LINK_TAG);
        ^///?}
    }

    static GlobalPos linkedPosition(ItemStack wand) {
        //?if >=1.21 {
        return wand.get(AEComponents.WIRELESS_LINK_TARGET);
        //?}else{
        /^var tag = wand.getTag();
        if (tag == null || !tag.contains(LINK_TAG)) return null;
        return GlobalPos.CODEC.parse(NbtOps.INSTANCE, tag.get(LINK_TAG)).result().orElse(null);
        ^///?}
    }

    private static boolean inRange(ServerPlayer player, IWirelessAccessPoint accessPoint) {
        var location = accessPoint.getLocation();
        if (!accessPoint.isActive() || location.getLevel() != player.level()) return false;
        var pos = location.getPos();
        double range = accessPoint.getRange();
        return player.distanceToSqr(pos.getX(), pos.getY(), pos.getZ()) < range * range;
    }

    private static IGrid reachableGrid(ServerPlayer player, GlobalPos target) {
        var server = ((ServerLevel) player.level()).getServer();
        var level = server.getLevel(target.dimension());
        // Like a wireless terminal, resolving the linked access point must never load its chunk.
        //?if >=26.1 {
        long chunkPos = ChunkPos.pack(target.pos());
        //?}else{
        /^long chunkPos = ChunkPos.asLong(target.pos());
        ^///?}
        if (level == null || !level.getChunkSource().isPositionTicking(chunkPos)) return null;
        if (!(level.getBlockEntity(target.pos()) instanceof IWirelessAccessPoint linked)) return null;

        var grid = linked.getGrid();
        if (grid == null || !grid.getEnergyService().isNetworkPowered()) return null;
        if (inRange(player, linked)) return grid;

        // AE2 indexes machine sets by concrete class. Another access point on the same
        // network can provide coverage, including one in the player's current dimension.
        for (var type : grid.getMachineClasses()) {
            if (IWirelessAccessPoint.class.isAssignableFrom(type)) {
                for (var point : grid.getMachines(type.asSubclass(IWirelessAccessPoint.class))) {
                    if (inRange(player, point)) return grid;
                }
            }
        }
        return null;
    }

    static MaterialSource open(ServerPlayer player, ItemStack wand) {
        var target = linkedPosition(wand);
        if (target == null) return MaterialSource.UNAVAILABLE;
        var grid = reachableGrid(player, target);
        if (grid == null) {
            Compat.displayClientMessage(player, Compat.translatable("wands.message.ae2_unavailable"), true);
            return MaterialSource.UNAVAILABLE;
        }
        var source = IActionSource.ofPlayer(player);
        var energy = grid.getEnergyService();
        var inventory = grid.getStorageService().getInventory();
        return (material, limit, operation) -> {
            if (limit <= 0 || material.isEmpty() || player.getMainHandItem() != wand) return 0;
            // A world edit can remove wireless coverage or change the grid during this action.
            if (!target.equals(linkedPosition(wand)) || reachableGrid(player, target) != grid) return 0;
            var key = AEItemKey.of(material);
            return (int) switch (operation) {
                case SIMULATE_EXTRACT -> StorageHelper.poweredExtraction(energy, inventory, key, limit, source, Actionable.SIMULATE);
                case EXTRACT -> StorageHelper.poweredExtraction(energy, inventory, key, limit, source, Actionable.MODULATE);
                case SIMULATE_INSERT -> StorageHelper.poweredInsert(energy, inventory, key, limit, source, Actionable.SIMULATE);
                case INSERT -> StorageHelper.poweredInsert(energy, inventory, key, limit, source, Actionable.MODULATE);
            };
        };
    }
}
*///?}
