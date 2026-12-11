import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Toolbox atlas: Salewa-style pixel art, 256x256 texels written x2 (512 px). One texel = ToolboxShape.PIXEL (1/64).
 * Black moulded plastic, olive latches and tray, smoky clear organiser lids.
 *   body back 0,0,64,24 | body front 0,24,64,24 | body ends 64,0,32,24 | body under 96,0,64,40 (body projected from the seam)
 *   lid back 0,48,64,12 | lid front 0,60,64,12 | lid ends 64,48,32,12 | lid top 128,64,64,40
 *   tray front 0,72,48,12 + edge 48,72,8,8 | latch 64,96,16,16 | handle 80,96,16,16 | bins 96,96,20,28 | interior 200,0,32,32
 * Run: java tools/GenerateToolboxAtlas.java [out.png]
 */
public class GenerateToolboxAtlas {
    static final int HI=0x4A4D4B,LIGHT=0x3A3D3B,BASE=0x2C2E2D,SHADE=0x232524,DARK=0x1A1B1B,
            OLIVE_HI=0x9AA566,OLIVE=0x7C874C,OLIVE_SHADE=0x5F6939,OLIVE_DARK=0x474F2A,
            TRAY_HI=0x5E6450,TRAY=0x4C513F,TRAY_SHADE=0x3C4032,
            CLEAR_HI=0x8D9594,CLEAR=0x5F6766,CLEAR_SHADE=0x464D4C,INNER=0x161717;
    static final int[][] px=new int[256][256];

    public static void main(String[] args) throws Exception {
        String out=args.length>0?args[0]:"src/main/resources/assets/minecrafteft/textures/block/toolbox_atlas.png";
        for(int[] row:px) java.util.Arrays.fill(row,BASE);
        // Body: rows count down from the seam (row 0 = rim). A moulded rim band, then plain walls with a lower bead.
        Paint wall=(x,y)->y==0?HI:y<=2?LIGHT:y==3?DARK:y==17?LIGHT:y>=18?SHADE:plastic(x,y,1);
        fill(0,0,64,24,wall);
        fill(0,24,64,24,wall);
        fill(64,0,32,24,wall);
        fill(96,0,64,40,(x,y)->plastic(x,y,2));
        // Lid edges: a lit top line and a dark parting line.
        Paint edge=(x,y)->y==0?HI:y>=5?DARK:y==4?SHADE:LIGHT;
        fill(0,48,64,12,edge);fill(0,60,64,12,edge);fill(64,48,32,12,edge);
        // Lid top: moulded panel with a raised border and a hinge-side groove.
        fill(128,64,64,40,(x,y)->{
            if(x==4||y==4||x==59||y==35) return HI;
            if(x==5||y==5||x==58||y==34) return DARK;
            return plastic(x,y,3);
        });
        // Tray front: olive-grey with a lit top edge and a recessed label strip.
        fill(0,72,48,12,(x,y)->{
            if(y==0) return TRAY_HI;
            if(y>=10||x==0||x==47) return TRAY_SHADE;
            if(y>=4&&y<=7&&x>=14&&x<=33) return y==4?TRAY_SHADE:0x6B705C;
            return hash(x,y,4)<.08?TRAY_SHADE:TRAY;
        });
        fill(48,72,8,8,(x,y)->y==0?TRAY_HI:TRAY_SHADE);
        fill(64,96,16,16,(x,y)->y<2?OLIVE_HI:y>13||x==0||x==15?OLIVE_DARK:y>=7&&y<=8?OLIVE_SHADE:OLIVE);
        fill(80,96,16,16,(x,y)->y<3?HI:y>12?DARK:x<2||x>13?OLIVE:LIGHT);
        // Organiser bins: 2 x 3 compartments with smoky clear lids, dark dividers, a lit corner on each.
        fill(96,96,20,28,(x,y)->{
            int cx=x%10,cy=(y-1)%9;
            if(x==0||x==19||y==0||y==27||cx==0||cy==0) return DARK;
            if(cx==1&&cy<=3||cy==1&&cx<=3) return CLEAR_HI;
            if(cx>=8||cy>=7) return CLEAR_SHADE;
            return hash(x,y,5)<.1?CLEAR_HI:CLEAR;
        });
        fill(200,0,32,32,(x,y)->hash(x,y,6)<.12?DARK:INNER);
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
    /** Matte moulded plastic: fine stipple and the odd scuff. */
    static int plastic(int x,int y,int salt) {
        double r=hash(x,y,salt);
        return r<.08?SHADE:r>.97?LIGHT:BASE;
    }
}
