import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Spray-stencil markings for the three supply crate variants, laid on the viewer's right front panel of the crate
 * (SupplyCrateRenderer). 64x48 texels written x2 (128x96 px), transparent background, weathered dropout:
 * a category colour band, a 24x24 icon and a 5x7 stencil word.
 *   crate_tools    orange band, crossed wrench and hammer, TOOLS
 *   crate_rations  olive band, fork and spoon, RATIONS
 *   crate_medical  red band, white plate with a red cross, MEDICAL
 * Run: java tools/GenerateCrateMarkings.java [outDir]
 */
public class GenerateCrateMarkings {
    static final int W=64,H=48;
    static final int INK=0x24211C,INK2=0x302C25,WHITE=0xE4DFCF,WHITE2=0xCFC9B7,RED=0xAC2A20,RED2=0x8E2219;
    static int[][] px;

    public static void main(String[] args) throws Exception {
        String dir=args.length>0?args[0]:"src/main/resources/assets/minecrafteft/textures/block/markings";
        write(dir+"/crate_tools.png",0xC4732C,0xA65E22,"TOOLS",1);
        write(dir+"/crate_rations.png",0x66702F,0x535C25,"RATIONS",2);
        write(dir+"/crate_medical.png",RED,RED2,"MEDICAL",3);
    }
    static void write(String out,int band,int band2,String word,int kind) throws Exception {
        px=new int[H][W];
        for(int y=2;y<6;y++) for(int x=4;x<60;x++) paint(x,y,hash(x,y,5)<.3?band2:band,kind*11+1);
        int ox=20,oy=8;
        for(int y=0;y<24;y++) for(int x=0;x<24;x++) {
            double cx=x+.5,cy=y+.5;
            int c=switch(kind) {
                case 1->tools(cx,cy)?INK:0;
                case 2->rations(cx,cy)?INK:0;
                default->medical(cx,cy);
            };
            if(c!=0) paint(ox+x,oy+y,c==INK&&hash(x,y,9)<.25?INK2:c,kind*11+2);
        }
        int tx=(W-(word.length()*6-1))/2;
        for(int i=0;i<word.length();i++) {
            String[] g=glyph(word.charAt(i));
            for(int y=0;y<7;y++) for(int x=0;x<5;x++) if(g[y].charAt(x)=='#')
                paint(tx+i*6+x,35+y,kind==3?(hash(x,y,i)<.3?RED2:RED):INK,kind*11+3);
        }
        // A thin stencil rule under the word.
        for(int x=tx;x<tx+word.length()*6-1;x++) paint(x,44,INK,kind*11+4);
        var img=new BufferedImage(W*2,H*2,BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<H*2;y++) for(int x=0;x<W*2;x++) img.setRGB(x,y,px[y/2][x/2]);
        new File(out).getParentFile().mkdirs();
        javax.imageio.ImageIO.write(img,"png",new File(out));
        System.out.println("Wrote "+new File(out).getAbsolutePath());
    }
    /** Paint with spray wear: scattered dropout plus a few worn patches. */
    static void paint(int x,int y,int rgb,int salt) {
        if(hash(x,y,salt)<.06 || noise(x,y,6,5,salt+50)<.07) return;
        px[y][x]=0xFF000000|rgb;
    }
    static boolean tools(double x,double y) {
        // Wrench from bottom-left to top-right: shaft, open jaw head, ring tail.
        boolean wrench=capsule(x,y,5,19,16,8,1.7)
                || (dist(x,y,17.5,6.5)<4.2 && dist(x,y,19.8,4.2)>2.4)
                || (dist(x,y,4.2,19.8)<2.9 && dist(x,y,4.2,19.8)>1.2);
        // Hammer from bottom-right to top-left: handle and a head across its end.
        boolean handle=capsule(x,y,19.5,19.5,8,8,1.4);
        double hx=x-6.5,hy=y-6.5;
        double along=(hx+hy)/Math.sqrt(2),across=(hx-hy)/Math.sqrt(2);
        boolean head=Math.abs(along)<2.4 && Math.abs(across)<6.2;
        return wrench || handle || head;
    }
    static boolean rations(double x,double y) {
        // Fork: tines, neck and handle.
        boolean fork=(y>2 && y<9 && (Math.abs(x-4.5)<.8 || Math.abs(x-7)<.8 || Math.abs(x-9.5)<.8))
                || (y>=8 && y<10.5 && x>3.7 && x<10.3)
                || (y>=10 && y<22 && Math.abs(x-7)<1.2);
        // Spoon: oval bowl and handle.
        boolean spoon=Math.pow((x-17)/3.4,2)+Math.pow((y-6.5)/4.6,2)<1
                || (y>=10 && y<22 && Math.abs(x-17)<1.2);
        return fork || spoon;
    }
    static int medical(double x,double y) {
        boolean plate=x>.5 && x<23.5 && y>.5 && y<23.5 && !((x<2||x>22)&&(y<2||y>22));
        if(!plate) return 0;
        boolean cross=(Math.abs(x-12)<3.6 && y>3 && y<21) || (Math.abs(y-12)<3.6 && x>3 && x<21);
        if(cross) return hash((int)x,(int)y,31)<.3?RED2:RED;
        return hash((int)x,(int)y,32)<.25?WHITE2:WHITE;
    }
    static double dist(double x,double y,double cx,double cy) { return Math.hypot(x-cx,y-cy); }
    static boolean capsule(double x,double y,double ax,double ay,double bx,double by,double r) {
        double dx=bx-ax,dy=by-ay,t=((x-ax)*dx+(y-ay)*dy)/(dx*dx+dy*dy);
        t=Math.max(0,Math.min(1,t));
        return dist(x,y,ax+dx*t,ay+dy*t)<r;
    }
    static String[] glyph(char c) {
        return switch(c) {
            case 'T'->new String[]{"#####","..#..","..#..","..#..","..#..","..#..","..#.."};
            case 'O'->new String[]{".###.","#...#","#...#","#...#","#...#","#...#",".###."};
            case 'L'->new String[]{"#....","#....","#....","#....","#....","#....","#####"};
            case 'S'->new String[]{".####","#....","#....",".###.","....#","....#","####."};
            case 'R'->new String[]{"####.","#...#","#...#","####.","#.#..","#..#.","#...#"};
            case 'A'->new String[]{".###.","#...#","#...#","#####","#...#","#...#","#...#"};
            case 'I'->new String[]{"#####","..#..","..#..","..#..","..#..","..#..","#####"};
            case 'N'->new String[]{"#...#","##..#","#.#.#","#.#.#","#..##","#...#","#...#"};
            case 'M'->new String[]{"#...#","##.##","#.#.#","#.#.#","#...#","#...#","#...#"};
            case 'E'->new String[]{"#####","#....","#....","####.","#....","#....","#####"};
            case 'D'->new String[]{"####.","#...#","#...#","#...#","#...#","#...#","####."};
            case 'C'->new String[]{".####","#....","#....","#....","#....","#....",".####"};
            default->new String[]{".....",".....",".....",".....",".....",".....","....."};
        };
    }
    static double hash(int x,int y,int salt) {
        long h=x*73856093L^y*19349663L^salt*83492791L;
        h^=h>>>13;h*=0x5bd1e995L;h^=h>>>15;
        return (h&0xffff)/65536.0;
    }
    static double noise(double x,double y,double cx,double cy,int salt) {
        double fx=x/cx,fy=y/cy;
        int ix=(int)Math.floor(fx),iy=(int)Math.floor(fy);
        double tx=fx-ix,ty=fy-iy;
        tx=tx*tx*(3-2*tx);ty=ty*ty*(3-2*ty);
        double a=hash(ix,iy,salt),b=hash(ix+1,iy,salt),c=hash(ix,iy+1,salt),d=hash(ix+1,iy+1,salt);
        return (a*(1-tx)+b*tx)*(1-ty)+(c*(1-tx)+d*tx)*ty;
    }
}
