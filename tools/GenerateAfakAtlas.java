import java.awt.image.BufferedImage;
import java.io.File;

/**
 * AFAK first aid kit atlas: Minecraft-style pixel art like the Salewa kit, 128x128 texels written x2
 * (256 px). Pouch texel = AfakKitShape.PIXEL (.0085), tools use AfakKitShape.FINE (.0045).
 * Run: java tools/GenerateAfakAtlas.java
 * Regions {x,y,w,h} match AfakKitShape materials:
 *   shell front 0,0,32,36 | back 32,0,32,36 | side 64,0,16,36 | top/bottom 80,0,32,16 | lining 0,72,32,32
 *   webbing 0,36,32,8 | strap 120,28,8,36 | buckle 48,36,16,8 | patch 112,16,12,12
 *   elastic 112,0,16,8 | snap 112,8,8,8 | zip pull 120,8,8,8
 *   tourniquet 0,48,16,24 | windlass rod 64,36,16,8 | red tab 80,36,8,8
 *   gauze 16,48,16,20 | bandage 32,48,16,24 | chest seal 48,48,20,20 | gloves 68,48,16,12
 *   shears handle 88,36,12,12 | blade 100,36,8,12
 */
public class GenerateAfakAtlas {
    static final int F_DARK=0x17181A,F_SHADE=0x212326,F=0x2A2C30,F_LIGHT=0x383B40,F_SHINE=0x474B51,
            WEB_DARK=0x1A1B1E,WEB=0x2D2F33,WEB_LIGHT=0x3E4146,ZIP=0x4B4F55,
            PL_DARK=0x0F1012,PL=0x1B1C1F,PL_LIGHT=0x2E3034,
            RED_DARK=0x6E1412,RED=0x9C1C1A,RED_LIGHT=0xB8302B,WHITE=0xDCDCD4,INK=0x26272A;
    static final int[][] px=new int[128][128];

    public static void main(String[] args) throws Exception {
        String out=args.length>0?args[0]:"src/main/resources/assets/minecrafteft/textures/item/afak_atlas.png";
        for(int[] row:px) java.util.Arrays.fill(row,F_SHADE);
        front(0,0);back(32,0);side(64,0);ends(80,0);lining(0,72);
        webbing(0,36);strap(120,28);buckle(48,36);patch(112,16);
        elastic(112,0);snap(112,8);pull(120,8);
        tourniquet(0,48);rod(64,36);tab(80,36);
        gauze(16,48);bandage(32,48);seal(48,48);gloves(68,48);handle(88,36);blade(100,36);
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

    /** Black cordura: faint diagonal weave, sparse lighter fibres and dark specks. */
    static int cordura(int x,int y,int salt) {
        double r=hash(x,y,salt);
        int c=(x*2+y)%5==0?F_SHADE:F;
        if(r<.06) c=F_LIGHT;
        else if(r>.95) c=F_DARK;
        return c;
    }
    /** Dashed seam one texel inside a panel edge. */
    static boolean stitch(int x,int y,int x0,int y0,int x1,int y1) {
        boolean onX=(x==x0 || x==x1) && y>=y0 && y<=y1,onY=(y==y0 || y==y1) && x>=x0 && x<=x1;
        return (onX && y%2==0) || (onY && x%2==0);
    }
    /** Front panel: padded face (texels 4..28 x 3..33) with a stitched border and soft puffed shading. */
    static void front(int x0,int y0) {
        for(int y=0;y<36;y++) for(int x=0;x<32;x++) {
            int c=cordura(x,y,1);
            if(y<=4 || x<=4) c=c==F?F_LIGHT:c;           // lit upper-left padding roll
            if(y>=31 || x>=27) c=c==F_LIGHT?F:F_SHADE;   // shaded lower-right roll
            if(stitch(x,y,5,5,26,30)) c=F_SHINE;
            // Faint creases between the webbing rows.
            if((y==16 || y==24) && x>5 && x<26 && hash(x,y,3)<.5) c=F_SHADE;
            set(x0+x,y0+y,c);
        }
    }
    /** Back panel: same cordura with horizontal stitched MOLLE rows behind the straps. */
    static void back(int x0,int y0) {
        for(int y=0;y<36;y++) for(int x=0;x<32;x++) {
            int c=cordura(x,y,2);
            if(y%6==2 && y>3 && y<33 && x>3 && x<28) c=x%4==0?F_DARK:F_LIGHT;
            if(stitch(x,y,4,4,27,31)) c=F_SHINE;
            set(x0+x,y0+y,c);
        }
    }
    /** Side wall: the clamshell zipper down the middle (u 7..8), MOLLE bands across both halves. */
    static void side(int x0,int y0) {
        for(int y=0;y<36;y++) for(int x=0;x<16;x++) {
            int c=cordura(x,y,3);
            boolean band=(y>=11 && y<=13) || (y>=18 && y<=21) || (y>=26 && y<=28);
            if(band && x!=6 && x!=9) c=(y==11 || y==18 || y==26)?WEB_LIGHT:WEB;
            if(band && (x==2 || x==13)) c=WEB_DARK;
            if(x==6 || x==9) c=F_DARK;                     // zipper tape edge
            if(x==7 || x==8) c=y<30?((y+x)%2==0?ZIP:F_DARK):F_SHADE;
            set(x0+x,y0+y,c);
        }
    }
    /** Top and bottom: zipper along the middle row pair. */
    static void ends(int x0,int y0) {
        for(int y=0;y<16;y++) for(int x=0;x<32;x++) {
            int c=cordura(x,y,4);
            if(y==6 || y==9) c=F_DARK;
            if(y==7 || y==8) c=(x+y)%2==0?ZIP:F_DARK;
            if(x<=2 || x>=29) c=F_SHADE;
            set(x0+x,y0+y,c);
        }
    }
    /** Inside: lighter grey lining with a sewn grid, so the tools read against it. */
    static void lining(int x0,int y0) {
        for(int y=0;y<32;y++) for(int x=0;x<32;x++) {
            int c=hash(x,y,5)<.3?0x34373C:0x3C4046;
            if(x%8==0 || y%8==0) c=0x2B2E32;
            if(hash(x,y,6)<.04) c=0x4A4E55;
            set(x0+x,y0+y,c);
        }
    }
    /** MOLLE webbing row: ribbed nylon with dark bar tacks every five texels. */
    static void webbing(int x0,int y0) {
        for(int y=0;y<8;y++) for(int x=0;x<32;x++) {
            int c=y%2==0?WEB_LIGHT:WEB;
            if(y==0) c=WEB_LIGHT;
            if(y==7) c=WEB_DARK;
            if(x%5==0) c=WEB_DARK;
            if(x%5==0 && y%2==1) c=F_SHINE;
            set(x0+x,y0+y,c);
        }
    }
    static void strap(int x0,int y0) {
        for(int y=0;y<36;y++) for(int x=0;x<8;x++) {
            int c=(x+y)%3==0?WEB_LIGHT:WEB;
            if(x==0 || x==7) c=WEB_DARK;
            set(x0+x,y0+y,c);
        }
    }
    static void buckle(int x0,int y0) {
        for(int y=0;y<8;y++) for(int x=0;x<16;x++) {
            int c=PL;
            if(y==0 || x==0) c=PL_LIGHT;
            if(y==7 || x==15) c=PL_DARK;
            if((x==4 || x==11) && y>1 && y<6) c=PL_DARK;   // release prongs
            if(y==2 && x>4 && x<11) c=PL_LIGHT;
            set(x0+x,y0+y,c);
        }
    }
    /** Velcro patch: grey border, dark field and a worn red cross lit from the upper left. */
    static void patch(int x0,int y0) {
        for(int y=0;y<12;y++) for(int x=0;x<12;x++) {
            int c=hash(x,y,7)<.2?0x303134:0x37383B;
            if(x==0 || y==0 || x==11 || y==11) c=0x4B4E53;
            boolean cross=(x>=5 && x<=6 && y>=2 && y<=9) || (y>=5 && y<=6 && x>=2 && x<=9);
            if(cross) c=(x==5 && y<5) || (y==5 && x<5)?RED_LIGHT:hash(x,y,8)<.15?RED_DARK:RED;
            set(x0+x,y0+y,c);
        }
    }
    static void elastic(int x0,int y0) {
        for(int y=0;y<8;y++) for(int x=0;x<16;x++) {
            int c=x%2==0?0x1D1E21:0x2C2E32;
            if(y==0) c=0x34373B;
            if(y==7) c=0x151618;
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
    static void pull(int x0,int y0) {
        for(int y=0;y<8;y++) for(int x=0;x<8;x++) set(x0+x,y0+y,(x==0 || y==0)?0x4A4E55:(x+y)%3==0?0x22242A:0x2B2D31);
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
    /** Chest seal: black pouch with a white label and a red band. */
    static void seal(int x0,int y0) {
        for(int y=0;y<20;y++) for(int x=0;x<20;x++) {
            int c=hash(x,y,14)<.2?0x18191C:0x222326;
            if(x==0 || y==0) c=0x34363A;
            if(y>=4 && y<=15 && x>=3 && x<=16) c=WHITE;
            if(y>=5 && y<=6 && x>=4 && x<=15) c=RED;
            if((y==9 || y==11 || y==13) && x>=5 && x<=14 && hash(x,y,15)>.3) c=INK;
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
    static void handle(int x0,int y0) {
        for(int y=0;y<12;y++) for(int x=0;x<12;x++) {
            int c=hash(x,y,17)<.2?0x2C2E32:0x26282B;
            if(x==0 || y==0) c=0x3E4146;
            if(x>=4 && x<=7 && y>=4 && y<=8) c=0x111214;   // finger hole
            set(x0+x,y0+y,c);
        }
    }
    static void blade(int x0,int y0) {
        for(int y=0;y<12;y++) for(int x=0;x<8;x++) {
            int c=x<=1?0xB9BFC4:x>=6?0x6A7076:0x8E949A;
            if(y%5==0 && x>1 && x<6) c=0xA3A9AE;
            set(x0+x,y0+y,c);
        }
    }
}
