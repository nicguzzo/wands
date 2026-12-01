package net.nicguzzo.wands.wand.modes;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import net.nicguzzo.wands.compat.Compat;
import net.nicguzzo.wands.config.WandsConfig;
import net.nicguzzo.wands.networking.ClientNetworking;
import net.nicguzzo.wands.networking.Networking;
import net.nicguzzo.wands.wand.Wand;
import net.nicguzzo.wands.wand.WandMode;
import net.nicguzzo.wands.wand.WandProps;

public class RockMode extends WandMode {
    SimplexNoise noise=null;
    public long seed=123427349;
    public RandomSource random = RandomSource.create();
    int rx=0,ry=0,rz=0;

    @Override
    public void randomize(){
        //TODO: fix randomize rocks
        if (Compat.getEnv() == Compat.Env.CLIENT) {
            rx = random.nextInt(-1000000, 1000000);
            ry = random.nextInt(-1000000, 1000000);
            rz = random.nextInt(-1000000, 1000000);
            last_pos=null;
            ClientNetworking.SendSyncRockPacket(rx,ry,rz);
        }
    }

    public void set_random_pos(int _rx,int _ry, int _rz){
        rx=_rx;
        ry=_ry;
        rz=_rz;
        last_pos=null;
    }

    @Override
    public void place_in_buffer(Wand wand) {
        if(noise==null) {
            random.setSeed(seed);
            noise = new SimplexNoise(random);
            randomize();
        }
        if(still_looking_at_same_pos(wand, true)){
            return;
        }
        //if(wand.preview && last_pos!=null && last_pos.getX()==wand.pos.getX() && last_pos.getY()==wand.pos.getY() && last_pos.getZ()==wand.pos.getZ()){
        //    if(wand.block_buffer.get_length()>0) {
        //        wand.valid = true;
        //    }
        //    return;
        //}
        //last_pos=wand.pos;
        wand.block_buffer.reset();
        if (wand.pos != null) {
            int xc;
            int yc;
            int zc;
            xc = wand.pos.getX();
            yc = wand.pos.getY();
            zc = wand.pos.getZ();
            int r = WandProps.getVal(wand.wand_stack, WandProps.Value.ROCK_RADIUS);
            int nf= WandProps.getVal(wand.wand_stack, WandProps.Value.ROCK_NOISE);
            //int r = 2;
            if(r<1){
                return;
            }
            int maxRadius = Math.min(Math.max((int) Math.cbrt(Math.max(1, WandsConfig.max_limit)) * 3, 64), 256);
            if (r > maxRadius) {
                wand.limit_reached = true;
                wand.valid = false;
                return;
            }
            long r2 = (long) r * (long) r;

            int x1=xc-r;
            int y1=yc-r;
            int z1=zc-r;
            int x2=xc+r;
            int y2=yc+r;
            int z2=zc+r;
            // Pre-set min/max Y for gradient palette mode
            wand.block_buffer.min_y = y1;
            wand.block_buffer.max_y = y2;
            int x,y,z;
            long xx,yy,zz;
            double n;
            //WandsMod.log( String.format("%d,%d,%d",x1,y1,z1),true);
            //WandsMod.log( String.format("%d,%d,%d",rx,ry,rz),true);

            x=-r;
            for(int i=x1;i<=x2 && !wand.limit_reached;i++,x++){
                xx=(long)x*x;
                y=-r;
                for(int j=y1;j<=y2 && !wand.limit_reached;j++,y++){
                    if (wand.level.isOutsideBuildHeight(j)) continue;
                    yy=(long)y*y;
                    z=-r;
                    for(int k=z1;k<=z2 && !wand.limit_reached;k++,z++){
                        zz=(long)z*z;
                        //?if < 26.3 {
                        n=noise.getValue(x+rx,y+ry,z+rz)*nf;
                        //?} else {
                        /*n=noise.get(x+rx,y+ry,z+rz)*nf;
                        *///?}
                        if( xx + yy + zz < r2+n )
                        {
                            wand.add_to_buffer(i, j, k);
                        }
                    }
                }
            }
            wand.block_buffer.renmove_neighbors_lte(1);
            //wand.validate_buffer();
            wand.valid=true;
        }
    }
}
