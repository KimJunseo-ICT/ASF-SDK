import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Tactical sling bag (Khaki) atlas: worn coyote/khaki nylon, Minecraft-style pixel art like the Takedown,
 * 128x128 texels written x2 (256 px). One texel = TakedownBagShape.PIXEL (.0125 blocks).
 * Run: java tools/GenerateTacticalSlingAtlas.java
 * Regions {x,y,w,h} match TacticalSlingShape materials:
 *   shell front 0,0,24,44 | back 24,0,24,44 | side 48,0,12,44 | top/bottom 60,0,24,12
 *   webbing 60,12,32,8 | strap 92,12,8,36 | buckle 100,12,16,8 | sling 116,12,12,64
 *   lower pocket 0,44,24,24 | organiser pocket with shock cord 24,44,24,16 | back panel 48,44,24,40
 *   velcro 72,44,8,8 | metal 80,44,8,8
 */
public class GenerateTacticalSlingAtlas {
    static final int KHAKI=0x9C8763,KHAKI_LIGHT=0xB09B74,KHAKI_HI=0xBFAB84,KHAKI_SHADE=0x857152,KHAKI_DARK=0x6C5B40,
            GRIME=0x5A4C36,WEB=0x8A7655,WEB_DARK=0x6E5D42,ZIP=0x3A3328,CORD=0x2E2B26,CORD_HI=0x4A463E,
            PLASTIC=0x262522,PLASTIC_LIGHT=0x3E3C37,MESH_DARK=0x2B2A27,MESH=0x46443F,MESH_LIGHT=0x5D5A53,
            METAL=0x8E9094,METAL_DARK=0x5C5E62,METAL_HI=0xB4B6BA;
    static final int[][] px=new int[128][128];

    public static void main(String[] args) throws Exception {
        String out=args.length>0?args[0]:"src/main/resources/assets/minecrafteft/textures/item/tactical_sling_atlas.png";
        for(int[] row:px) java.util.Arrays.fill(row,KHAKI);
        nylon(0,0,24,44,1,true);seams(0,0,24,44);
        nylon(24,0,24,44,2,false);nylon(48,0,12,44,3,false);sideZip(48,0,12,44);nylon(60,0,24,12,4,false);
        webbing(60,12,32,8);strap(92,12,8,36);buckle(100,12);sling(116,12);
        pocket(0,44);organiser(24,44);panel(48,44);velcro(72,44);metal(80,44);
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
    static double noise(double x,double y,int cell,int salt) {
        double fx=x/cell,fy=y/cell;
        int ix=(int)Math.floor(fx),iy=(int)Math.floor(fy);
        double tx=fx-ix,ty=fy-iy;
        tx=tx*tx*(3-2*tx);ty=ty*ty*(3-2*ty);
        double a=hash(ix,iy,salt),b=hash(ix+1,iy,salt),c=hash(ix,iy+1,salt),d=hash(ix+1,iy+1,salt);
        return (a*(1-tx)+b*tx)*(1-ty)+(c*(1-tx)+d*tx)*ty;
    }
    static void set(int x,int y,int c) { if(x>=0 && y>=0 && x<128 && y<128) px[y][x]=c; }
    /** Worn khaki nylon: weave speckle, faded light patches and darker dirt toward the bottom. */
    static int khaki(int x,int y,int h,int salt) {
        double r=hash(x,y,salt),fade=noise(x,y,6,salt+5),dirt=noise(x,y,4,salt+9);
        int c=r<.07?KHAKI_LIGHT:r>.93?KHAKI_SHADE:KHAKI;
        if(fade>.76) c=c==KHAKI_SHADE?KHAKI:KHAKI_LIGHT;
        if(fade>.90) c=KHAKI_HI;
        double low=h>0?(double)y/h:0;
        if(dirt>.84-low*.14) c=KHAKI_SHADE;
        if(dirt>.95-low*.08) c=KHAKI_DARK;
        if(r>.994) c=GRIME;
        return c;
    }
    static void nylon(int x0,int y0,int w,int h,int salt,boolean framed) {
        for(int y=0;y<h;y++) for(int x=0;x<w;x++) {
            int c=khaki(x,y,h,salt);
            if(framed && (x==0 || x==w-1)) c=KHAKI_SHADE;
            set(x0+x,y0+y,c);
        }
    }
    /** Stitch lines framing the front, a seam where the teardrop top starts. */
    static void seams(int x0,int y0,int w,int h) {
        for(int x=2;x<w-2;x++) if(x%2==0) set(x0+x,y0+12,KHAKI_DARK);
    }
    /** Main compartment zipper running up the side. */
    static void sideZip(int x0,int y0,int w,int h) {
        for(int y=0;y<h;y++) { set(x0+w/2,y0+y,y%2==0?ZIP:KHAKI_DARK); set(x0+w/2-1,y0+y,KHAKI_SHADE); }
    }
    static void webbing(int x0,int y0,int w,int h) {
        for(int y=0;y<h;y++) for(int x=0;x<w;x++) {
            int c=y==0 || y==h-1?WEB_DARK:hash(x,y,20)<.12?KHAKI_LIGHT:WEB;
            if(x%8==0) c=WEB_DARK;
            set(x0+x,y0+y,c);
        }
    }
    static void strap(int x0,int y0,int w,int h) {
        for(int y=0;y<h;y++) for(int x=0;x<w;x++) set(x0+x,y0+y,x==0 || x==w-1?WEB_DARK:y%3==0?WEB:KHAKI_SHADE);
    }
    static void buckle(int x0,int y0) {
        for(int y=0;y<8;y++) for(int x=0;x<16;x++) {
            int c=PLASTIC;
            if(y<2 || x<2) c=PLASTIC_LIGHT;
            if(y>=3 && y<=4 && x>=3 && x<=12) c=0x161614;
            set(x0+x,y0+y,c);
        }
    }
    /** Padded sling: khaki with stitched edges and quilting every eight texels. */
    static void sling(int x0,int y0) {
        for(int y=0;y<64;y++) for(int x=0;x<12;x++) {
            int c=khaki(x,y,0,30);
            if(x==1 || x==10) c=KHAKI_SHADE;
            if(x==0 || x==11) c=KHAKI_DARK;
            if(y%8==0 && x>1 && x<10) c=KHAKI_SHADE;
            set(x0+x,y0+y,c);
        }
    }
    /** Lower pocket face: zipper around the top, dirt toward the bottom. */
    static void pocket(int x0,int y0) {
        for(int y=0;y<24;y++) for(int x=0;x<24;x++) {
            int c=khaki(x,y,24,40);
            if(y==1 && x>1 && x<22) c=x%2==0?ZIP:KHAKI_DARK;
            if((x==1 || x==22) && y>1 && y<10) c=x%2==0?ZIP:KHAKI_DARK;
            set(x0+x,y0+y,c);
        }
    }
    /** Organiser pocket: shock cord laced in an X between small hooks, zipper along the top. */
    static void organiser(int x0,int y0) {
        for(int y=0;y<16;y++) for(int x=0;x<24;x++) {
            int c=khaki(x,y,16,50);
            if(y==1 && x>1 && x<22) c=x%2==0?ZIP:KHAKI_DARK;
            set(x0+x,y0+y,c);
        }
        int[][] hooks={{3,4},{20,4},{3,13},{20,13},{11,4},{12,13}};
        for(var h:hooks) {set(x0+h[0],y0+h[1],PLASTIC_LIGHT);set(x0+h[0]+1,y0+h[1],PLASTIC);}
        for(int i=0;i<=17;i++) {
            int y1=4+i*9/17,y2=13-i*9/17;
            set(x0+3+i,y0+y1,i%3==0?CORD_HI:CORD);
            set(x0+3+i,y0+y2,i%3==0?CORD_HI:CORD);
        }
    }
    /** Ventilated back panel: dark spacer mesh in a grid of air holes. */
    static void panel(int x0,int y0) {
        for(int y=0;y<40;y++) for(int x=0;x<24;x++) {
            int c=(x%3==1 && y%3==1)?MESH_DARK:hash(x,y,60)<.15?MESH_LIGHT:MESH;
            if(x==0 || x==23 || y==0 || y==39) c=KHAKI_SHADE;
            set(x0+x,y0+y,c);
        }
    }
    static void velcro(int x0,int y0) {
        for(int y=0;y<8;y++) for(int x=0;x<8;x++) set(x0+x,y0+y,(x+y)%2==0?KHAKI_SHADE:KHAKI_DARK);
    }
    static void metal(int x0,int y0) {
        for(int y=0;y<8;y++) for(int x=0;x<8;x++) set(x0+x,y0+y,x+y<5?METAL_HI:x+y>10?METAL_DARK:METAL);
    }
}
