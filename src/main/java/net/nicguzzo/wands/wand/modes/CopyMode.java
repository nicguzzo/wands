package net.nicguzzo.wands.wand.modes;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.nicguzzo.wands.config.WandsConfig;
import net.nicguzzo.wands.WandsMod;
import net.nicguzzo.wands.compat.Compat;
import net.nicguzzo.wands.networking.Networking;
import net.nicguzzo.wands.utils.WandUtils;
import net.nicguzzo.wands.wand.CopyBuffer;
import net.nicguzzo.wands.wand.Wand;
import net.nicguzzo.wands.wand.WandMode;

public class CopyMode extends WandMode {

    public void place_in_buffer(Wand wand) {
        if (wand.preview) {
            if (wand.getP1() != null) {
                // Use P2 if set, otherwise use current look position
                BlockPos endPos = (wand.getP2() != null) ? wand.getP2() : wand.pos;
                wand.calc_pv_bbox(wand.getP1(), endPos);
                wand.valid = true;
            }
            return;
        }
        copyBlocks(wand);
    }

    public void copyBlocks(Wand wand) {
        if (wand.level == null || wand.getP1() == null || wand.getP2() == null) {
            return;
        }
        int xs = wand.getP1().getX();
        int xe = wand.getP2().getX();
        int ys = wand.getP1().getY();
        int ye = wand.getP2().getY();
        int zs = wand.getP1().getZ();
        int ze = wand.getP2().getZ();
        int xsgn = (xs >= xe ? -1 : 1);
        int ysgn = (ys >= ye ? -1 : 1);
        int zsgn = (zs >= ze ? -1 : 1);
        long lxL = Math.abs((long) xe - (long) xs);
        long lyL = Math.abs((long) ye - (long) ys);
        long lzL = Math.abs((long) ze - (long) zs);
        boolean isClient = wand.preview || wand.level.isClientSide();
        if (WandUtils.withinVolumeLimit(lxL, lyL, lzL, wand.MAX_COPY_VOL)) {
            if (!WandUtils.areChunksLoaded(wand.level, xs, zs, xe, ze)) {
                wand.unloadedChunkDenied = true;
                return;
            }
            int lx = (int) lxL;
            int ly = (int) lyL;
            int lz = (int) lzL;
            BlockPos.MutableBlockPos bp = new BlockPos.MutableBlockPos();
            wand.copy_paste_buffer.clear();
            int cp = 0;
            for (int z = 0; z <= lz; z++) {
                for (int y = 0; y <= ly; y++) {
                    for (int x = 0; x <= lx; x++) {
                        bp.set(xs + x * xsgn, ys + y * ysgn, zs + z * zsgn);
                        BlockState bs = wand.level.getBlockState(bp);
                        if (!WandsConfig.isDenied(bs)) {
                            if (!bs.isAir() && !(bs.getBlock() instanceof ShulkerBoxBlock)) {
                                cp++;
                                wand.copy_paste_buffer.add(new CopyBuffer(new BlockPos(x * xsgn, y * ysgn, z * zsgn), bs));
                            }
                        }
                    }
                }
            }
            // Switch active paste source back to the newly copied in-memory buffer
            wand.setActiveBlueprintId("");
            if (!isClient) {
                if (wand.player instanceof ServerPlayer serverPlayer && wand.player_data != null) {
                    Networking.SendPlayerData(serverPlayer, wand.player_data);
                }
                if (!WandsMod.config.disable_info_messages) {
                    Compat.displayClientMessage(wand.player, Compat.translatable("wands.message.copied_blocks", cp), false);
                }
            }
        } else {
            if (!isClient) {
                Compat.displayClientMessage(wand.player, Compat.translatable("wands.message.copy_limit_reached"), false);
            }
        }
    }
}
