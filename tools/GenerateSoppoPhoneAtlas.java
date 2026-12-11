import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Map;

/**
 * Soppo phone atlas: the tactical phone recoloured after the user's SoppoPhone concept (resource/Phone/SoppoPhone):
 * black housing, red corner bumpers, red/black checker bands, cream slashes, red screen marks, an "AR TEAM" display
 * and a red "SOPPO" plate on the back. Same regions as GeneratePhoneAtlas (192x192 texels) plus keyring hardware,
 * painted at 2 sub-pixels per texel (384 px) so the small lettering stays legible.
 * Run: java tools/GenerateSoppoPhoneAtlas.java
 * Regions {x,y,w,h} in texels: body front 0,0,46,82 | back 46,0,46,82 | side 92,0,8,82 | top 100,0,46,8
 *   screen 0,84,40,68 | screen edge 44,84,4,4 | bumper 100,10,12,14 | tab 114,10,10,6 | button 126,10,6,12
 *   antenna 134,10,6,12 | cap 142,10,6,6 | ring 150,10,6,6 | cord 156,10,4,8
 *   foldable: inner display 50,84,92,82 | inner bezel 142,84,46,82 | hinge barrel 178,0,10,82
 */
public class GenerateSoppoPhoneAtlas {
    static final int BLACK_HI=0x3A3A42,BLACK_LIGHT=0x2A2A31,BLACK=0x212127,BLACK_SHADE=0x1A1A1E,BLACK_DARK=0x111114,
            RED_HI=0xE45A74,RED_LIGHT=0xD03A58,RED=0xBF2240,RED_SHADE=0x951B35,RED_DARK=0x5E1727,
            NAVY=0x0A131D,NAVY_LIGHT=0x111D2B,GRID=0x16263A,PINK=0xF07C94,
            CREAM=0xE3D7B0,GOLD=0xC9B27A,GOLD_DARK=0x7E7052,STEEL=0xB9C6C8,
            TEAL=0x1C2A2E,TEAL_LIGHT=0x46575A,GREY_HI=0xC4BEAE,GREY=0x8E8A82,GREY_DARK=0x55524F,
            METAL_HI=0xE6E8EC,METAL=0xA9AEB6,METAL_DARK=0x6C717A,LED_RED=0xFF5A6A,LED_GREEN=0x7CFF7A;
    static final int SUB=2,SIZE=192*SUB;
    static final int[][] px=new int[SIZE][SIZE];

    public static void main(String[] args) throws Exception {
        String out=args.length>0?args[0]:"src/main/resources/assets/minecrafteft/textures/item/soppo_phone_atlas.png";
        for(int[] row:px) java.util.Arrays.fill(row,BLACK);
        front(0,0);back(46,0);
        texels(92,0,8,82,(x,y)->side(x,y));
        texels(100,0,46,8,(x,y)->{ int c=black(x,y,13);return y==0?BLACK_LIGHT:y==7?BLACK_DARK:y==4?BLACK_SHADE:c; });
        offScreen(0,84);
        // Foldable (same regions as the tactical atlas): inner display across both halves, inner bezel, hinge spine.
        texels(50,84,92,82,(x,y)->{
            int g=x+y;
            if(g>=40 && g<=45) return 0x15171D;
            if(g>=50 && g<=52) return 0x111318;
            if(x==45 || x==46) return 0x101116;
            return hash(x,y,43)>.97?0x0D0E12:0x09090C;
        });
        texels(142,84,46,82,(x,y)->x==0 || y==0 || x==45 || y==81?RED_SHADE:x==1 || y==1 || x==44 || y==80?0x09090B:BLACK_DARK);
        // Hinge barrel (178,0,10,82): black knuckles with dark seams and a red middle knuckle, red ends like the bumpers.
        texels(178,0,10,82,(x,y)->{
            boolean end=y<12 || y>=70,mid=y>33 && y<48;
            int c=end || mid?(hash(x,y,23)<.1?RED_SHADE:RED):black(x,y,17);
            if(x>=4 && x<=6) c=end || mid?RED_LIGHT:BLACK_LIGHT;
            if(x==0 || x==9) c=end || mid?RED_DARK:BLACK_DARK;
            if(y==12 || y==69 || y==33 || y==48) c=BLACK_DARK;
            if(end && (y==1 || y==80)) c=RED_HI;
            return c;
        });
        texels(44,84,4,4,(x,y)->BLACK_DARK);
        bumper(100,10);
        texels(114,10,10,6,(x,y)->y==0?TEAL_LIGHT:x==0||x==9?0x26363A:hash(x,y,31)>.9?0x26363A:TEAL);
        texels(126,10,6,12,(x,y)->y%3==0?BLACK_LIGHT:x==0?BLACK_LIGHT:BLACK_DARK);
        texels(134,10,6,12,(x,y)->y%4==0?RED_SHADE:x<2?RED_DARK:BLACK_DARK);
        texels(142,10,6,6,(x,y)->x+y<4?RED_LIGHT:RED);
        texels(150,10,6,6,(x,y)->x+y<3?METAL_HI:x+y>8?METAL_DARK:METAL);
        texels(156,10,4,8,(x,y)->(y+x)%3==0?RED_SHADE:x==0?RED_LIGHT:RED);
        var img=new BufferedImage(SIZE,SIZE,BufferedImage.TYPE_INT_RGB);
        for(int y=0;y<SIZE;y++) for(int x=0;x<SIZE;x++) img.setRGB(x,y,px[y][x]);
        javax.imageio.ImageIO.write(img,"png",new File(out));
        System.out.println("Wrote "+new File(out).getAbsolutePath());
    }

    // ---- Painting helpers: texel coordinates, or half-texel "sub" coordinates for fine detail ----
    interface Paint { int at(int x,int y); }
    static void texels(int x0,int y0,int w,int h,Paint p) {
        for(int y=0;y<h;y++) for(int x=0;x<w;x++) tex(x0+x,y0+y,p.at(x,y));
    }
    static void tex(int x,int y,int c) { for(int j=0;j<SUB;j++) for(int i=0;i<SUB;i++) sub(x*SUB+i,y*SUB+j,c); }
    static void sub(int x,int y,int c) { if(x>=0 && y>=0 && x<SIZE && y<SIZE) px[y][x]=c; }
    static void rect(int x0,int y0,int w,int h,int c) { for(int y=0;y<h;y++) for(int x=0;x<w;x++) tex(x0+x,y0+y,c); }
    static double hash(int x,int y,int salt) {
        long h=x*73856093L^y*19349663L^salt*83492791L;
        h^=h>>>13;h*=0x5bd1e995L;h^=h>>>15;
        return (h&0xffff)/65536.0;
    }
    static int black(int x,int y,int salt) {
        double r=hash(x,y,salt);
        return r<.07?BLACK_SHADE:r>.95?BLACK_LIGHT:BLACK;
    }

    /** 3x5 pixel font for the lettering, drawn in sub-pixels (each glyph 3 subs wide, 1 sub apart). */
    static final Map<Character,String[]> FONT=Map.ofEntries(
            Map.entry('A',new String[]{"010","101","111","101","101"}),Map.entry('E',new String[]{"111","100","110","100","111"}),
            Map.entry('M',new String[]{"101","111","111","101","101"}),Map.entry('O',new String[]{"111","101","101","101","111"}),
            Map.entry('P',new String[]{"110","101","110","100","100"}),Map.entry('R',new String[]{"110","101","110","101","101"}),
            Map.entry('S',new String[]{"011","100","010","001","110"}),Map.entry('T',new String[]{"111","010","010","010","010"}),
            Map.entry('0',new String[]{"111","101","101","101","111"}),Map.entry('2',new String[]{"110","001","010","100","111"}),
            Map.entry(' ',new String[]{"000","000","000","000","000"}));
    static int textWidth(String s) { return s.length()*4-1; }
    /** Text with its top-left at sub-pixel (sx,sy). */
    static void text(int sx,int sy,String s,int c) {
        for(int i=0;i<s.length();i++) {
            String[] g=FONT.get(s.charAt(i));
            for(int y=0;y<5;y++) for(int x=0;x<3;x++) if(g[y].charAt(x)=='1') sub(sx+i*4+x,sy+y,c);
        }
    }
    /** Text centred in a texel box. */
    static void textIn(int tx,int ty,int tw,int th,String s,int c) {
        text(tx*SUB+(tw*SUB-textWidth(s))/2,ty*SUB+(th*SUB-5+1)/2,s,c);
    }
    static void checker(int x0,int y0,int w,int h,int cell) {
        for(int y=0;y<h;y++) for(int x=0;x<w;x++) tex(x0+x,y0+y,((x/cell)+(y/cell))%2==0?RED:BLACK_SHADE);
    }
    /** Diagonal 45° slash, one texel thick, rising to the right. */
    static void slash(int x0,int y0,int len,int c) { for(int i=0;i<len;i++) { tex(x0+i,y0-i,c);tex(x0+i+1,y0-i,c); } }

    /** Front: black frame with a lettered top strip, checker and red side panels, cream slashes, LEDs and hazard marks. */
    static void front(int x0,int y0) {
        texels(x0,y0,46,82,(x,y)->{
            int c=black(x,y,1);
            if(x==0 || y==0) c=BLACK_HI;
            else if(x==45 || y==81) c=BLACK_DARK;
            boolean ring=x>=3 && x<=42 && y>=7 && y<=74;
            // Its outer texels show as the thin black gap around the 39x67 screen.
            if(ring) c=(x==3 || y==7 || x==42 || y==74)?0x09090B:BLACK_DARK;
            return c;
        });
        // Top strip between the bumpers: SOPPO plate, a small gold mark left and a gold bolt right.
        rect(x0+13,y0+1,20,5,BLACK_DARK);
        for(int x=13;x<33;x++) tex(x0+x,y0+1,BLACK_SHADE);
        textIn(x0+13,y0+1,20,5,"SOPPO",STEEL);
        rect(x0+11,y0+3,1,1,GOLD);rect(x0+10,y0+2,1,1,GOLD_DARK);
        slash(x0+33,y0+5,3,GOLD);
        // Left frame: vertical red marks (tiny lettering) and a red tag; right frame: red/black checker.
        for(int y=12;y<30;y+=3) rect(x0+1,y0+y,2,2,(y/3)%2==0?RED_SHADE:RED);
        checker(x0+43,y0+12,2,16,1);
        // Cream slashes on both sides, and a red panel low on the right.
        slash(x0+0,y0+36,2,CREAM);slash(x0+43,y0+36,2,CREAM);slash(x0+43,y0+54,2,CREAM);
        checker(x0+1,y0+52,2,20,1);
        for(int y=58;y<74;y++) for(int x=43;x<45;x++) tex(x0+x,y0+y,hash(x,y,8)>.75?RED_LIGHT:RED);
        // Bottom: red hazard stripes, two red LED pads.
        for(int i=0;i<4;i++) slash(x0+12+i*3,y0+79,2,RED);
        rect(x0+26,y0+76,4,3,RED_SHADE);rect(x0+27,y0+77,2,1,LED_RED);
        rect(x0+32,y0+76,4,3,RED_SHADE);rect(x0+33,y0+77,2,1,PINK);
    }

    /** Back as seen from behind: red camera ring, AR TEAM display, checker bands and the SOPPO door. */
    static void back(int x0,int y0) {
        texels(x0,y0,46,82,(x,y)->{
            int c=black(x,y,2);
            if(x==0 || y==0) c=BLACK_LIGHT;
            else if(x==45 || y==81) c=BLACK_DARK;
            return c;
        });
        // Red angled panel on the left with fine dark lettering.
        for(int y=12;y<29;y++) for(int x=1;x<12;x++) if(x<=10-Math.max(0,y-20)) tex(x0+x,y0+y,hash(x,y,4)>.85?RED_LIGHT:RED);
        for(int y=14;y<24;y+=2) for(int x=2;x<7;x++) if(hash(x,y,6)>.35) sub((x0+x)*SUB+1,(y0+y)*SUB,RED_DARK);
        // Gold signature mark top-left, red slanted label with hatching top right.
        for(int i=0;i<5;i++) sub((x0+5)*SUB+i*2,(y0+7)*SUB-i,GOLD);
        for(int i=0;i<4;i++) sub((x0+7)*SUB+i*2,(y0+5)*SUB+i,GOLD);
        for(int y=3;y<7;y++) for(int x=18;x<36;x++) if(x>=18+(6-y) && x<=34+(6-y)) tex(x0+x,y0+y,RED);
        for(int x=24;x<34;x++) { sub((x0+x)*SUB,(y0+4)*SUB+1,BLACK_DARK);sub((x0+x)*SUB,(y0+5)*SUB,BLACK_DARK); }
        // Camera: octagonal red ring with a black lens.
        for(int y=8;y<23;y++) for(int x=8;x<24;x++) {
            int dx=Math.abs(x-15),dy=Math.abs(y-15);
            int oct=Math.max(Math.max(dx,dy),(dx+dy)*3/4);
            if(oct<=6) tex(x0+x,y0+y,oct==6?RED_SHADE:RED);
            if(oct<=4) tex(x0+x,y0+y,BLACK_DARK);
            if(oct<=2) tex(x0+x,y0+y,0x0B0D12);
        }
        tex(x0+14,y0+14,0x5FA9C9);
        // Display: dark panel with a gold status line and AR TEAM.
        rect(x0+23,y0+10,16,11,BLACK_DARK);
        for(int x=23;x<39;x++) { tex(x0+x,y0+10,BLACK_LIGHT);tex(x0+x,y0+20,BLACK_SHADE); }
        for(int x=25;x<37;x++) if(x%3!=0) sub((x0+x)*SUB,(y0+12)*SUB+1,GOLD_DARK);
        textIn(x0+23,y0+14,16,5,"AR TEAM",GOLD);
        // Gold tag on the right.
        rect(x0+40,y0+11,3,9,GOLD);
        for(int y=12;y<19;y+=2) sub((x0+41)*SUB,(y0+y)*SUB,GOLD_DARK);
        // Checker bands.
        checker(x0+1,y0+30,44,4,2);
        checker(x0+1,y0+76,44,4,2);
        // Door: inner panel with ruled lines, gold corner crosses, the SOPPO plate, a vehicle, chevrons and a badge.
        for(int y=35;y<75;y++) for(int x=6;x<40;x++) {
            int c=(x==6 || y==35)?BLACK_DARK:(x==39 || y==74)?BLACK_LIGHT:hash(x,y,9)>.93?BLACK_LIGHT:0x24232A;
            if(y>40 && (y-41)%6==0 && x>7 && x<38) c=BLACK_SHADE;
            tex(x0+x,y0+y,c);
        }
        // Road: a darker diagonal band under the vehicle.
        for(int y=36;y<74;y++) for(int x=8;x<26;x++) { int r=11+(y-36)*7/38; if(x>=r && x<=r+3) tex(x0+x,y0+y,0x2E2C33); }
        for(int[] k:new int[][]{{8,37},{36,37},{8,71},{36,71}}) {
            tex(x0+k[0],y0+k[1],GOLD);tex(x0+k[0]-1,y0+k[1]-1,GOLD_DARK);tex(x0+k[0]+1,y0+k[1]-1,GOLD_DARK);
            tex(x0+k[0]-1,y0+k[1]+1,GOLD_DARK);tex(x0+k[0]+1,y0+k[1]+1,GOLD_DARK);
        }
        rect(x0+15,y0+38,16,5,RED);
        for(int x=15;x<31;x++) { tex(x0+x,y0+38,RED_LIGHT);tex(x0+x,y0+42,RED_SHADE); }
        textIn(x0+15,y0+38,16,5,"SOPPO",0x2A0F17);
        // Armoured vehicle seen from above.
        for(int y=45;y<64;y++) for(int x=9;x<16;x++) {
            int c=(x==9 || x==15)?GREY_DARK:(y==45 || y==63)?GREY_DARK:GREY;
            if(y>=50 && y<=52) c=GREY_HI;
            if(y==55 || y==58) c=GREY_DARK;
            if((x==11 || x==13) && y>=47 && y<=48) c=0x2E2C33;
            tex(x0+x,y0+y,c);
        }
        for(int i=0;i<4;i++) { int cx=18+i*3; tex(x0+cx,y0+47,GREY_DARK);tex(x0+cx+1,y0+48,GREY_DARK);tex(x0+cx,y0+49,GREY_DARK); }
        for(int y=45;y<54;y++) for(int x=30;x<37;x++) {
            int half=y<50?3:3-(y-49);
            if(Math.abs(x-33)<=half) tex(x0+x,y0+y,(y==46 || y==49) && Math.abs(x-33)<2?BLACK_DARK:Math.abs(x-33)==half?GREY:CREAM);
        }
        // Gold chevrons down both sides of the door.
        for(int i=0;i<4;i++) { slash(x0+2,y0+58+i*3,2,GOLD);slash(x0+41,y0+58+i*3,2,GOLD); }
    }

    /** Edge strip: black with a centre seam, red hazard stripes on the lower part. */
    static int side(int across,int along) {
        int c=black(across,along,11);
        if(across==0) c=BLACK_LIGHT;
        if(across==7) c=BLACK_DARK;
        if(across==3 || across==4) c=BLACK_SHADE;
        if(along>=52 && along<=68 && across!=0 && across!=7 && Math.floorMod(along+across,4)<2) c=RED;
        return c;
    }

    /** Screen at rest: navy grid with red status marks, brackets, a divider and a squad counter. */
    static void screen(int x0,int y0) {
        // Black glass round the edge; the lit page area is the inner 36x64 (where the HUD and apps draw).
        texels(x0,y0,40,68,(x,y)->0x07090D);
        x0+=2;y0+=2;
        texels(x0,y0,36,64,(x,y)->{
            int c=(x%4==0 || y%4==0)?GRID:NAVY;
            if(y<5) c=NAVY_LIGHT;
            if(y==5) c=RED_SHADE;
            boolean bx=x==3 || x==32,by=y==8 || y==60;
            if(bx && (y>=8 && y<=11 || y>=57 && y<=60) || by && (x>=3 && x<=6 || x>=29 && x<=32)) c=PINK;
            return c;
        });
        // Battery (cream outline, red charge) and signal bars.
        for(int x=2;x<=6;x++) { tex(x0+x,y0+1,CREAM);tex(x0+x,y0+3,CREAM); }
        tex(x0+2,y0+2,CREAM);tex(x0+6,y0+2,CREAM);tex(x0+3,y0+2,RED);tex(x0+4,y0+2,RED);
        for(int i=0;i<3;i++) for(int y=3-i;y<=3;y++) tex(x0+9+i*2,y0+y,CREAM);
        tex(x0+29,y0+2,RED);tex(x0+32,y0+2,LED_GREEN);
        // Two short red lines top-left, a flower mark and "02" top-right.
        for(int x=5;x<10;x++) { sub((x0+x)*SUB,(y0+10)*SUB,RED_LIGHT);sub((x0+x)*SUB+1,(y0+10)*SUB,RED_LIGHT);sub((x0+x)*SUB,(y0+11)*SUB+1,RED_LIGHT);sub((x0+x)*SUB+1,(y0+11)*SUB+1,RED_LIGHT); }
        for(int[] p:new int[][]{{24,10},{25,9},{25,11},{26,10},{25,10}}) tex(x0+p[0],y0+p[1],p[0]==25 && p[1]==10?NAVY:RED_LIGHT);
        text((x0+27)*SUB+1,(y0+9)*SUB,"02",RED_LIGHT);
    }

    /**
     * Screen switched off: black glass with a faint diagonal reflection. The Soppo pages (client PhoneTheme.SOPPO)
     * are drawn over it when the phone is up; the old lit design ({@link #screen}) is kept for reference.
     */
    static void offScreen(int x0,int y0) {
        texels(x0,y0,40,68,(x,y)->{
            int g=x+y;
            if(g>=26 && g<=29) return 0x15171D;
            if(g>=32 && g<=33) return 0x111318;
            return hash(x,y,41)>.97?0x0D0E12:0x09090C;
        });
    }
    /** Red rubber bumper lit from the upper left, with a black screw socket. */
    static void bumper(int x0,int y0) {
        texels(x0,y0,12,14,(x,y)->{
            double r=hash(x,y,21);
            int c=r<.1?RED_SHADE:r>.9?RED_LIGHT:RED;
            if(x==0 || y==0) c=RED_HI;
            else if(x==11 || y==13) c=RED_DARK;
            else if(x==1 || y==1) c=RED_LIGHT;
            int dx=x-6,dy=y-7;
            if(Math.abs(dx)<=1 && Math.abs(dy)<=1) c=BLACK_DARK;
            if(dx==-1 && dy==-1) c=BLACK_LIGHT;
            return c;
        });
    }
}
