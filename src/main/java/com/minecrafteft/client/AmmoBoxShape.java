package com.minecrafteft.client;

/**
 * Wooden ammunition box: pale pine plank box with finger-jointed corners, a stencilled front, wooden end cleats and a
 * plank lid with two cross battens. Salewa-style flat facets and pixel atlas
 * ({@code textures/block/ammo_box_atlas.png}, 256x256 texels written x2, generator {@code tools/GenerateAmmoBoxAtlas.java}).
 * Pure JOML, no game classes.
 * <p>
 * Units are blocks, one texel = {@link #PIXEL}. Origin is the centre of the bottom, +Y up, -Z the front.
 * {@link #base()} is fixed; {@link #lid()} turns about ({@link #SEAM}, {@link #HINGE_Z}) and stands at
 * {@link #ANGLE} degrees while looted.
 */
public final class AmmoBoxShape {
    public static final float PIXEL=1/64F;
    public static final float WIDTH=52*PIXEL,DEPTH=32*PIXEL,SEAM=30*PIXEL,TOP=34*PIXEL,ANGLE=100;
    private static final float HW=WIDTH/2,HD=DEPTH/2,WALL=2*PIXEL,FLOOR=2*PIXEL;
    public static final float HINGE_Z=HD;

    private static int[] r(int x,int y,int w,int h) {return new int[]{x,y,w,h};}
    // Walls are projected in model space so the boards line up across the corners.
    static final FacetMesh.Material BODY=new FacetMesh.Material(r(0,0,64,32),r(0,32,64,32),r(64,0,32,32),r(96,0,64,40),SEAM);
    static final FacetMesh.Material LID=new FacetMesh.Material(r(0,64,64,8),r(0,72,64,8),r(64,64,32,8),r(96,64,64,40),Float.NaN);
    static final FacetMesh.Material BATTEN=FacetMesh.Material.uniform(160,0,8,40);
    static final FacetMesh.Material CLEAT=FacetMesh.Material.uniform(168,0,16,8);
    static final FacetMesh.Material INNER=FacetMesh.Material.uniform(192,0,64,64);
    static final FacetMesh.Material IRON=FacetMesh.Material.uniform(184,0,8,8);

    private static float[] base,lid;
    private AmmoBoxShape() {}
    public static float[] base() { if(base==null) base=buildBase(); return base; }
    public static float[] lid() { if(lid==null) lid=buildLid(); return lid; }

    private static float[] buildBase() {
        var m=new FacetMesh(PIXEL,256);
        m.chamfered(BODY,-HW,0,-HD,HW,FLOOR,HD,.004F);
        m.chamfered(BODY,-HW,0,-HD,HW,SEAM,-HD+WALL,.004F);
        m.chamfered(BODY,-HW,0,HD-WALL,HW,SEAM,HD,.004F);
        for(float s:new float[]{-1,1}) {
            float a=s*HW,b=s*(HW-WALL);
            m.chamfered(BODY,Math.min(a,b),0,-HD+WALL,Math.max(a,b),SEAM,HD-WALL,.003F);
            // Wooden cleat handle on each end.
            float c=s*HW,d=s*(HW+.035F);
            m.chamfered(CLEAT,Math.min(c,d),.30F,-.11F,Math.max(c,d),.36F,.11F,.008F);
        }
        // Rough interior faces.
        m.chamfered(INNER,-HW+WALL,FLOOR,-HD+WALL,HW-WALL,FLOOR+.003F,HD-WALL,.001F);
        for(float s:new float[]{-1,1}) {
            float a=s*(HD-WALL-.001F),b=s*(HD-WALL-.003F);
            m.chamfered(INNER,-HW+WALL,FLOOR,Math.min(a,b),HW-WALL,SEAM-.003F,Math.max(a,b),.001F);
            float c=s*(HW-WALL-.001F),d=s*(HW-WALL-.003F);
            m.chamfered(INNER,Math.min(c,d),FLOOR,-HD+WALL+.003F,Math.max(c,d),SEAM-.003F,HD-WALL-.003F,.001F);
        }
        // Small iron hinge leaves on the back.
        for(float x:new float[]{-.24F,.24F}) m.chamfered(IRON,x-.05F,SEAM-.06F,HD-.001F,x+.05F,SEAM-.004F,HD+.006F,.002F);
        return m.finish();
    }

    private static float[] buildLid() {
        var m=new FacetMesh(PIXEL,256);
        m.chamfered(LID,-HW,SEAM,-HD,HW,TOP,HD,.005F);
        m.chamfered(INNER,-HW+WALL,SEAM-.003F,-HD+WALL,HW-WALL,SEAM+.001F,HD-WALL,.001F);
        // Cross battens near each end, running front to back.
        for(float s:new float[]{-1,1}) {
            float x=s*(HW-.075F);
            m.chamfered(BATTEN,x-.035F,TOP-.002F,-HD,x+.035F,TOP+2*PIXEL,HD,.005F);
        }
        for(float x:new float[]{-.24F,.24F}) m.chamfered(IRON,x-.05F,SEAM+.004F,HD-.001F,x+.05F,TOP-.006F,HD+.006F,.002F);
        return m.finish();
    }
}
