import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Salewa first aid kit atlas: Minecraft-style pixel art, 128x128 texels written x2 (256 px) so
 * every texel stays a crisp block. One texel is .3/32 model units (SalewaKitModel.PIXEL).
 * Run: java tools/GenerateSalewaAtlas.java
 * Regions {x,y,w,h} in texels match SalewaKitModel materials:
 *   body front 0,0,32,56 | back 32,0,32,56 | side 64,0,16,56 | bottom 80,0,32,16
 *   roll 0,56,40,16 / 40,56,10,16 / 50,56,40,10 | strap 90,56 | buckle 106,56 (16x16)
 *   collar 0,76,40,16 / 40,76,10,16 | lining 50,76,40,16 | gauze 90,76,16,24
 *   pack 106,76,16,24 + top 106,100,16,16 | bandage 0,100,16,16 / 16,100,16,16
 */
public class GenerateSalewaAtlas {
    static final int RED_DARK=0x6E1F1D,RED_SHADE=0x8E2A27,RED=0xAA3530,RED_LIGHT=0xBF443B,RED_SHINE=0xD0574A;
    static final int INK=0xE9DFD9,INK_WORN=0xC98D84,WEB_DARK=0x1F2024,WEB=0x2F3136,WEB_LIGHT=0x41444B,
            PLASTIC_DARK=0x121315,PLASTIC=0x1D1E21,PLASTIC_LIGHT=0x2E3034,
            GAUZE=0xEEEDE6,GAUZE_SHADE=0xD3D1C6,GAUZE_EDGE=0xAEAC9F,PACK=0xC9D3DA,PACK_SHADE=0xA9B5BE;
    static final int[][] px=new int[128][128];

    public static void main(String[] args) throws Exception {
        String out=args.length>0?args[0]:"src/main/resources/assets/minecrafteft/textures/item/salewa_atlas.png";
        for(int[] row:px) java.util.Arrays.fill(row,RED_DARK);
        front(0,0);
        back(32,0);
        side(64,0);
        bottom(80,0);
        folds(0,56,40,16);folds(40,56,10,16);rollTop(50,56,40,10);
        webbing(90,56);
        plastic(106,56);
        collar(0,76,40,16);collar(40,76,10,16);
        lining(50,76,40,16);
        gauze(90,76,16,24);
        pack(106,76,16,24);packTop(106,100);
        bandage(0,100,true);bandage(16,100,false);
        syringe();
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

    /** Coated nylon: base red, sparse speckles, soft vertical fold highlights. */
    static int cloth(int x,int y,int salt) {
        double r=hash(x,y,salt);
        if(r<.07) return RED_SHADE;
        if(r>.95) return RED_LIGHT;
        return RED;
    }
    /** Shared wall treatment for front, back and side: neck pinch, creases and the bottom welt. */
    static int wall(int x,int y,int w,int salt) {
        int c=cloth(x,y,salt);
        // Puckered neck under the roll (rows 0-6 are the narrowing top of the bag).
        if(y<=5) c=(x+y)%4==0?RED_DARK:(y<3?RED_SHADE:c);
        if(y==6 && x%3!=2) c=RED_SHADE;
        // Bottom welt seam and the folded gusset below it.
        if(y==50) c=RED_LIGHT;
        if(y==51) c=RED_SHADE;
        if(y>=53) c=y>=55?RED_DARK:RED_SHADE;
        if(x==0 || x==w-1) c=RED_SHADE;
        return c;
    }
    static void front(int x0,int y0) {
        for(int y=0;y<56;y++) for(int x=0;x<32;x++) {
            int c=wall(x,y,32,1);
            if(y>6 && y<50) {
                if(x==7 || x==8) c=hash(x,y,11)<.25?RED:RED_LIGHT;
                if(x==25 && hash(x,y,12)<.5) c=RED_LIGHT;
                if((x+y*2==62 || x-y==-27) && x>2 && x<29) c=RED_SHADE;
                if(x+y*2==63 && x>2 && x<29) c=RED_LIGHT;
            }
            set(x0+x,y0+y,c);
        }
        // Circle and cross emblem; one texel ring with a solid cross, slightly worn.
        int cx=16,cy=14;
        for(int y=cy-7;y<=cy+7;y++) for(int x=cx-7;x<=cx+7;x++) {
            double d=Math.hypot(x-cx+.5,y-cy+.5);
            boolean ring=d>=5.4 && d<=6.9;
            boolean cross=(Math.abs(x-cx+.5)<1.6 && Math.abs(y-cy+.5)<3.7) || (Math.abs(y-cy+.5)<1.6 && Math.abs(x-cx+.5)<3.7);
            if(ring || cross) set(x0+x,y0+y,hash(x,y,9)<.16?INK_WORN:INK);
        }
        // Three label lines, unreadable blocks: two bold lines and a thin third one.
        line(x0,y0,24,8,24,new int[]{3,2,4,3,3},2);
        line(x0,y0,27,4,28,new int[]{4,4,2,5,3},2);
        line(x0,y0,30,6,26,new int[]{9,7,3},1);
    }
    static void line(int x0,int y0,int y,int start,int end,int[] words,int height) {
        int x=start,w=0;
        while(x<end) {
            int len=Math.min(words[w++%words.length],end-x);
            for(int i=0;i<len;i++) for(int k=0;k<height;k++) {
                double r=hash(x+i,y+k,5);
                if(r<.14) continue;
                set(x0+x+i,y0+y+k,r<.42?INK_WORN:INK);
            }
            x+=len+1;
        }
    }
    static void back(int x0,int y0) {
        for(int y=0;y<56;y++) for(int x=0;x<32;x++) {
            int c=wall(x,y,32,2);
            if(y>6 && y<50) {
                // Crumpled back: a few broad soft dents.
                if((x-10)*(x-10)/30.0+(y-22)*(y-22)/12.0<1 && hash(x,y,21)<.6) c=RED_SHADE;
                if((x-21)*(x-21)/26.0+(y-36)*(y-36)/10.0<1 && hash(x,y,22)<.6) c=RED_SHADE;
                if((x-19)*(x-19)/20.0+(y-17)*(y-17)/6.0<1 && hash(x,y,23)<.5) c=RED_LIGHT;
            }
            set(x0+x,y0+y,c);
        }
    }
    static void side(int x0,int y0) {
        for(int y=0;y<56;y++) for(int x=0;x<16;x++) {
            int c=wall(x,y,16,3);
            if(y>6 && y<50 && (x==7 || x==8) && hash(x,y,31)<.45) c=RED_SHADE;
            set(x0+x,y0+y,c);
        }
    }
    static void bottom(int x0,int y0) {
        for(int y=0;y<16;y++) for(int x=0;x<32;x++) {
            int c=hash(x,y,4)<.3?RED_SHADE:RED_DARK;
            if(y==0 || y==15 || x==0 || x==31) c=RED_SHADE;
            set(x0+x,y0+y,c);
        }
    }
    /** Rolled top seen from the front: tight bands with a lit crest on each fold. */
    static void folds(int x0,int y0,int w,int h) {
        for(int y=0;y<h;y++) for(int x=0;x<w;x++) {
            int band=y%3;
            int c=band==0?RED_LIGHT:band==1?RED:RED_SHADE;
            if(band==0 && hash(x,y,3)<.2) c=RED_SHINE;
            if(hash(x,y,30)<.06) c=RED_DARK;
            set(x0+x,y0+y,c);
        }
    }
    static void rollTop(int x0,int y0,int w,int h) {
        for(int y=0;y<h;y++) for(int x=0;x<w;x++)
            set(x0+x,y0+y,(x+y)%5==0?RED_SHADE:hash(x,y,33)<.15?RED_LIGHT:RED);
    }
    static void webbing(int x0,int y0) {
        for(int y=0;y<16;y++) for(int x=0;x<16;x++) {
            int c=(x+y)%3==0?WEB_LIGHT:WEB;
            if(y%8==0) c=WEB_DARK;
            set(x0+x,y0+y,c);
        }
    }
    static void plastic(int x0,int y0) {
        for(int y=0;y<16;y++) for(int x=0;x<16;x++) {
            int c=PLASTIC;
            if(y==0 || x==0) c=PLASTIC_LIGHT;
            if(y==15 || x==15) c=PLASTIC_DARK;
            if((x==7 || x==8) && y>3 && y<12) c=PLASTIC_DARK;
            set(x0+x,y0+y,c);
        }
    }
    /** Unrolled top: still creased from the folds. */
    static void collar(int x0,int y0,int w,int h) {
        for(int y=0;y<h;y++) for(int x=0;x<w;x++) {
            int c=cloth(x,y,6);
            if(y%4==1) c=RED_SHADE;
            if(y%4==2 && hash(x,y,7)<.4) c=RED_LIGHT;
            if(y==0) c=RED_LIGHT;
            set(x0+x,y0+y,c);
        }
    }
    static void lining(int x0,int y0,int w,int h) {
        for(int y=0;y<h;y++) for(int x=0;x<w;x++)
            set(x0+x,y0+y,x%6==0 || y%6==0?RED_DARK:hash(x,y,4)<.25?RED:RED_SHADE);
    }
    static void gauze(int x0,int y0,int w,int h) {
        for(int y=0;y<h;y++) for(int x=0;x<w;x++) {
            int c=hash(x,y,8)<.15?GAUZE_SHADE:GAUZE;
            if(y<2 || y>=h-2) c=(x%2==0)?GAUZE_EDGE:GAUZE_SHADE;  // crimped seal
            if(x==0 || x==w-1) c=GAUZE_EDGE;
            set(x0+x,y0+y,c);
        }
    }
    static void pack(int x0,int y0,int w,int h) {
        for(int y=0;y<h;y++) for(int x=0;x<w;x++) {
            int c=hash(x,y,40)<.12?PACK_SHADE:PACK;
            if(y<2) c=(x%2==0)?PACK_SHADE:GAUZE_EDGE;
            if(x==0 || x==w-1) c=PACK_SHADE;
            set(x0+x,y0+y,c);
        }
        for(int i=-2;i<=2;i++) for(int k=0;k<2;k++) { set(x0+7+k,y0+8+i,RED); set(x0+7+i+(i>=0?1:0),y0+8+k-1+1,RED); }
    }
    static void packTop(int x0,int y0) {
        for(int y=0;y<16;y++) for(int x=0;x<16;x++)
            set(x0+x,y0+y,(x+y)%2==0?PACK_SHADE:GAUZE_EDGE);
    }
    /**
     * Syringe parts (SalewaSyringeModel, finer texel): barrel 32,100,32,8 + end 64,100,8,8 |
     * plunger 72,100,16,8 | cap 88,100,16,8 | needle 32,108,16,4 | hub and flange 48,108,16,8.
     */
    static void syringe() {
        int clear=0xDDE7EB,clearShade=0xBFCCD2,tick=0x4E555B,liquid=0xE8D9A8;
        for(int y=0;y<8;y++) for(int x=0;x<32;x++) {
            int c=y==0||y==7?clearShade:clear;
            // Medicine fills the needle end of the barrel; graduation ticks along one side.
            if(x<14 && y>1 && y<6) c=liquid;
            if(y<=2 && x>2 && x<29 && x%3==0) c=tick;
            if(y==3 && x>2 && x<29 && x%6==0) c=tick;
            set(32+x,100+y,c);
        }
        for(int y=0;y<8;y++) for(int x=0;x<8;x++) set(64+x,100+y,(x+y)%3==0?clearShade:clear);
        for(int y=0;y<8;y++) for(int x=0;x<16;x++) {
            int c=x>=12?0xF2F2EE:(y==0||y==7?0xB7BCC0:0xD9DDE0);
            if(x>=12 && (y==0||y==7)) c=0xC9CCCF;
            set(72+x,100+y,c);
        }
        for(int y=0;y<8;y++) for(int x=0;x<16;x++) {
            int c=y==0||y==7?0xA8331C:(x%5==0?0xC23F22:0xDD5230);
            if(x>=12) c=y%2==0?0xA8331C:0xC23F22;   // ribbed collar end
            set(88+x,100+y,c);
        }
        for(int y=0;y<4;y++) for(int x=0;x<16;x++) set(32+x,108+y,y==1?0xD6DADF:0x9AA0A6);
        for(int y=0;y<8;y++) for(int x=0;x<16;x++) set(48+x,108+y,y==0||x==0?0xF6F6F2:(x+y)%4==0?0xCDD1D4:0xE6E8E8);
    }
    static void bandage(int x0,int y0,boolean side) {
        for(int y=0;y<16;y++) for(int x=0;x<16;x++) {
            int c=GAUZE;
            if(side) { if(y%3==0) c=GAUZE_SHADE; }
            else {
                double d=Math.hypot(x-7.5,y-7.5);
                c=d<2.5?GAUZE_EDGE:((int)d)%2==0?GAUZE_SHADE:GAUZE;
            }
            set(x0+x,y0+y,c);
        }
    }
}
