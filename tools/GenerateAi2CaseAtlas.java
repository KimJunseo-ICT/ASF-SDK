import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Replacement AI-2 case atlas: orange moulded plastic, Minecraft-style pixel art like the Salewa kit,
 * 128x128 texels written x2 (256 px). Case texel = Ai2CaseShape.PIXEL (.0085), syringe = FINE (.0045).
 * Run: java tools/GenerateAi2CaseAtlas.java
 * Regions {x,y,w,h} match Ai2CaseShape materials:
 *   case face 0,0,36,40 | back 36,0,36,40 | side 72,0,16,40 | top/bottom 88,0,36,16 | inside 0,40,36,40
 *   emboss 36,40,16,16 | lettering 52,40,28,8 | small lettering 52,48,28,8 | ruled line 80,40,24,4
 *   divider 80,44,24,8 | hinge 104,40,12,12 | white pill case 88,16,12,12 | red case 100,16,12,12
 *   teal box 112,16,12,12 | white box 88,28,12,12 | ampoule 100,28,12,12 | elastic 112,28,16,8 | foil packet 36,56,24,16
 *   barrel 0,80,24,12 | plunger 24,80,24,8 | needle 48,80,8,8 | cap 56,80,16,8 | thumb 72,80,12,12 | flange 84,80,12,8
 */
public class GenerateAi2CaseAtlas {
    static final int O_DARK=0x8F4614,O_SHADE=0xC0621A,O=0xE07A1E,O_LIGHT=0xF0973A,O_HI=0xF8B25A,
            IN_DARK=0x9A5418,IN=0xB8691F,IN_LIGHT=0xC97A2A,
            WHITE=0xE8E6DE,WHITE_SHADE=0xC9C6BC,RED=0xB82A22,RED_DARK=0x821A15,TEAL=0x2E8C8A,TEAL_DARK=0x1F6664,
            INK=0x3A3A3A,AMBER=0xC27A28,AMBER_LIGHT=0xE2A24C,STEEL=0xB9BFC4,STEEL_DARK=0x6A7076;
    static final int[][] px=new int[128][128];

    public static void main(String[] args) throws Exception {
        String out=args.length>0?args[0]:"src/main/resources/assets/minecrafteft/textures/item/ai2_case_atlas.png";
        for(int[] row:px) java.util.Arrays.fill(row,O);
        face(0,0);plain(36,0,36,40,1,true);plain(72,0,16,40,2,false);plain(88,0,36,16,3,false);inside(0,40);
        emboss(36,40);lettering(52,40,9,true);lettering(52,48,13,false);line(80,40);divider(80,44);hinge(104,40);
        pillCase(88,16,WHITE,WHITE_SHADE);pillCase(100,16,RED,RED_DARK);box(112,16,TEAL,TEAL_DARK);box(88,28,WHITE,0x3B67B0);
        ampoule(100,28);elastic(112,28);packet(36,56);
        barrel(0,80);rod(24,80);steel(48,80);cap(56,80);thumb(72,80);flange(84,80);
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
    /** Moulded plastic: faint orange-peel speckle. */
    static int plastic(int x,int y,int salt) {
        double r=hash(x,y,salt);
        return r<.035?O_LIGHT:r>.975?O_SHADE:O;
    }
    /** Lid face: lit upper-left, shaded lower-right, a moulded rim one texel in. */
    static void face(int x0,int y0) {
        for(int y=0;y<40;y++) for(int x=0;x<36;x++) {
            int c=plastic(x,y,1);
            if(x<=4 || y<=3) c=c==O?O_LIGHT:O_HI;
            if(x>=31 || y>=36) c=c==O?O_SHADE:O_DARK;
            if((x==6 || x==29) && y>5 && y<34 || (y==5 || y==34) && x>5 && x<30) c=O_SHADE;
            set(x0+x,y0+y,c);
        }
    }
    static void plain(int x0,int y0,int w,int h,int salt,boolean dark) {
        for(int y=0;y<h;y++) for(int x=0;x<w;x++) {
            int c=plastic(x,y,salt);
            if(dark) c=c==O?O_SHADE:c==O_LIGHT?O:O_DARK;
            set(x0+x,y0+y,c);
        }
    }
    static void inside(int x0,int y0) {
        for(int y=0;y<40;y++) for(int x=0;x<36;x++) {
            double r=hash(x,y,4);
            set(x0+x,y0+y,r<.1?IN_LIGHT:r>.9?IN_DARK:IN);
        }
    }
    /** Ring around the cross: light raised ring, plain field, dark inner edge. */
    static void emboss(int x0,int y0) {
        for(int y=0;y<16;y++) for(int x=0;x<16;x++) {
            double d=Math.hypot(x-7.5,y-7.5);
            int c=O_LIGHT;
            if(d>3.4 && d<4.6) c=O_HI;
            if(d>=4.6 && d<5.2) c=O_SHADE;
            if(x+y<10 && c==O_LIGHT) c=O_HI;
            set(x0+x,y0+y,c);
        }
    }
    /** Raised lettering: blurred glyph strokes (unreadable on purpose, like the Salewa label). */
    static void lettering(int x0,int y0,int glyphs,boolean big) {
        for(int y=0;y<8;y++) for(int x=0;x<28;x++) set(x0+x,y0+y,O_LIGHT);
        int top=big?2:3,bottom=big?5:4,width=28/glyphs;
        for(int g=0;g<glyphs;g++) {
            int gx=x0+1+g*width;
            for(int y=top;y<=bottom;y++) for(int x=0;x<width-1;x++)
                if(hash(g*7+x,y,big?5:6)<.55 || x==0) set(gx+x,y0+y,y==top?O_HI:O_SHADE);
        }
    }
    static void line(int x0,int y0) {
        for(int y=0;y<4;y++) for(int x=0;x<24;x++) set(x0+x,y0+y,y==0?O_HI:y==3?O_SHADE:O_LIGHT);
    }
    static void divider(int x0,int y0) {
        for(int y=0;y<8;y++) for(int x=0;x<24;x++) set(x0+x,y0+y,y<=1?IN_LIGHT:y>=6?IN_DARK:IN);
    }
    static void hinge(int x0,int y0) {
        for(int y=0;y<12;y++) for(int x=0;x<12;x++) set(x0+x,y0+y,y%4==0?O_DARK:y%4==1?O_LIGHT:O_SHADE);
    }
    /** Round pill case lid: rim and a stamped centre. */
    static void pillCase(int x0,int y0,int c0,int shade) {
        for(int y=0;y<12;y++) for(int x=0;x<12;x++) {
            double d=Math.hypot(x-5.5,y-5.5);
            int c=d>4.5?shade:c0;
            if(d<2 && c0==WHITE) c=RED;
            if(d<1.5 && c0==RED) c=WHITE;
            set(x0+x,y0+y,c);
        }
    }
    static void box(int x0,int y0,int c0,int stripe) {
        for(int y=0;y<12;y++) for(int x=0;x<12;x++) {
            int c=c0;
            if(y>=4 && y<=5) c=stripe;
            if(y>=8 && y<=9 && x>=2 && x<=9 && hash(x,y,7)<.6) c=INK;
            if(x==0 || y==0) c=c==c0?WHITE:c;
            if(x==11 || y==11) c=c0==WHITE?WHITE_SHADE:stripe;
            set(x0+x,y0+y,c);
        }
    }
    static void ampoule(int x0,int y0) {
        for(int y=0;y<12;y++) for(int x=0;x<12;x++) set(x0+x,y0+y,y<=3?AMBER_LIGHT:x%4==0?0xA8661E:AMBER);
    }
    static void elastic(int x0,int y0) {
        for(int y=0;y<8;y++) for(int x=0;x<16;x++) set(x0+x,y0+y,x%2==0?0x2A2B30:0x3A3B40);
    }
    /** Foil packet: silver with a printed white panel and a red stripe. */
    static void packet(int x0,int y0) {
        for(int y=0;y<16;y++) for(int x=0;x<24;x++) {
            int c=hash(x,y,8)<.2?0xA9ADB1:0xC2C5C8;
            if(y<=1 || y>=14) c=x%2==0?0x9A9EA2:0xD0D3D6;
            if(y>=4 && y<=10 && x>=4 && x<=19) c=WHITE;
            if(y==5 && x>=4 && x<=19) c=RED;
            if((y==7 || y==9) && x>=6 && x<=17 && hash(x,y,9)>.3) c=INK;
            set(x0+x,y0+y,c);
        }
    }
    /** Clear barrel over the dose: pale glass with graduation ticks and a red label band. */
    static void barrel(int x0,int y0) {
        for(int y=0;y<12;y++) for(int x=0;x<24;x++) {
            int c=y<=2?0xF2F4F4:y>=9?0xAEB6BA:0xD4DADC;
            if(x%3==0 && y>=3 && y<=5) c=INK;
            if(x>=14 && x<=19) c=y<=2?0xD04536:RED;
            set(x0+x,y0+y,c);
        }
    }
    static void rod(int x0,int y0) {
        for(int y=0;y<8;y++) for(int x=0;x<24;x++) set(x0+x,y0+y,y<=1?0xF4F2EC:y>=6?0xBDBAB0:WHITE);
    }
    static void steel(int x0,int y0) {
        for(int y=0;y<8;y++) for(int x=0;x<8;x++) set(x0+x,y0+y,y<=2?STEEL:STEEL_DARK);
    }
    static void cap(int x0,int y0) {
        for(int y=0;y<8;y++) for(int x=0;x<16;x++) set(x0+x,y0+y,y<=1?0x4FA24A:y>=6?0x2C6A29:0x3D8838);
    }
    static void thumb(int x0,int y0) {
        for(int y=0;y<12;y++) for(int x=0;x<12;x++) set(x0+x,y0+y,(x+y)<8?0xD04536:Math.hypot(x-5.5,y-5.5)>5?RED_DARK:RED);
    }
    static void flange(int x0,int y0) {
        for(int y=0;y<8;y++) for(int x=0;x<12;x++) set(x0+x,y0+y,y<=1?0xF2F4F4:0xC9CED0);
    }
}
