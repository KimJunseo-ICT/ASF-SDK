package com.minecrafteft.client;

/**
 * Drawer unit: one .475-block storey of a greige steel filing cabinet. Salewa-style flat facets and pixel atlas
 * ({@code textures/block/drawer_atlas.png}, 256x256 texels written x2, generator {@code tools/GenerateDrawerAtlas.java}).
 * Pure JOML, no game classes.
 * <p>
 * Units are blocks. Origin is the centre of the unit's bottom, +Y up, -Z the front. {@link #carcass()} is the fixed
 * shell, {@link #drawer()} the sliding drawer (move along -Z by up to {@link #TRAVEL}), {@link #cap()} the top trim and
 * lock drawn on the highest unit only.
 */
public final class DrawerShape {
    public static final float PIXEL=1/64F;
    public static final float WIDTH=.94F,DEPTH=.94F,HEIGHT=.475F,TRAVEL=.36F;
    private static final float HW=WIDTH/2,HD=DEPTH/2,H=HEIGHT,SIDE=.02F;

    private static int[] r(int x,int y,int w,int h) {return new int[]{x,y,w,h};}
    static final FacetMesh.Material SHELL=new FacetMesh.Material(r(0,0,64,40),r(0,40,64,40),r(64,0,64,40),r(64,40,64,64),Float.NaN);
    static final FacetMesh.Material FRONT=new FacetMesh.Material(r(0,80,60,36),r(0,80,60,36),r(60,80,4,36),r(0,116,60,4),Float.NaN);
    static final FacetMesh.Material INNER=FacetMesh.Material.uniform(128,0,64,64);
    static final FacetMesh.Material BOX=FacetMesh.Material.uniform(160,64,64,40);
    static final FacetMesh.Material METAL=FacetMesh.Material.uniform(128,64,16,16);
    static final FacetMesh.Material SLOT=FacetMesh.Material.uniform(144,64,16,8);
    static final FacetMesh.Material LABEL=FacetMesh.Material.uniform(144,72,12,8);

    private static float[] carcass,drawer,cap;
    private DrawerShape() {}
    public static float[] carcass() { if(carcass==null) carcass=buildCarcass(); return carcass; }
    public static float[] drawer() { if(drawer==null) drawer=buildDrawer(); return drawer; }
    public static float[] cap() { if(cap==null) cap=buildCap(); return cap; }

    private static float[] buildCarcass() {
        var m=new FacetMesh(PIXEL,256);
        for(float s:new float[]{-1,1}) {
            float a=s*HW,b=s*(HW-SIDE);
            m.chamfered(SHELL,Math.min(a,b),0,-HD,Math.max(a,b),H,HD,.004F);
            // Front stiles stand a hair proud of the sides, framing the drawer front.
            float c=s*(HW+.003F),d=s*(HW-.036F);
            m.chamfered(SHELL,Math.min(c,d),0,-HD-.006F,Math.max(c,d),H,-HD+.03F,.006F);
        }
        m.chamfered(SHELL,-HW+SIDE,0,HD-SIDE,HW-SIDE,H,HD,.003F);
        // Bottom and top decks; their front edges are the rails between drawer fronts.
        m.chamfered(SHELL,-HW+SIDE,0,-HD-.004F,HW-SIDE,.032F,HD-SIDE,.005F);
        m.chamfered(SHELL,-HW+SIDE,H-.026F,-HD-.004F,HW-SIDE,H,HD-SIDE,.005F);
        // Dark cavity faces, seen around a pulled drawer.
        m.chamfered(INNER,-HW+SIDE+.001F,.032F,-HD+.02F,HW-SIDE-.001F,.034F,HD-SIDE-.001F,.001F);
        m.chamfered(INNER,-HW+SIDE+.001F,H-.028F,-HD+.02F,HW-SIDE-.001F,H-.026F,HD-SIDE-.001F,.001F);
        m.chamfered(INNER,-HW+SIDE+.001F,.034F,HD-SIDE-.003F,HW-SIDE-.001F,H-.028F,HD-SIDE-.001F,.001F);
        for(float s:new float[]{-1,1}) {
            float a=s*(HW-SIDE-.001F),b=s*(HW-SIDE-.003F);
            m.chamfered(INNER,Math.min(a,b),.034F,-HD+.03F,Math.max(a,b),H-.028F,HD-SIDE-.003F,.001F);
        }
        return m.finish();
    }

    private static float[] buildDrawer() {
        var m=new FacetMesh(PIXEL,256);
        // Front plate, slightly recessed inside the stiles and rails.
        m.chamfered(FRONT,-HW+.04F,.036F,-HD-.002F,HW-.04F,H-.03F,-HD+.022F,.007F);
        // Pull handle at the upper right (local -X, the viewer's right) with its dark finger slot, and a label holder beside it.
        m.chamfered(METAL,-.35F,H-.125F,-HD-.02F,-.20F,H-.07F,-HD-.001F,.006F);
        m.chamfered(SLOT,-.335F,H-.112F,-HD-.0205F,-.215F,H-.094F,-HD-.019F,.001F);
        m.chamfered(LABEL,.17F,H-.12F,-HD-.008F,.33F,H-.075F,-HD-.001F,.003F);
        // The drawer box itself, normally hidden inside the cabinet.
        for(float s:new float[]{-1,1}) {
            float a=s*(HW-.06F),b=s*(HW-.075F);
            m.chamfered(BOX,Math.min(a,b),.046F,-HD+.022F,Math.max(a,b),H-.09F,HD-.06F,.002F);
        }
        m.chamfered(BOX,-HW+.06F,.046F,HD-.075F,HW-.06F,H-.09F,HD-.06F,.002F);
        m.chamfered(INNER,-HW+.075F,.046F,-HD+.022F,HW-.075F,.058F,HD-.075F,.002F);
        return m.finish();
    }

    private static float[] buildCap() {
        var m=new FacetMesh(PIXEL,256);
        // Top sheet folded over the edges, with the cabinet lock in the front right corner (-X).
        m.chamfered(SHELL,-HW-.004F,H-.014F,-HD-.009F,HW+.004F,H,HD+.003F,.004F);
        m.chamfered(METAL,-.37F,H-.026F,-HD-.016F,-.31F,H-.005F,-HD-.006F,.005F);
        return m.finish();
    }
}
