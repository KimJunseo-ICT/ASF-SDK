import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Large special weapon case atlas: Salewa-style pixel art, 512x512 texels written x1. One texel =
 * LargeWeaponCaseShape.PIXEL (1/64 block). Same white/gold/black skin as the small special case
 * (GenerateCommonWeaponCaseAtlas ... white).
 * Run: java tools/GenerateLargeWeaponCaseAtlas.java [out.png]
 * Regions {x,y,w,h} match LargeWeaponCaseShape materials. Shell regions are projected in model space:
 * u = 88 + x*64 on +Z faces, u = 88 - x*64 on the front (-Z) faces; rows count down from the material top.
 *   base back 0,0,176,52 | base front 0,52,176,52 | base under/rim 0,104,176,104
 *   lid back 0,208,176,20 | lid front 0,228,176,20 | lid top 0,248,176,104
 *   foam 0,352,176,104 | inner wall 0,456,176,40 | base ends 176,0,104,52 | lid ends 176,52,104,20
 *   cap front/back 280,0,16,56 | cap ends 296,0,108,56 | cap top 404,0,20,108 | grip band 424,0,24,108
 *   latch 448,0,10,18 (+ side 458,0,8,18, top 448,18,10,6) | badge 448,40,18,14
 *   hardware 472,0,16,16 | metal 488,0,8,8 | rubber 496,0,8,8 | handle 472,16,32,12
 */
public class GenerateLargeWeaponCaseAtlas {
    static final int HI=0xFAFAF7,LIGHT=0xEEEEEA,BASE=0xE2E2DD,SHADE=0xCFCFC9,DARK=0xB4B4AE,DEEP=0x96968F,
            GOLD_HI=0xF2D37A,GOLD=0xD4AA3E,GOLD_SHADE=0xA9822A,
            A_HI=0x44464B,A_LIGHT=0x35373B,A_BASE=0x292A2E,A_SHADE=0x202124,A_DARK=0x18191B,A_DEEP=0x101112,
            L_HI=0xF4DB8C,L_LIGHT=0xE2BE5C,L_BASE=0xCDA443,L_SHADE=0xAD8732,L_DARK=0x8A6A26,L_DEEP=0x5E481A,
            FOAM=0x202124,FOAM_DARK=0x141517,FOAM_LIGHT=0x2A2B2F,
            METAL_HI=0xC4C6C8,METAL=0x9A9DA1,METAL_SHADE=0x6E7176;
    static final float[] LATCH_X={-.95F,-.33F,.33F,.95F};
    static final int[][] px=new int[512][512];

    public static void main(String[] args) throws Exception {
        String out=args.length>0?args[0]:"src/main/resources/assets/minecrafteft/textures/block/large_weapon_case_atlas.png";
        for(int[] row:px) java.util.Arrays.fill(row,BASE);
        fill(0,0,176,52,(x,y)->edge(plastic(x,y,1),y,51));
        // Base front: gold line at y ~ .62, lid front: gold line at y ~ .94.
        fill(0,52,176,52,(x,y)->stripe(edge(plastic(x,y,2),y,51),x,y,11));
        fill(0,104,176,104,(x,y)->shade(plastic(x,y,3)));
        fill(0,208,176,20,(x,y)->plastic(x,y,4));
        fill(0,228,176,20,(x,y)->stripe(plastic(x,y,5),x,y,10));
        lidTop(0,248);
        foam(0,352,176,104);
        fill(0,456,176,40,(x,y)->hash(x,y,9)<.15?DEEP:DARK);
        fill(176,0,104,52,(x,y)->edge(plastic(x,y,10),y,51));
        fill(176,52,104,20,(x,y)->plastic(x,y,13));
        fill(280,0,16,56,(x,y)->x<1||x>14||y<1?A_LIGHT:accent(plastic(x,y,11)));
        capEnd(296,0,108,56);
        fill(404,0,20,108,(x,y)->x<2||x>17||y<2||y>105?A_LIGHT:accent(plastic(x,y,14)));
        fill(424,0,24,108,(x,y)->x==0||x==23?A_DEEP:((x+y)%4==0||(x-y+128)%4==0)?A_DEEP:A_DARK);
        fill(448,0,10,18,(x,y)->x==0||x==9?L_DARK:y==0?L_HI:y>=7&&y<=9&&x>=2&&x<=7?L_DEEP:x<2?L_LIGHT:L_BASE);
        fill(458,0,8,18,(x,y)->y==0?L_HI:L_SHADE);
        fill(448,18,10,6,(x,y)->x==0||x==9?L_SHADE:L_LIGHT);
        badge(448,40);
        fill(472,0,16,16,(x,y)->x==0||y==0?A_LIGHT:x==15||y==15?A_DEEP:hash(x,y,20)<.2?A_SHADE:A_DARK);
        fill(488,0,8,8,(x,y)->y<2?METAL_HI:y>5?METAL_SHADE:METAL);
        fill(496,0,8,8,(x,y)->hash(x,y,21)<.2?A_DARK:A_DEEP);
        fill(472,16,32,12,(x,y)->x%3==0?A_DEEP:y<3?A_LIGHT:A_SHADE);
        var img=new BufferedImage(512,512,BufferedImage.TYPE_INT_RGB);
        for(int y=0;y<512;y++) for(int x=0;x<512;x++) img.setRGB(x,y,px[y][x]);
        javax.imageio.ImageIO.write(img,"png",new File(out));
        System.out.println("Wrote "+new File(out).getAbsolutePath());
    }
    interface Paint { int at(int x,int y); }
    static void fill(int x0,int y0,int w,int h,Paint p) { for(int y=0;y<h;y++) for(int x=0;x<w;x++) set(x0+x,y0+y,p.at(x,y)); }
    static void set(int x,int y,int c) { if(x>=0 && y>=0 && x<512 && y<512) px[y][x]=c; }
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
    static int plastic(int x,int y,int salt) {
        double r=hash(x,y,salt),scuff=noise(x,y,6,salt+3);
        int c=r<.12?SHADE:r>.92?LIGHT:BASE;
        if(scuff>.93 && r>.5) c=LIGHT;
        return c;
    }
    static int accent(int c) { return c==HI?A_HI:c==LIGHT?A_LIGHT:c==BASE?A_BASE:c==SHADE?A_SHADE:c==DARK?A_DARK:c==DEEP?A_DEEP:c; }
    static int shade(int c) { return c==LIGHT||c==HI?BASE:c==BASE?SHADE:DARK; }
    static int edge(int c,int y,int h) { return y==0?HI:y>=h-3?shade(c):c; }
    /** Two-row gold line on a front face, broken by the latch housings and the centre handle/badge. */
    static int stripe(int c,int u,int row,int at) {
        if(row!=at && row!=at+1) return c;
        float x=(88-u-.5F)/64F;
        if(Math.abs(x)<.30F || Math.abs(x)>1.17F) return c;
        for(float lx:LATCH_X) if(Math.abs(x-lx)<.125F) return c;
        return row==at?GOLD_HI:hash(u,row,30)<.15?GOLD_SHADE:GOLD;
    }
    static void lidTop(int x0,int y0) {
        fill(x0,y0,176,104,(x,y)->plastic(x,y,6));
        // Moulded maker's mark on the left panel: blocky raised strokes, deliberately unreadable.
        for(int y=42;y<62;y++) for(int x=14;x<30;x++) {
            boolean stroke=(y%4<2 && x%3!=2) || (x==14 || x==29);
            if(stroke) set(x0+x,y0+y,(y%4==0)?HI:LIGHT);
        }
    }
    static void foam(int x0,int y0,int w,int h) {
        fill(x0,y0,w,h,(x,y)->{
            int cx=x%4,cy=y%4;
            if(cx==0||cy==0) return FOAM_DARK;
            if(cx==1&&cy==1) return FOAM_LIGHT;
            return hash(x,y,40)<.1?FOAM_DARK:FOAM;
        });
    }
    static void capEnd(int x0,int y0,int w,int h) {
        fill(x0,y0,w,h,(x,y)->{
            if(x<3||x>=w-3||y<4||y>=h-4) return x<1||y<5?A_LIGHT:accent(plastic(x,y,12));
            return ((x+y)%3==0)?A_DARK:A_SHADE;
        });
    }
    static void badge(int x0,int y0) {
        fill(x0,y0,18,14,(x,y)->x==0||x==17||y==0||y==13?A_LIGHT:A_DEEP);
        for(int x=3;x<15;x++) for(int y=5;y<9;y++) {
            boolean letter=(x%4!=2) && !(y==6 && x%4==0) && !(y==7 && x%8==5);
            if(letter) set(x0+x,y0+y,y==5?GOLD_HI:0xC29C3E);
        }
    }
}
