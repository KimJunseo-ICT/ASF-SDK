package com.minecrafteft.client;

/**
 * Plastic toolbox: black moulded tub with a pull-out olive tray front and olive latches, under an organiser lid with
 * clear-topped compartments and a carry handle. Salewa-style flat facets and pixel atlas
 * ({@code textures/block/toolbox_atlas.png}, 256x256 texels written x2, generator {@code tools/GenerateToolboxAtlas.java}).
 * Pure JOML, no game classes.
 * <p>
 * Units are blocks, one texel = {@link #PIXEL}. Origin is the centre of the bottom, +Y up, -Z the front.
 * {@link #base()} is fixed; {@link #lid()} turns about ({@link #SEAM}, {@link #HINGE_Z}) and stands at
 * {@link #ANGLE} degrees while looted.
 */
public final class ToolboxShape {
    public static final float PIXEL=1/64F;
    public static final float WIDTH=56*PIXEL,DEPTH=32*PIXEL,SEAM=.30F,TOP=.42F,ANGLE=45;
    private static final float HW=WIDTH/2,HD=DEPTH/2,WALL=.025F,FOOT=.02F;
    public static final float HINGE_Z=HD;

    private static int[] r(int x,int y,int w,int h) {return new int[]{x,y,w,h};}
    static final FacetMesh.Material BODY=new FacetMesh.Material(r(0,0,64,24),r(0,24,64,24),r(64,0,32,24),r(96,0,64,40),SEAM);
    static final FacetMesh.Material LID=new FacetMesh.Material(r(0,48,64,12),r(0,60,64,12),r(64,48,32,12),r(128,64,64,40),Float.NaN);
    static final FacetMesh.Material INNER=FacetMesh.Material.uniform(200,0,32,32);
    static final FacetMesh.Material TRAY=new FacetMesh.Material(r(48,72,8,8),r(0,72,48,12),r(48,72,8,8),r(48,72,8,8),Float.NaN);
    static final FacetMesh.Material LATCH=FacetMesh.Material.uniform(64,96,16,16);
    static final FacetMesh.Material HANDLE=FacetMesh.Material.uniform(80,96,16,16);
    static final FacetMesh.Material BIN=FacetMesh.Material.uniform(96,96,20,28);

    private static float[] base,lid;
    private ToolboxShape() {}
    public static float[] base() { if(base==null) base=buildBase(); return base; }
    public static float[] lid() { if(lid==null) lid=buildLid(); return lid; }

    private static float[] buildBase() {
        var m=new FacetMesh(PIXEL,256);
        // Foot rails, floor and the four tub walls.
        for(float x:new float[]{-HW+.04F,HW-.10F}) m.chamfered(BODY,x,0,-HD+.03F,x+.06F,FOOT,HD-.03F,.006F);
        m.chamfered(BODY,-HW,FOOT,-HD,HW,FOOT+.03F,HD,.012F);
        m.chamfered(BODY,-HW,FOOT,-HD,HW,SEAM,-HD+WALL,.01F);
        m.chamfered(BODY,-HW,FOOT,HD-WALL,HW,SEAM,HD,.01F);
        for(float s:new float[]{-1,1}) {
            float a=s*HW,b=s*(HW-WALL);
            m.chamfered(BODY,Math.min(a,b),FOOT,-HD+WALL,Math.max(a,b),SEAM,HD-WALL,.008F);
            // Moulded grip ribs on the ends.
            for(float z:new float[]{-.12F,0,.12F}) {
                float c=s*(HW+.008F),d=s*(HW-.002F);
                m.chamfered(BODY,Math.min(c,d),.07F,z-.018F,Math.max(c,d),.24F,z+.018F,.004F);
            }
        }
        // Dark tub interior.
        m.chamfered(INNER,-HW+WALL,FOOT+.03F,-HD+WALL,HW-WALL,FOOT+.034F,HD-WALL,.002F);
        for(float s:new float[]{-1,1}) {
            float a=s*(HD-WALL-.001F),b=s*(HD-WALL-.004F);
            m.chamfered(INNER,-HW+WALL,FOOT+.03F,Math.min(a,b),HW-WALL,SEAM-.004F,Math.max(a,b),.001F);
            float c=s*(HW-WALL-.001F),d=s*(HW-WALL-.004F);
            m.chamfered(INNER,Math.min(c,d),FOOT+.03F,-HD+WALL+.004F,Math.max(c,d),SEAM-.004F,HD-WALL-.004F,.001F);
        }
        // Pull-out tray front across the lower front, with a finger lip.
        m.chamfered(TRAY,-HW+.07F,.045F,-HD-.012F,HW-.07F,.20F,-HD+.002F,.008F);
        m.chamfered(BODY,-.12F,.175F,-HD-.026F,.12F,.195F,-HD-.010F,.004F);
        // Olive latches near the ends of the front, standing up past the seam.
        for(float s:new float[]{-1,1}) {
            float x=s*(HW-.10F);
            m.chamfered(LATCH,x-.05F,SEAM-.075F,-HD-.022F,x+.05F,SEAM+.015F,-HD-.004F,.008F);
        }
        // Hinge knuckles along the back seam.
        for(float x:new float[]{-.30F,0,.30F}) m.rodX(BODY,x-.06F,x+.06F,SEAM-.012F,HD+.006F,.014F,.014F,8);
        return m.finish();
    }

    private static float[] buildLid() {
        var m=new FacetMesh(PIXEL,256);
        float t=TOP-.03F;
        // Lid shell with a slight overhang at the front edge.
        m.chamfered(LID,-HW,SEAM,-HD-.006F,HW,t,HD,.02F);
        // Underside seen when open.
        m.chamfered(INNER,-HW+WALL,SEAM-.004F,-HD+WALL,HW-WALL,SEAM+.001F,HD-WALL,.002F);
        // Two organiser bins on the lid either side of the handle, clear tops painted in the bin texture.
        for(float s:new float[]{-1,1}) {
            float x0=s<0?-HW+.04F:.13F,x1=s<0?-.13F:HW-.04F;
            m.chamfered(BIN,x0,t-.004F,-HD+.04F,x1,t+.022F,HD-.04F,.006F);
        }
        // Carry handle: two posts and the grip.
        for(float x:new float[]{-.11F,.11F}) m.chamfered(HANDLE,x-.022F,t-.004F,-.03F,x+.022F,TOP+.005F,.03F,.006F);
        m.rodX(HANDLE,-.12F,.12F,TOP,0,.022F,.022F,8);
        // Latch keepers on the lid front edge.
        for(float s:new float[]{-1,1}) {
            float x=s*(HW-.10F);
            m.chamfered(LATCH,x-.035F,SEAM+.02F,-HD-.016F,x+.035F,t-.02F,-HD-.004F,.005F);
        }
        return m.finish();
    }
}
