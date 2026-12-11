import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Injector atlases: one 64x64-texel sheet (written x4, 256 px) per kind, all on the same layout so every
 * injector shares InjectorShape. Minecraft-style pixel art like the Salewa kit.
 * Run: java tools/GenerateInjectorAtlas.java   (writes textures/item/injector/<kind>.png)
 * Layout (texels):
 *   strip 0,0,32,64: the round surface unwrapped, 8 facets x 4 columns (facet 4 = columns 16-19 faces the
 *     front), rows from the cap top (row 0, template pixel 16) to the dial bottom (row 64, pixel 1).
 *     cap rows 0-29 | body rows 30-56 | silver ring 56-58 | dial knob 58-64
 *   dial end 32,0,12,12 | cap end 44,0,12,12 | clip 56,0,4,24
 *   needle shield 32,16,8,8 | needle 40,16,4,8 | cap inside 44,16,8,8 | shoulder 32,24,8,8
 */
public class GenerateInjectorAtlas {
    /** cap colour, body colour (white bodies use WHITE), dial colour, label ink, label plate, extra mark. */
    record Kind(String id,int cap,int body,int dial,int ink,int plate,String mark) {}
    static final int WHITE=0xD9DCD9;
    static final Kind[] KINDS={
            new Kind("morphine",0x2E6475,0x2E6475,0x2E6475,0x2A3A44,0xB9C0C4,"silver"),
            new Kind("propital",0xB7A22C,WHITE,0xB7A22C,0x6E6420,0xEDEFEA,""),
            new Kind("zagustin",0x6B3F99,WHITE,0x6B3F99,0x3A4F8E,0xEDEFEA,"stripes"),
            new Kind("sj6",0x4E6E92,WHITE,0x4E6E92,0x2F5E86,0xEDEFEA,""),
            new Kind("etg_change",0x5D9944,WHITE,0x5D9944,0x3C7A3A,0xEDEFEA,""),
            new Kind("adrenaline",0xA2443F,0xA2443F,0xA2443F,0x2A2628,0xE4E2DC,"band"),
    };
    static final int METAL_HI=0xE2E4E6,METAL=0xB3B7BB,METAL_SHADE=0x868A8F,DARK=0x1D1E21,WINDOW=0x3A4046,HUB=0xE3E6E6;
    static int[][] px;

    public static void main(String[] args) throws Exception {
        String dir=args.length>0?args[0]:"src/main/resources/assets/minecrafteft/textures/item/injector";
        new File(dir).mkdirs();
        for(var k:KINDS) {
            px=new int[64][64];
            for(int[] row:px) java.util.Arrays.fill(row,DARK);
            strip(k);ends(k);
            var img=new BufferedImage(256,256,BufferedImage.TYPE_INT_RGB);
            for(int y=0;y<256;y++) for(int x=0;x<256;x++) img.setRGB(x,y,px[y/4][x/4]);
            var file=new File(dir,k.id()+".png");
            javax.imageio.ImageIO.write(img,"png",file);
            System.out.println("Wrote "+file.getAbsolutePath());
        }
    }
    static double hash(int x,int y,int salt) {
        long h=x*73856093L^y*19349663L^salt*83492791L;
        h^=h>>>13;h*=0x5bd1e995L;h^=h>>>15;
        return (h&0xffff)/65536.0;
    }
    static void set(int x,int y,int c) { if(x>=0 && y>=0 && x<64 && y<64) px[y][x]=c; }
    static int shade(int c,double f) {
        int r=(int)Math.min(255,Math.max(0,((c>>16)&255)*f)),g=(int)Math.min(255,Math.max(0,((c>>8)&255)*f)),b=(int)Math.min(255,Math.max(0,(c&255)*f));
        return r<<16|g<<8|b;
    }
    /** Moulded plastic: sparse light and dark speckle. */
    static int plastic(int c,int x,int y,int salt) {
        double r=hash(x,y,salt);
        return r<.07?shade(c,.88):r>.95?shade(c,1.12):c;
    }

    static void strip(Kind k) {
        for(int y=0;y<64;y++) for(int x=0;x<32;x++) {
            int c;
            if(y<30) {
                // Cap: lighter chamfer at the very top, a darker lip where it closes over the body.
                c=plastic(k.cap(),x,y,1);
                if(y<2) c=shade(k.cap(),1.15);
                if(y==29) c=shade(k.cap(),.72);
                if(k.mark().equals("stripes") && (y==24 || y==26)) c=0xE8E8EC;
                if(k.mark().equals("band") && x>=17 && x<=18 && y>=4 && y<=22) c=DARK;
            } else if(y<56) {
                c=plastic(k.body(),x,y,2);
                if(y==30 || y==31) c=shade(k.body(),.82);
                if(y==32) c=k.mark().equals("silver")?METAL_HI:shade(k.cap(),1.0);
                if(y==33 && k.mark().equals("silver")) c=METAL_SHADE;
                if(y==34 && k.mark().equals("silver")) c=METAL;
                if(y==55) c=shade(k.body(),.80);
            } else if(y<58) {
                c=y==56?METAL_HI:METAL;
                if(x%4==3) c=METAL_SHADE;
            } else {
                // Dial knob: knurled ribs, a darker bottom edge.
                c=x%2==0?k.dial():shade(k.dial(),.78);
                if(y==63) c=shade(k.dial(),.65);
            }
            set(x,y,c);
        }
        label(k);doseWindow(k);
    }
    /** Label on the front facets: a pale plate with the drug name as ink dashes and a coloured code bar. */
    static void label(Kind k) {
        int x0=13,x1=22,y0=36,y1=45;
        if(k.mark().equals("band")) { y0=34;y1=42;x0=12;x1=23; }
        for(int y=y0;y<=y1;y++) for(int x=x0;x<=x1;x++) {
            int c=k.plate();
            if(x==x0 || x==x1 || y==y0 || y==y1) c=shade(k.plate(),.82);
            set(x,y,c);
        }
        if(k.mark().equals("band")) {
            // Adrenaline: large dark letters across the white band.
            for(int x=x0+1;x<x1;x++) for(int y=y0+2;y<=y1-2;y++) if((x-x0)%3!=0 && hash(x,y,9)>.22) set(x,y,k.ink());
            return;
        }
        for(int x=x0+2;x<x1-1;x++) { if(hash(x,1,k.id().hashCode())>.2) set(x,y0+2,k.ink()); if(x<x1-3 && hash(x,2,k.id().hashCode())>.35) set(x,y0+4,shade(k.ink(),1.4)); }
        for(int x=x0+2;x<x1-1;x++) set(x,y0+6,k.cap());
        if(!k.mark().equals("silver")) for(int x=x0+2;x<x0+5;x++) set(x,y0+7,k.cap());
    }
    /** Dose window lower on the front: dark slot with a pointer, and the 4 / 6 dose marks beside it. */
    static void doseWindow(Kind k) {
        int light=k.body()==WHITE?0x8E9396:shade(k.body(),1.35);
        for(int y=47;y<=53;y++) for(int x=15;x<=19;x++) set(x,y,(x==15||x==19||y==47||y==53)?light:WINDOW);
        for(int y=48;y<=52;y++) set(17,y,y<=50?0xE6E6E6:WINDOW);
        set(16,48,0xE6E6E6);set(18,48,0xE6E6E6);
        int ink=k.body()==WHITE?0x34383C:0xE4E2DC;
        set(21,48,ink);set(21,49,ink);set(22,49,ink);set(22,48,ink);
        set(21,51,ink);set(22,51,ink);set(21,52,ink);set(22,52,ink);
        if(k.body()==WHITE) set(20,50,0xC0392B);
    }
    static void ends(Kind k) {
        for(int y=0;y<12;y++) for(int x=0;x<12;x++) {
            double d=Math.hypot(x-5.5,y-5.5);
            set(32+x,y,d<1.6?shade(k.dial(),.6):d<4?k.dial():shade(k.dial(),.8));
            set(44+x,y,d<3?shade(k.cap(),1.08):plastic(k.cap(),x,y,5));
        }
        for(int y=0;y<24;y++) for(int x=0;x<4;x++) set(56+x,y,x==0?shade(k.cap(),1.15):x==3?shade(k.cap(),.75):plastic(k.cap(),x,y,6));
        // Needle shield: white moulded plastic with a faint seam ring near its base.
        for(int y=16;y<24;y++) for(int x=32;x<40;x++) set(x,y,y==22?0xB8BDC0:hash(x,y,7)<.12?0xC4C9CC:HUB);
        for(int y=16;y<24;y++) for(int x=40;x<44;x++) set(x,y,x==40?METAL_HI:x==43?METAL_SHADE:METAL);
        for(int y=16;y<24;y++) for(int x=44;x<52;x++) set(x,y,shade(k.cap(),.35));
        for(int y=24;y<32;y++) for(int x=32;x<40;x++) set(x,y,shade(k.body(),.85));
    }
}
