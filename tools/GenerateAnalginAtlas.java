import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Analgin blister atlas: Minecraft-style pixel art like the Salewa kit, 128x128 texels written x2.
 * One texel is AnalginModel.PIXEL (.005) model units. Run: java tools/GenerateAnalginAtlas.java
 * Regions {x,y,w,h}: card front (dome side) 0,0,28,56 | foil back 28,0,28,56 | edge 56,0,8,56
 *   dome 64,0,16,16 | torn pocket 80,0,16,16 | pill 96,0,16,16
 */
public class GenerateAnalginAtlas {
    static final int DARK=0x4A4D52,SHADE=0x62666C,BASE=0x7A7F86,LIGHT=0x969BA2,SHINE=0xB9BEC4,
            DOME_DARK=0x81858B,DOME=0xAFB3B8,DOME_LIGHT=0xCDD0D4,DOME_SHINE=0xEDEFF1,
            INK=0x3A3D42,PILL=0xF1F0EB,PILL_SHADE=0xD8D6CF,PILL_EDGE=0xBDBBB3;
    static final int[][] px=new int[128][128];

    public static void main(String[] args) throws Exception {
        String out=args.length>0?args[0]:"src/main/resources/assets/minecrafteft/textures/item/analgin_atlas.png";
        foil(0,0,true);
        foil(28,0,false);
        edge(56,0);
        dome(64,0);
        torn(80,0);
        pill(96,0);
        var img=new BufferedImage(256,256,BufferedImage.TYPE_INT_RGB);
        for(int y=0;y<256;y++) for(int x=0;x<256;x++) img.setRGB(x,y,px[y/2][x/2]);
        javax.imageio.ImageIO.write(img,"png",new File(out));
        System.out.println("Wrote "+new File(out).getAbsolutePath());
    }
    static double hash(int x,int y,int salt) {
        long h=x*73856093L^y*19349663L^salt*83492791L;
        h^=h>>>13;h*=0x5bd1e995L;h^=h>>>15;
        return (h&0xffff)/65536.0;
    }
    static void set(int x,int y,int c) { if(x>=0 && y>=0 && x<128 && y<128) px[y][x]=c; }

    /**
     * 28x56 card face, texel (14,28) is the card centre. Heat-sealed crosshatch like the original,
     * a smooth band around each pocket and a bright sealed rim. The back carries a smudged print.
     */
    static void foil(int x0,int y0,boolean front) {
        for(int y=0;y<56;y++) for(int x=0;x<28;x++) {
            // Diamond crosshatch of the sealing die, one texel lines every third texel.
            int c=((x+y)%3==0 || (x-y+300)%3==0)?SHADE:BASE;
            if(hash(x,y,front?1:2)<.06) c=LIGHT;
            // Diagonal sheen across the sheet.
            int d=x+y;
            if(d>18 && d<23) c=c==SHADE?BASE:LIGHT;
            if(d>48 && d<51) c=c==SHADE?BASE:LIGHT;
            set(x0+x,y0+y,c);
        }
        // Card edge outline (the model is 26.4 x 51.2 texels).
        for(int y=1;y<55;y++) for(int x=0;x<28;x++) {
            boolean rim=x==1 || x==26 || y==2 || y==53;
            if(rim && x>=1 && x<=26 && y>=2 && y<=53) set(x0+x,y0+y,front?LIGHT:SHADE);
        }
        if(front) {
            // Flat seal around each pocket.
            float[][] cav={{6.2F,19.6F},{-6.2F,19.6F},{6.2F,9.8F},{-6.2F,9.8F},{6.2F,0},{-6.2F,0},
                    {6.2F,-9.8F},{-6.2F,-9.8F},{6.2F,-19.6F},{-6.2F,-19.6F}};
            for(var c:cav) for(int y=0;y<56;y++) for(int x=0;x<28;x++) {
                double dx=(x+.5-14-c[0])/6.6,dy=(-(y+.5-28)-c[1])/5.4,r=dx*dx+dy*dy;
                if(r<1 && r>.62) set(x0+x,y0+y,r>.86?DARK:LIGHT);
            }
        } else {
            // Smudged print lines on the foil, unreadable on purpose.
            int[][] lines={{8,6,20},{11,4,24},{30,6,22},{33,5,23},{36,8,18},{45,7,21}};
            for(var l:lines) for(int x=l[1];x<l[2];x++)
                if(hash(x,l[0],7)>.22 && (x-l[1])%7!=6) set(x0+x,y0+l[0],hash(x,l[0],8)<.35?SHADE:INK);
        }
    }
    static void edge(int x0,int y0) {
        for(int y=0;y<56;y++) for(int x=0;x<8;x++) set(x0+x,y0+y,(y%4==0)?LIGHT:SHINE);
    }
    /** Clear plastic pocket over a white tablet: lit from the upper left like the vanilla items. */
    static void dome(int x0,int y0) {
        for(int y=0;y<16;y++) for(int x=0;x<16;x++) {
            double dx=(x+.5-8)/6.0,dy=(y+.5-8)/4.6,r=dx*dx+dy*dy;
            int c=DOME;
            if(r>.75) c=DOME_DARK;
            if(dx+dy>.55) c=c==DOME?DOME_DARK:c;
            if(dx+dy<-.45 && r<.75) c=DOME_LIGHT;
            if(dx<-.2 && dx>-.6 && dy<-.15 && dy>-.6) c=DOME_SHINE;
            set(x0+x,y0+y,c);
        }
    }
    /** Pushed-through pocket: crumpled plastic rim and torn foil with the dark hole. */
    static void torn(int x0,int y0) {
        for(int y=0;y<16;y++) for(int x=0;x<16;x++) {
            double dx=(x+.5-8)/6.0,dy=(y+.5-8)/4.6,r=dx*dx+dy*dy;
            int c=hash(x,y,11)<.5?DOME_DARK:DOME;
            if(r<.45) c=hash(x,y,12)<.3?SHADE:0x2E3034;
            if(r<.45 && (x+y)%4==0) c=LIGHT;
            set(x0+x,y0+y,c);
        }
    }
    /** White tablet with a score line across the face. */
    static void pill(int x0,int y0) {
        for(int y=0;y<16;y++) for(int x=0;x<16;x++) {
            int c=hash(x,y,13)<.12?PILL_SHADE:PILL;
            if(y==8 && x>3 && x<12) c=PILL_EDGE;
            if(x+y>20) c=PILL_SHADE;
            set(x0+x,y0+y,c);
        }
    }
}
