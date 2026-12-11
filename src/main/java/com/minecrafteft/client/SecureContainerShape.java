package com.minecrafteft.client;

/**
 * Secure container Alpha: a small Pelican-style hard case, Salewa-style flat facets and pixel atlas
 * ({@code textures/item/secure_container_atlas.png}, 128x128 texels, generator
 * {@code tools/GenerateSecureContainerAtlas.java}). Pure JOML, no game classes.
 * <p>
 * Units are blocks. Origin is the centre of the case's bottom, +Y up, +Z the front (latches, handle,
 * pressure valve), -Z the back (hinges). The case is {@link #WIDTH} x {@link #HEIGHT} x {@link #DEPTH},
 * a little smaller than a chest and about as tall as a chest's lower half. The lid is green and the base
 * brown, like a grass block but kept to plain plastic.
 */
public final class SecureContainerShape {
    public static final float PIXEL=1/64F;
    public static final float WIDTH=.80F,DEPTH=.66F,HEIGHT=.54F;
    /** Base from the feet to {@link #SEAM}, lid lip from the seam to {@link #LIP}, lid crown to {@link #CROWN}. */
    static final float FEET=.014F,SEAM=.38F,LIP=.43F,CROWN=.53F,OVER=.012F;
    private static final float HW=WIDTH/2,HD=DEPTH/2;

    private static int[] r(int x,int y,int w,int h) {return new int[]{x,y,w,h};}
    // Texels projected in model space from the top of each part (see FacetMesh.Material.top).
    static final FacetMesh.Material BASE=new FacetMesh.Material(r(0,0,56,26),r(56,0,56,26),r(0,26,46,26),r(0,72,56,46),.40F);
    static final FacetMesh.Material LID=new FacetMesh.Material(r(56,72,56,10),r(56,82,56,10),r(56,92,46,10),r(46,26,56,46),CROWN);
    static final FacetMesh.Material LATCH=new FacetMesh.Material(r(112,0,8,16),r(112,0,8,16),r(112,0,8,16),r(112,16,8,4),Float.NaN);
    static final FacetMesh.Material HINGE=FacetMesh.Material.uniform(120,0,8,16);
    static final FacetMesh.Material GRIP=FacetMesh.Material.uniform(102,26,16,8);
    static final FacetMesh.Material METAL=FacetMesh.Material.uniform(118,26,8,8);
    static final FacetMesh.Material VALVE=FacetMesh.Material.uniform(102,34,12,12);
    static final FacetMesh.Material LABEL=FacetMesh.Material.uniform(102,48,20,20);
    static final FacetMesh.Material RUBBER=FacetMesh.Material.uniform(122,48,6,8);
    static final FacetMesh.Material RIB=FacetMesh.Material.uniform(122,56,6,8);

    private static float[] mesh;
    private SecureContainerShape() {}

    public static float[] mesh() {
        if(mesh==null) mesh=build();
        return mesh;
    }

    private static float[] build() {
        var m=new FacetMesh(PIXEL,128);
        // Feet runners, then the base body with its rounded bottom edge and the lip it closes onto.
        for(float z:new float[]{-.20F,.20F}) m.chamfered(RUBBER,-HW+.07F,0,z-.035F,HW-.07F,FEET+.004F,z+.035F,.004F);
        m.chamfered(BASE,-HW,FEET,-HD,HW,SEAM-.03F,HD,.045F);
        m.chamfered(BASE,-HW-OVER*.5F,SEAM-.045F,-HD-OVER*.5F,HW+OVER*.5F,SEAM,HD+OVER*.5F,.008F);
        // Lid: a wider lip band and the crowned top.
        m.chamfered(LID,-HW-OVER,SEAM,-HD-OVER,HW+OVER,LIP,HD+OVER,.010F);
        m.chamfered(LID,-HW+.004F,LIP-.004F,-HD+.004F,HW-.004F,CROWN,HD-.004F,.035F);
        // Two raised ribs running front to back over the lid where the latches meet it.
        for(float x:new float[]{-.24F,.24F}) {
            m.chamfered(RIB,x-.032F,CROWN-.006F,-HD+.03F,x+.032F,CROWN+.010F,HD-.03F,.006F);
            m.chamfered(LID,x-.07F,SEAM-.02F,HD-.02F,x+.07F,LIP+.02F,HD+OVER+.022F,.008F);
        }
        // Label on the lid, a hair above the crown.
        m.chamfered(LABEL,-.155F,CROWN-.002F,-.17F,.155F,CROWN+.0035F,.14F,.0015F);
        // Front: two draw latches over the seam, the pressure valve between them and the folding handle below.
        for(float x:new float[]{-.24F,.24F}) {
            m.chamfered(LATCH,x-.045F,.20F,HD-.004F,x+.045F,LIP+.01F,HD+.030F,.008F);
            m.rodX(METAL,x-.05F,x+.05F,.215F,HD+.022F,.012F,.012F,6);
        }
        m.disc(VALVE,0,.26F,HD-.004F,HD+.020F,.050F,12,.008F);
        m.disc(METAL,0,.26F,HD+.016F,HD+.026F,.018F,6,.004F);
        for(float x:new float[]{-.135F,.135F}) {
            m.chamfered(BASE,x-.03F,.15F,HD-.004F,x+.03F,.22F,HD+.018F,.008F);
            m.chamfered(METAL,x-.016F,.075F,HD+.012F,x+.016F,.19F,HD+.034F,.005F);
        }
        m.rodX(GRIP,-.14F,.14F,.085F,HD+.026F,.020F,.020F,8);
        // Back: two hinges at the seam.
        for(float x:new float[]{-.24F,.24F}) {
            m.chamfered(HINGE,x-.06F,SEAM-.06F,-HD-.022F,x+.06F,SEAM+.045F,-HD+.004F,.006F);
            m.rodX(METAL,x-.065F,x+.065F,SEAM,-HD-.024F,.016F,.016F,6);
        }
        // Sides: one draw latch each, slightly toward the front.
        for(float side:new float[]{-1,1}) {
            float x0=side>0?HW-.004F:-HW-.030F,x1=side>0?HW+.030F:-HW+.004F;
            m.chamfered(LATCH,x0,.20F,.02F,x1,LIP+.01F,.11F,.008F);
            m.chamfered(LID,side>0?HW-.02F:-HW-OVER-.022F,SEAM-.02F,0,side>0?HW+OVER+.022F:-HW+.02F,LIP+.02F,.13F,.008F);
        }
        return m.finish();
    }
}
