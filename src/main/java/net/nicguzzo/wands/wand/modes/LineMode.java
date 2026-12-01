package net.nicguzzo.wands.wand.modes;

import net.minecraft.core.BlockPos;
import net.nicguzzo.wands.config.WandsConfig;
import net.nicguzzo.wands.wand.Wand;
import net.nicguzzo.wands.wand.WandMode;

public class LineMode extends WandMode {
    public void place_in_buffer(Wand wand) {
        wand.block_buffer.reset();
        if (wand.getP1() != null && (wand.getP2() !=null || wand.preview)) {
            int x1 = wand.getP1().getX();
            int y1 = wand.getP1().getY();
            int z1 = wand.getP1().getZ();
            // Use P2 if set (placement - already offset), otherwise use effective pos (preview)
            BlockPos endPos = (wand.getP2() != null) ? wand.getP2() : wand.getEffectiveEndPos();
            int x2 = endPos.getX();
            int y2 = endPos.getY();
            int z2 = endPos.getZ();
            // Pre-set min/max Y for gradient palette mode
            wand.block_buffer.min_y = Math.min(y1, y2);
            wand.block_buffer.max_y = Math.max(y1, y2);
            long dx = Math.abs((long) x2 - x1);
            long dy = Math.abs((long) y2 - y1);
            long dz = Math.abs((long) z2 - z1);
            long maxAxis = Math.max((long) WandsConfig.max_limit, 4096L);
            if (dx > maxAxis || dy > maxAxis || dz > maxAxis) {
                wand.limit_reached = true;
                wand.valid = false;
                return;
            }
            int xs = (x2 > x1) ? 1 : -1;
            int ys = (y2 > y1) ? 1 : -1;
            int zs = (z2 > z1) ? 1 : -1;
            long lp1, lp2;
            wand.add_to_buffer(x1, y1, z1);
            // X
            if (dx >= dy && dx >= dz) {
                lp1 = 2 * dy - dx;
                lp2 = 2 * dz - dx;
                while (x1 != x2 && !wand.limit_reached) {
                    x1 += xs;
                    if (lp1 >= 0) {
                        y1 += ys;
                        lp1 -= 2 * dx;
                    }
                    if (lp2 >= 0) {
                        z1 += zs;
                        lp2 -= 2 * dx;
                    }
                    lp1 += 2 * dy;
                    lp2 += 2 * dz;
                    wand.add_to_buffer(x1, y1, z1);
                }
            } else if (dy >= dx && dy >= dz) {
                lp1 = 2 * dx - dy;
                lp2 = 2 * dz - dy;
                while (y1 != y2 && !wand.limit_reached) {
                    y1 += ys;
                    if (lp1 >= 0) {
                        x1 += xs;
                        lp1 -= 2 * dy;
                    }
                    if (lp2 >= 0) {
                        z1 += zs;
                        lp2 -= 2 * dy;
                    }
                    lp1 += 2 * dx;
                    lp2 += 2 * dz;
                    wand.add_to_buffer(x1, y1, z1);
                }
            } else {
                lp1 = 2 * dy - dz;
                lp2 = 2 * dx - dz;
                while (z1 != z2 && !wand.limit_reached) {
                    z1 += zs;
                    if (lp1 >= 0) {
                        y1 += ys;
                        lp1 -= 2 * dz;
                    }
                    if (lp2 >= 0) {
                        x1 += xs;
                        lp2 -= 2 * dz;
                    }
                    lp1 += 2 * dy;
                    lp2 += 2 * dx;
                    wand.add_to_buffer(x1, y1, z1);
                }
            }
        }
        wand.validate_buffer();
    }
}
