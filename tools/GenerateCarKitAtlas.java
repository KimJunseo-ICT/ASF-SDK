import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Car first aid kit atlas: red soft nylon with a grey cross and "АПТЕЧКА" print, Minecraft-style pixel art
 * like the Salewa kit, 128x128 texels written x2 (256 px). Pouch texel = CarKitShape.PIXEL (.0075),
 * small tools = FINE (.0045). Run: java tools/GenerateCarKitAtlas.java
 * Regions {x,y,w,h} match CarKitShape materials:
 *   front 0,0,80,48 | back 0,48,80,48 | side 80,0,24,48 | top/bottom 0,96,80,24 | zipper tape 0,120,64,4
 *   lining 104,0,24,24 | webbing 104,24,12,12 | slider 116,24,12,12 | elastic 80,48,24,6 | pocket 80,54,24,24
 *   dressing 104,36,24,16 | rubber 104,52,12,8 | plaster 116,52,12,8 | gloves 80,78,20,14
 *   gauze side 104,60,16,12 | gauze end 116,72,12,12 | carton side 80,92,24,12 | carton end 104,84,12,8
 *   carton top 80,104,24,8 | foil 80,112,24,10 | bubble 116,84,6,6 | needle 122,84,6,6
 *   barrel 104,96,24,10 | plunger rod 104,106,24,6 | cap 104,112,16,6 | thumb 120,112,8,8
 */
public class GenerateCarKitAtlas {
    static final int RED=0xB5442F,RED_LIGHT=0xC95A3F,RED_HI=0xD8704F,RED_SHADE=0x973624,RED_DARK=0x742818,GRIME=0x5E2A20,
            GREY=0xA8A6A0,GREY_LIGHT=0xC4C2BA,GREY_DARK=0x7E7C76,
            LINING=0x4E2420,LINING_LIGHT=0x63302A,BLACK=0x1C1C1D,BLACK_LIGHT=0x2E2F31,BLACK_HI=0x45474A,
            BEIGE=0xC2B394,BEIGE_DARK=0x9C8E72,TOOTH=0x2A2A2A,TOOTH_HI=0x55565A,
            WHITE=0xE9E7E1,WHITE_SHADE=0xCFCCC3,BLUE=0x3B67B0,BLUE_DARK=0x274A85,CROSS=0xC8302A,
            RUBBER=0xB8683C,RUBBER_DARK=0x8A4A28,PLASTER=0xD8B088,PLASTER_DARK=0xB89068,
            GLOVE=0x86AFCF,GLOVE_DARK=0x5F8AAE,SILVER=0xC9CDD1,SILVER_DARK=0x9DA2A8,SILVER_HI=0xE6E9EC,
            STEEL=0xB9BFC4,STEEL_DARK=0x6A7076,BARREL=0xE4EAEC,BARREL_SHADE=0xC6CED2,INK=0x3A3A3A;
    static final int[][] px=new int[128][128];

    public static void main(String[] args) throws Exception {
        String out=args.length>0?args[0]:"src/main/resources/assets/minecrafteft/textures/item/car_kit_atlas.png";
        for(int[] row:px) java.util.Arrays.fill(row,RED);
        fabric(0,0,80,48,1,true);print(0,0);
        fabric(0,48,80,48,2,true);
        fabric(80,0,24,48,3,false);
        fabric(0,96,80,24,4,false);
        tape(0,120);
        lining(104,0);webbing(104,24,12,12);slider(116,24);elastic(80,48);pocket(80,54);
        dressing(104,36);rubber(104,52);plaster(116,52);gloves(80,78);
        gauzeSide(104,60);gauzeEnd(116,72);carton(80,92);cartonEnd(104,84);cartonTop(80,104);
        foil(80,112);bubble(116,84);steel(122,84);
        barrel(104,96);rod(104,106);cap(104,112);thumb(120,112);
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
    /** Smooth value noise over a coarse grid, for the dirty blotches on the nylon. */
    static double blotch(int x,int y,int salt,int cell) {
        int gx=Math.floorDiv(x,cell),gy=Math.floorDiv(y,cell);
        double fx=(x-gx*cell)/(double)cell,fy=(y-gy*cell)/(double)cell;
        fx=fx*fx*(3-2*fx);fy=fy*fy*(3-2*fy);
        double a=hash(gx,gy,salt),b=hash(gx+1,gy,salt),c=hash(gx,gy+1,salt),d=hash(gx+1,gy+1,salt);
        return a+(b-a)*fx+(c-a)*fy+(a-b-c+d)*fx*fy;
    }
    static void set(int x,int y,int c) { if(x>=0 && y>=0 && x<128 && y<128) px[y][x]=c; }
    static int get(int x,int y) { return px[y][x]; }
    /** Worn red nylon: weave speckle, dark grime blotches, lighter on top/left and darker at the edges if framed. */
    static void fabric(int x0,int y0,int w,int h,int salt,boolean framed) {
        for(int y=0;y<h;y++) for(int x=0;x<w;x++) {
            double r=hash(x,y,salt),b=blotch(x,y,salt+10,6);
            int c=r<.06?RED_LIGHT:r>.94?RED_SHADE:RED;
            if(b>.74) c=RED_SHADE;
            if(b>.86) c=RED_DARK;
            if(b<.16) c=RED_LIGHT;
            if(framed) {
                int edge=Math.min(Math.min(x-4,w-5-x),Math.min(y-5,h-6-y));
                if(edge<1) c=c==RED_LIGHT?RED:RED_SHADE;
                if(x<16 && y<14 && edge>=2 && c==RED) c=RED_LIGHT;
            } else if((x+y)%7==0 && r<.3) c=RED_SHADE;
            if(r>.992) c=GRIME;
            set(x0+x,y0+y,c);
        }
    }
    // 3x5 glyphs for the Cyrillic print.
    static final String[] A={".#.","#.#","###","#.#","#.#"},P={"###","#.#","#.#","#.#","#.#"},T={"###",".#.",".#.",".#.",".#."},
            E={"###","#..","##.","#..","###"},CH={"#.#","#.#","###","..#","..#"},K={"#.#","#.#","##.","#.#","#.#"};
    static void glyph(int x0,int y0,String[] g,int c) {
        for(int y=0;y<5;y++) for(int x=0;x<3;x++) if(g[y].charAt(x)=='#') set(x0+x,y0+y,c);
    }
    /** Grey cross on the left, "АПТЕЧКА / автомобильная" on the right, a small underlined standard line on top. */
    static void print(int x0,int y0) {
        // Cross: 17 long, 6 thick, centred at (20,26), with a darker rim and worn spots.
        int cx=x0+20,cy=y0+26;
        for(int y=-8;y<=8;y++) for(int x=-8;x<=8;x++) {
            boolean arm=Math.abs(x)<=2 || Math.abs(y)<=2;
            if(!arm) continue;
            boolean rim=(Math.abs(x)==2 && Math.abs(y)>2) || (Math.abs(y)==2 && Math.abs(x)>2) || Math.abs(x)==8 || Math.abs(y)==8;
            double r=hash(x,y,21);
            int c=rim?GREY_DARK:r<.12?GREY_LIGHT:r>.9?GREY_DARK:GREY;
            if(!rim && hash(x,y,22)>.95) c=RED_SHADE;
            set(cx+x,cy+y,c);
        }
        // АПТЕЧКА, 3x5 glyphs with one texel spacing.
        String[][] word={A,P,T,E,CH,K,A};
        int tx=x0+37,ty=y0+19;
        for(int i=0;i<word.length;i++) glyph(tx+i*4,ty,word[i],GREY_LIGHT);
        // автомобильная: a smaller line, broken strokes.
        for(int x=0;x<24;x++) {
            int c=hash(x,3,23)<.7?GREY:RED;
            if(x%5==4) c=RED;
            set(tx+2+x,ty+7,c);
            if(hash(x,4,24)<.45 && x%5!=4) set(tx+2+x,ty+8,GREY_DARK);
        }
        // НОВЫЙ СТАНДАРТ ДСТУ 0110 - 0010, underlined.
        for(int x=0;x<38;x++) {
            if(hash(x,5,25)<.72 && x%9!=8) set(x0+30+x,y0+9,GREY);
            set(x0+29+x,y0+11,GREY_DARK);
        }
    }
    /** Zipper tape: beige tape rows (outer), interlocking dark teeth rows (middle). */
    static void tape(int x0,int y0) {
        for(int x=0;x<64;x++) {
            set(x0+x,y0,hash(x,0,30)<.2?BEIGE_DARK:BEIGE);
            set(x0+x,y0+3,hash(x,3,30)<.2?BEIGE_DARK:BEIGE);
            set(x0+x,y0+1,x%2==0?TOOTH:TOOTH_HI);
            set(x0+x,y0+2,x%2==0?TOOTH_HI:TOOTH);
        }
    }
    static void lining(int x0,int y0) {
        for(int y=0;y<24;y++) for(int x=0;x<24;x++) {
            double r=hash(x,y,31);
            set(x0+x,y0+y,(x+y)%4==0?LINING_LIGHT:r<.08?LINING_LIGHT:r>.93?GRIME:LINING);
        }
    }
    static void webbing(int x0,int y0,int w,int h) {
        for(int y=0;y<h;y++) for(int x=0;x<w;x++) set(x0+x,y0+y,y%3==0?BLACK_LIGHT:hash(x,y,32)<.1?BLACK_HI:BLACK);
    }
    static void slider(int x0,int y0) {
        for(int y=0;y<12;y++) for(int x=0;x<12;x++) {
            int c=BLACK_HI;
            if(x<3 || y<3) c=0x6A6D72;
            if(x>8 || y>8) c=BLACK_LIGHT;
            set(x0+x,y0+y,c);
        }
    }
    static void elastic(int x0,int y0) {
        for(int y=0;y<6;y++) for(int x=0;x<24;x++) set(x0+x,y0+y,x%2==0?BLACK_LIGHT:BLACK);
    }
    static void pocket(int x0,int y0) {
        for(int y=0;y<24;y++) for(int x=0;x<24;x++) set(x0+x,y0+y,(x%3==0 || y%3==0)?BLACK_HI:LINING);
    }
    static void dressing(int x0,int y0) {
        for(int y=0;y<16;y++) for(int x=0;x<24;x++) {
            int c=hash(x,y,33)<.08?WHITE_SHADE:WHITE;
            if(x==0 || y==0 || x==23 || y==15) c=WHITE_SHADE;
            if(y>=11 && y<=12) c=BLUE;
            set(x0+x,y0+y,c);
        }
        for(int i=-2;i<=2;i++) {set(x0+5+i,y0+5,CROSS);set(x0+5,y0+5+i,CROSS);}
        for(int x=10;x<20;x++) if(hash(x,6,34)<.7) set(x0+x,y0+4,INK);
        for(int x=10;x<17;x++) if(hash(x,7,34)<.6) set(x0+x,y0+7,0x7A7A7A);
    }
    static void rubber(int x0,int y0) {
        for(int y=0;y<8;y++) for(int x=0;x<12;x++) set(x0+x,y0+y,y%4==0?RUBBER_DARK:hash(x,y,35)<.1?0xCC7A4C:RUBBER);
    }
    static void plaster(int x0,int y0) {
        for(int y=0;y<8;y++) for(int x=0;x<12;x++) {
            int c=hash(x,y,36)<.1?PLASTER_DARK:PLASTER;
            if(x>=4 && x<=7 && y>=2 && y<=5) c=WHITE;
            set(x0+x,y0+y,c);
        }
    }
    static void gloves(int x0,int y0) {
        for(int y=0;y<14;y++) for(int x=0;x<20;x++) {
            int c=hash(x,y,37)<.15?GLOVE_DARK:GLOVE;
            if(x==0 || y==0 || x==19 || y==13) c=GLOVE_DARK;
            if(y>=4 && y<=8 && x>=4 && x<=15) c=WHITE;
            if(y==6 && x>=6 && x<=13 && hash(x,y,38)<.7) c=INK;
            set(x0+x,y0+y,c);
        }
    }
    static void gauzeSide(int x0,int y0) {
        for(int y=0;y<12;y++) for(int x=0;x<16;x++) set(x0+x,y0+y,(x%2==0 && y%2==0)?WHITE_SHADE:hash(x,y,39)<.06?0xD9D5CB:WHITE);
    }
    static void gauzeEnd(int x0,int y0) {
        for(int y=0;y<12;y++) for(int x=0;x<12;x++) {
            double d=Math.hypot(x-5.5,y-5.5);
            int c=((int)(d*1.4))%2==0?WHITE:WHITE_SHADE;
            if(d<1.4) c=0xB8B4AA;
            set(x0+x,y0+y,c);
        }
    }
    static void carton(int x0,int y0) {
        for(int y=0;y<12;y++) for(int x=0;x<24;x++) {
            int c=WHITE;
            if(y<=1) c=BLUE;
            if(y==10 || y==11) c=CROSS;
            if(y>=4 && y<=6 && x>=3 && x<=18 && hash(x,y,40)<.75 && x%5!=2) c=BLUE_DARK;
            if(y==8 && x>=3 && x<=12 && hash(x,y,41)<.6) c=INK;
            set(x0+x,y0+y,c);
        }
    }
    static void cartonEnd(int x0,int y0) {
        for(int y=0;y<8;y++) for(int x=0;x<12;x++) set(x0+x,y0+y,y<=1?BLUE:y>=6?CROSS:WHITE_SHADE);
    }
    static void cartonTop(int x0,int y0) {
        for(int y=0;y<8;y++) for(int x=0;x<24;x++) set(x0+x,y0+y,x%8==0?WHITE_SHADE:WHITE);
    }
    static void foil(int x0,int y0) {
        for(int y=0;y<10;y++) for(int x=0;x<24;x++) {
            int c=hash(x,y,42)<.12?SILVER_HI:SILVER;
            if(x%5==4) c=SILVER_DARK;
            set(x0+x,y0+y,c);
        }
    }
    static void bubble(int x0,int y0) {
        for(int y=0;y<6;y++) for(int x=0;x<6;x++) set(x0+x,y0+y,x+y<4?SILVER_HI:x+y>7?SILVER_DARK:SILVER);
    }
    static void steel(int x0,int y0) {
        for(int y=0;y<6;y++) for(int x=0;x<6;x++) set(x0+x,y0+y,y<3?STEEL:STEEL_DARK);
    }
    static void barrel(int x0,int y0) {
        for(int y=0;y<10;y++) for(int x=0;x<24;x++) {
            int c=y<3?BARREL:BARREL_SHADE;
            if(y==4 && x%3==0 && x>2 && x<21) c=0x8A9094;
            if(y==5 && x%6==0 && x>2 && x<21) c=0x6A7076;
            set(x0+x,y0+y,c);
        }
    }
    static void rod(int x0,int y0) {
        for(int y=0;y<6;y++) for(int x=0;x<24;x++) set(x0+x,y0+y,y<2?WHITE:WHITE_SHADE);
    }
    static void cap(int x0,int y0) {
        for(int y=0;y<6;y++) for(int x=0;x<16;x++) set(x0+x,y0+y,y<2?0x5A92D8:BLUE);
    }
    static void thumb(int x0,int y0) {
        for(int y=0;y<8;y++) for(int x=0;x<8;x++) set(x0+x,y0+y,(x+y)<6?WHITE:WHITE_SHADE);
    }
}
