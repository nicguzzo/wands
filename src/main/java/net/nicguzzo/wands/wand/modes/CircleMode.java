package net.nicguzzo.wands.wand.modes;


import net.minecraft.core.BlockPos;
import net.nicguzzo.wands.config.WandsConfig;
import net.nicguzzo.wands.wand.Wand;
import net.nicguzzo.wands.wand.WandMode;
import net.nicguzzo.wands.wand.WandProps;

public class CircleMode extends WandMode {
    public void place_in_buffer(Wand wand) {
        int plane = WandProps.getPlane(wand.wand_stack).ordinal();
        boolean fill = WandProps.getFlag(wand.wand_stack, WandProps.Flag.CFILLED);
        boolean even= WandProps.getFlag(wand.wand_stack, WandProps.Flag.EVEN);
        wand.block_buffer.reset();
        int diameter=0;
        if (wand.getP1() != null && (wand.getP2() !=null || wand.preview)) {
            int xc = wand.getP1().getX();
            int yc = wand.getP1().getY();
            int zc = wand.getP1().getZ();
            // Use P2 if set (placement - already offset), otherwise use effective pos (preview)
            BlockPos radiusPos = (wand.getP2() != null) ? wand.getP2() : wand.getEffectiveEndPos();
            double px = (double) radiusPos.getX() - xc;
            double py = (double) radiusPos.getY() - yc;
            double pz = (double) radiusPos.getZ() - zc;
            double dist = Math.sqrt(px * px + py * py + pz * pz);
            int maxRadius = fill
                    ? Math.min(Math.max((int) Math.sqrt(Math.max(1, WandsConfig.max_limit)) * 4, 256), 2048)
                    : Math.min(Math.max(WandsConfig.max_limit, 512), 4096);
            if (dist > maxRadius) {
                wand.radius = (int) Math.min(dist, Integer.MAX_VALUE);
                wand.limit_reached = true;
                wand.valid = false;
                return;
            }
            int r = (int) dist;
            int radius=r+1;
            wand.radius = r;
            if(r<1){
                return;
            }
            diameter=2*r;
            if (plane == 0) {// XZ;
                int x = r;
                int y = 0;
                int z = 0;
                int d = 1 - r;
                do {
                    drawCircleOctants(xc, yc, zc, x, y, z, plane,even,fill,wand);
                    z++;
                    if (d< 0 )
                        d+= 2 * z + 1;
                    else {
                        x--;
                        d+=  2 * (z - x) + 1;
                    }
                    //break;
                }while(z<=x && !wand.limit_reached);
                if (fill  && !even && !wand.limit_reached) {
                    if(r==1){
                        wand.add_to_buffer(xc, yc, zc);
                    }else {
                        long r2 = (long) r * (long) r;
                        for (z = -r; z <= r && !wand.limit_reached; z++) {
                            for (x = -r; x <= r && !wand.limit_reached; x++) {
                                if ( ((long) x * x) + ((long) z * z) < r2) {
                                    wand.add_to_buffer(xc + x, yc, zc + z);
                                }
                            }
                        }
                    }
                }
            } else if (plane == 1) {// XY;
                int x = r;
                int y = 0;
                int z = 0;
                int d = 1 - r;
                do {
                    drawCircleOctants(xc, yc, zc, x, y, z, plane,even,fill,wand);
                    y++;
                    if (d< 0 )
                        d+= 2 * y + 1;
                    else {
                        x--;
                        d+=  2 * (y - x) + 1;
                    }
                    //break;
                }while(y<=x && !wand.limit_reached);
                if (fill  && !even && !wand.limit_reached) {
                    if(r==1){
                        wand.add_to_buffer(xc, yc, zc);
                    }else {
                        long r2 = (long) r * (long) r;
                        for (y = -r; y <= r && !wand.limit_reached; y++) {
                            for (x = -r; x <= r && !wand.limit_reached; x++) {
                                if (((long) x * x) + ((long) y * y) <= r2) {
                                    wand.add_to_buffer(xc + x, yc + y, zc);
                                }
                            }
                        }
                    }
                }
            } else if (plane == 2) {// YZ;

                int x = 0;
                int y = 0;
                int z = r;
                int d = 1 - r;
                do {
                    drawCircleOctants(xc, yc, zc, x, y, z, plane,even,fill,wand);
                    y++;
                    if (d< 0 )
                        d+= 2 * y + 1;
                    else {
                        z--;
                        d+=  2 * (y - z) + 1;
                    }
                    //break;
                }while(y<=z && !wand.limit_reached);
                if (fill && !even && !wand.limit_reached) {
                    long r2 = (long) r * (long) r;
                    for (z = -r; z <= r && !wand.limit_reached; z++) {
                        for (y = -r; y <= r && !wand.limit_reached; y++) {
                            if (((long) y * y) + ((long) z * z) <= r2) {
                                wand.add_to_buffer(xc, yc + y, zc + z);
                            }
                        }
                    }
                }
            }
        }
        wand.validate_buffer();
    }
    void drawCircleOctants(int xc, int yc, int zc, int x, int y, int z, int plane,boolean even,boolean fill,Wand wand) {
        switch (plane) {

            case 0: {// XZ
                if(even){
                    wand.add_to_buffer(xc + x, yc, zc + z);
                    wand.add_to_buffer(xc + z, yc, zc + x);
                    wand.add_to_buffer(xc + z, yc, zc - x-1);
                    wand.add_to_buffer(xc + x, yc, zc - z-1);
                    wand.add_to_buffer(xc - x-1, yc, zc - z-1);
                    wand.add_to_buffer(xc - z-1, yc, zc - x-1);
                    wand.add_to_buffer(xc - z-1, yc, zc + x);
                    wand.add_to_buffer(xc - x-1, yc, zc + z);
                    if(fill){
//                        int xx=x;
                        //for (int fz = z; fz >0; fz--) {
//                            wand.add_to_buffer(xc+x, yc+1, zc+fz-1);
//                        }
                        //wand.add_to_buffer(xc, yc, zc);
                        //wand.add_to_buffer(xc-1, yc, zc);
                        //wand.add_to_buffer(xc-1, yc, zc-1);
                        //wand.add_to_buffer(xc, yc, zc-1);
                    }

                }else {
                    wand.add_to_buffer(xc + x, yc, zc + z);
                    if (x != z) {
                        wand.add_to_buffer(xc + z, yc, zc + x);
                        wand.add_to_buffer(xc + z, yc, zc - x);
                        wand.add_to_buffer(xc - x, yc, zc - z);
                    }
                    if (z > 0) {
                        wand.add_to_buffer(xc + x, yc, zc - z);
                        wand.add_to_buffer(xc - z, yc, zc - x);
                        wand.add_to_buffer(xc - z, yc, zc + x);
                        if (x != z) {
                            wand.add_to_buffer(xc - x, yc, zc + z);
                        }
                    }
                }
            }break;
            case 1: {// XY
                if(even){
                    wand.add_to_buffer(xc + x, yc + y, zc);
                    wand.add_to_buffer(xc + y, yc + x, zc);
                    wand.add_to_buffer(xc + y, yc - x-1, zc);
                    wand.add_to_buffer(xc - x-1, yc - y-1, zc);
                    wand.add_to_buffer(xc + x, yc - y-1, zc);
                    wand.add_to_buffer(xc - y-1, yc - x-1, zc);
                    wand.add_to_buffer(xc - y-1, yc + x, zc);
                    wand.add_to_buffer(xc - x-1, yc + y, zc);
                }else {
                    wand.add_to_buffer(xc + x, yc + y, zc);
                    if (x != y) {
                        wand.add_to_buffer(xc + y, yc + x, zc);
                        wand.add_to_buffer(xc + y, yc - x, zc);
                        wand.add_to_buffer(xc - x, yc - y, zc);
                    }
                    if (y > 0) {
                        wand.add_to_buffer(xc + x, yc - y, zc);
                        wand.add_to_buffer(xc - y, yc - x, zc);
                        wand.add_to_buffer(xc - y, yc + x, zc);
                        if (x != y) {
                            wand.add_to_buffer(xc - x, yc + y, zc);
                        }
                    }
                }
            }break;
            case 2: {// YZ
                if(even){
                    wand.add_to_buffer(xc, yc + z  , zc + y);
                    wand.add_to_buffer(xc, yc + y  , zc + z);
                    wand.add_to_buffer(xc, yc + y  , zc - z-1);
                    wand.add_to_buffer(xc, yc - z-1, zc - y-1);
                    wand.add_to_buffer(xc, yc + z  , zc - y-1);
                    wand.add_to_buffer(xc, yc - y-1, zc - z-1);
                    wand.add_to_buffer(xc, yc - y-1, zc + z);
                    wand.add_to_buffer(xc, yc - z-1, zc + y);
                }else {
                    wand.add_to_buffer(xc, yc + y, zc + z);
                    if (y != z) {
                        wand.add_to_buffer(xc, yc + z, zc + y);
                        wand.add_to_buffer(xc, yc + z, zc - y);
                        wand.add_to_buffer(xc, yc - y, zc - z);
                    }
                    if (z > 0) {
                        wand.add_to_buffer(xc, yc + y, zc - z);
                        wand.add_to_buffer(xc, yc - z, zc - y);
                        wand.add_to_buffer(xc, yc - z, zc + y);
                        if (y != z) {
                            wand.add_to_buffer(xc, yc - y, zc + z);
                        }
                    }
                }
            }break;
        }
    }
}
