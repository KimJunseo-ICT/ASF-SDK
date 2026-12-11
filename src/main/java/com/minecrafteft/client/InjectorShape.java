package com.minecrafteft.client;

import org.joml.Vector3f;

/**
 * Shared pen-injector shape for every stimulant/drug injector; the kinds differ only in their atlas
 * ({@code textures/item/injector/<kind>.png}, 64x64 texels written x4, generator
 * {@code tools/GenerateInjectorAtlas.java}). Salewa-style flat facets, pure JOML.
 * <p>
 * Frame matches the old baked templates so {@link InjectorMotion} keeps its numbers: units are blocks with the
 * origin at the item centre (template pixel 8,8,8), the pen lies on Y with the needle and cap toward +Y. The
 * needle tip is at template pixel 15.7 (a short needle out of a white shield ending at 14.6), the cap spans
 * 9.0..16 and the dial knob sits at the -Y end. Front (+Z)
 * carries the label and dose window.
 * <p>
 * Pieces: {@link #body()} the open pen (dial, body, hub, needle), {@link #cap()} the cap alone; the closed pen
 * is both drawn together.
 * <p>
 * Atlas: column strip x 0..32 unwraps the round surface (8 facets x 4 texels, facet 4 faces +Z), rows 0..63 run
 * along the pen from pixel 16 (row 0) to pixel 1 (row 64). End discs and small parts live at x 32..64.
 */
public final class InjectorShape {
    static final int ATLAS=64,SIDES=8,FACET=4;
    static final float TOP_PX=16,BOTTOM_PX=1;
    /** Texel size in blocks (the strip's 64 rows cover the pen's 15 pixels). */
    static final float PIXEL=(TOP_PX-BOTTOM_PX)/16/ATLAS;
    static final float CAP_BOTTOM_PX=9.0F,TIP_PX=15.7F;
    /** End of the needle shield; only TIP_PX - NOZZLE_PX (about a pixel) of bare needle shows. */
    static final float NOZZLE_PX=14.6F;

    static final FacetMesh.Material CLIP=FacetMesh.Material.uniform(56,0,4,24);
    static final int[] KNOB_END={32,0,12,12},CAP_END={44,0,12,12},HUB={32,16,8,8},NEEDLE={40,16,4,8},INSIDE={44,16,8,8},SHOULDER={32,24,8,8};

    private static float[] body,cap;
    private InjectorShape() {}

    static float y(float px) {return (px-8)/16;}
    /** Radii are authored in template pixels and slimmed to the reference pens' length/width of about 1:6. */
    static float r(float px) {return px/16*THIN;}
    static final float THIN=.82F;
    /** Strip row of a template pixel height. */
    static float row(float px) {return (TOP_PX-px)/(TOP_PX-BOTTOM_PX)*ATLAS;}

    public static float[] body() {if(body==null) body=buildBody();return body;}
    public static float[] cap() {if(cap==null) cap=buildCap();return cap;}

    private static float[] buildBody() {
        var m=new FacetMesh(PIXEL,ATLAS);
        // Dial knob, silver ring, the long body, then the shoulder narrowing to the needle hub.
        disc(m,KNOB_END,BOTTOM_PX,1.50F,false);
        tube(m,BOTTOM_PX,1.50F,2.30F,1.50F);
        step(m,2.30F,1.50F,1.38F);
        tube(m,2.30F,1.38F,2.70F,1.38F);
        step(m,2.70F,1.38F,1.32F);
        tube(m,2.70F,1.32F,8.70F,1.32F);
        // Under the cap (reference video): the body narrows into a white needle shield that tapers almost to
        // the tip, so only a short needle shows. The tip stays at TIP_PX, where InjectorMotion aims it.
        cone(m,SHOULDER,8.70F,1.32F,9.30F,.84F);
        cone(m,HUB,9.30F,.84F,10.10F,.84F);
        step(m,10.10F,.84F,.70F,HUB);
        cone(m,HUB,10.10F,.70F,NOZZLE_PX,.56F);
        disc(m,HUB,NOZZLE_PX,.56F,true);
        cone(m,NEEDLE,NOZZLE_PX,.07F,TIP_PX,.05F);
        return m.finish();
    }

    private static float[] buildCap() {
        var m=new FacetMesh(PIXEL,ATLAS);
        // Hollow cap: outer wall with a slight taper and chamfered top, open bottom with a dark inside.
        tube(m,CAP_BOTTOM_PX,1.48F,15.55F,1.46F);
        cone(m,null,15.55F,1.46F,TOP_PX,1.28F);
        disc(m,CAP_END,TOP_PX,1.28F,true);
        ring(m,CAP_BOTTOM_PX,1.48F,1.36F);
        wall(m,INSIDE,CAP_BOTTOM_PX,15.4F,1.36F);
        // Pocket clip along the +X side.
        float x=r(1.46F);
        m.chamfered(CLIP,x-.004F,y(10.6F),-r(.36F),x+r(.42F),y(15.3F),r(.36F),.006F);
        return m.finish();
    }

    private static Vector3f at(float px,float radiusPx,float angle) {
        return new Vector3f((float)Math.sin(angle)*r(radiusPx),y(px),(float)Math.cos(angle)*r(radiusPx));
    }
    /** Corner angle k; facet k lies between corners k and k+1 and faces (k-4)*45 degrees, so facet 4 faces +Z. */
    private static float corner(int k) {return (float)Math.toRadians((k-4)*360.0/SIDES-180.0/SIDES);}

    /** Round surface mapped onto the strip: facet k takes columns 4k..4k+4, rows follow the height. */
    private static void tube(FacetMesh m,float px0,float r0,float px1,float r1) {
        float v0=row(px0),v1=row(px1);
        for(int k=0;k<SIDES;k++) {
            float a=corner(k),b=corner(k+1),u0=k*FACET,u1=u0+FACET;
            var mid=at((px0+px1)/2,1,(a+b)/2);mid.y=0;
            m.quadUV(mid,new Vector3f[]{at(px0,r0,a),at(px0,r0,b),at(px1,r1,b),at(px1,r1,a)},
                    new float[][]{{u0,v0},{u1,v0},{u1,v1},{u0,v1}});
        }
    }
    /** Tapered section on its own small region (null = the strip, like {@link #tube}). */
    private static void cone(FacetMesh m,int[] region,float px0,float r0,float px1,float r1) {
        if(region==null) {tube(m,px0,r0,px1,r1);return;}
        float w=region[2]/(float)SIDES;
        for(int k=0;k<SIDES;k++) {
            float a=corner(k),b=corner(k+1),u0=region[0]+k*w,u1=u0+w,v0=region[1]+region[3],v1=region[1];
            var mid=at((px0+px1)/2,1,(a+b)/2);mid.y=(r0-r1)*.06F;
            m.quadUV(mid,new Vector3f[]{at(px0,r0,a),at(px0,r0,b),at(px1,r1,b),at(px1,r1,a)},
                    new float[][]{{u0,v0},{u1,v0},{u1,v1},{u0,v1}});
        }
    }
    /** Flat annulus where the radius changes, coloured from the strip row at that height. */
    private static void step(FacetMesh m,float px,float outer,float inner) {
        float v=row(px);
        for(int k=0;k<SIDES;k++) {
            float a=corner(k),b=corner(k+1),u0=k*FACET,u1=u0+FACET;
            m.quadUV(new Vector3f(0,1,0),new Vector3f[]{at(px,outer,a),at(px,outer,b),at(px,inner,b),at(px,inner,a)},
                    new float[][]{{u0,v},{u1,v},{u1,v+.5F},{u0,v+.5F}});
        }
    }
    /** Flat annulus filled from one small region (the needle shield's collar). */
    private static void step(FacetMesh m,float px,float outer,float inner,int[] region) {
        float u=region[0]+region[2]/2F,v=region[1]+1;
        for(int k=0;k<SIDES;k++) {
            float a=corner(k),b=corner(k+1);
            m.quadUV(new Vector3f(0,1,0),new Vector3f[]{at(px,outer,a),at(px,outer,b),at(px,inner,b),at(px,inner,a)},
                    new float[][]{{u-.5F,v},{u+.5F,v},{u+.5F,v+.5F},{u-.5F,v+.5F}});
        }
    }
    /** Downward-facing rim of the open cap end. */
    private static void ring(FacetMesh m,float px,float outer,float inner) {
        float v=row(px)-.5F;
        for(int k=0;k<SIDES;k++) {
            float a=corner(k),b=corner(k+1),u0=k*FACET,u1=u0+FACET;
            m.quadUV(new Vector3f(0,-1,0),new Vector3f[]{at(px,outer,a),at(px,outer,b),at(px,inner,b),at(px,inner,a)},
                    new float[][]{{u0,v},{u1,v},{u1,v+.4F},{u0,v+.4F}});
        }
    }
    /** Inside wall of the cap, facing the axis, plus the inner end. */
    private static void wall(FacetMesh m,int[] region,float px0,float px1,float radius) {
        float w=region[2]/(float)SIDES;
        for(int k=0;k<SIDES;k++) {
            float a=corner(k),b=corner(k+1),u0=region[0]+k*w,u1=u0+w;
            var in=at(0,1,(a+b)/2);in.y=0;in.negate();
            m.quadUV(in,new Vector3f[]{at(px0,radius,a),at(px0,radius,b),at(px1,radius,b),at(px1,radius,a)},
                    new float[][]{{u0,region[1]+region[3]},{u1,region[1]+region[3]},{u1,region[1]},{u0,region[1]}});
        }
        disc(m,region,px1,radius,false);
    }
    /** Octagonal end disc facing up (+Y) or down, texels projected from above into its square region. */
    private static void disc(FacetMesh m,int[] region,float px,float radius,boolean up) {
        float cx=region[0]+region[2]/2F,cy=region[1]+region[3]/2F,s=region[2]/2F/r(radius);
        var centre=new Vector3f(0,y(px),0);
        for(int k=0;k<SIDES;k++) {
            var a=at(px,radius,corner(k));var b=at(px,radius,corner(k+1));
            m.quadUV(new Vector3f(0,up?1:-1,0),new Vector3f[]{centre,a,b,new Vector3f(b)},
                    new float[][]{{cx,cy},{cx+a.x*s,cy-a.z*s},{cx+b.x*s,cy-b.z*s},{cx+b.x*s,cy-b.z*s}});
        }
    }
}
