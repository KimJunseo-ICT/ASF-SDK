import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashMap;
import java.util.Map;

/**
 * Marked dogtag (Soppo) atlas. Ordinary stamped steel dogtags (embossed operator lines, no character name) that a
 * PMC dresses in Soppo-themed trim, after the Soppo "Love" head frame: a pink-red rubber silencer with a black/red
 * checker run over the top-right corner, cyan dots and a gold sparkle; a small gas cylinder charm with a cyan band
 * and a pressure gauge; a red pull strap with white marks. The second tag wears a plain black silencer.
 * 128x128 texels painted at 4 sub-pixels per texel (512 px).
 * Run: java tools/GenerateSoppoDogtagAtlas.java
 * Regions {x,y,w,h} in texels:
 *   tag face 0,0,26,46 | tag back 26,0,26,46 | silencer front 52,0,30,50 | back 82,0,30,50 | side 112,0,6,50
 *   steel 120,0,6,6 | chain link 126,0,2,6 | bead 120,8,6,6 | ring 120,16,6,6 | valve 120,24,6,6 | cylinder end 120,32,6,6 | gauge 118,40,8,8
 *   second tag face 0,52,22,40 | back 22,52,22,40 | silencer front 44,52,26,44 | back 70,52,26,44 | side 96,52,6,44
 *   silencer top/bottom 0,93,30,6 | second 30,93,26,6
 *   cylinder body 0,100,20,10 | strap front 24,100,6,20 | strap back 30,100,6,20 | strap edge 36,100,4,4
 */
public class GenerateSoppoDogtagAtlas {
    static final int BLACK_HI=0x3A3A42,BLACK_LIGHT=0x2A2A31,BLACK=0x212127,BLACK_SHADE=0x1A1A1E,BLACK_DARK=0x111114,
            RED_HI=0xF0708A,PINK_LIGHT=0xFFB3C8,RED_LIGHT=0xE04664,RED=0xC9294A,RED_SHADE=0x9A1C38,RED_DARK=0x5E1727,
            GOLD_HI=0xFFF1B0,GOLD=0xE8C96A,GOLD_DARK=0x9C8040,CYAN=0x46D8E6,CYAN_DARK=0x1E8E9C,WHITE=0xF4F1EA,
            STEEL_HI=0xE2E7E9,STEEL_LIGHT=0xC9D0D3,STEEL=0xB1BABE,STEEL_MID=0x98A2A7,STEEL_DARK=0x6B747A,STEEL_DEEP=0x464D52;
    static final int SUB=4,SIZE=128*SUB;
    static final int[][] px=new int[SIZE][SIZE];

    public static void main(String[] args) throws Exception {
        String out=args.length>0?args[0]:"src/main/resources/assets/minecrafteft/textures/item/soppo_dogtag_atlas.png";
        for(int[] row:px) java.util.Arrays.fill(row,BLACK);
        frontTag(0,0);
        backTag(26,0,26,46,5.5F,11);
        silencer(52,0,30,50,13,23,true,true);
        silencer(82,0,30,50,13,23,true,false);
        side(112,0,6,50,true);
        texels(120,0,6,6,(x,y)->x+y<3?STEEL_HI:x+y>8?STEEL_DARK:STEEL);
        texels(120,8,6,6,(x,y)->x+y<3?STEEL_HI:x+y>7?STEEL_DEEP:STEEL_MID);
        texels(120,16,6,6,(x,y)->x+y<4?STEEL_HI:x+y>8?STEEL_DARK:STEEL_LIGHT);
        texels(120,24,6,6,(x,y)->x==0||y==0?BLACK_HI:x==5||y==5?BLACK_DARK:hash(x,y,3)>.8?BLACK_LIGHT:BLACK);
        texels(120,32,6,6,(x,y)->{ double d=Math.hypot(x-2.5,y-2.5);return d<1.2?STEEL_MID:d<2.2?STEEL_LIGHT:STEEL; });
        gauge(118,40);
        plainTag(0,52,22,40);
        backTag(22,52,22,40,4.5F,13);
        silencer(44,52,26,44,11,20,false,true);
        silencer(70,52,26,44,11,20,false,false);
        side(96,52,6,44,false);
        edge(0,93,30,6,true);
        edge(30,93,26,6,false);
        cylinder(0,100,20,10);
        strap(24,100,6,20,true);
        strap(30,100,6,20,false);
        texels(36,100,4,4,(x,y)->RED_SHADE);
        texels(126,0,2,6,(x,y)->STEEL_DEEP);
        var img=new BufferedImage(SIZE,SIZE,BufferedImage.TYPE_INT_RGB);
        for(int y=0;y<SIZE;y++) for(int x=0;x<SIZE;x++) img.setRGB(x,y,px[y][x]);
        javax.imageio.ImageIO.write(img,"png",new File(out));
        System.out.println("Wrote "+new File(out).getAbsolutePath());
    }

    // ---- Painting helpers: texel coordinates, or sub-pixel coordinates (4 per texel) for fine detail ----
    interface Paint { int at(int x,int y); }
    static void texels(int x0,int y0,int w,int h,Paint p) { for(int y=0;y<h;y++) for(int x=0;x<w;x++) tex(x0+x,y0+y,p.at(x,y)); }
    /** Per sub-pixel inside a texel box; the painter gets sub-pixel coordinates relative to the box. */
    static void subs(int x0,int y0,int w,int h,Paint p) {
        for(int y=0;y<h*SUB;y++) for(int x=0;x<w*SUB;x++) sub(x0*SUB+x,y0*SUB+y,p.at(x,y));
    }
    static void tex(int x,int y,int c) { for(int j=0;j<SUB;j++) for(int i=0;i<SUB;i++) sub(x*SUB+i,y*SUB+j,c); }
    static void sub(int x,int y,int c) { if(x>=0 && y>=0 && x<SIZE && y<SIZE) px[y][x]=c; }
    static double hash(int x,int y,int salt) {
        long h=x*73856093L^y*19349663L^salt*83492791L;
        h^=h>>>13;h*=0x5bd1e995L;h^=h>>>15;
        return (h&0xffff)/65536.0;
    }
    static int black(int x,int y,int salt) { double r=hash(x,y,salt);return r<.07?BLACK_SHADE:r>.95?BLACK_LIGHT:BLACK; }
    static int shade(int c,float f) {
        int r=Math.min(255,Math.round(((c>>16)&255)*f)),g=Math.min(255,Math.round(((c>>8)&255)*f)),b=Math.min(255,Math.round((c&255)*f));
        return r<<16|g<<8|b;
    }
    /** Signed distance (texels) to a rounded rectangle of half size hw x hh, corner radius r, centred at (cx,cy). */
    static float rounded(float x,float y,float cx,float cy,float hw,float hh,float r) {
        float qx=Math.abs(x-cx)-(hw-r),qy=Math.abs(y-cy)-(hh-r);
        return (float)Math.hypot(Math.max(qx,0),Math.max(qy,0))+Math.min(Math.max(qx,qy),0)-r;
    }

    /** 3x5 pixel font (sub-pixels), {@code scale} sub-pixels per font pixel. */
    static final Map<Character,String[]> FONT=new HashMap<>();
    static {
        String[][] g={
            {"A","010","101","111","101","101"},{"B","110","101","110","101","110"},{"C","011","100","100","100","011"},
            {"D","110","101","101","101","110"},{"E","111","100","110","100","111"},{"F","111","100","110","100","100"},
            {"G","011","100","101","101","011"},{"I","111","010","010","010","111"},{"K","101","101","110","101","101"},
            {"L","100","100","100","100","111"},{"M","101","111","111","101","101"},{"N","110","101","101","101","101"},
            {"O","111","101","101","101","111"},{"P","110","101","110","100","100"},{"R","110","101","110","101","101"},
            {"S","011","100","010","001","110"},{"T","111","010","010","010","010"},{"U","101","101","101","101","111"},
            {"V","101","101","101","101","010"},{"Y","101","101","010","010","010"},
            {"0","111","101","101","101","111"},{"1","010","110","010","010","111"},{"2","110","001","010","100","111"},
            {"3","110","001","010","001","110"},{"4","101","101","111","001","001"},{"5","111","100","110","001","110"},
            {"6","011","100","111","101","111"},{"7","111","001","010","010","010"},{"8","111","101","111","101","111"},
            {"9","111","101","111","001","110"},
            {"-","000","000","111","000","000"},{"+","000","010","111","010","000"},{" ","000","000","000","000","000"}};
        for(var e:g) FONT.put(e[0].charAt(0),new String[]{e[1],e[2],e[3],e[4],e[5]});
    }
    static void text(int sx,int sy,String s,int scale,int c) {
        for(int i=0;i<s.length();i++) {
            String[] g=FONT.get(s.charAt(i));
            for(int y=0;y<5;y++) for(int x=0;x<3;x++) if(g[y].charAt(x)=='1')
                for(int j=0;j<scale;j++) for(int k=0;k<scale;k++) sub(sx+(i*4+x)*scale+k,sy+y*scale+j,c);
        }
    }
    /**
     * Embossed lettering: the model raises the letters as geometry, so the face only carries the shadow they cast
     * (below right) and a darker steel under them.
     */
    static void embossed(float tx,float ty,String s,int scale) {
        int x=Math.round(tx*SUB),y=Math.round(ty*SUB);
        text(x+1,y+2,s,scale,STEEL_DARK);text(x,y,s,scale,STEEL_MID);
    }
    /** Stamped (debossed) lettering: dark letters, light lip. */
    static void stamped(float tx,float ty,String s,int scale) {
        int x=Math.round(tx*SUB),y=Math.round(ty*SUB);
        text(x+1,y+1,s,scale,STEEL_HI);text(x,y,s,scale,STEEL_DARK);
    }

    /** Brushed steel with a rolled edge and the chain hole at (w/2, holeY) texels, following the tag's round corners. */
    static void steel(int x0,int y0,int w,int h,float holeY,int salt) {
        float cx=w/2F;
        subs(x0,y0,w,h,(x,y)->{
            float tx=(x+.5F)/SUB,ty=(y+.5F)/SUB;
            double streak=hash(0,y/2,salt)*.10+hash(x/9,y,salt+1)*.05;
            int c=shade(STEEL,(float)(.94+streak));
            float e=-rounded(tx,ty,w/2F,h/2F,w/2F,h/2F,4.5F);
            if(e<1.1F) c=STEEL_LIGHT;
            if(e<.45F) c=ty<h/2F?STEEL_HI:STEEL_DARK;
            if(hash(x,y,salt+7)>.996) c=STEEL_HI;
            // Square hole inside the model's block eyelet.
            float d=Math.max(Math.abs(tx-cx),Math.abs(ty-holeY));
            if(d<1.5F) c=d<1.1F?0x2A2E31:STEEL_DEEP;
            return c;
        });
    }

    /**
     * Front tag face (26x46): four embossed operator lines like a real tag (no character name), and small stickers:
     * a red/black checker strip and three cyan triangles low down, a gold sparkle beside the hole.
     */
    static void frontTag(int x0,int y0) {
        steel(x0,y0,26,46,5.5F,3);
        embossed(x0+3.2F,y0+11.5F,"OPERATOR",2);
        embossed(x0+3.2F,y0+15F,"0221 0702",2);
        embossed(x0+3.2F,y0+18.5F,"O POS",2);
        embossed(x0+3.2F,y0+22F,"NO PREF",2);
        subs(x0+3,y0+29,14,4,(x,y)->{
            if(x<2 || y<2 || x>=54 || y>=14) return WHITE;
            return (((x-2)/4)+((y-2)/4))%2==0?RED:BLACK_SHADE;
        });
        for(int k=0;k<3;k++) triangle(x0+5.5F+k*5,y0+37.5F,1.9F);
        sparkle(x0+19.5F,y0+5.5F,2.6F);
    }
    /** Downward triangle (cyan with a dark rim), centre at texel (cx,cy). */
    static void triangle(float cx,float cy,float r) {
        for(int y=Math.round((cy-r)*SUB);y<=Math.round((cy+r)*SUB);y++) for(int x=Math.round((cx-r-.5F)*SUB);x<=Math.round((cx+r+.5F)*SUB);x++) {
            float dx=(x+.5F)/SUB-cx,dy=(y+.5F)/SUB-cy;
            float half=(r-dy)*.62F;
            if(dy>=-r && dy<=r && Math.abs(dx)<=half) sub(x,y,Math.abs(dx)>half-.3F || dy<-r+.3F?CYAN_DARK:CYAN);
        }
    }
    /** Gold four-point sparkle (the head frame's star burst). */
    static void sparkle(float cx,float cy,float r) {
        for(int y=Math.round((cy-r)*SUB);y<=Math.round((cy+r)*SUB);y++) for(int x=Math.round((cx-r)*SUB);x<=Math.round((cx+r)*SUB);x++) {
            float dx=Math.abs((x+.5F)/SUB-cx),dy=Math.abs((y+.5F)/SUB-cy);
            float f=(float)(Math.sqrt(dx/r)+Math.sqrt(dy/r));
            if(f<=1) sub(x,y,f<.55F?GOLD_HI:GOLD);
            else if(f<=1.12F) sub(x,y,GOLD_DARK);
        }
    }
    /** Back of a tag: stamped serial lines and a barcode. */
    static void backTag(int x0,int y0,int w,int h,float holeY,int salt) {
        steel(x0,y0,w,h,holeY,salt);
        float y=holeY+5;
        stamped(x0+3,y0+y,"SN 0221-0702",1);
        stamped(x0+3,y0+y+2.2F,"PMC ISSUE",1);
        int bx=(x0+3)*SUB,by=Math.round((y0+y+5)*SUB),bw=(w-6)*SUB;
        for(int i=0;i<bw;i++) if(hash(i/2,0,salt+21)>.45) for(int j=0;j<10;j++) sub(bx+i,by+j,STEEL_DEEP);
    }
    /** Second tag front: the same embossed lines, no stickers. */
    static void plainTag(int x0,int y0,int w,int h) {
        steel(x0,y0,w,h,4.5F,17);
        embossed(x0+2.6F,y0+10,"OPERATOR",2);
        embossed(x0+2.6F,y0+13.5F,"0221 0702",2);
        embossed(x0+2.6F,y0+17,"O POS",2);
        embossed(x0+2.6F,y0+20.5F,"NO PREF",2);
    }

    /** Stepped corner profiles {inset, height}, the same as {@code SoppoDogtagShape}: outer ring, opening, lip opening. */
    static final float[][] OUTER={{4,1.5F},{1.5F,2}},OPEN={{2.5F,1},{1,1}},LIP_OPEN={{2,1},{.8F,1}};
    /** Half width of a stepped rectangle at {@code y} texels from its centre, or -1 outside it. */
    static float half(float hw,float hh,float[][] steps,float y) {
        float d=hh-Math.abs(y);
        if(d<0) return -1;
        float acc=0;
        for(float[] st:steps) { acc+=st[1];if(d<acc) return hw-st[0]; }
        return hw;
    }
    static boolean inside(float hw,float hh,float[][] steps,float dx,float dy) { return Math.abs(dx)<=half(hw,hh,steps,dy); }
    /** Within {@code e} texels of the stepped outline, on its inside. */
    static boolean near(float hw,float hh,float[][] steps,float dx,float dy,float e) {
        return inside(hw,hh,steps,dx,dy) && !(inside(hw,hh,steps,dx-e,dy) && inside(hw,hh,steps,dx+e,dy) && inside(hw,hh,steps,dx,dy-e) && inside(hw,hh,steps,dx,dy+e));
    }

    /**
     * Silencer face, projected like the model and top-aligned in the region: the outer ring (tag outline grown by 1.8
     * texels, stepped corners) down to the opening (shrunk by 1.4), then the lip one step lower down to the lip opening
     * (0.8 further in). Main: pink-red rubber, dark outer edge, black pin line, a light pink lip, a checker run over
     * the top-right corner (bottom-left on the back), cyan dots and a gold sparkle top-left. Second: black with a red lip.
     */
    static void silencer(int x0,int y0,int w,int h,float tagW,float tagH,boolean main,boolean front) {
        float cx=w/2F,cy=tagH+1.8F,ow=tagW+1.8F,oh=tagH+1.8F,iw=tagW-1.4F,ih=tagH-1.4F;
        subs(x0,y0,w,h,(x,y)->{
            float dx=(x+.5F)/SUB-cx,dy=(y+.5F)/SUB-cy;
            boolean ring=!inside(iw,ih,OPEN,dx,dy),edge=near(ow,oh,OUTER,dx,dy,.5F),pin=ring && inside(iw+.5F,ih+.5F,OPEN,dx,dy);
            if(!main) {
                int c=black(x/2,y/2,front?51:53);
                if(!ring) c=hash(x/2,y/2,57)>.9?RED_LIGHT:RED;
                if(edge) c=BLACK_DARK;
                return c;
            }
            double r=hash(x/2,y/2,front?31:37);
            int c=r<.08?RED_SHADE:r>.93?RED_LIGHT:RED;
            if(!ring) c=hash(x/2,y/2,39)>.9?PINK_LIGHT:RED_HI;
            if(pin) c=BLACK_SHADE;
            if(edge) c=RED_DARK;
            boolean checker=front?dx>3 && dy<-oh+9:dx<-3 && dy>oh-9;
            if(checker && ring && !pin && !edge) c=((x/6)+(y/6))%2==0?RED:BLACK_SHADE;
            return c;
        });
        if(main && front) {
            sparkle(x0+cx-ow+3.2F,y0+cy-oh+3.6F,2.2F);
            for(float[] d:new float[][]{{-ow+1.4F,oh-12},{ow-1.4F,oh-6},{-ow+1.4F,oh-8.5F}})
                for(int j=-3;j<3;j++) for(int i=-3;i<3;i++) sub(Math.round((x0+cx+d[0])*SUB)+i,Math.round((y0+cy+d[1])*SUB)+j,CYAN);
        }
    }
    /** Silencer edge (depth across, length down): rubber with a centre groove. */
    static void side(int x0,int y0,int w,int h,boolean main) {
        texels(x0,y0,w,h,(x,y)->{
            int c=main?(hash(x,y,41)>.9?RED_LIGHT:RED):black(x,y,41);
            if(x==w/2 || x==w/2-1) c=main?RED_SHADE:BLACK_SHADE;
            return c;
        });
    }
    /** Silencer top and bottom faces (width across, depth down). */
    static void edge(int x0,int y0,int w,int h,boolean main) {
        texels(x0,y0,w,h,(x,y)->{
            int c=main?(hash(x,y,43)>.9?RED_LIGHT:RED):black(x,y,43);
            if(y==h/2 || y==h/2-1) c=main?RED_SHADE:BLACK_SHADE;
            return c;
        });
    }
    /**
     * Gas cylinder body, length across, around down. The model projects the front and back halves mirrored, so it is
     * painted symmetric about the middle: silver, two cyan bands, a black label between them.
     */
    static void cylinder(int x0,int y0,int w,int h) {
        texels(x0,y0,w,h,(x,y)->{
            float d=Math.abs(x+.5F-w/2F);
            int c=y<2?STEEL_HI:y>=h-2?STEEL_DARK:hash(x,y,61)>.9?STEEL_LIGHT:STEEL;
            if(d>=4 && d<6) c=y<2?0x9AF3FA:y>=h-2?CYAN_DARK:CYAN;
            if(d<3 && y>=3 && y<7) c=d>=2.5F?BLACK_DARK:BLACK_LIGHT;
            if(d<2 && y==5 && x%2==0) c=WHITE;
            if(d>=8.5F) c=y<2?STEEL_LIGHT:STEEL_MID;
            return c;
        });
    }
    /** Round gauge face (dial radius 1.9 texels about the region centre): white dial, dark rim, red needle. */
    static void gauge(int x0,int y0) {
        subs(x0,y0,8,8,(x,y)->{
            float dx=(x+.5F)/SUB-4,dy=(y+.5F)/SUB-4,d=(float)Math.hypot(dx,dy);
            if(d>2.1F) return BLACK_DARK;
            if(d>1.65F) return STEEL_DARK;
            int c=WHITE;
            double a=Math.atan2(dx,-dy);
            if(d>1.2F && d<1.5F && Math.abs(a)<2.2 && ((int)((a+3)*4))%2==0) c=BLACK_LIGHT;
            float t=dx*.71F-dy*.71F,n=Math.abs(dx*.71F+dy*.71F);
            if(t>-.2F && t<1.3F && n<.2F) c=RED;
            if(d<.3F) c=BLACK_DARK;
            return c;
        });
    }
    /** Red pull strap: stitched border, white marks (a box, a block, a sparkle, a bar). */
    static void strap(int x0,int y0,int w,int h,boolean front) {
        subs(x0,y0,w,h,(x,y)->{
            float tx=(x+.5F)/SUB,ty=(y+.5F)/SUB;
            int c=hash(x/2,y/2,front?71:73)>.92?RED_LIGHT:RED;
            if(tx<.6F || tx>w-.6F) c=RED_SHADE;
            if((tx>.9F && tx<1.15F || tx>w-1.15F && tx<w-.9F) && ((int)(ty*2))%2==0) c=RED_DARK;
            if(!front) return c;
            if(ty>3 && ty<5.2F && tx>1.5F && tx<4.5F) c=(tx<1.9F || tx>4.1F || ty<3.4F || ty>4.8F)?WHITE:RED;
            if(ty>6.2F && ty<7.6F && tx>1.5F && tx<4.5F) c=WHITE;
            if(ty>13 && ty<13.6F && tx>1.5F && tx<4.5F) c=WHITE;
            return c;
        });
        if(front) {
            float cx=x0+3,cy=y0+10.2F;
            for(int y=Math.round((cy-1.6F)*SUB);y<=Math.round((cy+1.6F)*SUB);y++) for(int x=Math.round((cx-1.6F)*SUB);x<=Math.round((cx+1.6F)*SUB);x++) {
                float dx=Math.abs((x+.5F)/SUB-cx),dy=Math.abs((y+.5F)/SUB-cy);
                if(dx<.22F && dy<1.5F || dy<.22F && dx<1.5F || Math.abs(dx-dy)<.2F && dx<1.05F) sub(x,y,WHITE);
            }
        }
    }
}
