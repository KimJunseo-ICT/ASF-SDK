import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Tactical phone atlas: Minecraft-style pixel art like the Salewa kit, 192x192 texels written x2 (384 px).
 * One texel = PhoneShape.PIXEL (1/128 block). Worn olive housing, dark green corner bumpers, a navy screen with
 * a faint grid and mint status marks, after the user's rugged-phone concept.
 * Run: java tools/GeneratePhoneAtlas.java
 * Regions {x,y,w,h} match PhoneShape materials:
 *   body front 0,0,46,82 | body back 46,0,46,82 | body side 92,0,8,82 | body top/bottom 100,0,46,8
 *   screen 0,84,40,68 | screen edge 44,84,4,4 | bumper 100,10,12,14 | tab 114,10,10,6
 *   button 126,10,6,12 | antenna 134,10,6,12 | antenna cap 142,10,6,6
 *   foldable: inner display 50,84,92,82 | inner bezel 142,84,46,82 | hinge barrel 178,0,10,82
 */
public class GeneratePhoneAtlas {
    static final int OLIVE_HI=0x8F8E62,OLIVE_LIGHT=0x7A7A52,OLIVE=0x666744,OLIVE_SHADE=0x53553A,OLIVE_DARK=0x3E412D,
            GREEN_HI=0x5F7351,GREEN_LIGHT=0x4C5E41,GREEN=0x3D4D35,GREEN_SHADE=0x303D2A,GREEN_DARK=0x232D1F,
            BEZEL=0x1A1E1B,BEZEL_LIGHT=0x2C322D,
            NAVY=0x0E1A27,NAVY_LIGHT=0x132235,GRID=0x1A2B3E,MINT=0x8FC9B2,MINT_DARK=0x4E8577,
            METAL_HI=0xBFC2C0,METAL=0x8F9391,METAL_DARK=0x5B5F5D,RUBBER=0x1E2220,RUBBER_LIGHT=0x313733,
            SLATE=0x24333A,SLATE_LIGHT=0x34474F,RED=0xD83A35,RED_HI=0xFF8A7A,LED_GREEN=0x3BD25A,LED_GREEN_HI=0xA6FFB4;
    static final int SIZE=192;
    static final int[][] px=new int[SIZE][SIZE];

    public static void main(String[] args) throws Exception {
        String out=args.length>0?args[0]:"src/main/resources/assets/minecrafteft/textures/item/tactical_phone_atlas.png";
        for(int[] row:px) java.util.Arrays.fill(row,OLIVE);
        front(0,0);back(46,0);
        fill(92,0,8,82,(x,y)->side(x,y,8,82,11));
        fill(100,0,46,8,(x,y)->side(y,x,8,46,13));
        offScreen(0,84);
        fill(44,84,4,4,(x,y)->BEZEL);
        // Foldable: inner display over both halves (92 wide, left half then right half), inner bezel, hinge spine.
        innerScreen(50,84);
        fill(142,84,46,82,(x,y)->x==0 || y==0 || x==45 || y==81?OLIVE_SHADE:x==1 || y==1 || x==44 || y==80?0x0C0E0D:BEZEL);
        hinge(178,0);
        bumper(100,10);tab(114,10);
        fill(126,10,6,12,(x,y)->y%3==0?RUBBER_LIGHT:x==0?RUBBER_LIGHT:RUBBER);
        fill(134,10,6,12,(x,y)->y%4==0?RUBBER_LIGHT:x<2?0x3A3F3C:RUBBER);
        fill(142,10,6,6,(x,y)->x+y<4?0x3A3F3C:RUBBER);
        var img=new BufferedImage(SIZE*2,SIZE*2,BufferedImage.TYPE_INT_RGB);
        for(int y=0;y<SIZE*2;y++) for(int x=0;x<SIZE*2;x++) img.setRGB(x,y,px[y/2][x/2]);
        javax.imageio.ImageIO.write(img,"png",new File(out));
        System.out.println("Wrote "+new File(out).getAbsolutePath());
    }
    interface Paint { int at(int x,int y); }
    static void fill(int x0,int y0,int w,int h,Paint p) { for(int y=0;y<h;y++) for(int x=0;x<w;x++) set(x0+x,y0+y,p.at(x,y)); }
    static double hash(int x,int y,int salt) {
        long h=x*73856093L^y*19349663L^salt*83492791L;
        h^=h>>>13;h*=0x5bd1e995L;h^=h>>>15;
        return (h&0xffff)/65536.0;
    }
    static double noise(double x,double y,int cell,int salt) {
        double fx=x/cell,fy=y/cell;
        int ix=(int)Math.floor(fx),iy=(int)Math.floor(fy);
        double tx=fx-ix,ty=fy-iy;
        tx=tx*tx*(3-2*tx);ty=ty*ty*(3-2*ty);
        double a=hash(ix,iy,salt),b=hash(ix+1,iy,salt),c=hash(ix,iy+1,salt),d=hash(ix+1,iy+1,salt);
        return (a*(1-tx)+b*tx)*(1-ty)+(c*(1-tx)+d*tx)*ty;
    }
    static void set(int x,int y,int c) { if(x>=0 && y>=0 && x<SIZE && y<SIZE) px[y][x]=c; }

    /** Olive housing: speckle, pale worn edges and scratches, grime collecting in dark patches. */
    static int olive(int x,int y,int salt) {
        double r=hash(x,y,salt),wear=noise(x,y,5,salt+3),dirt=noise(x,y,4,salt+7);
        int c=r<.08?OLIVE_SHADE:r>.94?OLIVE_LIGHT:OLIVE;
        if(wear>.80) c=OLIVE_LIGHT;
        if(wear>.92) c=OLIVE_HI;
        if(dirt>.88) c=OLIVE_SHADE;
        if(dirt>.96) c=OLIVE_DARK;
        // Thin diagonal scratches.
        if(hash((x+y)/3,salt,salt+11)>.93 && hash(x,y,salt+13)>.35) c=OLIVE_HI;
        return c;
    }
    /** Front: light upper-left edge, dark lower-right edge, a dark bezel ring around the screen, speaker and LEDs. */
    static void front(int x0,int y0) {
        fill(x0,y0,46,82,(x,y)->{
            int c=olive(x,y,1);
            if(x==0 || y==0) c=OLIVE_HI;
            else if(x==45 || y==81) c=OLIVE_DARK;
            else if(x==1 || y==1) c=OLIVE_LIGHT;
            else if(x==44 || y==80) c=OLIVE_SHADE;
            // Bezel ring under the edges of the 40x68 screen (which covers 3..42 x 7..74).
            boolean ring=x>=3 && x<=42 && y>=7 && y<=74;
            // Its outer texels show as the thin black gap around the 39x67 screen.
            if(ring) c=(x==3 || y==7 || x==42 || y==74)?0x0C0E0D:BEZEL;
            if(ring && x>=4 && x<=41 && y>=8 && y<=73) c=(x==4 || y==8)?BEZEL_LIGHT:BEZEL;
            // Earpiece slot.
            if(y>=3 && y<=4 && x>=18 && x<=27) c=(x+y)%2==0?BEZEL:OLIVE_DARK;
            // Bottom: two LEDs on small dark pads, and a lanyard notch.
            if(y>=76 && y<=78 && (x>=26 && x<=29 || x>=32 && x<=35)) c=BEZEL;
            if(y==77 && (x==27 || x==28)) c=x==27?RED_HI:RED;
            if(y==77 && (x==33 || x==34)) c=x==33?LED_GREEN_HI:LED_GREEN;
            if(y>=76 && y<=78 && x>=10 && x<=17) c=y==76?OLIVE_DARK:OLIVE_SHADE;
            return c;
        });
    }
    /** Back: battery door with screws, a camera window near the top and a small stencilled plate. */
    static void back(int x0,int y0) {
        fill(x0,y0,46,82,(x,y)->{
            int c=olive(x,y,2);
            if(x==0 || y==0) c=OLIVE_LIGHT;
            else if(x==45 || y==81) c=OLIVE_DARK;
            boolean door=x>=6 && x<=39 && y>=30 && y<=72;
            if(door && (x==6 || y==30)) c=OLIVE_DARK;
            if(door && (x==39 || y==72)) c=OLIVE_HI;
            if(door && x>8 && x<37 && y>32 && y<70 && (y-33)%6==0) c=OLIVE_SHADE;
            for(int[] s:new int[][]{{9,33},{36,33},{9,69},{36,69}}) {
                int dx=x-s[0],dy=y-s[1];
                if(Math.abs(dx)<=1 && Math.abs(dy)<=1) c=(dx==0 || dy==0)?METAL_DARK:METAL;
                if(dx==0 && dy==0) c=METAL_HI;
            }
            int cx=x-15,cy=y-14;double d=Math.sqrt(cx*cx+cy*cy);
            if(d<=5.5) c=BEZEL_LIGHT;
            if(d<=4) c=BEZEL;
            if(d<=2.2) c=NAVY_LIGHT;
            if(cx==-1 && cy==-1) c=MINT;
            if(x>=25 && x<=38 && y>=10 && y<=19) {
                c=(x==25 || y==10 || x==38 || y==19)?OLIVE_DARK:OLIVE_SHADE;
                if(y>=12 && y<=17 && x>=27 && x<=36 && (y==13 || y==16) && hash(x,y,5)>.3) c=OLIVE_HI;
            }
            return c;
        });
    }
    /** Edge strips: a moulded seam along the middle of the depth. */
    static int side(int across,int along,int width,int length,int salt) {
        int c=olive(across,along,salt);
        if(across==0) c=OLIVE_LIGHT;
        if(across==width-1) c=OLIVE_SHADE;
        if(across==width/2) c=OLIVE_DARK;
        return c;
    }
    /** Screen switched off: black glass with a faint diagonal glare (the HUD and apps draw the lit pages). */
    static void offScreen(int x0,int y0) {
        fill(x0,y0,40,68,(x,y)->{
            int g=x+y;
            if(g>=26 && g<=29) return 0x161A1F;
            if(g>=32 && g<=33) return 0x111418;
            return hash(x,y,41)>.97?0x0D1013:0x090B0E;
        });
    }
    /** Foldable inner display, switched off: one black panel across both halves with a faint crease in the middle. */
    static void innerScreen(int x0,int y0) {
        fill(x0,y0,92,82,(x,y)->{
            int g=x+y;
            if(g>=40 && g<=45) return 0x161A1F;
            if(g>=50 && g<=52) return 0x111418;
            if(x==45 || x==46) return 0x0F1215;
            return hash(x,y,43)>.97?0x0D1013:0x090B0E;
        });
    }
    /**
     * Foldable hinge barrel, 10 around (back to front) x 82 along: olive knuckles split by dark seams, and bumper-green
     * ends (12 texels, the bumpers' height) so the corner bumpers seem to wrap round the hinge.
     */
    static void hinge(int x0,int y0) {
        fill(x0,y0,10,82,(x,y)->{
            boolean end=y<12 || y>=70;
            int c=end?(hash(x,y,23)<.1?GREEN_SHADE:GREEN):olive(x,y,17);
            if(x>=4 && x<=6) c=end?GREEN_LIGHT:(c==OLIVE?OLIVE_LIGHT:c);
            if(x==0 || x==9) c=end?GREEN_DARK:OLIVE_DARK;
            if(y==12 || y==69 || y==33 || y==48) c=end?GREEN_DARK:(y==12 || y==69?GREEN_DARK:OLIVE_DARK);
            if(y==13 || y==34 || y==49) c=c==OLIVE_DARK?c:OLIVE_HI;
            if(end && (y==1 || y==80)) c=GREEN_HI;
            return c;
        });
    }
    /** Old lit screen (kept for reference): navy glass with a faint grid, mint status marks, corner brackets and a glare streak. */
    static void screen(int x0,int y0) {
        // Black glass round the edge; the lit page area is the inner 36x64 (where the HUD and apps draw).
        fill(x0,y0,40,68,(x,y)->0x080B0F);
        x0+=2;y0+=2;
        fill(x0,y0,36,64,(x,y)->{
            int c=(x%4==0 || y%4==0)?GRID:NAVY;
            if(y<5) c=NAVY_LIGHT;
            if(y==5) c=GRID;
            // Battery (left) and signal bars, LEDs on the right of the status row.
            if(y>=1 && y<=3 && x>=2 && x<=6) c=(y==1 || y==3 || x==2 || x==6)?MINT:x<=4?MINT_DARK:NAVY_LIGHT;
            if(x>=9 && x<=13 && x%2==1 && y>=3-(x-9)/2 && y<=3) c=MINT;
            if(y==2 && x==29) c=RED;
            if(y==2 && x==32) c=LED_GREEN;
            // Corner brackets of the content frame.
            boolean bx=x==3 || x==32,by=y==8 || y==60;
            if(bx && (y>=8 && y<=11 || y>=57 && y<=60) || by && (x>=3 && x<=6 || x>=29 && x<=32)) c=MINT_DARK;
            // Diagonal glare.
            int g=x+y;
            if(g>=40 && g<=42 && y>6) c=c==NAVY?NAVY_LIGHT:c;
            return c;
        });
    }
    /** Rubber corner bumper: dark green, lit from the upper left, with a cross-head screw in the middle. */
    static void bumper(int x0,int y0) {
        fill(x0,y0,12,14,(x,y)->{
            double r=hash(x,y,21);
            int c=r<.1?GREEN_SHADE:r>.92?GREEN_LIGHT:GREEN;
            if(x==0 || y==0) c=GREEN_HI;
            else if(x==11 || y==13) c=GREEN_DARK;
            else if(x==1 || y==1) c=GREEN_LIGHT;
            int dx=x-6,dy=y-7;
            if(Math.abs(dx)<=1 && Math.abs(dy)<=1) c=METAL;
            if((dx==0 && Math.abs(dy)<=1) || (dy==0 && Math.abs(dx)<=1)) c=METAL_DARK;
            if(dx==-1 && dy==-1) c=METAL_HI;
            return c;
        });
    }
    /** Top tab: slate with a mint top edge, like the tabs in the concept art. */
    static void tab(int x0,int y0) {
        fill(x0,y0,10,6,(x,y)->{
            if(y==0) return MINT_DARK;
            if(x==0 || x==9) return SLATE_LIGHT;
            return hash(x,y,31)>.9?SLATE_LIGHT:SLATE;
        });
    }
}
