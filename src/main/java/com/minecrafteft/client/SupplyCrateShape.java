package com.minecrafteft.client;

/**
 * Large wooden supply crate: plank box on two skids with a proud batten frame, iron corner guards, two hasps,
 * rope end handles and a framed plank lid. Salewa-style flat facets and pixel atlas
 * ({@code textures/block/supply_crate_atlas.png}, 256x256 texels written x2, generator
 * {@code tools/GenerateSupplyCrateAtlas.java}). Pure JOML, no game classes.
 * <p>
 * Units are blocks, one texel = {@link #PIXEL}. Origin is the centre of the bottom, +Y up, -Z the front (hasps),
 * +Z the back (hinges). {@link #base()} is the box, {@link #lid()} the closed lid; turn it about
 * ({@link #SEAM}, {@link #HINGE_Z}) to open.
 */
public final class SupplyCrateShape {
    public static final float PIXEL=1/48F;
    public static final float LENGTH=2.64F,DEPTH=1.56F;
    static final float SKID=.07F,FLOOR=.13F,SEAM=.98F,TOP=1.15F;
    public static final float HINGE_Z=DEPTH/2+.03F;
    private static final float HL=LENGTH/2,HD=DEPTH/2,WALL=.05F,PROUD=.03F,BAT=.09F;
    private static final float[] STILES={-.44F,.44F};
    private static final float[] HASPS={-.86F,.86F};

    private static int[] r(int x,int y,int w,int h) {return new int[]{x,y,w,h};}
    // Planks are projected in model space so board seams run on across walls and frame gaps.
    static final FacetMesh.Material BODY=new FacetMesh.Material(r(0,0,128,48),r(0,48,128,48),r(128,0,76,48),r(0,96,128,76),SEAM);
    static final FacetMesh.Material LID=new FacetMesh.Material(r(0,172,128,10),r(0,182,128,10),r(128,48,76,10),r(128,96,128,76),TOP+.02F);
    static final FacetMesh.Material RAIL=FacetMesh.Material.uniform(0,192,128,16);
    static final FacetMesh.Material STILE=FacetMesh.Material.uniform(204,0,16,80);
    static final FacetMesh.Material INNER=FacetMesh.Material.uniform(128,172,128,68);
    static final FacetMesh.Material IRON=FacetMesh.Material.uniform(220,0,16,16);
    static final FacetMesh.Material ROPE=FacetMesh.Material.uniform(236,0,20,8);

    private static float[] base,lid;
    private SupplyCrateShape() {}
    public static float[] base() { if(base==null) base=buildBase(); return base; }
    public static float[] lid() { if(lid==null) lid=buildLid(); return lid; }

    private static float[] buildBase() {
        var m=new FacetMesh(PIXEL,256);
        for(float z:new float[]{-.52F,.52F}) m.chamfered(RAIL,-HL+.05F,0,z-.07F,HL-.05F,SKID,z+.07F,.012F);
        // Plank box: floor, long walls and end walls.
        m.chamfered(BODY,-HL,SKID,-HD,HL,FLOOR,HD,.01F);
        m.chamfered(BODY,-HL,SKID,-HD,HL,SEAM,-HD+WALL,.008F);
        m.chamfered(BODY,-HL,SKID,HD-WALL,HL,SEAM,HD,.008F);
        for(float s:new float[]{-1,1}) {
            float a=s*HL,b=s*(HL-WALL);
            m.chamfered(BODY,Math.min(a,b),SKID,-HD+WALL,Math.max(a,b),SEAM,HD-WALL,.006F);
        }
        m.chamfered(INNER,-HL+WALL,FLOOR,-HD+WALL,HL-WALL,FLOOR+.004F,HD-WALL,.002F);
        // Rough inner faces of the walls (the outer plank faces carry the stencil).
        for(float z:new float[]{-1,1}) {
            float a=z*(HD-WALL-.001F),b=z*(HD-WALL-.004F);
            m.chamfered(INNER,-HL+WALL,FLOOR,Math.min(a,b),HL-WALL,SEAM-.004F,Math.max(a,b),.001F);
        }
        for(float x:new float[]{-1,1}) {
            float a=x*(HL-WALL-.001F),b=x*(HL-WALL-.004F);
            m.chamfered(INNER,Math.min(a,b),FLOOR,-HD+WALL+.004F,Math.max(a,b),SEAM-.004F,HD-WALL-.004F,.001F);
        }
        // Proud batten frame on the front and back: top and bottom rails, end and middle stiles.
        for(float s:new float[]{-1,1}) {
            float z0=s<0?-HD-PROUD:HD,z1=s<0?-HD:HD+PROUD;
            m.chamfered(RAIL,-HL,SKID,z0,HL,SKID+BAT,z1,.008F);
            m.chamfered(RAIL,-HL,SEAM-BAT,z0,HL,SEAM,z1,.008F);
            for(float e:new float[]{-1,1}) m.chamfered(STILE,e>0?HL-BAT:-HL,SKID+BAT,z0,e>0?HL:-HL+BAT,SEAM-BAT,z1,.008F);
            for(float x:STILES) m.chamfered(STILE,x-BAT/2,SKID+BAT,z0,x+BAT/2,SEAM-BAT,z1,.008F);
        }
        // End frames with a rope handle between two cleats.
        for(float e:new float[]{-1,1}) {
            float x0=e<0?-HL-PROUD:HL,x1=e<0?-HL:HL+PROUD;
            m.chamfered(RAIL,x0,SKID,-HD,x1,SKID+BAT,HD,.008F);
            m.chamfered(RAIL,x0,SEAM-BAT,-HD,x1,SEAM,HD,.008F);
            for(float z:new float[]{-1,1}) m.chamfered(STILE,x0,SKID+BAT,z>0?HD-BAT:-HD,x1,SEAM-BAT,z>0?HD:-HD+BAT,.008F);
            float c0=e<0?-HL-PROUD-.05F:HL+PROUD,c1=e<0?-HL-PROUD:HL+PROUD+.05F;
            for(float z:new float[]{-.30F,.30F}) m.chamfered(RAIL,c0,.50F,z-.05F,c1,.62F,z+.05F,.01F);
            float r0=e<0?-HL-PROUD-.075F:HL+PROUD+.035F,r1=e<0?-HL-PROUD-.035F:HL+PROUD+.075F;
            m.chamfered(ROPE,r0,.53F,-.30F,r1,.57F,.30F,.012F);
        }
        // Iron corner guards over the frame corners.
        for(float x:new float[]{-1,1}) for(float z:new float[]{-1,1}) for(float y:new float[]{0,1}) {
            float y0=y>0?SEAM-.14F:SKID,y1=y>0?SEAM:SKID+.14F;
            float xa=x*(HL+PROUD+.006F),xb=x*(HL-.12F),za=z*(HD+PROUD+.006F),zb=z*(HD-.12F);
            m.chamfered(IRON,Math.min(xa,xb),y0,Math.min(za,zb),Math.max(xa,xb),y1,Math.max(za,zb),.006F);
        }
        // Hasp staples on the front, lower hinge leaves on the back.
        for(float x:HASPS) {
            m.chamfered(IRON,x-.06F,SEAM-.2F,-HD-PROUD-.012F,x+.06F,SEAM-.10F,-HD-PROUD+.002F,.005F);
            m.chamfered(IRON,x-.025F,SEAM-.185F,-HD-PROUD-.03F,x+.025F,SEAM-.115F,-HD-PROUD-.01F,.006F);
            m.chamfered(IRON,x-.09F,SEAM-.12F,HD+PROUD-.002F,x+.09F,SEAM-.006F,HD+PROUD+.01F,.005F);
        }
        return m.finish();
    }

    private static float[] buildLid() {
        var m=new FacetMesh(PIXEL,256);
        m.chamfered(LID,-HL-PROUD,SEAM,-HD-PROUD,HL+PROUD,TOP,HD+PROUD,.012F);
        // Top frame: rails along the long edges, end battens and two cross battens over the planks.
        float t=TOP+.035F;
        for(float s:new float[]{-1,1}) m.chamfered(RAIL,-HL-PROUD,TOP-.004F,s>0?HD+PROUD-.11F:-HD-PROUD,HL+PROUD,t,s>0?HD+PROUD:-HD-PROUD+.11F,.008F);
        for(float x:new float[]{-HL-PROUD+.055F,-.44F,.44F,HL+PROUD-.055F})
            m.chamfered(STILE,x-.055F,TOP-.004F,-HD-PROUD+.11F,x+.055F,t-.004F,HD+PROUD-.11F,.008F);
        // Lid corner guards, hasp plates hanging over the front, upper hinge leaves.
        for(float x:new float[]{-1,1}) for(float z:new float[]{-1,1}) {
            float xa=x*(HL+PROUD+.008F),xb=x*(HL-.10F),za=z*(HD+PROUD+.008F),zb=z*(HD-.10F);
            m.chamfered(IRON,Math.min(xa,xb),SEAM+.005F,Math.min(za,zb),Math.max(xa,xb),t+.006F,Math.max(za,zb),.006F);
        }
        for(float x:HASPS) {
            m.chamfered(IRON,x-.045F,SEAM-.13F,-HD-PROUD-.045F,x+.045F,TOP-.02F,-HD-PROUD-.032F,.005F);
            m.chamfered(IRON,x-.09F,SEAM+.006F,HD+PROUD-.002F,x+.09F,TOP-.03F,HD+PROUD+.01F,.005F);
        }
        // Plank underside seen when the lid stands open.
        m.chamfered(INNER,-HL+WALL+.01F,SEAM-.006F,-HD+WALL+.01F,HL-WALL-.01F,SEAM+.001F,HD-WALL-.01F,.002F);
        return m.finish();
    }
}
