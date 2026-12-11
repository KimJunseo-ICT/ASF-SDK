import java.awt.image.BufferedImage;
import java.io.File;

/**
 * 마인 banknote bundle atlas: Salewa-style pixel art, 256x256 texels written x2 (512 px). One texel = MoneyShape.PIXEL.
 * An original note design: the top of the wad is the pale back of the outer note folded over (red serial, watermark
 * ring), below it the cream-and-rose face with a large 1000, a colonnaded hall and a guilloche rosette.
 * The wad face is 64 x 80 texels centred in its 64 x 90 region (rows 5..84 show).
 *   wad front 0,0,64,90 | wad back 64,0,64,90 | wad sides 128,0,20,90 | wad top 148,0,64,20
 *   fold 148,24,64,20 | loose sheet 212,0,16,16 | rubber band 212,16,16,8 | dog-ear 212,24,16,16
 * Run: java tools/GenerateMoneyAtlas.java [out.png]
 */
public class GenerateMoneyAtlas {
    static final int PAPER=0xE6E4DC,PAPER_SHADE=0xD2D0C8,PAPER_DARK=0xB9B7AF,
            CREAM=0xEADBA9,CREAM_HI=0xF2E6BF,ROSE=0xDDB1A4,ROSE_DEEP=0xB86A70,OCHRE=0xB98A47,BROWN=0x7E5A35,
            GUILLOCHE=0xD8C08A,SERIAL=0xB0302C,BAND_HI=0x4D9A85,BAND=0x34796A,BAND_DARK=0x235449;
    static final int[][] px=new int[256][256];

    public static void main(String[] args) throws Exception {
        String out=args.length>0?args[0]:"src/main/resources/assets/minecrafteft/textures/item/money_atlas.png";
        fill(0,0,64,90,GenerateMoneyAtlas::front);
        fill(64,0,64,90,(x,y)->face(63-x,y,true));
        // Paper edges: stacked sheets, one texel each, varying shade.
        fill(128,0,20,90,(x,y)->edge(x,y));
        fill(148,0,64,20,(x,y)->edge(y,x));
        fill(148,24,64,20,(x,y)->edge(y,x+7));
        fill(212,0,16,16,(x,y)->y==0?0xF1EFE8:hash(x,y,3)<.2?PAPER_SHADE:PAPER);
        fill(212,16,16,8,(x,y)->y<=1?BAND_HI:y>=6?BAND_DARK:BAND);
        fill(212,24,16,16,(x,y)->hash(x,y,4)<.25?PAPER_SHADE:0xDCDAD2);
        var img=new BufferedImage(512,512,BufferedImage.TYPE_INT_RGB);
        for(int y=0;y<512;y++) for(int x=0;x<512;x++) img.setRGB(x,y,px[y/2][x/2]);
        new File(out).getParentFile().mkdirs();
        javax.imageio.ImageIO.write(img,"png",new File(out));
        System.out.println("Wrote "+new File(out).getAbsolutePath());
    }
    interface Paint { int at(int x,int y); }
    static void fill(int x0,int y0,int w,int h,Paint p) { for(int y=0;y<h;y++) for(int x=0;x<w;x++) px[y0+y][x0+x]=p.at(x,y); }
    static double hash(int x,int y,int salt) {
        long h=x*73856093L^y*19349663L^salt*83492791L;
        h^=h>>>13;h*=0x5bd1e995L;h^=h>>>15;
        return (h&0xffff)/65536.0;
    }
    static int edge(int across,int along) {
        double r=hash(across,0,5);
        int c=r<.18?PAPER_DARK:r<.5?PAPER_SHADE:r<.8?PAPER:CREAM;
        return hash(across,along/6,6)<.08?PAPER_DARK:c;
    }
    /** Wad front: folded-over pale note above row 34, printed face below. */
    static int front(int x,int y) {
        if(y<34) {
            if(y==33) return PAPER_DARK;
            if(y==32) return PAPER_SHADE;
            // Watermark ring on the left, red serial on the right.
            double d=Math.hypot(x-15.5,y-18.5);
            if(d>6.5&&d<8) return PAPER_SHADE;
            if(serial(x-28,y-20)) return SERIAL;
            // The dog-eared corner lifts off here: show the next note's cream edge beneath it.
            if(x+ (y) > 63+0 && x>50 && y<14) return x+y>66?CREAM:ROSE;
            return hash(x,y,7)<.12?PAPER_SHADE:PAPER;
        }
        return face(x,y,false);
    }
    static int face(int x,int y,boolean back) {
        // Rose margin strip on the left, cream field with a rose blush towards the bottom left.
        if(x<4) return x==3?ROSE_DEEP:(hash(x,y,8)<.3?ROSE_DEEP:ROSE);
        double blush=(90-y)/90.0*.0+(y-34)/56.0*(1-x/64.0);
        int base=blush>.45?ROSE:CREAM;
        // Guilloche: two crossing sine waves.
        double w1=Math.sin(x*.55+y*.18)*2.2,w2=Math.sin(x*.4-y*.22+1.3)*2.2;
        if(Math.abs(((y+w1)%6+6)%6-3)<.45 || Math.abs(((y+w2+3)%7+7)%7-3.5)<.4) base=blush>.45?0xD49F95:GUILLOCHE;
        if(back) {
            if(digits("1000",x-18,y-50,1)) return OCHRE;
            return base;
        }
        // Large 1000.
        if(digits("1000",x-10,y-37,2)) return OCHRE;
        if(digits("1000",x-9,y-36,2)) return BROWN;
        // Colonnaded hall: pediment, frieze, five columns, steps.
        int hx=x-14,hy=y-60;
        if(hy>=0&&hy<=24&&hx>=0&&hx<=40&&y<=84) {
            if(hy<=6 && Math.abs(hx-20)<=hy*20/6+0 && (Math.abs(hx-20)>=hy*20/6-1 || hy==6)) return BROWN;
            if(hy==8||hy==9) return hy==8?BROWN:OCHRE;
            if(hy>=10&&hy<=20 && hx>=3&&hx<=37 && (hx-3)%8<2) return (hx-3)%8==0?BROWN:OCHRE;
            if(hy==21||hy==23) return BROWN;
            if(hy==22||hy==24) return OCHRE;
        }
        // Rosette in the lower left.
        double d=Math.hypot(x-10.5,y-77.5),a=Math.atan2(y-77.5,x-10.5);
        if(d<6.5 && (Math.abs(d-6)<.5 || Math.abs(d-3.5+Math.sin(a*8)*.9)<.5 || d<1.2)) return BROWN;
        if(hash(x,y,9)<.05) return blush>.45?0xD1A498:0xE0CF9C;
        return base;
    }
    static boolean serial(int x,int y) {
        String s="M1 0472";
        if(y<0||y>4||x<0||x>=s.length()*4) return false;
        int i=x/4,cx=x%4;
        return cx<3 && glyph(s.charAt(i))[y].charAt(cx)=='#';
    }
    /** {@code s} in the 3x5 font scaled by {@code k}, top-left at the origin. */
    static boolean digits(String s,int x,int y,int k) {
        if(x<0||y<0||y>=5*k) return false;
        int cell=4*k,i=x/cell,cx=(x%cell)/k;
        if(i>=s.length()||cx>2) return false;
        return glyph(s.charAt(i))[y/k].charAt(cx)=='#';
    }
    static String[] glyph(char c) {
        return switch(c) {
            case '0'->new String[]{"###","#.#","#.#","#.#","###"};
            case '1'->new String[]{".#.","##.",".#.",".#.","###"};
            case '2'->new String[]{"###","..#","###","#..","###"};
            case '4'->new String[]{"#.#","#.#","###","..#","..#"};
            case '7'->new String[]{"###","..#",".#.",".#.",".#."};
            case 'M'->new String[]{"#.#","###","###","#.#","#.#"};
            default->new String[]{"...","...","...","...","..."};
        };
    }
}
