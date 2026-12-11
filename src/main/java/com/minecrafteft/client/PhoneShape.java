package com.minecrafteft.client;

/**
 * Tactical phone: a rugged olive handset with dark corner bumpers, a stub antenna and five tabs along the top,
 * Salewa-style flat facets and pixel atlas ({@code textures/item/tactical_phone_atlas.png}, 192x192 texels,
 * generator {@code tools/GeneratePhoneAtlas.java}). Pure JOML, no game classes.
 * <p>
 * Units are blocks; one texel is {@link #PIXEL}. Origin is the centre of the body, +Y up (portrait), +Z the
 * screen. The screen plate is {@link #SCREEN_W} x {@link #SCREEN_H} texels centred on the origin, so the HUD and
 * the messenger can draw their pages exactly over it.
 */
public final class PhoneShape {
    public static final float PIXEL=1/128F;
    /** Body and screen in texels. */
    public static final int BODY_W=46,BODY_H=82,DEPTH=8,SCREEN_W=39,SCREEN_H=67;
    /** Opening in the front frame (bumpers stop here); the screen sits half a texel inside it, leaving a thin black gap. */
    static final int FRAME_W=40,FRAME_H=68;
    /** Lit page area inside the screen's black glass edge, where the HUD home and the apps draw their pages. */
    public static final int PAGE_W=36,PAGE_H=64;
    static final float HW=BODY_W/2F*PIXEL,HH=BODY_H/2F*PIXEL,HD=DEPTH/2F*PIXEL;
    /** Front of the screen plate, where pages are drawn. */
    public static final float SCREEN_Z=HD+1.2F*PIXEL;

    private static int[] r(int x,int y,int w,int h) {return new int[]{x,y,w,h};}
    static final FacetMesh.Material BODY=new FacetMesh.Material(r(0,0,46,82),r(46,0,46,82),r(92,0,8,82),r(100,0,46,8),HH);
    static final FacetMesh.Material SCREEN=new FacetMesh.Material(r(0,84,40,68),r(44,84,4,4),r(44,84,4,4),r(44,84,4,4),SCREEN_H/2F*PIXEL);
    static final FacetMesh.Material BUMPER=FacetMesh.Material.uniform(100,10,12,14);
    static final FacetMesh.Material TAB=FacetMesh.Material.uniform(114,10,10,6);
    static final FacetMesh.Material BUTTON=FacetMesh.Material.uniform(126,10,6,12);
    static final FacetMesh.Material ANTENNA=FacetMesh.Material.uniform(134,10,6,12);
    static final FacetMesh.Material CAP=FacetMesh.Material.uniform(142,10,6,6);

    /**
     * Soppo keyring: a red lug on the front-left of the top-left bumper (static), and hanging from it a short strap,
     * a metal ring threaded through the charm's hole and the acrylic charm (its own texture). The hanging parts are
     * built around the pivot at the top of the strap so they can swing.
     */
    static final FacetMesh.Material RING=FacetMesh.Material.uniform(150,10,6,6);
    static final FacetMesh.Material CORD=FacetMesh.Material.uniform(156,10,4,8);
    /** Top of the strap, at the lug. */
    public static final float PIVOT_X=-HW-.4F*PIXEL,PIVOT_Y=HH-8*PIXEL;
    /** Depth of the charm plane, ring and strap: in front of the bumpers. */
    public static final float CHARM_Z=HD+3.2F*PIXEL;
    /** Charm size in texels (texture 176x224) and its hole (80% across, 11/224 down); strap length and ring radius. */
    static final float CHARM_W=34,CHARM_H=CHARM_W*224/176F,HOLE_U=.80F,HOLE_V=11/224F,CORD_LEN=3,RING_R=1.7F,RING_TUBE=.4F;
    /** Hole centre below the pivot: the bottom of the ring passes through it. */
    static final float HOLE_Y=-(CORD_LEN+2*RING_R);

    private static float[] mesh,lug,hanger,charm;
    private PhoneShape() {}

    /** Red lug standing off the bumper, drawn with the phone (atlas). */
    public static float[] lug() {
        if(lug==null) {
            var m=new FacetMesh(PIXEL,192);
            m.chamfered(CORD,PIVOT_X-p(1.1F),PIVOT_Y-p(1.2F),HD+p(1.2F),PIVOT_X+p(1.1F),PIVOT_Y+p(1.4F),CHARM_Z+p(.6F),p(.5F));
            lug=m.finish();
        }
        return lug;
    }
    private static float[] foldArm;
    /**
     * Foldable Soppo: a red arm sticks out to the left from the top corner of the hinge barrel's outer side, and the
     * keyring hangs from its tip. The keyring (strap, ring, charm; built about PIVOT at CHARM_Z) is drawn shifted by
     * FOLD_LUG_DX/DY/DZ so its pivot is the arm's tip: 7 texels left of the body, 3 below the top, 4.6 texels deep.
     * That depth keeps the charm (which reaches 6.8 texels right of its hole) just in front of the barrel.
     */
    public static final float FOLD_LUG_DX=-6.6F*PIXEL,FOLD_LUG_DY=5F*PIXEL,FOLD_LUG_DZ=-2.6F*PIXEL;
    public static float[] foldArm() {
        if(foldArm==null) {
            var m=new FacetMesh(PIXEL,192);
            m.chamfered(CORD,-HW-p(8.1F),HH-p(4.2F),p(1.4F),-HW-p(3.4F),HH-p(1.6F),p(5.4F),p(.5F));
            foldArm=m.finish();
        }
        return foldArm;
    }
    /** Strap and metal ring relative to the pivot (origin); atlas texels. */
    public static float[] hanger() {
        if(hanger==null) {
            var m=new FacetMesh(PIXEL,192);
            m.chamfered(CORD,-p(.6F),-p(CORD_LEN+.6F),CHARM_Z-p(.6F),p(.6F),p(.4F),CHARM_Z+p(.6F),p(.25F));
            var out=new java.util.ArrayList<Float>();
            for(float f:m.finish()) out.add(f);
            torus(out,new org.joml.Vector3f(0,-p(CORD_LEN+RING_R),CHARM_Z),p(RING_R),p(RING_TUBE));
            hanger=new float[out.size()];
            for(int i=0;i<hanger.length;i++) hanger[i]=out.get(i);
        }
        return hanger;
    }
    /**
     * Split-ring torus in the plane of Y and a direction turned 37 degrees off +Z toward +X, so it reads as a ring from
     * the front while its bottom passes through the charm plane (and the hole) front to back.
     */
    private static void torus(java.util.List<Float> out,org.joml.Vector3f c,float big,float tube) {
        var e1=new org.joml.Vector3f(0,1,0);var e2=new org.joml.Vector3f(.6F,0,.8F);var n=new org.joml.Vector3f(e1).cross(e2).normalize();
        int around=14,sides=6;
        for(int i=0;i<around;i++) for(int j=0;j<sides;j++) {
            int[][] corners={{i,j},{i+1,j},{i+1,j+1},{i,j+1}};
            for(int[] k:corners) {
                double t=k[0]*2*Math.PI/around,f=k[1]*2*Math.PI/sides;
                var dir=new org.joml.Vector3f(e1).mul((float)Math.cos(t)).add(new org.joml.Vector3f(e2).mul((float)Math.sin(t)));
                var normal=new org.joml.Vector3f(dir).mul((float)Math.cos(f)).add(new org.joml.Vector3f(n).mul((float)Math.sin(f)));
                var p=new org.joml.Vector3f(c).add(new org.joml.Vector3f(dir).mul(big)).add(new org.joml.Vector3f(normal).mul(tube));
                float u=(150+.5F+5F*k[1]/sides)/192F,v=(10+.5F+5F*k[0]/around)/192F;
                out.add(p.x);out.add(p.y);out.add(p.z);out.add(u);out.add(v);out.add(normal.x);out.add(normal.y);out.add(normal.z);
            }
        }
    }
    /** Charm quad relative to the pivot (origin), facing +Z, uv over the whole charm texture. */
    public static float[] charm() {
        if(charm==null) {
            float w=p(CHARM_W),h=p(CHARM_H);
            float x0=-w*HOLE_U,x1=x0+w,y1=p(HOLE_Y)+h*HOLE_V,y0=y1-h,z=CHARM_Z;
            charm=new float[]{
                    x0,y1,z,0,0,0,0,1, x0,y0,z,0,1,0,0,1, x1,y0,z,1,1,0,0,1, x1,y1,z,1,0,0,0,1};
        }
        return charm;
    }

    public static float[] mesh() {
        if(mesh==null) mesh=build();
        return mesh;
    }

    /*
     * Foldable phones (book fold). Built folded, in the same frame as the bar phone: the front half carries the cover
     * screen (the original screen, so the HUD pages still fit) and turns about the hinge on the left edge, opening
     * from its right edge toward the left; the back half stays put. The landscape app view turns the phone clockwise
     * so the hinge is on top and the cover swings up and over: opened 180 degrees it lies above the back half and the
     * two inner faces form one tall display.
     */
    static final FacetMesh.Material FOLD_FRONT=new FacetMesh.Material(r(0,0,46,82),r(142,84,46,82),r(92,0,8,82),r(100,0,46,8),HH);
    static final FacetMesh.Material FOLD_BACK=new FacetMesh.Material(r(142,84,46,82),r(46,0,46,82),r(92,0,8,82),r(100,0,46,8),HH);
    static final FacetMesh.Material FOLD_INNER_BACK=new FacetMesh.Material(r(96,84,46,82),r(44,84,4,4),r(44,84,4,4),r(44,84,4,4),HH);
    static final FacetMesh.Material FOLD_INNER_FRONT=new FacetMesh.Material(r(44,84,4,4),r(50,84,46,82),r(44,84,4,4),r(44,84,4,4),HH);
    /** Hinge axis (along Y) on the left edge, in the plane where the two inner displays meet. */
    public static final float HINGE_X=-HW,HINGE_Z=-.5F*PIXEL;
    /** Back of the back half (the folded phone is 9 texels thick), gap between the halves' bodies, hinge radius (flush with both faces). */
    static final float FOLD_BACK_Z=-HD-PIXEL,FOLD_GAP=.3F*PIXEL,HINGE_R=4.5F*PIXEL;
    /** Opened flat: body with bumpers (texels, across the fold x along the hinge), and the lit page inside the inner display's black edge. */
    public static final int FOLD_BODY_W=2*BODY_W+2,FOLD_BODY_H=BODY_H+2,FOLD_PAGE_W=84,FOLD_PAGE_H=72;
    /** Front of the opened inner display, relative to the body centre. */
    public static final float FOLD_SCREEN_Z=HINGE_Z;
    private static float[] foldFront,foldBack,hinge;
    public static float[] foldFront() { if(foldFront==null) buildFold();return foldFront; }
    public static float[] foldBack() { if(foldBack==null) buildFold();return foldBack; }
    /**
     * Hinge barrel on the outside of the bend (-x), flush with the front and back faces, built for the closed phone; it
     * turns by half the fold angle. Painted like the body (atlas 178,0,10,82, one texel per texel along its length):
     * knuckle seams in the housing colour and bumper-coloured ends that carry the corner bumpers round the hinge.
     */
    public static float[] hinge() {
        if(hinge==null) {
            var m=new FacetMesh(PIXEL,192);
            int n=12;float y0=-HH+p(.3F),y1=HH-p(.3F);
            var top=new org.joml.Vector3f[n+1];var bottom=new org.joml.Vector3f[n+1];
            for(int i=0;i<=n;i++) {
                double a=Math.PI/2+Math.PI*i/n;
                float x=HINGE_X+HINGE_R*(float)Math.cos(a),z=HINGE_Z+HINGE_R*(float)Math.sin(a);
                top[i]=new org.joml.Vector3f(x,y1,z);bottom[i]=new org.joml.Vector3f(x,y0,z);
            }
            float v0=(HH-y1)/PIXEL,v1=(HH-y0)/PIXEL;
            for(int i=0;i<n;i++) {
                float u0=178+.05F+9.9F*i/n,u1=178+.05F+9.9F*(i+1)/n;
                var mid=new org.joml.Vector3f(top[i]).add(top[i+1]).mul(.5F).sub(HINGE_X,y1,HINGE_Z);
                m.quadUV(mid,new org.joml.Vector3f[]{bottom[i],bottom[i+1],top[i+1],top[i]},
                        new float[][]{{u0,v1},{u1,v1},{u1,v0},{u0,v0}});
            }
            var axisTop=new org.joml.Vector3f(HINGE_X,y1,HINGE_Z);var axisBottom=new org.joml.Vector3f(HINGE_X,y0,HINGE_Z);
            float[][] uv={{183.5F,2.5F},{183.5F,2.5F},{183.5F,2.5F},{183.5F,2.5F}};
            for(int i=0;i<n;i++) {
                m.quadUV(new org.joml.Vector3f(0,1,0),new org.joml.Vector3f[]{axisTop,top[i+1],top[i],top[i]},uv);
                m.quadUV(new org.joml.Vector3f(0,-1,0),new org.joml.Vector3f[]{axisBottom,bottom[i],bottom[i+1],bottom[i+1]},uv);
            }
            hinge=m.finish();
        }
        return hinge;
    }
    private static void buildFold() {
        float sw=SCREEN_W/2F*PIXEL,sh=SCREEN_H/2F*PIXEL,z=HINGE_Z;
        // Inner display: inset at the free edge, top and bottom, flush with the hinge edge so the halves meet.
        float ix0=-HW+p(.05F),ix1=HW-p(2),iy=HH-p(3),plate=p(.3F);
        float in=HW/PIXEL-10,out=HW/PIXEL+1,inY=HH/PIXEL-12,outY=HH/PIXEL+1,ex=FRAME_W/2F,ey=FRAME_H/2F,cut=2;
        float[][] block={{in,inY},{out,inY},{out,outY-cut},{out-cut,outY},{in,outY}};
        float[][] ell={{in,ey},{ex,ey},{ex,inY},{out,inY},{out,outY-cut},{out-cut,outY},{in,outY}};

        // Front half: cover screen, the original L bumpers at the two free (right) corners, half the top tabs and the
        // two short keys (on the free edge).
        var f=new FacetMesh(PIXEL,192);
        f.chamfered(FOLD_FRONT,-HW,-HH,z+FOLD_GAP,HW,HH,HD,p(1.4F));
        f.chamfered(SCREEN,-sw,-sh,HD-p(.5F),sw,sh,SCREEN_Z,p(.4F));
        f.chamfered(FOLD_INNER_FRONT,ix0,-iy,z,ix1,iy,z+plate+p(.05F),p(.15F));
        for(float sy:new float[]{-1,1}) {
            float ox=p((ex+out)/2),oy=sy*p((ey+outY)/2),oz=p(.4F);
            f.prism(BUMPER,corner(block,1,sy),z+p(1),HD+p(.4F),p(.6F),0,true,true,ox,oy,oz);
            f.prism(BUMPER,corner(ell,1,sy),HD+p(.4F),HD+p(1.8F),0,p(1),false,true,ox,oy,oz);
        }
        for(int i=-2;i<=2;i++) {
            float cx=p(i*5.5F);
            f.chamfered(TAB,cx-p(2),HH-p(1.5F),z+p(.8F),cx+p(2),HH+p(1.6F),HD-p(.5F),p(.6F));
        }
        for(float[] key:new float[][]{{18,10},{6,-2}})
            f.chamfered(BUTTON,HW-p(.4F),p(key[1]),z+p(1.2F),HW+p(1.2F),p(key[0]),HD-p(1),p(.5F));
        foldFront=f.finish();

        // Back half: battery door, bumpers on its free corners, tabs, antenna (top right) and the long key.
        var b=new FacetMesh(PIXEL,192);
        b.chamfered(FOLD_BACK,-HW,-HH,FOLD_BACK_Z,HW,HH,z-FOLD_GAP,p(1.4F));
        b.chamfered(FOLD_INNER_BACK,ix0,-iy,z-plate-p(.05F),ix1,iy,z,p(.15F));
        for(float sy:new float[]{-1,1}) {
            float ox=p((ex+out)/2),oy=sy*p((ey+outY)/2),oz=p(.4F);
            b.prism(BUMPER,corner(block,1,sy),FOLD_BACK_Z-p(1),z-p(1),p(1.6F),p(.6F),true,true,ox,oy,oz);
        }
        for(int i=-2;i<=2;i++) {
            float cx=p(i*5.5F);
            b.chamfered(TAB,cx-p(2),HH-p(1.5F),FOLD_BACK_Z+p(1),cx+p(2),HH+p(1.6F),z-p(.8F),p(.6F));
        }
        int from=b.size();
        b.rodX(ANTENNA,0,p(8),0,0,p(1.6F),p(1.3F),8);
        b.rodX(CAP,p(7.5F),p(10),0,0,p(1.9F),p(1.9F),8);
        b.transform(from,new org.joml.Matrix4f().translate(HW-p(6),HH+p(.8F),(FOLD_BACK_Z+z)/2).rotateZ((float)Math.PI/2));
        b.chamfered(BUTTON,HW-p(.4F),p(2),FOLD_BACK_Z+p(1.2F),HW+p(1.2F),p(16),z-p(1.2F),p(.5F));
        foldBack=b.finish();
    }

    private static float p(float texels) {return texels*PIXEL;}
    /** Top-right outline (texels) mirrored to the corner given by the signs, in blocks, kept counter-clockwise. */
    private static float[][] corner(float[][] shape,float sx,float sy) {
        int n=shape.length;var out=new float[n][];
        for(int i=0;i<n;i++) out[i]=new float[]{sx*p(shape[i][0]),sy*p(shape[i][1])};
        if(sx*sy<0) java.util.Collections.reverse(java.util.Arrays.asList(out));
        return out;
    }

    private static float[] build() {
        var m=new FacetMesh(PIXEL,192);
        // Olive body, then the screen plate standing a little proud of the front bezel.
        m.chamfered(BODY,-HW,-HH,-HD,HW,HH,HD,p(1.6F));
        float sw=SCREEN_W/2F*PIXEL,sh=SCREEN_H/2F*PIXEL;
        m.chamfered(SCREEN,-sw,-sh,HD-p(.5F),sw,sh,SCREEN_Z,p(.4F));
        // Four corner bumpers, each one solid piece: a full block behind the screen face and an L in front of it whose
        // inner edges line up with the screen's edges, so the screen (and the pages drawn on it) is a clean rectangle.
        // Corner shape for the top-right in absolute texels (counter-clockwise); mirrored for the others.
        float in=HW/PIXEL-10,out=HW/PIXEL+1,inY=HH/PIXEL-12,outY=HH/PIXEL+1,ex=FRAME_W/2F,ey=FRAME_H/2F,cut=2;
        float[][] block={{in,inY},{out,inY},{out,outY-cut},{out-cut,outY},{in,outY}};
        float[][] ell={{in,ey},{ex,ey},{ex,inY},{out,inY},{out,outY-cut},{out-cut,outY},{in,outY}};
        for(float sx:new float[]{-1,1}) for(float sy:new float[]{-1,1}) {
            // Texels centred on the outer corner square, so the screw sits there on the front.
            float ox=sx*p((ex+out)/2),oy=sy*p((ey+outY)/2),oz=p(.4F);
            m.prism(BUMPER,corner(block,sx,sy),-HD-p(1),HD+p(.4F),p(1.6F),0,true,true,ox,oy,oz);
            m.prism(BUMPER,corner(ell,sx,sy),HD+p(.4F),HD+p(1.8F),0,p(1),false,true,ox,oy,oz);
        }
        // Five tabs along the top edge between the bumpers.
        for(int i=-2;i<=2;i++) {
            float cx=p(i*5.5F);
            m.chamfered(TAB,cx-p(2),HH-p(1.5F),-HD+p(1),cx+p(2),HH+p(1.6F),HD-p(.5F),p(.6F));
        }
        // Stub antenna on the top-left bumper, with a cap.
        int from=m.size();
        m.rodX(ANTENNA,0,p(8),0,0,p(1.6F),p(1.3F),8);
        m.rodX(CAP,p(7.5F),p(10),0,0,p(1.9F),p(1.9F),8);
        m.transform(from,new org.joml.Matrix4f().translate(-HW+p(6),HH+p(.8F),-p(.5F)).rotateZ((float)Math.PI/2));
        // Side keys: two on the left, one long one on the right.
        for(float[] key:new float[][]{{-1,18,10},{-1,6,-2},{1,16,2}}) {
            float x0=key[0]<0?-HW-p(1.2F):HW-p(.4F),x1=key[0]<0?-HW+p(.4F):HW+p(1.2F);
            m.chamfered(BUTTON,x0,p(key[2]),-p(1.6F),x1,p(key[1]),p(1.6F),p(.5F));
        }
        return m.finish();
    }
}
