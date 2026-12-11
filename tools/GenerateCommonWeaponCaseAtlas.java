import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Common weapon case (Case_M01) atlas: Salewa-style pixel art, 256x256 texels written x2 (512 px).
 * One texel = CommonWeaponCaseShape.PIXEL (1/64 block). Black textured polymer with orange accent lines.
 * Run: java tools/GenerateCommonWeaponCaseAtlas.java [out.png] [white]
 * "white" writes the special weapon case (Case_M02) skin on the same layout: white shell, gold stripe and latches,
 * black end caps, grip bands, handle, hinges and badge.
 * Regions {x,y,w,h} match CommonWeaponCaseShape materials. Shell regions are projected in model space:
 * u = 56 + x*64 on +Z faces, u = 56 - x*64 on the front (-Z) faces; rows count down from the material top.
 *   base back 0,0,112,20 | base front 0,20,112,20 | base under/rim 0,40,112,56
 *   lid back 0,96,112,8 | lid front 0,104,112,8 | lid top 0,112,112,56
 *   foam 0,168,104,48 | inner wall 0,216,104,24
 *   base ends 112,0,56,20 | cap front/back 112,20,56,26 | cap ends 112,46,56,26 | lid ends 112,72,56,8
 *   cap top 168,0,24,56 | grip band 192,0,32,56 | handle 168,56,32,12 | badge 168,68,32,10
 *   latch 224,0,12,20 (+ side 236,0,8,20, top 224,20,12,6) | hardware 224,32,16,16 | metal 240,32,8,8 | rubber 248,32,8,8
 */
public class GenerateCommonWeaponCaseAtlas {
    // Shell palette (walls, lid, inner faces). Accent (A_) and latch (L_) palettes follow it on the black case.
    static int HI=0x51545B,LIGHT=0x404349,BASE=0x34363B,SHADE=0x2A2C30,DARK=0x1F2023,DEEP=0x151618,
            ORANGE_HI=0xF5A24A,ORANGE=0xE5801F,ORANGE_SHADE=0xB5621A;
    static int A_HI=HI,A_LIGHT=LIGHT,A_BASE=BASE,A_SHADE=SHADE,A_DARK=DARK,A_DEEP=DEEP,
            L_HI=HI,L_LIGHT=LIGHT,L_BASE=BASE,L_SHADE=SHADE,L_DARK=DARK,L_DEEP=DEEP,BADGE_HI=0xD9DADC,BADGE_LO=0xA9ABAF;
    static final int
            FOAM=0x202124,FOAM_DARK=0x141517,FOAM_LIGHT=0x2A2B2F,
            METAL_HI=0xC4C6C8,METAL=0x9A9DA1,METAL_SHADE=0x6E7176;
    static final float[] LATCH_X={-.62F,-.19F,.19F,.62F};
    static final int[][] px=new int[256][256];

    public static void main(String[] args) throws Exception {
        boolean white=args.length>1 && args[1].equals("white");
        String out=args.length>0?args[0]:"src/main/resources/assets/minecrafteft/textures/block/common_weapon_case_atlas.png";
        if(white) {
            HI=0xFAFAF7;LIGHT=0xEEEEEA;BASE=0xE2E2DD;SHADE=0xCFCFC9;DARK=0xB4B4AE;DEEP=0x96968F;
            ORANGE_HI=0xF2D37A;ORANGE=0xD4AA3E;ORANGE_SHADE=0xA9822A;
            A_HI=0x44464B;A_LIGHT=0x35373B;A_BASE=0x292A2E;A_SHADE=0x202124;A_DARK=0x18191B;A_DEEP=0x101112;
            L_HI=0xF4DB8C;L_LIGHT=0xE2BE5C;L_BASE=0xCDA443;L_SHADE=0xAD8732;L_DARK=0x8A6A26;L_DEEP=0x5E481A;
            BADGE_HI=0xF2D37A;BADGE_LO=0xC29C3E;
        }
        for(int[] row:px) java.util.Arrays.fill(row,BASE);
        fill(0,0,112,20,(x,y)->edge(plastic(x,y,1),y,20));
        fill(0,20,112,20,(x,y)->stripe(edge(plastic(x,y,2),y,20),x,y,4));
        fill(0,40,112,56,(x,y)->shade(plastic(x,y,3)));
        fill(0,96,112,8,(x,y)->plastic(x,y,4));
        fill(0,104,112,8,(x,y)->stripe(plastic(x,y,5),x,y,4));
        lidTop(0,112);
        foam(0,168,104,48);
        fill(0,216,104,24,(x,y)->hash(x,y,9)<.15?DEEP:DARK);
        fill(112,0,56,20,(x,y)->plastic(x,y,10));
        fill(112,20,56,26,(x,y)->x<1||x>54||y<1?A_LIGHT:accent(plastic(x,y,11)));
        capEnd(112,46,56,26);
        fill(112,72,56,8,(x,y)->plastic(x,y,13));
        fill(168,0,24,56,(x,y)->x<2||x>21||y<2||y>53?A_LIGHT:accent(plastic(x,y,14)));
        fill(192,0,32,56,(x,y)->x==0||x==31?A_DEEP:((x+y)%4==0||(x-y+64)%4==0)?A_DEEP:A_DARK);
        fill(168,56,32,12,(x,y)->x%3==0?A_DEEP:y<3?A_LIGHT:A_SHADE);
        badge(168,68);
        fill(224,0,12,20,(x,y)->x==0||x==11?L_DARK:y==0?L_HI:y>=8&&y<=10&&x>=3&&x<=8?L_DEEP:x<2?L_LIGHT:L_BASE);
        fill(236,0,8,20,(x,y)->y==0?L_HI:L_SHADE);
        fill(224,20,12,6,(x,y)->x==0||x==11?L_SHADE:L_LIGHT);
        fill(224,32,16,16,(x,y)->x==0||y==0?A_LIGHT:x==15||y==15?A_DEEP:hash(x,y,20)<.2?A_SHADE:A_DARK);
        fill(240,32,8,8,(x,y)->y<2?METAL_HI:y>5?METAL_SHADE:METAL);
        fill(248,32,8,8,(x,y)->hash(x,y,21)<.2?A_DARK:A_DEEP);
        var img=new BufferedImage(512,512,BufferedImage.TYPE_INT_RGB);
        for(int y=0;y<512;y++) for(int x=0;x<512;x++) img.setRGB(x,y,px[y/2][x/2]);
        javax.imageio.ImageIO.write(img,"png",new File(out));
        System.out.println("Wrote "+new File(out).getAbsolutePath());
    }
    interface Paint { int at(int x,int y); }
    static void fill(int x0,int y0,int w,int h,Paint p) { for(int y=0;y<h;y++) for(int x=0;x<w;x++) set(x0+x,y0+y,p.at(x,y)); }
    static void set(int x,int y,int c) { if(x>=0 && y>=0 && x<256 && y<256) px[y][x]=c; }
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
    /** Pebbled black polymer with a few scuffs. */
    static int plastic(int x,int y,int salt) {
        double r=hash(x,y,salt),scuff=noise(x,y,6,salt+3);
        int c=r<.12?SHADE:r>.92?LIGHT:BASE;
        if(scuff>.93 && r>.5) c=LIGHT;
        return c;
    }
    /** Maps a shell colour onto the accent (black) palette. */
    static int accent(int c) { return c==HI?A_HI:c==LIGHT?A_LIGHT:c==BASE?A_BASE:c==SHADE?A_SHADE:c==DARK?A_DARK:c==DEEP?A_DEEP:c; }
    static int shade(int c) { return c==LIGHT||c==HI?BASE:c==BASE?SHADE:DARK; }
    /** Lighter top row and darker bottom rows on the shell walls. */
    static int edge(int c,int y,int h) { return y==0?HI:y>=h-3?shade(c):c; }
    /** Orange accent line on a front face, broken by the latch housings and the centre handle/badge. */
    static int stripe(int c,int u,int row,int at) {
        if(row!=at && row!=at+1) return c;
        float x=(56-u-.5F)/64F;
        if(Math.abs(x)<.21F || Math.abs(x)>.76F) return c;
        for(float lx:LATCH_X) if(Math.abs(x-lx)<.085F) return c;
        return row==at?ORANGE_HI:hash(u,row,30)<.15?ORANGE_SHADE:ORANGE;
    }
    static void lidTop(int x0,int y0) {
        fill(x0,y0,112,56,(x,y)->plastic(x,y,6));
        // Moulded maker's mark at the left end: blocky raised strokes, deliberately unreadable.
        for(int y=20;y<36;y++) for(int x=8;x<20;x++) {
            boolean stroke=(y%4<2 && x%3!=2) || (x==8 || x==19);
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
            if(x<2||x>=w-2||y<3||y>=h-3) return x<1||y<4?A_LIGHT:accent(plastic(x,y,12));
            // Recessed pad with a moulded grid, like the reference bumper ends.
            return ((x+y)%3==0)?A_DARK:A_SHADE;
        });
    }
    static void badge(int x0,int y0) {
        fill(x0,y0,32,10,(x,y)->x==0||x==31||y==0||y==9?A_LIGHT:A_DEEP);
        // Plain white wordmark blocks, kept illegible.
        for(int x=6;x<26;x++) for(int y=3;y<7;y++) {
            boolean letter=(x%4!=1) && !(y==4 && x%4==3) && !(y==5 && x%8==6);
            if(letter) set(x0+x,y0+y,y==3?BADGE_HI:BADGE_LO);
        }
    }
}
