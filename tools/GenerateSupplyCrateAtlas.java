import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Large wooden supply crate atlas: Salewa-style pixel art, 256x256 texels written x2 (512 px). One texel =
 * SupplyCrateShape.PIXEL (1/48 block). Pine planks, lighter battens, dark iron, hemp rope.
 * Plank regions are projected in model space: u = 64 + x*48 on +Z faces, 64 - x*48 on the front (-Z),
 * rows count down from the material top (body 0.98, lid 1.17).
 *   body back 0,0,128,48 | body front 0,48,128,48 | body ends 128,0,76,48 | body under 0,96,128,76
 *   lid back 0,172,128,10 | lid front 0,182,128,10 | lid ends 128,48,76,10 | lid top 128,96,128,76
 *   rail (grain along u) 0,192,128,16 | stile (grain along v) 204,0,16,80 | interior 128,172,128,68
 *   iron 220,0,16,16 | rope 236,0,20,8
 * Run: java tools/GenerateSupplyCrateAtlas.java [out.png]
 */
public class GenerateSupplyCrateAtlas {
    static final int[] WOOD={0xC59E62,0xB58E54,0xA4804A,0x93703F,0x7C5D33,0x5E4626};
    static final int[] BATTEN={0xD7B57A,0xC9A66C,0xB99760,0xA48453,0x8A6D43};
    static final int[] INNER={0x7A5A33,0x6B4E2C,0x5C4226,0x4A351E};
    static final int IRON_HI=0x6A695C,IRON=0x4C4B41,IRON_SHADE=0x393830,IRON_DEEP=0x2A2923,RUST=0x6B4A2E,
            ROPE_HI=0xC8B58A,ROPE=0xAA9670,ROPE_SHADE=0x857456,STENCIL=0x5A5039;
    static final int[][] px=new int[256][256];

    public static void main(String[] args) throws Exception {
        String out=args.length>0?args[0]:"src/main/resources/assets/minecrafteft/textures/block/supply_crate_atlas.png";
        // Body walls: four horizontal boards over the 47 rows of wall.
        fill(0,0,128,48,(x,y)->plank(x,y,12,1,false));
        fill(0,48,128,48,(x,y)->stencil(x,y,plank(x,y,12,2,false)));
        fill(128,0,76,48,(x,y)->plank(x,y,12,3,false));
        fill(0,96,128,76,(x,y)->plank(x,y,15,4,false));
        // Lid edges: one board each; lid top: boards running the length of the crate.
        fill(0,172,128,10,(x,y)->plank(x,y,10,5,false));
        fill(0,182,128,10,(x,y)->plank(x,y,10,6,false));
        fill(128,48,76,10,(x,y)->plank(x,y,10,7,false));
        fill(128,96,128,76,(x,y)->plank(x,y,15,8,false));
        fill(0,192,128,16,(x,y)->batten(x,y,9,false));
        fill(204,0,16,80,(x,y)->batten(y,x,10,true));
        fill(128,172,128,68,(x,y)->{
            double g=grain(x,y,11,false);
            int c=y%14==0?INNER[3]:g<.25?INNER[2]:g>.8?INNER[0]:INNER[1];
            return c;
        });
        fill(220,0,16,16,(x,y)->{
            if((x==3||x==12)&&(y==3||y==12)) return IRON_HI;      // rivet heads
            if((x==4||x==13)&&(y==4||y==13)) return IRON_DEEP;
            double r=hash(x,y,12);
            return x==0||y==0?IRON_HI:x==15||y==15?IRON_DEEP:r<.08?RUST:r<.3?IRON_SHADE:IRON;
        });
        fill(236,0,20,8,(x,y)->{
            int t=(x+y*2)%5;
            return y==0?ROPE_HI:t==0?ROPE_SHADE:t<3?ROPE:ROPE_HI;
        });
        var img=new BufferedImage(512,512,BufferedImage.TYPE_INT_RGB);
        for(int y=0;y<512;y++) for(int x=0;x<512;x++) img.setRGB(x,y,px[y/2][x/2]);
        javax.imageio.ImageIO.write(img,"png",new File(out));
        System.out.println("Wrote "+new File(out).getAbsolutePath());
    }
    interface Paint { int at(int x,int y); }
    static void fill(int x0,int y0,int w,int h,Paint p) { for(int y=0;y<h;y++) for(int x=0;x<w;x++) px[y0+y][x0+x]=p.at(x,y); }
    static double hash(int x,int y,int salt) {
        long h=x*73856093L^y*19349663L^salt*83492791L;
        h^=h>>>13;h*=0x5bd1e995L;h^=h>>>15;
        return (h&0xffff)/65536.0;
    }
    static double noise(double x,double y,double cx,double cy,int salt) {
        double fx=x/cx,fy=y/cy;
        int ix=(int)Math.floor(fx),iy=(int)Math.floor(fy);
        double tx=fx-ix,ty=fy-iy;
        tx=tx*tx*(3-2*tx);ty=ty*ty*(3-2*ty);
        double a=hash(ix,iy,salt),b=hash(ix+1,iy,salt),c=hash(ix,iy+1,salt),d=hash(ix+1,iy+1,salt);
        return (a*(1-tx)+b*tx)*(1-ty)+(c*(1-tx)+d*tx)*ty;
    }
    /** Long streaky grain: stretched noise along the board. */
    static double grain(int x,int y,int salt,boolean vertical) {
        return vertical?noise(y,x,9,1.5,salt)*.7+hash(x,y,salt+1)*.3:noise(x,y,9,1.5,salt)*.7+hash(x,y,salt+1)*.3;
    }
    /** Horizontal boards {@code board} rows tall: dark seam row, lit top edge, grain, the odd knot. */
    static int plank(int x,int y,int board,int salt,boolean vertical) {
        int row=y%board,index=y/board;
        if(row==0) return WOOD[5];
        if(row==1) return WOOD[1];
        if(row==board-1) return WOOD[3];
        double knotX=hash(index,7,salt)*120,knotY=index*board+board/2.0;
        double d=Math.hypot((x-knotX)/1.6,y-knotY);
        if(hash(index,9,salt)<.5 && d<1.6) return d<.8?WOOD[5]:WOOD[4];
        double g=grain(x,y+index*31,salt+index,vertical)+(hash(index,3,salt)-.5)*.25;
        return g<.22?WOOD[3]:g<.45?WOOD[2]:g>.85?WOOD[0]:WOOD[1];
    }
    /** Battens: lighter, single board, grain along their length ({@code x}). */
    static int batten(int along,int across,int salt,boolean vertical) {
        if(across==0) return BATTEN[0];
        double g=noise(along,across,10,1.5,salt)*.7+hash(along,across,salt+1)*.3;
        if(vertical ? across==15 : across==15) return BATTEN[4];
        return g<.25?BATTEN[3]:g>.82?BATTEN[1]:BATTEN[2];
    }
    /** Faded, deliberately unreadable stencil block on the middle front panel. */
    static int stencil(int u,int row,int c) {
        if(row<16 || row>29 || u<44 || u>84) return c;
        int lx=(u-44)%7,ly=row-16;
        boolean stroke=(lx<5) && (ly%5<2 || lx==0 || lx==4) && !(ly%5==1 && lx==2);
        return stroke && hash(u,row,77)>.45?(hash(u,row,78)<.5?STENCIL:0x6A5E40):c;
    }
}
