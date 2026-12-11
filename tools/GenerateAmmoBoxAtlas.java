import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Wooden ammunition box atlas: Salewa-style pixel art, 256x256 texels written x2 (512 px). One texel =
 * AmmoBoxShape.PIXEL (1/64). Pale pine, finger-jointed corners, faded stencil on the front.
 * Body walls are projected from the seam: u = 32 + x*64 on the back, 32 - x*64 on the front (walls span u 6..58),
 * rows count down from the seam (30 rows). Ends: u = 16 -/+ z*64 (0..32).
 *   body back 0,0,64,32 | body front 0,32,64,32 | body ends 64,0,32,32 | body under 96,0,64,40
 *   lid back 0,64,64,8 | lid front 0,72,64,8 | lid ends 64,64,32,8 | lid top 96,64,64,40
 *   batten (grain along v) 160,0,8,40 | cleat 168,0,16,8 | iron 184,0,8,8 | interior 192,0,64,64
 * Run: java tools/GenerateAmmoBoxAtlas.java [out.png]
 */
public class GenerateAmmoBoxAtlas {
    static final int[] WOOD={0xDCC592,0xCFB57F,0xC1A56F,0xB0935F,0x97794B,0x76603B};
    static final int[] INNER={0xA88D5C,0x987E50,0x856D44,0x6E5A38};
    static final int STENCIL=0x5C5248,STENCIL2=0x6B6052,IRON=0x4E4D47,IRON_HI=0x6C6B63,IRON_DARK=0x34332F;
    static final int[][] px=new int[256][256];

    public static void main(String[] args) throws Exception {
        String out=args.length>0?args[0]:"src/main/resources/assets/minecrafteft/textures/block/ammo_box_atlas.png";
        fill(0,0,64,32,(x,y)->joint(x,y,6,57,true,plank(x,y,15,1)));
        fill(0,32,64,32,(x,y)->joint(x,y,6,57,true,stencil(x,y,plank(x,y,15,2))));
        fill(64,0,32,32,(x,y)->joint(x,y,0,30,false,plank(x,y,15,3)));
        fill(96,0,64,40,(x,y)->plank(x,y,20,4));
        fill(0,64,64,8,(x,y)->y==0?WOOD[0]:y==3?WOOD[4]:WOOD[2]);
        fill(0,72,64,8,(x,y)->y==0?WOOD[0]:y==3?WOOD[4]:WOOD[2]);
        fill(64,64,32,8,(x,y)->y==0?WOOD[1]:y==3?WOOD[5]:WOOD[3]);
        // Lid top: two boards running the length of the box (rows 4..35 used).
        fill(96,64,64,40,(x,y)->plank(x,y+12,16,5));
        fill(160,0,8,40,(x,y)->{
            if(x==0) return WOOD[0];
            if(x==7) return WOOD[4];
            double g=noise(y,x,9,1.5,6)*.7+hash(x,y,7)*.3;
            return g<.25?WOOD[3]:g>.8?WOOD[1]:WOOD[2];
        });
        fill(168,0,16,8,(x,y)->y==0?WOOD[0]:y==7||x==0||x==15?WOOD[4]:grain(x,y,8)<.3?WOOD[3]:WOOD[2]);
        fill(184,0,8,8,(x,y)->(x==2||x==5)&&y==3?IRON_HI:y==0?IRON_HI:y==7?IRON_DARK:IRON);
        fill(192,0,64,64,(x,y)->{
            double g=grain(x,y,9);
            return y%15==0?INNER[3]:g<.25?INNER[2]:g>.8?INNER[0]:INNER[1];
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
    static double grain(int x,int y,int salt) { return noise(x,y,9,1.5,salt)*.7+hash(x,y,salt+1)*.3; }
    /** Horizontal boards {@code board} rows tall: dark seam row, lit top edge, grain, the odd knot. */
    static int plank(int x,int y,int board,int salt) {
        int row=y%board,index=y/board;
        if(row==0) return WOOD[5];
        if(row==1) return WOOD[0];
        if(row==board-1) return WOOD[3];
        double knotX=hash(index,7,salt)*60,knotY=index*board+board/2.0;
        double d=Math.hypot((x-knotX)/1.5,y-knotY);
        if(hash(index,9,salt)<.45 && d<1.4) return d<.7?WOOD[5]:WOOD[4];
        double g=grain(x,y+index*31,salt+index)+(hash(index,3,salt)-.5)*.2;
        return g<.22?WOOD[3]:g<.45?WOOD[2]:g>.86?WOOD[0]:WOOD[1];
    }
    /**
     * Finger joints: two texel columns at each corner ({@code left}, {@code right}) alternate every five rows between
     * this face's board and the neighbour's darker end grain; {@code phase} offsets the ends against the long walls.
     */
    static int joint(int u,int row,int left,int right,boolean phase,int c) {
        boolean edge=u==left||u==left+1||u==right||u==right+1;
        if(!edge || row>29) return c;
        boolean endGrain=((row/5)%2==0)==phase;
        if(!endGrain) return row%5==0?WOOD[4]:c;
        return hash(u,row,40)<.4?WOOD[4]:WOOD[3];
    }
    /** Faded two-line stencil (calibre and count) on the middle of the front, deliberately worn. */
    static int stencil(int u,int row,int c) {
        String[] lines={"545X39","1080"};
        for(int l=0;l<lines.length;l++) {
            String s=lines[l];
            int y0=7+l*8,x0=32-(s.length()*4-1)/2;
            int ly=row-y0,lx=u-x0;
            if(ly<0||ly>4||lx<0||lx>=s.length()*4) continue;
            int ch=lx/4,cx=lx%4;
            if(cx==3) continue;
            if(digit(s.charAt(ch))[ly].charAt(cx)=='#' && hash(u,row,77)>.07) return hash(u,row,78)<.5?STENCIL:STENCIL2;
        }
        return c;
    }
    static String[] digit(char c) {
        return switch(c) {
            case '0'->new String[]{"###","#.#","#.#","#.#","###"};
            case '1'->new String[]{".#.","##.",".#.",".#.","###"};
            case '3'->new String[]{"###","..#",".##","..#","###"};
            case '4'->new String[]{"#.#","#.#","###","..#","..#"};
            case '5'->new String[]{"###","#..","###","..#","###"};
            case '8'->new String[]{"###","#.#","###","#.#","###"};
            case '9'->new String[]{"###","#.#","###","..#","###"};
            case 'X'->new String[]{"...","#.#",".#.","#.#","..."};
            default->new String[]{"...","...","...","...","..."};
        };
    }
}
