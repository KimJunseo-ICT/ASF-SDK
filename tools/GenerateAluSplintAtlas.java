import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Replacement aluminium splint atlas: terracotta outer skin, navy closed-cell foam with a pebbled pattern,
 * layered edge. 128x128 texels written x2 (256 px). Texel = AluSplintShape.PIXEL (.0085).
 * Run: java tools/GenerateAluSplintAtlas.java
 * Regions {x,y,w,h} (u runs along the strip, v across it): outer 0,0,112,20 | foam 0,20,112,20 | edge 0,40,112,4
 */
public class GenerateAluSplintAtlas {
    static final int T_DARK=0x8A4A33,T_SHADE=0xA15A3F,T=0xB46A4E,T_LIGHT=0xC67C5E,T_HI=0xD38E70,
            N_DARK=0x1C2257,N_SHADE=0x252C6E,N=0x2E3784,N_LIGHT=0x3B4597,ALU=0x9EA3A8;
    static final int[][] px=new int[128][128];

    public static void main(String[] args) throws Exception {
        String out=args.length>0?args[0]:"src/main/resources/assets/minecrafteft/textures/item/alu_splint_atlas.png";
        for(int[] row:px) java.util.Arrays.fill(row,0);
        for(int y=0;y<20;y++) for(int x=0;x<112;x++) {
            // Terracotta skin: soft leather grain, lighter along one edge, a stitched-looking rim.
            double r=hash(x,y,1);
            int c=r<.08?T_LIGHT:r>.93?T_SHADE:T;
            if(y<=2) c=c==T?T_LIGHT:T_HI;
            if(y>=17) c=c==T?T_SHADE:T_DARK;
            set(x,y,c);
        }
        for(int y=0;y<20;y++) for(int x=0;x<112;x++) {
            // Navy foam: pebbled cells from a coarse hash, rim darker.
            double cell=hash(x/2,y/2+(x/2)%2,2),r=hash(x,y,3);
            int c=cell<.25?N_LIGHT:cell>.8?N_SHADE:N;
            if(r<.05) c=N_DARK;
            if(y<=1 || y>=18) c=N_SHADE;
            set(x,20+y,c);
        }
        for(int x=0;x<112;x++) {set(x,40,N_SHADE);set(x,41,ALU);set(x,42,T_SHADE);set(x,43,T_DARK);}
        var img=new BufferedImage(256,256,BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<256;y++) for(int x=0;x<256;x++) img.setRGB(x,y,0xFF000000|px[y/2][x/2]);
        javax.imageio.ImageIO.write(img,"png",new File(out));
        System.out.println("Wrote "+new File(out).getAbsolutePath());
    }
    static double hash(int x,int y,int salt) {
        long h=x*73856093L^y*19349663L^salt*83492791L;
        h^=h>>>13;h*=0x5bd1e995L;h^=h>>>15;
        return (h&0xffff)/65536.0;
    }
    static void set(int x,int y,int c) { if(x>=0 && y>=0 && x<128 && y<128) px[y][x]=c; }
}
