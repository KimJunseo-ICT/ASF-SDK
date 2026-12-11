import java.awt.image.BufferedImage;
import java.io.File;

/**
 * New IFAK pouch atlas: digital woodland camo, Minecraft-style pixel art like the Salewa and AFAK kits,
 * 128x128 texels written x2 (256 px). Pouch texel = IfakPouchShape.PIXEL (.0085), tools use FINE (.0045).
 * Run: java tools/GenerateIfakPouchAtlas.java
 * Regions {x,y,w,h} match IfakPouchShape materials:
 *   shell front 0,0,32,36 | back 32,0,32,36 | side 64,0,16,36 | top/bottom 80,0,32,16 | lining 0,72,32,32
 *   back panel 96,72,32,36 | webbing 0,36,32,8 | strap 120,28,8,36 | zipper 80,16,32,8 | IFAK tab 0,104,28,16 + plain top 0,120,28,8 (fine texels)
 *   cross patch 112,16,12,12 (rim 32,36,4,8) | elastic 112,0,16,8 | snap 112,8,8,8 | zip pull 120,8,8,8
 *   tourniquet 0,48,16,24 | windlass rod 64,36,16,8 | red tab 80,36,8,8 | gauze 16,48,16,20
 *   bandage 32,48,16,24 | tape roll 48,48,20,20 | gloves 68,48,16,12 | airway 88,36,12,12
 */
public class GenerateIfakPouchAtlas {
    // Digital woodland: olive-brown base, brown, dark green and near-black blocks, a few sand flecks.
    static final int BASE=0x4E4A38,BROWN=0x5C4934,GREEN=0x3E4531,DARK=0x2B2A21,SAND=0x6B6450,SHADE=0x403D2F,
            WEB_DARK=0x262620,WEB=0x34342C,WEB_LIGHT=0x44443A,ZIP_DARK=0x15161A,ZIP=0x2A2B30,ZIP_LIGHT=0x3E4046,
            RED=0x9C1C1A,RED_DARK=0x6E1412,WHITE=0xDCDCD4,INK=0x26272A;
    static final int[][] px=new int[128][128];

    public static void main(String[] args) throws Exception {
        String out=args.length>0?args[0]:"src/main/resources/assets/minecrafteft/textures/item/ifak_pouch_atlas.png";
        for(int[] row:px) java.util.Arrays.fill(row,BASE);
        front(0,0);back(32,0);side(64,0);ends(80,0);lining(0,72);panel(96,72);
        webbing(0,36);strap(120,28);zipper(80,16);label(0,104);patch(112,16);rim(32,36);
        elastic(112,0);snap(112,8);pull(120,8);
        tourniquet(0,48);rod(64,36);tab(80,36);gauze(16,48);bandage(32,48);tape(48,48);gloves(68,48);airway(88,36);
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
     * Digital camo: colour picked per 2x2 block from layered block noise, so blobs read as pixel clusters;
     * single-texel fibre specks keep it fabric-like.
     */
    static int camo(int x,int y,int salt) {
        int bx=x/2,by=y/2;
        double big=(hash(bx/3,by/3,salt)+hash((bx+1)/3,(by+2)/3,salt+1))/2,fine=hash(bx,by,salt+2);
        int c=BASE;
        if(big>.62 && fine>.25) c=BROWN;
        else if(big<.36 && fine>.3) c=GREEN;
        if(fine>.9) c=DARK;
        else if(fine<.06) c=SAND;
        double r=hash(x,y,salt+3);
        if(r<.05) c=SHADE;
        return c;
    }
    static int shade(int c) {return c==SAND?BASE:c==BASE?SHADE:c==BROWN?SHADE:c==GREEN?DARK:c;}
    static int light(int c) {return c==SHADE?BASE:c==BASE?SAND:c==DARK?GREEN:c;}
    static boolean stitch(int x,int y,int x0,int y0,int x1,int y1) {
        boolean onX=(x==x0 || x==x1) && y>=y0 && y<=y1,onY=(y==y0 || y==y1) && x>=x0 && x<=x1;
        return (onX && y%2==0) || (onY && x%2==0);
    }
    /** Domed front: lit upper-left roll, shaded lower-right, faint crease wrinkles. */
    static void front(int x0,int y0) {
        for(int y=0;y<36;y++) for(int x=0;x<32;x++) {
            int c=camo(x,y,1);
            if(y<=5 || x<=6) c=light(c);
            if(y>=30 || x>=26) c=shade(c);
            if((x+y*2)%13==0 && hash(x,y,4)<.4) c=shade(c);
            set(x0+x,y0+y,c);
        }
    }
    static void back(int x0,int y0) {
        for(int y=0;y<36;y++) for(int x=0;x<32;x++) set(x0+x,y0+y,shade(camo(x,y,2)));
    }
    /** Side wall; the zipper itself is a separate band, here only its stitched tape edges (u 6 and 9). */
    static void side(int x0,int y0) {
        for(int y=0;y<36;y++) for(int x=0;x<16;x++) {
            int c=camo(x,y,3);
            if(x==6 || x==9) c=y%2==0?WEB_DARK:SHADE;
            if(x>=12) c=shade(c);
            set(x0+x,y0+y,c);
        }
    }
    static void ends(int x0,int y0) {
        for(int y=0;y<16;y++) for(int x=0;x<32;x++) {
            int c=camo(x,y,4);
            if(y==6 || y==9) c=x%2==0?WEB_DARK:SHADE;
            set(x0+x,y0+y,c);
        }
    }
    /** Inside: dark olive lining with a sewn grid. */
    static void lining(int x0,int y0) {
        for(int y=0;y<32;y++) for(int x=0;x<32;x++) {
            int c=hash(x,y,5)<.3?0x34362B:0x3B3D31;
            if(x%8==0 || y%8==0) c=0x2A2B22;
            set(x0+x,y0+y,c);
        }
    }
    /** Rigid back panel: dark olive cordura with a bound edge. */
    static void panel(int x0,int y0) {
        for(int y=0;y<36;y++) for(int x=0;x<32;x++) {
            int c=hash(x,y,6)<.25?0x3A3B30:0x42433A;
            if(x<=2 || y<=2 || x>=29 || y>=33) c=(x+y)%2==0?0x2E2F27:0x4B4C42;
            set(x0+x,y0+y,c);
        }
    }
    static void webbing(int x0,int y0) {
        for(int y=0;y<8;y++) for(int x=0;x<32;x++) {
            int c=y%2==0?WEB_LIGHT:WEB;
            if(y==7) c=WEB_DARK;
            if(x%5==0) c=WEB_DARK;
            set(x0+x,y0+y,c);
        }
    }
    static void strap(int x0,int y0) {
        for(int y=0;y<36;y++) for(int x=0;x<8;x++) {
            int c=(x+y)%3==0?WEB_LIGHT:WEB;
            if(x==0 || x==7) c=WEB_DARK;
            if(x==1 && y%2==0) c=0x55554A;   // edge stitching
            set(x0+x,y0+y,c);
        }
    }
    /** Chunky coil zipper: alternating teeth across the tape. */
    static void zipper(int x0,int y0) {
        for(int y=0;y<8;y++) for(int x=0;x<32;x++) {
            int c=ZIP;
            if(y==0 || y==7) c=ZIP_DARK;
            boolean tooth=y>=2 && y<=5 && ((x%2==0) == (y<4));
            if(tooth) c=ZIP_LIGHT;
            set(x0+x,y0+y,c);
        }
    }
    /**
     * IFAK pull tab, drawn at the fine texel (FINE .0045) so the letters read: plain olive fabric with a
     * stitched edge and 5-texel tall blue-grey "IFAK" with a dark drop shadow, on rows 6..10 centred on u 14
     * (the hanging front face). The part lying on the pouch top uses the plain strip below (0,120,28,8).
     */
    static void label(int x0,int y0) {
        String[][] glyphs={
                {"111","010","010","010","111"},
                {"1111","1000","1110","1000","1000"},
                {"0110","1001","1111","1001","1001"},
                {"1001","1010","1100","1010","1001"}};
        for(int y=0;y<16;y++) for(int x=0;x<28;x++) {
            int c=hash(x,y,8)<.2?0x4F5040:0x5B5C49;
            if(y<=1) c=0x67684F;                       // lit fold at the top edge
            if(stitch(x,y,2,1,25,14)) c=0x3F4033;
            set(x0+x,y0+y,c);
        }
        int x=5;
        for(var g:glyphs) {
            for(int row=0;row<5;row++) for(int col=0;col<g[row].length();col++) if(g[row].charAt(col)=='1') {
                set(x0+x+col+1,y0+6+row+1,0x3A3B2F);
                set(x0+x+col,y0+6+row,0x7F8E9C);
            }
            x+=g[0].length()+1;
        }
        for(int y=0;y<8;y++) for(int xx=0;xx<28;xx++) {
            int c=hash(xx,y,19)<.2?0x4F5040:0x5B5C49;
            if((xx==2 || xx==25) && y%2==0) c=0x3F4033;
            set(x0+xx,y0+16+y,c);
        }
        // Redraw letters over shadows that fell on neighbouring strokes.
        x=5;
        for(var g:glyphs) {
            for(int row=0;row<5;row++) for(int col=0;col<g[row].length();col++) if(g[row].charAt(col)=='1') set(x0+x+col,y0+6+row,0x7F8E9C);
            x+=g[0].length()+1;
        }
    }
    /** Grey rubber patch: dark rim, raised pale grey cross. */
    static void patch(int x0,int y0) {
        for(int y=0;y<12;y++) for(int x=0;x<12;x++) {
            int c=hash(x,y,9)<.2?0x2C2D30:0x333437;
            if(x==0 || y==0 || x==11 || y==11) c=0x1E1F22;
            boolean cross=(x>=5 && x<=6 && y>=2 && y<=9) || (y>=5 && y<=6 && x>=2 && x<=9);
            if(cross) c=(x==5 && y<5) || (y==5 && x<5)?0x9EA2A6:0x7E8286;
            set(x0+x,y0+y,c);
        }
    }
    static void rim(int x0,int y0) {
        for(int y=0;y<8;y++) for(int x=0;x<4;x++) set(x0+x,y0+y,0x1E1F22);
    }
    static void elastic(int x0,int y0) {
        for(int y=0;y<8;y++) for(int x=0;x<16;x++) {
            int c=x%2==0?0x23241D:0x30312A;
            if(y==0) c=0x3A3B33;
            if(y==7) c=0x1A1B16;
            set(x0+x,y0+y,c);
        }
    }
    static void pull(int x0,int y0) {
        for(int y=0;y<8;y++) for(int x=0;x<8;x++) set(x0+x,y0+y,(x==0 || y==0)?ZIP_LIGHT:(x+y)%3==0?ZIP_DARK:ZIP);
    }
    /** White cloth tape roll: wound face with rings, the cut edge darker. */
    static void tape(int x0,int y0) {
        for(int y=0;y<20;y++) for(int x=0;x<20;x++) {
            double d=Math.hypot(x-9.5,y-9.5);
            int c=((int)d)%3==0?0xC9C7BC:0xE4E2D8;
            if(hash(x,y,18)<.08) c=0xB8B6AB;
            set(x0+x,y0+y,c);
        }
    }
    /** Nasopharyngeal airway: soft amber tube with darker lengthwise shading. */
    static void airway(int x0,int y0) {
        for(int y=0;y<12;y++) for(int x=0;x<12;x++) {
            int c=y<=3?0xC9A26B:y>=9?0x8E6C3E:0xB08852;
            if(x%5==0) c=0xA07A47;
            set(x0+x,y0+y,c);
        }
    }
    static void snap(int x0,int y0) {
        for(int y=0;y<8;y++) for(int x=0;x<8;x++) {
            double d=Math.hypot(x-3.5,y-3.5);
            int c=d<1.6?0x55595F:d<3?0x3A3D42:0x26282B;
            if(d<3 && x+y<5) c=0x666B72;
            set(x0+x,y0+y,c);
        }
    }
    /** CAT tourniquet: black strap with a grey hook-and-loop band and a white time label. */
    static void tourniquet(int x0,int y0) {
        for(int y=0;y<24;y++) for(int x=0;x<16;x++) {
            int c=(x+y)%4==0?0x1B1C1F:0x242529;
            if(y>=8 && y<=14) c=hash(x,y,9)<.5?0x3B3E43:0x45484E;   // velcro band
            if(x==3 || x==12) c=0x18191B;
            if(y>=17 && y<=19 && x>=5 && x<=10) c=(y==18 && x%2==0)?INK:WHITE;
            set(x0+x,y0+y,c);
        }
    }
    static void rod(int x0,int y0) {
        for(int y=0;y<8;y++) for(int x=0;x<16;x++) {
            int c=x%3==0?0x3A3D41:0x26282B;
            if(y==0) c=0x45484D;
            set(x0+x,y0+y,c);
        }
    }
    static void tab(int x0,int y0) {
        for(int y=0;y<8;y++) for(int x=0;x<8;x++) set(x0+x,y0+y,(x==0 || y==0)?0xD04536:(x==7 || y==7)?0x821A15:0xB52A22);
    }
    /** Compressed gauze: olive vacuum brick, crimped ends and a printed white label. */
    static void gauze(int x0,int y0) {
        for(int y=0;y<20;y++) for(int x=0;x<16;x++) {
            int c=hash(x,y,10)<.15?0x4C5036:0x5D6142;
            if(x==0 || y==2) c=0x6E7350;
            if(y<2 || y>=18) c=x%2==0?0x474A30:0x6E7350;
            if(y>=6 && y<=12 && x>=3 && x<=12) c=WHITE;
            if((y==8 || y==10) && x>=4 && x<=11 && hash(x,y,11)>.25) c=INK;
            set(x0+x,y0+y,c);
        }
    }
    /** Israeli bandage: grey-silver vacuum pack with a white print panel and a small red cross. */
    static void bandage(int x0,int y0) {
        for(int y=0;y<24;y++) for(int x=0;x<16;x++) {
            int c=hash(x,y,12)<.18?0x7C8085:0x8F9397;
            if(x==0 || y==2) c=0xA9ADB1;
            if(y<2 || y>=22) c=x%2==0?0x6F7377:0xA3A7AB;
            if(y>=5 && y<=15 && x>=2 && x<=13) c=0xE2E1DA;
            if((y==11 || y==13) && x>=3 && x<=12 && hash(x,y,13)>.25) c=INK;
            boolean cross=(x>=7 && x<=8 && y>=6 && y<=9) || (y>=7 && y<=8 && x>=6 && x<=9);
            if(cross) c=RED;
            set(x0+x,y0+y,c);
        }
    }
    /** Folded blue nitrile gloves: fold lines and finger bumps along the top. */
    static void gloves(int x0,int y0) {
        for(int y=0;y<12;y++) for(int x=0;x<16;x++) {
            int c=hash(x,y,16)<.2?0x3466A8:0x3D6DB3;
            if(y==0 && x%4!=3) c=0x5A8AD0;
            if(y==1 && x%4==3) c=0x2E5794;
            if(y==6) c=0x2E5794;
            if(y==5 || x==0) c=0x5A8AD0;
            set(x0+x,y0+y,c);
        }
    }
}
