import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Hazard 4 Takedown sling bag atlas (MultiCam): Minecraft-style pixel art like the Salewa kit, 128x128 texels
 * written x2 (256 px). One texel = TakedownBagShape.PIXEL (.0125 blocks).
 * Run: java tools/GenerateTakedownAtlas.java
 * Regions {x,y,w,h} match TakedownBagShape materials:
 *   shell front 0,0,28,68 | back 28,0,28,68 | side 56,0,16,68 | top/bottom 72,0,28,16
 *   webbing 72,16,32,8 | strap 72,24,8,36 | buckle 80,24,16,8 | velcro 80,32,16,16 | logo 96,32,12,12
 *   top pocket 100,0,28,16 | middle pocket 0,68,28,24 | lower pocket 28,68,28,32
 *   back pad 56,68,24,12 | back panel 80,48,28,56 | sling 108,16,12,64
 */
public class GenerateTakedownAtlas {
    // MultiCam: tan base, light sand, olive green, brown, dark branch specks.
    static final int TAN=0x8B7D5A,TAN_SHADE=0x7C6F4F,LIGHT=0xA8996F,LIGHT_HI=0xB8AA80,
            GREEN=0x6B6A45,GREEN_DARK=0x5A5A3A,BROWN=0x5E4B33,DARK=0x3F3A2A,
            WEB_DARK=0x55503A,WEB=0x7A6F50,WEB_LIGHT=0x938764,ZIP=0x2E2B22,
            PLASTIC=0x2A2A26,PLASTIC_LIGHT=0x42423C,MESH_DARK=0x2F2C24,MESH=0x48443A,MESH_LIGHT=0x5C574A,
            VELCRO_DARK=0x6C6249,VELCRO=0x80755A;
    static final int[][] px=new int[128][128];

    public static void main(String[] args) throws Exception {
        String out=args.length>0?args[0]:"src/main/resources/assets/minecrafteft/textures/item/takedown_atlas.png";
        for(int[] row:px) java.util.Arrays.fill(row,TAN);
        front(0,0);back(28,0);side(56,0);ends(72,0);
        webbing(72,16);strap(72,24);buckle(80,24);velcro(80,32);logo(96,32);
        pocket(100,0,28,16,7,true);pocket(0,68,28,24,8,true);pocket(28,68,28,32,9,false);
        pad(56,68);panel(80,48);sling(108,16);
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
    /** Smooth value noise with cells of {@code cell} texels. */
    static double noise(double x,double y,int cell,int salt) {
        double fx=x/cell,fy=y/cell;
        int ix=(int)Math.floor(fx),iy=(int)Math.floor(fy);
        double tx=fx-ix,ty=fy-iy;
        tx=tx*tx*(3-2*tx);ty=ty*ty*(3-2*ty);
        double a=hash(ix,iy,salt),b=hash(ix+1,iy,salt),c=hash(ix,iy+1,salt),d=hash(ix+1,iy+1,salt);
        return (a*(1-tx)+b*tx)*(1-ty)+(c*(1-tx)+d*tx)*ty;
    }
    static void set(int x,int y,int c) { if(x>=0 && y>=0 && x<128 && y<128) px[y][x]=c; }

    /**
     * MultiCam at texel (x, y) of a panel: soft sand and tan fields, olive blobs, brown blobs over them
     * and thin dark branch specks. {@code salt} gives each panel its own pattern.
     */
    static int camo(int x,int y,int salt) {
        double sand=noise(x,y,7,salt),green=noise(x+3,y*1.2,5,salt+11),brown=noise(x*1.1,y+5,4,salt+23);
        int c=sand>.58?LIGHT:TAN;
        if(green>.62) c=GREEN;
        if(green>.78) c=GREEN_DARK;
        if(brown>.72) c=BROWN;
        // Branch specks: short dark dashes where a fine noise peaks inside the brown and green fields.
        if(noise(x,y,2,salt+31)>.80 && (brown>.55 || green>.55)) c=DARK;
        double r=hash(x,y,salt+41);
        if(c==TAN && r<.08) c=TAN_SHADE;
        if(c==LIGHT && r<.06) c=LIGHT_HI;
        return c;
    }
    static int shade(int c) {
        return c==LIGHT_HI?LIGHT:c==LIGHT?TAN:c==TAN?TAN_SHADE:c==TAN_SHADE?GREEN_DARK:c==GREEN?GREEN_DARK:c==BROWN?DARK:c;
    }
    static int light(int c) {
        return c==TAN_SHADE?TAN:c==TAN?LIGHT:c==LIGHT?LIGHT_HI:c==GREEN_DARK?GREEN:c==DARK?BROWN:c;
    }
    static boolean stitch(int x,int y,int x0,int y0,int x1,int y1) {
        boolean onX=(x==x0 || x==x1) && y>=y0 && y<=y1,onY=(y==y0 || y==y1) && x>=x0 && x<=x1;
        return (onX && y%2==0) || (onY && x%2==0);
    }

    /**
     * Outer shell front, projected in bag space: u 0..27 across (body is ~24 wide, centred), v 0 at the bag
     * top (.43) down to 67 at the bottom. Mostly covered by the pockets, so it carries the shell seams.
     */
    static void front(int x0,int y0) {
        for(int y=0;y<68;y++) for(int x=0;x<28;x++) {
            int c=camo(x,y,1);
            if(x<=3) c=light(c);
            if(x>=24) c=shade(c);
            if(stitch(x,y,3,2,24,65)) c=WEB_DARK;
            set(x0+x,y0+y,c);
        }
    }
    /** Body side of the shell: darker, the padded panel covers most of it. */
    static void back(int x0,int y0) {
        for(int y=0;y<68;y++) for(int x=0;x<28;x++) {
            int c=shade(camo(x,y,2));
            if(stitch(x,y,3,2,24,65)) c=WEB_DARK;
            set(x0+x,y0+y,c);
        }
    }
    /** Side walls: a zipper running the whole length near the back edge (u 4..5). */
    static void side(int x0,int y0) {
        for(int y=0;y<68;y++) for(int x=0;x<16;x++) {
            int c=camo(x,y,3);
            if(x==3 || x==6) c=WEB_DARK;
            if(x==4 || x==5) c=(x+y)%2==0?ZIP:MESH;
            if(x>=13) c=shade(c);
            set(x0+x,y0+y,c);
        }
    }
    /** Top and bottom domes: the main zipper across (rows 7..8). */
    static void ends(int x0,int y0) {
        for(int y=0;y<16;y++) for(int x=0;x<28;x++) {
            int c=camo(x,y,4);
            if(y==6 || y==9) c=WEB_DARK;
            if(y==7 || y==8) c=(x+y)%2==0?ZIP:MESH;
            set(x0+x,y0+y,c);
        }
    }
    /** MOLLE row: coyote nylon webbing with bar tacks every five texels. */
    static void webbing(int x0,int y0) {
        for(int y=0;y<8;y++) for(int x=0;x<32;x++) {
            int c=y%2==0?WEB_LIGHT:WEB;
            if(y==7) c=WEB_DARK;
            if(x%5==0) c=WEB_DARK;
            set(x0+x,y0+y,c);
        }
    }
    /** Handle and compression strap: coyote webbing with ribs along its length. */
    static void strap(int x0,int y0) {
        for(int y=0;y<36;y++) for(int x=0;x<8;x++) {
            int c=x%2==0?WEB_LIGHT:WEB;
            if(x==0 || x==7) c=WEB_DARK;
            if(y%9==0) c=WEB_DARK;
            set(x0+x,y0+y,c);
        }
    }
    /** Black plastic buckle with its slot. */
    static void buckle(int x0,int y0) {
        for(int y=0;y<8;y++) for(int x=0;x<16;x++) {
            int c=y<3?PLASTIC_LIGHT:PLASTIC;
            if(y==0 || y==7 || x==0 || x==15) c=MESH_DARK;
            if(y>=3 && y<=4 && x>=4 && x<=11) c=MESH_DARK;
            set(x0+x,y0+y,c);
        }
    }
    /** Loop velcro panel: slightly darker fuzzy field with a stitched edge. */
    static void velcro(int x0,int y0) {
        for(int y=0;y<16;y++) for(int x=0;x<16;x++) {
            int c=hash(x,y,51)<.5?VELCRO:VELCRO_DARK;
            if(stitch(x,y,1,1,14,14)) c=WEB_DARK;
            set(x0+x,y0+y,c);
        }
    }
    /** Hazard 4 diamond patch, centred (the face shows the middle ~4 texels). */
    static void logo(int x0,int y0) {
        for(int y=0;y<12;y++) for(int x=0;x<12;x++) {
            int d=Math.abs(x*2-11)+Math.abs(y*2-11);
            int c=d<=5?LIGHT_HI:d<=8?DARK:BROWN;
            if(d<=2) c=DARK;
            set(x0+x,y0+y,c);
        }
    }
    /**
     * Zippered pocket face, centred: camo with a stitched border, a zipper along the top edge and, on
     * the lower pocket, a darker bottom where it bulges.
     */
    static void pocket(int x0,int y0,int w,int h,int salt,boolean zipTop) {
        for(int y=0;y<h;y++) for(int x=0;x<w;x++) {
            int c=camo(x,y,salt);
            if(y<=h/2-8 || x<=w/2-9) c=light(c);
            if(x>=w/2+9) c=shade(c);
            if(!zipTop && y>=h/2+11) c=shade(c);
            if(stitch(x,y,2,2,w-3,h-3)) c=WEB_DARK;
            if(zipTop && (y==h/2-6 || y==h/2-5) && x>2 && x<w-3) c=(x+y)%2==0?ZIP:MESH;
            set(x0+x,y0+y,c);
        }
    }
    /** Ventilated foam pad: dark spacer mesh with a lighter rim. */
    static void pad(int x0,int y0) {
        for(int y=0;y<12;y++) for(int x=0;x<24;x++) {
            int c=(x+y)%2==0?MESH:MESH_DARK;
            if((x%3==0 && y%3==0)) c=MESH_LIGHT;
            if(y<=3 || y>=8 || x<=4 || x>=19) c=y<=3?MESH_LIGHT:MESH;
            set(x0+x,y0+y,c);
        }
    }
    /** Back panel between the pads: dark mesh with a stitched outline. */
    static void panel(int x0,int y0) {
        for(int y=0;y<56;y++) for(int x=0;x<28;x++) {
            int c=hash(x,y,61)<.5?MESH_DARK:MESH;
            if(stitch(x,y,4,1,23,54)) c=MESH_LIGHT;
            set(x0+x,y0+y,c);
        }
    }
    /** Padded sling: camo face (u 0..5) with webbing edges, stitched every few texels. */
    static void sling(int x0,int y0) {
        for(int y=0;y<64;y++) for(int x=0;x<12;x++) {
            int c=camo(x,y,71);
            if(x==0 || x==5) c=WEB_DARK;
            if(x>5) c=WEB;
            if(y%8==0 && x>0 && x<5) c=WEB_DARK;
            set(x0+x,y0+y,c);
        }
    }
}
