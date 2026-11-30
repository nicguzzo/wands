package net.nicguzzo.wands.wand.modes;

import net.minecraft.core.BlockPos;
import net.nicguzzo.wands.config.WandsConfig;
import net.nicguzzo.wands.utils.WandUtils;
import net.nicguzzo.wands.wand.Wand;
import net.nicguzzo.wands.wand.WandMode;
import net.nicguzzo.wands.wand.WandProps;

public class FillMode extends WandMode {
    public void place_in_buffer(Wand wand) {
        //if(!need_update(wand,true)){
        //    return;
        //}
        if (wand.getP1() != null ){
            if(wand.getP2() !=null || wand.preview){
                // Use P2 if set (placement - already offset), otherwise use effective pos (preview)
                BlockPos p1 = wand.getP1();
                BlockPos endPos = (wand.getP2() != null) ? wand.getP2() : wand.getEffectiveEndPos();
                wand.calc_pv_bbox(p1, endPos);
                long nx = Math.abs((long) endPos.getX() - p1.getX());
                long ny = Math.abs((long) endPos.getY() - p1.getY());
                long nz = Math.abs((long) endPos.getZ() - p1.getZ());
                long maxAxis = Math.max((long) WandsConfig.max_limit, 4096L);
                if (nx > maxAxis || ny > maxAxis || nz > maxAxis) {
                    wand.block_buffer.reset();
                    wand.limit_reached = true;
                    wand.valid = false;
                    return;
                }
                if (!WandUtils.areChunksLoaded(wand.level, p1.getX(), p1.getZ(), endPos.getX(), endPos.getZ())) {
                    wand.block_buffer.reset();
                    wand.unloadedChunkDenied = true;
                    wand.valid = false;
                    return;
                }
                boolean fill = WandProps.getFlag(wand.wand_stack, WandProps.Flag.RFILLED);
                wand.fill(p1, endPos, !fill, 0, 0, 0);
                wand.validate_buffer();
            }
        }
    }
}
