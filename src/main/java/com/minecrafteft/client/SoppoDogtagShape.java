package com.minecrafteft.client;

import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Marked dogtag (Soppo): ordinary stamped steel dogtags on a ball chain, dressed in Soppo-themed trim after her
 * "Love" head frame: a pink-red rubber silencer (checker, cyan dots, gold sparkle), a small gas cylinder charm with
 * a gauge and a red pull strap. No character name: the tags read like any operator's. Atlas
 * {@code textures/item/soppo_dogtag_atlas.png} (128x128 texels, generator {@code tools/GenerateSoppoDogtagAtlas.java}).
 * Pure JOML, no game classes.
 * <p>
 * Units are blocks, one texel is {@link #PIXEL}; +Y up, +Z the front of the tags. {@link #chain()} hangs from its
 * origin (a finger or hook) down to {@link #DROP}; the {@link #pieces()} hang from that point, each swinging on its own.
 */
public final class SoppoDogtagShape {
    public static final float PIXEL=1/128F;
    /** Chain length from the top of the loop to the point where the tags hang (the front tag's hole). */
    public static final float DROP=50*PIXEL;

    /**
     * Something hanging on the chain: its mesh (origin at the hanging point), where it hangs in the chain's frame
     * ({@code x, y}; the tags at the chain end) and how far in front (+) or behind, its resting tilt in degrees about
     * Z, and how much more than the chain it swings (side about Z, depth about X).
     */
    public record Piece(float[] mesh,float x,float y,float z,float tilt,float side,float depth) { }

    private static float p(float texels) { return texels*PIXEL; }
    private static int[] r(int x,int y,int w,int h) { return new int[]{x,y,w,h}; }
    private static final FacetMesh.Material BEAD=FacetMesh.Material.uniform(120,8,6,6);
    private static final FacetMesh.Material RING=FacetMesh.Material.uniform(120,16,6,6);
    private static final FacetMesh.Material VALVE=FacetMesh.Material.uniform(120,24,6,6);
    private static final FacetMesh.Material GAUGE=FacetMesh.Material.uniform(118,40,8,8);
    private static final FacetMesh.Material BOTTLE=new FacetMesh.Material(r(0,100,20,10),r(0,100,20,10),r(120,32,6,6),r(0,100,20,10),Float.NaN);
    private static final FacetMesh.Material STRAP=new FacetMesh.Material(r(24,100,6,20),r(30,100,6,20),r(36,100,4,4),r(36,100,4,4),p(9));

    private static float[] chain;
    private static Piece[] pieces;

    /** The loop: a small arc over the top, two strands converging on the front tag's hole. */
    public static float[] chain() {
        if(chain==null) {
            var m=new FacetMesh(PIXEL,128);
            float arc=3F;
            float px=arc,py=-arc;
            for(int i=0;i<=5;i++) {
                double a=Math.PI*i/5;
                float x=arc*(float)Math.cos(a),y=-arc+arc*(float)Math.sin(a);
                if(i>0) link(m,px,py,x,y);
                bead(m,p(x),p(y),0);px=x;py=y;
            }
            strand(m,-arc,-arc,-1.1F,-47.8F);
            strand(m,arc,-arc,1.1F,-47.8F);
            chain=m.finish();
        }
        return chain;
    }
    /**
     * Front tag (pink-red silencer) and back tag (black silencer, short chain) at the chain end; the gas cylinder on a
     * longer lanyard in front, out to the lower right beside the lettering; the red strap tied on the left strand above
     * the tags.
     */
    public static Piece[] pieces() {
        if(pieces==null) {
            var front=new FacetMesh(PIXEL,128);
            bead(front,0,0,0);
            tag(front,13,23,5.5F,0,
                    new FacetMesh.Material(r(0,0,26,46),r(26,0,26,46),r(120,0,6,6),r(120,0,6,6),p(23)),
                    new FacetMesh.Material(r(52,0,30,50),r(82,0,30,50),r(112,0,6,50),r(0,93,30,6),p(23+RIM)),
                    3.25F,new float[]{11.5F,15,18.5F,22},3.2F);
            var back=new FacetMesh(PIXEL,128);
            drop(back,4,1.4F);
            tag(back,11,20,4.5F,-10.6F,
                    new FacetMesh.Material(r(0,52,22,40),r(22,52,22,40),r(120,0,6,6),r(120,0,6,6),p(20)),
                    new FacetMesh.Material(r(44,52,26,44),r(70,52,26,44),r(96,52,6,44),r(30,93,26,6),p(20+RIM)),
                    2.5F,new float[]{10,13.5F,17,20.5F},2.6F);
            float end=-DROP;
            pieces=new Piece[]{
                    new Piece(front.finish(),0,end,0,0,.35F,.35F),
                    new Piece(back.finish(),0,end,p(-4.6F),9,.5F,.45F),
                    new Piece(bottle(),0,end,p(5.4F),50,.6F,.55F),
                    new Piece(strap(),p(-2.2F),p(-20),p(1.4F),-14,.5F,.5F)};
        }
        return pieces;
    }

    /** One ball of the chain: a small block (texel units are converted here). */
    private static void bead(FacetMesh m,float x,float y,float z) {
        float h=p(.85F);
        m.box(BEAD,x-h,y-h,z-h,x+h,y+h,z+h);
    }
    /** The dark link between two beads (texel coordinates), stretched along the main direction. */
    private static void link(FacetMesh m,float x0,float y0,float x1,float y1) {
        float cx=(x0+x1)/2,cy=(y0+y1)/2,t=.3F;
        float hx=Math.abs(x1-x0)>Math.abs(y1-y0)?Math.abs(x1-x0)/2:t,hy=Math.abs(x1-x0)>Math.abs(y1-y0)?t:Math.abs(y1-y0)/2;
        m.box(LINK,p(cx-hx),p(cy-hy),p(-t),p(cx+hx),p(cy+hy),p(t));
    }
    /** Beads about 2.3 texels apart on a straight line with links between (texel coordinates). */
    private static void strand(FacetMesh m,float x0,float y0,float x1,float y1) {
        float len=(float)Math.hypot(x1-x0,y1-y0);int n=Math.max(1,Math.round(len/2.3F));
        float px=x0,py=y0;
        for(int i=1;i<=n;i++) {
            float t=i/(float)n,x=x0+(x1-x0)*t,y=y0+(y1-y0)*t;
            link(m,px,py,x,y);bead(m,p(x),p(y),0);px=x;py=y;
        }
    }
    /** A short straight drop of {@code n} beads under the origin (texel spacing 2.3). */
    private static void drop(FacetMesh m,int n,float first) {
        float y=0;
        for(int i=0;i<n;i++) { float ny=-first-i*2.3F;link(m,0,y,0,ny);bead(m,0,p(ny),0);y=ny; }
    }

    /** Plate half thickness, silencer half depth (outer ring, inner lip), how far the silencer stands out past the tag. */
    private static final float PLATE=1.1F,RUBBER=2.1F,LIP=1.6F,RIM=1.8F;
    /**
     * Stepped corners, block-model style: {inset, height} from the edge inward. Outer silencer, its opening, the lip's
     * opening and the steel plate. The atlas paints with the same profiles ({@code GenerateSoppoDogtagAtlas.STEPS}).
     */
    private static final float[][] OUTER={{4,1.5F},{1.5F,2}},OPEN={{2.5F,1},{1,1}},LIP_OPEN={{2,1},{.8F,1}},PLATE_STEPS={{3,1},{1,1.5F}};
    /** Half width of a stepped rectangle at height {@code y} (texels from its centre), or -1 outside it. */
    static float half(float hw,float hh,float[][] steps,float y) {
        float d=hh-Math.abs(y);
        if(d<0) return -1;
        float acc=0;
        for(float[] st:steps) { acc+=st[1];if(d<acc) return hw-st[0]; }
        return hw;
    }
    /** Heights (from the centre, both halves) where a stepped profile changes width. */
    private static java.util.List<Float> breaks(float hh,float[][] steps) {
        var out=new java.util.ArrayList<Float>();
        float acc=0;out.add(hh);out.add(-hh);
        for(float[] st:steps) { acc+=st[1];out.add(hh-acc);out.add(-hh+acc); }
        return out;
    }
    /** Solid stepped rectangle (texels), as horizontal bands of boxes. */
    private static void stepped(FacetMesh m,FacetMesh.Material mat,float hw,float hh,float[][] steps,float z0,float z1) {
        ring(m,mat,hw,hh,steps,0,0,null,z0,z1);
    }
    /** Stepped rectangle with a stepped opening (iw x ih, isteps; none when null), as bands of boxes. */
    private static void ring(FacetMesh m,FacetMesh.Material mat,float hw,float hh,float[][] steps,float iw,float ih,float[][] isteps,float z0,float z1) {
        var ys=new java.util.TreeSet<Float>(breaks(hh,steps));
        if(isteps!=null) ys.addAll(breaks(ih,isteps));
        Float prev=null;
        for(float y:ys) {
            if(prev!=null) {
                float mid=(prev+y)/2,o=half(hw,hh,steps,mid),i=isteps==null?-1:half(iw,ih,isteps,mid);
                if(o>0) {
                    if(i<=0) m.box(mat,p(-o),p(prev),p(z0),p(o),p(y),p(z1));
                    else {
                        m.box(mat,p(-o),p(prev),p(z0),p(-i),p(y),p(z1));
                        m.box(mat,p(i),p(prev),p(z0),p(o),p(y),p(z1));
                    }
                }
            }
            prev=y;
        }
    }
    /**
     * A tag of half size {@code hw x hh} texels hanging by its hole (centre {@code hole} texels below its top) from the
     * point {@code (0, holeY)}, built like a block model: a stepped steel plate, raised block lettering, a square steel
     * eyelet ({@code eye} half size) round the hole, and a two-layer rubber silencer: an outer ring and an inner lip one
     * step lower, both with stepped corners.
     */
    private static void tag(FacetMesh m,float hw,float hh,float hole,float holeY,FacetMesh.Material face,FacetMesh.Material rubber,
                            float textLeft,float[] lines,float eye) {
        int start=m.size();
        stepped(m,face,hw,hh,PLATE_STEPS,-PLATE,PLATE);
        String[] words={"OPERATOR","0221 0702","O POS","NO PREF"};
        for(int i=0;i<lines.length;i++) emboss(m,words[i],hw,hh,textLeft,lines[i]);
        float hy=hh-hole,in=eye/2,cut=eye*.55F,z=PLATE+.45F;
        m.box(EYELET,p(-cut),p(hy+in),p(-z),p(cut),p(hy+eye),p(z));
        m.box(EYELET,p(-cut),p(hy-eye),p(-z),p(cut),p(hy-in),p(z));
        m.box(EYELET,p(-eye),p(hy-cut),p(-z),p(-in),p(hy+cut),p(z));
        m.box(EYELET,p(in),p(hy-cut),p(-z),p(eye),p(hy+cut),p(z));
        float ow=hw+RIM,oh=hh+RIM,iw=hw-1.4F,ih=hh-1.4F;
        ring(m,rubber,ow,oh,OUTER,iw,ih,OPEN,-RUBBER,RUBBER);
        ring(m,rubber,iw,ih,OPEN,iw-.8F,ih-.8F,LIP_OPEN,-LIP,LIP);
        m.transform(start,new Matrix4f().translate(0,p(holeY-hy),0));
    }
    /**
     * Raised block letters on the tag face, matching the atlas lettering (3x5 font, half-texel pixels, left edge
     * {@code left} and top {@code top} in texels from the tag's top-left): each run of lit pixels is a box.
     */
    private static void emboss(FacetMesh m,String text,float hw,float hh,float left,float top) {
        for(int row=0;row<5;row++) {
            int run=-1;
            for(int col=0;col<=text.length()*4;col++) {
                boolean on=false;
                if(col<text.length()*4 && col%4<3) {
                    String[] g=GLYPHS.get(text.charAt(col/4));
                    on=g!=null && g[row].charAt(col%4)=='1';
                }
                if(on && run<0) run=col;
                if(!on && run>=0) {
                    float u0=left+run*.5F,u1=left+col*.5F,v0=top+row*.5F,v1=v0+.5F;
                    m.box(LETTER,p(u0-hw),p(hh-v1),p(PLATE-.1F),p(u1-hw),p(hh-v0),p(PLATE+.45F));
                    run=-1;
                }
            }
        }
    }
    private static final FacetMesh.Material LETTER=FacetMesh.Material.uniform(120,16,6,6);
    private static final FacetMesh.Material EYELET=FacetMesh.Material.uniform(120,16,6,6);
    private static final FacetMesh.Material LINK=FacetMesh.Material.uniform(126,0,2,6);
    private static final java.util.Map<Character,String[]> GLYPHS=java.util.Map.ofEntries(
            java.util.Map.entry('O',new String[]{"111","101","101","101","111"}),java.util.Map.entry('P',new String[]{"110","101","110","100","100"}),
            java.util.Map.entry('E',new String[]{"111","100","110","100","111"}),java.util.Map.entry('R',new String[]{"110","101","110","101","101"}),
            java.util.Map.entry('A',new String[]{"010","101","111","101","101"}),java.util.Map.entry('T',new String[]{"111","010","010","010","010"}),
            java.util.Map.entry('S',new String[]{"011","100","010","001","110"}),java.util.Map.entry('N',new String[]{"110","101","101","101","101"}),
            java.util.Map.entry('F',new String[]{"111","100","110","100","100"}),java.util.Map.entry('0',new String[]{"111","101","101","101","111"}),
            java.util.Map.entry('1',new String[]{"010","110","010","010","111"}),java.util.Map.entry('2',new String[]{"110","001","010","100","111"}),
            java.util.Map.entry('7',new String[]{"111","001","010","010","010"}),java.util.Map.entry(' ',new String[]{"000","000","000","000","000"}));
    /**
     * Gas cylinder charm (the head frame's oxygen bottle): split ring, black valve with a round gauge, shoulder and a
     * silver body with a cyan band. Hangs from its origin.
     */
    private static float[] bottle() {
        var m=new FacetMesh(PIXEL,128);
        drop(m,3,1.4F);
        int lanyard=m.size();
        int ring=m.size();
        torus(m,new Vector3f(0,p(-3.6F),0),p(1.5F),p(.35F));
        m.transform(ring,new Matrix4f().rotateY((float)Math.toRadians(90)));
        m.chamfered(VALVE,p(-1.3F),p(-7.6F),p(-1.3F),p(1.3F),p(-4.8F),p(1.3F),p(.35F));
        m.disc(GAUGE,0,p(-6.2F),p(1.1F),p(1.9F),p(2),12,p(.25F));
        int body=m.size();
        // Built along X (bottom at -X, valve end at +X), then stood up under the valve.
        m.rodX(BOTTLE,p(-8),p(7),0,0,p(2.7F),p(2.7F),10);
        m.rodX(RING,p(7),p(8.6F),0,0,p(2.7F),p(1.5F),10);
        m.rodX(VALVE,p(8.6F),p(9.8F),0,0,p(1),p(1),8);
        m.transform(body,new Matrix4f().translate(0,p(-17.4F),0).rotateZ((float)Math.toRadians(90)));
        m.transform(lanyard,new Matrix4f().translate(0,p(-6.4F),0));
        return m.finish();
    }
    /** Red pull strap: a small ring and a thin fabric strip with white marks. */
    private static float[] strap() {
        var m=new FacetMesh(PIXEL,128);
        int ring=m.size();
        torus(m,new Vector3f(0,p(-1.7F),0),p(1.5F),p(.3F));
        m.transform(ring,new Matrix4f().rotateY((float)Math.toRadians(90)));
        int strip=m.size();
        m.slab(STRAP,p(2.6F),p(9),p(.8F),p(-.25F),p(.25F),p(.1F));
        m.transform(strip,new Matrix4f().translate(0,p(-12.6F),0).rotateX((float)Math.toRadians(-8)));
        return m.finish();
    }
    /** Torus about the X axis (ring in the YZ plane), uniform metal. */
    private static void torus(FacetMesh m,Vector3f c,float R,float t) {
        int n=14,k=6;
        for(int i=0;i<n;i++) for(int j=0;j<k;j++) {
            var a=point(c,R,t,i,j,n,k);var b=point(c,R,t,i+1,j,n,k);var cc=point(c,R,t,i+1,j+1,n,k);var d=point(c,R,t,i,j+1,n,k);
            double u=2*Math.PI*(i+.5)/n;
            var centre=new Vector3f(c.x,c.y+R*(float)Math.cos(u),c.z+R*(float)Math.sin(u));
            var mid=new Vector3f(a).add(b).add(cc).add(d).mul(.25F);
            m.quad(RING,mid.sub(centre),a,b,cc,d);
        }
    }
    private static Vector3f point(Vector3f c,float R,float t,int i,int j,int n,int k) {
        double u=2*Math.PI*i/n,v=2*Math.PI*j/k;
        float rr=R+t*(float)Math.cos(v);
        return new Vector3f(c.x+t*(float)Math.sin(v),c.y+rr*(float)Math.cos(u),c.z+rr*(float)Math.sin(u));
    }
}
