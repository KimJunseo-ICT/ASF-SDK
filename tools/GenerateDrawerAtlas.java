import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Drawer (filing cabinet) atlas: Salewa-style pixel art, 256x256 texels written x2 (512 px). One texel =
 * DrawerShape.PIXEL (1/64 block). Greige enamelled steel (swapped with the safe's charcoal at the user's request). Regions match DrawerShape materials (all centred):
 *   shell back 0,0,64,40 | shell front edges 0,40,64,40 | shell sides 64,0,64,40 | shell top/bottom 64,40,64,64
 *   drawer front 0,80,60,36 (+ edge 60,80,4,36, top 0,116,60,4) | cavity 128,0,64,64 | drawer box 160,64,64,40
 *   handle 128,64,16,16 | finger slot 144,64,16,8 | label holder 144,72,12,8
 * Run: java tools/GenerateDrawerAtlas.java [out.png]
 */
public class GenerateDrawerAtlas {
    static final int HI=0xA9A69A,LIGHT=0x9A978B,BASE=0x8B887D,SHADE=0x7B786E,DARK=0x625F57,DEEP=0x1C1E20,
            METAL_HI=0x9EA3A8,METAL=0x7E8388,METAL_SHADE=0x5C6065,CARD=0xC9C4B4,CARD_SHADE=0xA9A496;
    static final int[][] px=new int[256][256];

    public static void main(String[] args) throws Exception {
        String out=args.length>0?args[0]:"src/main/resources/assets/minecrafteft/textures/block/drawer_atlas.png";
        for(int[] row:px) java.util.Arrays.fill(row,BASE);
        fill(0,0,64,40,(x,y)->paint(x,y,1));
        fill(0,40,64,40,(x,y)->y==0?HI:paint(x,y,2));
        fill(64,0,64,40,(x,y)->y==0?LIGHT:y>=37?SHADE:paint(x,y,3));
        fill(64,40,64,64,(x,y)->x==0||y==0?LIGHT:paint(x,y,4));
        // Drawer front: pressed panel with a lighter top bevel, shaded lower edge and a faint centre crease.
        fill(0,80,60,36,(x,y)->{
            if(y==0) return HI;
            if(x==0) return LIGHT;
            if(x==59 || y>=34) return DARK;
            if(y==1 || x==1) return LIGHT;
            if(y>=32 || x==58) return DARK+0x080808;
            return paint(x,y,5);
        });
        fill(60,80,4,36,(x,y)->x==0?LIGHT:SHADE);
        fill(0,116,60,4,(x,y)->y==0?HI:LIGHT);
        fill(128,0,64,64,(x,y)->hash(x,y,6)<.18?DEEP:0x34332F);
        fill(160,64,64,40,(x,y)->y==0?LIGHT:hash(x,y,7)<.12?DARK:SHADE);
        fill(128,64,16,16,(x,y)->y<3?METAL_HI:y>12?METAL_SHADE:x==0||x==15?METAL_SHADE:METAL);
        fill(144,64,16,8,(x,y)->y==0?0x0E0F10:0x151617);
        fill(144,72,12,8,(x,y)->x==0||x==11||y==0||y==7?METAL_SHADE:y==1?CARD:CARD_SHADE);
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
    /** Powder coat: mostly flat with fine speckle and the odd worn light fleck. */
    static int paint(int x,int y,int salt) {
        double r=hash(x,y,salt);
        return r<.07?SHADE:r>.975?LIGHT:BASE;
    }
}
