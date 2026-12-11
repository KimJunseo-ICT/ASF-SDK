import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Safe atlas: Salewa-style pixel art, 256x256 texels written x2 (512 px). Worn charcoal enamel over steel (swapped with the drawer's greige at the user's request), white control
 * plate, chrome key cylinder and combination dial. Regions match SafeShape materials (all centred):
 *   body back 0,0,64,64 | body front lip 0,64,64,64 | body sides 64,0,64,64 | body top/bottom 64,64,64,64
 *   door front 128,0,48,56 | door inside 128,64,48,56 | door edges 176,0,8,56 / 184,0,48,8 | hinge 184,8,16,16
 *   interior 192,0,64,64
 *   (1/128 texels) plate 0,128,44,20 + edge 52,128,4,4 | key 48,128,8,8 + side 56,128,4,4
 *   dial 64,128,24,24 | chrome side 88,128,4,4 | knob 96,128,16,16
 * Run: java tools/GenerateSafeAtlas.java [out.png]
 */
public class GenerateSafeAtlas {
    static final int HI=0x5C6166,LIGHT=0x484C51,BASE=0x3C4044,SHADE=0x35383C,DARK=0x2A2D30,GRIME=0x222427,RUST=0x6E5A44,
            INNER=0x3E3D39,INNER_DARK=0x31302D,
            WHITE=0xE9E8E2,WHITE_SHADE=0xCFCEC8,WHITE_EDGE=0xB4B3AD,
            CHROME_HI=0xDADDE0,CHROME=0xB2B6BA,CHROME_SHADE=0x868A8E,CHROME_DARK=0x55585B,BLACK=0x1E1F21;
    static final int[][] px=new int[256][256];

    public static void main(String[] args) throws Exception {
        String out=args.length>0?args[0]:"src/main/resources/assets/minecrafteft/textures/block/safe_atlas.png";
        for(int[] row:px) java.util.Arrays.fill(row,BASE);
        fill(0,0,64,64,(x,y)->enamel(x,y,1));
        fill(0,64,64,64,(x,y)->y==0||x==0?HI:enamel(x,y,2));
        fill(64,0,64,64,(x,y)->y>=61?grime(x,y,3):enamel(x,y,3));
        fill(64,64,64,64,(x,y)->enamel(x,y,4));
        // Door front: a pressed border three texels in (shadow line above/left, lit line below/right), grime low down.
        fill(128,0,48,56,(x,y)->{
            if(x==0||y==0) return HI;
            if(x==47||y==55) return DARK;
            boolean inX=x>=3&&x<=44,inY=y>=3&&y<=52;
            if(inX&&inY&&(x==3||y==3)) return DARK;
            if(inX&&inY&&(x==44||y==52)) return HI;
            if(y>=48 && hash(x,y,5)<(y-47)*.08) return grime(x,y,5);
            return enamel(x,y,5);
        });
        fill(128,64,48,56,(x,y)->x==0||y==0||x==47||y==55?SHADE:hash(x,y,6)<.08?SHADE:LIGHT);
        fill(176,0,8,56,(x,y)->x==0?LIGHT:SHADE);
        fill(184,0,48,8,(x,y)->y==0?LIGHT:SHADE);
        fill(184,8,16,16,(x,y)->y<3?CHROME_HI:y>12?CHROME_DARK:hash(x,y,7)<.15?CHROME_SHADE:CHROME);
        fill(192,0,64,64,(x,y)->hash(x,y,8)<.16?INNER_DARK:INNER);
        // Control plate: white with soft lower shading and a smudge or two.
        fill(0,128,44,20,(x,y)->{
            if(y>=17||x==0||x==43) return WHITE_EDGE;
            if(y>=14) return WHITE_SHADE;
            return hash(x,y,9)<.06?WHITE_SHADE:WHITE;
        });
        fill(52,128,4,4,(x,y)->WHITE_EDGE);
        // Key cylinder: chrome face with a dark vertical slot.
        fill(48,128,8,8,(x,y)->{
            double d=Math.hypot(x-3.5,y-3.5);
            if(x>=3&&x<=4&&y>=1&&y<=6) return BLACK;
            return d>3.2?CHROME_SHADE:d<1.5?CHROME_HI:CHROME;
        });
        fill(56,128,4,4,(x,y)->CHROME_SHADE);
        // Dial: chrome bezel, black ring with white ticks (long every fifth), chrome centre.
        fill(64,128,24,24,(x,y)->{
            double dx=x-11.5,dy=y-11.5,d=Math.hypot(dx,dy);
            if(d>=11) return CHROME_SHADE;
            if(d>=10) return CHROME_HI;
            if(d>=6.5) {
                double a=Math.toDegrees(Math.atan2(dy,dx))+360;
                int tick=(int)Math.round(a/9)%40;
                boolean on=Math.abs(a-Math.round(a/9)*9)<2.6;
                if(on && (tick%5==0 ? d<9.8 : d>=8.3)) return 0xE6E6E0;
                return BLACK;
            }
            return d>=5.5?CHROME_DARK:CHROME;
        });
        fill(88,128,4,4,(x,y)->y==0?CHROME_HI:CHROME_SHADE);
        // Knob: knurled chrome rim, domed centre with a pointer notch at the top.
        fill(96,128,16,16,(x,y)->{
            double dx=x-7.5,dy=y-7.5,d=Math.hypot(dx,dy);
            if(Math.abs(dx)<1 && dy<-4 && d<7.5) return BLACK;
            if(d>=6.5) return ((int)Math.round(Math.toDegrees(Math.atan2(dy,dx))/15)&1)==0?CHROME_DARK:CHROME;
            if(d>=5.5) return CHROME_SHADE;
            return dx+dy<-3?CHROME_HI:CHROME;
        });
        var img=new BufferedImage(512,512,BufferedImage.TYPE_INT_RGB);
        for(int y=0;y<512;y++) for(int x=0;x<512;x++) img.setRGB(x,y,px[y/2][x/2]);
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
    static double noise(double x,double y,double cx,double cy,int salt) {
        double fx=x/cx,fy=y/cy;
        int ix=(int)Math.floor(fx),iy=(int)Math.floor(fy);
        double tx=fx-ix,ty=fy-iy;
        tx=tx*tx*(3-2*tx);ty=ty*ty*(3-2*ty);
        double a=hash(ix,iy,salt),b=hash(ix+1,iy,salt),c=hash(ix,iy+1,salt),d=hash(ix+1,iy+1,salt);
        return (a*(1-tx)+b*tx)*(1-ty)+(c*(1-tx)+d*tx)*ty;
    }
    /** Worn enamel: blotchy tone, short bright scratches, rare rust pits. */
    static int enamel(int x,int y,int salt) {
        double r=hash(x,y,salt);
        if(r<.004) return RUST;
        // Scratches: short horizontal-ish runs where a stretched noise peaks.
        if(noise(x,y,6,1,salt+20)>.9 && hash(x/3,y,salt+21)<.5) return HI;
        double n=noise(x,y,7,7,salt+30);
        if(r<.035) return SHADE;
        return n<.16?SHADE:n>.88?LIGHT:BASE;
    }
    static int grime(int x,int y,int salt) { return hash(x,y,salt+40)<.4?GRIME:DARK; }
}
