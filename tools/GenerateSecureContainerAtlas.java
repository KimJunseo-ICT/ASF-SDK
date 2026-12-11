import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Secure container Alpha atlas: Minecraft-style pixel art like the Salewa kit, 128x128 texels written x2
 * (256 px). One texel = SecureContainerShape.PIXEL (1/64 block). Green lid over a brown base, a nod to the
 * grass block kept to worn hard-case plastic.
 * Run: java tools/GenerateSecureContainerAtlas.java
 * Regions {x,y,w,h} match SecureContainerShape materials:
 *   base front 0,0,56,26 | base back 56,0,56,26 | base side 0,26,46,26 | base bottom 0,72,56,46
 *   lid front 56,72,56,10 | lid back 56,82,56,10 | lid side 56,92,46,10 | lid top 46,26,56,46
 *   latch 112,0,8,16 (+ end 112,16,8,4) | hinge 120,0,8,16 | grip 102,26,16,8 | metal 118,26,8,8
 *   valve 102,34,12,12 | label 102,48,20,20 | rubber 122,48,6,8 | rib 122,56,6,8
 */
public class GenerateSecureContainerAtlas {
    static final int GREEN_HI=0x8EBB5B,GREEN_LIGHT=0x79A84B,GREEN=0x679640,GREEN_SHADE=0x557F35,GREEN_DARK=0x41632A,
            BROWN_HI=0x9B7651,BROWN_LIGHT=0x8A6744,BROWN=0x79593A,BROWN_SHADE=0x654A31,BROWN_DARK=0x4E3826,
            METAL_HI=0xC4C6C8,METAL=0x9A9DA1,METAL_SHADE=0x75787D,METAL_DARK=0x4F5256,
            RUBBER=0x232322,RUBBER_LIGHT=0x383836,
            LABEL=0xD23A6A,LABEL_LIGHT=0xE45C88,LABEL_DARK=0xA82A55,PAPER=0xE9E6DE,PAPER_SHADE=0xBDB9AF,INK=0x45464A;
    static final int[][] px=new int[128][128];

    public static void main(String[] args) throws Exception {
        String out=args.length>0?args[0]:"src/main/resources/assets/minecrafteft/textures/item/secure_container_atlas.png";
        for(int[] row:px) java.util.Arrays.fill(row,BROWN);
        baseWall(0,0,56,26,1,false);baseWall(56,0,56,26,2,false);baseWall(0,26,46,26,3,true);baseBottom(0,72,56,46);
        lidWall(56,72,56,10,5);lidWall(56,82,56,10,6);lidWall(56,92,46,10,7);lidTop(46,26,56,46);
        latch(112,0);hinge(120,0);grip(102,26);metal(118,26);valve(102,34);label(102,48);
        fill(122,48,6,8,(x,y)->hash(x,y,90)<.2?RUBBER_LIGHT:RUBBER);
        fill(122,56,6,8,(x,y)->x==0||x==5?GREEN_SHADE:y%3==0?GREEN_HI:GREEN_LIGHT);
        var img=new BufferedImage(256,256,BufferedImage.TYPE_INT_RGB);
        for(int y=0;y<256;y++) for(int x=0;x<256;x++) img.setRGB(x,y,px[y/2][x/2]);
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
    static void set(int x,int y,int c) { if(x>=0 && y>=0 && x<128 && y<128) px[y][x]=c; }

    /** Brown hard plastic: sparse speckle, pale scuffs and grime gathering toward the bottom. */
    static int brown(int x,int y,int h,int salt) {
        double r=hash(x,y,salt),scuff=noise(x,y,5,salt+3),dirt=noise(x,y,4,salt+7);
        int c=r<.08?BROWN_SHADE:r>.94?BROWN_LIGHT:BROWN;
        if(scuff>.80) c=BROWN_LIGHT;
        if(scuff>.92) c=BROWN_HI;
        double low=h>0?(double)y/h:0;
        if(dirt>.86-low*.18) c=BROWN_SHADE;
        if(dirt>.96-low*.10) c=BROWN_DARK;
        return c;
    }
    static int green(int x,int y,int salt) {
        double r=hash(x,y,salt),scuff=noise(x,y,5,salt+3);
        int c=r<.08?GREEN_SHADE:r>.94?GREEN_LIGHT:GREEN;
        if(scuff>.80) c=GREEN_LIGHT;
        if(scuff>.93) c=GREEN_HI;
        if(r>.995) c=GREEN_DARK;
        return c;
    }
    /**
     * Base wall, row 0 at height .40: rows 1-3 are the lip under the lid (light edge, dark seam), the rest the
     * body, darker over the last rows where the bottom rounds under. The side carries the faded diamond logo.
     */
    static void baseWall(int x0,int y0,int w,int h,int salt,boolean logo) {
        for(int y=0;y<h;y++) for(int x=0;x<w;x++) {
            int c=brown(x,y,h,salt);
            if(y<=1) c=BROWN_DARK;
            else if(y==2) c=BROWN_HI;
            else if(y==4) c=BROWN_SHADE;
            if(y>=h-3) c=y==h-1?BROWN_DARK:BROWN_SHADE;
            set(x0+x,y0+y,c);
        }
        if(logo) {
            int cx=x0+w*2/3,cy=y0+15;
            for(int dy=-4;dy<=4;dy++) for(int dx=-6;dx<=6;dx++) {
                int d=Math.abs(dx)*2+Math.abs(dy)*3;
                if(d<=12 && hash(cx+dx,cy+dy,77)>.18) set(cx+dx,cy+dy,d>=10||dy==0?BROWN_HI:0xB3967A);
            }
        }
    }
    static void baseBottom(int x0,int y0,int w,int h) {
        for(int y=0;y<h;y++) for(int x=0;x<w;x++) {
            int c=brown(x,y,0,4);
            if(x<3||y<3||x>=w-3||y>=h-3) c=BROWN_SHADE;
            set(x0+x,y0+y,c);
        }
    }
    /** Lid wall, row 0 at height .53: the crown fades into the lip band (rows 7-9) with a shaded lower edge. */
    static void lidWall(int x0,int y0,int w,int h,int salt) {
        for(int y=0;y<h;y++) for(int x=0;x<w;x++) {
            int c=green(x,y,salt);
            if(y==0) c=GREEN_HI;
            if(y==6) c=GREEN_SHADE;
            if(y==7) c=GREEN_LIGHT;
            if(y==h-1) c=hash(x,y,salt+20)<.3?GREEN_DARK:GREEN_SHADE;
            set(x0+x,y0+y,c);
        }
    }
    /** Lid top: worn green with a moulded border and recessed channels toward front and back. */
    static void lidTop(int x0,int y0,int w,int h) {
        for(int y=0;y<h;y++) for(int x=0;x<w;x++) {
            int c=green(x,y,8);
            if(x<=2||y<=2||x>=w-3||y>=h-3) c=x==0||y==0||x==w-1||y==h-1?GREEN_SHADE:GREEN_LIGHT;
            if((y==6||y==h-7) && x>5 && x<w-6) c=GREEN_SHADE;
            if((y==7||y==h-6) && x>5 && x<w-6) c=GREEN_HI;
            set(x0+x,y0+y,c);
        }
    }
    /** Draw latch: lid-green plastic, two slots near the top, a pressed release tab low down. */
    static void latch(int x0,int y0) {
        fill(x0,y0,8,16,(x,y)->{
            int c=green(x,y,30);
            if(x==0) c=GREEN_LIGHT;
            if(x==7) c=GREEN_DARK;
            if((x==2||x==5) && y>=2 && y<=5) c=GREEN_DARK;
            if(y>=11 && y<=13 && x>=1 && x<=6) c=y==11?GREEN_HI:GREEN_SHADE;
            return c;
        });
        fill(x0,y0+16,8,4,(x,y)->y==0?GREEN_HI:GREEN_SHADE);
    }
    static void hinge(int x0,int y0) {
        fill(x0,y0,8,16,(x,y)->{
            int c=x%3==0?METAL_SHADE:METAL;
            if(hash(x,y,40)<.12) c=METAL_HI;
            if(y==0||y==15) c=METAL_DARK;
            return c;
        });
    }
    static void grip(int x0,int y0) {
        fill(x0,y0,16,8,(x,y)->{
            if(y==0) return METAL_SHADE;
            if(y==7) return RUBBER;
            return (x+y)%2==0?METAL_HI:METAL;
        });
    }
    static void metal(int x0,int y0) {
        fill(x0,y0,8,8,(x,y)->x+y<4?METAL_HI:x+y>10?METAL_SHADE:METAL);
    }
    /** Pressure valve: knurled steel ring around a flat cap. */
    static void valve(int x0,int y0) {
        fill(x0,y0,12,12,(x,y)->{
            double dx=x-5.5,dy=y-5.5,d=Math.sqrt(dx*dx+dy*dy);
            if(d>4.2) return ((int)Math.round(Math.atan2(dy,dx)*6/Math.PI)&1)==0?METAL_HI:METAL_SHADE;
            if(d>3.2) return METAL_DARK;
            return dx+dy<-1?METAL_HI:METAL;
        });
    }
    // 3x5 glyphs.
    static final String[] A={"###","#.#","###","#.#","#.#"},L={"#..","#..","#..","#..","###"},
            P={"###","#.#","###","#..","#.."},H={"#.#","#.#","###","#.#","#.#"};
    /**
     * Label: a magenta-red sticker with ALPHA in white, two print lines and a pale strip with fine print at
     * the bottom. Drawn upside down because the lid-top projection flips rows (front edge = first row), so it
     * reads correctly from the case's front.
     */
    static void label(int x0,int y0) {
        int[][] l=new int[20][20];
        for(int y=0;y<20;y++) for(int x=0;x<20;x++) {
            int c=hash(x,y,60)<.15?LABEL_LIGHT:LABEL;
            if(y>=13) c=y==13?PAPER_SHADE:PAPER;
            if(x==0||x==19||y==0||y==19) c=y>=13?PAPER_SHADE:LABEL_DARK;
            l[y][x]=c;
        }
        String[][] word={A,L,P,H,A};
        for(int i=0;i<5;i++) for(int gy=0;gy<5;gy++) for(int gx=0;gx<3;gx++)
            if(word[i][gy].charAt(gx)=='#') l[2+gy][1+i*4+gx-1]=0xFFFFFF;
        for(int x=2;x<17;x++) { if(hash(x,8,61)>.25) l[8][x]=PAPER; if(x<12 && hash(x,10,62)>.3) l[10][x]=LABEL_LIGHT; }
        for(int x=14;x<18;x++) for(int y=9;y<12;y++) l[y][x]=(x+y)%2==0?PAPER:LABEL_DARK;
        for(int y=15;y<=17;y++) for(int x=2;x<18;x++) if(hash(x,y,63)>.45 && (y!=16 || x<12)) l[y][x]=INK;
        for(int y=0;y<20;y++) for(int x=0;x<20;x++) set(x0+x,y0+19-y,l[y][x]);
    }
}
