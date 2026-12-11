package com.minecrafteft.client;

/**
 * Large special weapon case: the {@link CommonWeaponCaseShape} design scaled up to a 2.70 x 1.08 x 1.60 trunk
 * in the white/gold/black special-case skin. Salewa-style flat facets and pixel atlas
 * ({@code textures/block/large_weapon_case_atlas.png}, 512x512 texels, generator
 * {@code tools/GenerateLargeWeaponCaseAtlas.java}). Pure JOML, no game classes.
 * <p>
 * Units are blocks. Origin is the centre of the bottom, +Y up, -Z the front (latches, handle), +Z the back
 * (hinges). The lid turns about ({@link #SEAM}, {@link #HINGE_Z}); latches sit at {@link #LATCH_X} /
 * {@link #LATCH_Y} / {@link #LATCH_Z} and tip forward to open. Stored guns lie on the foam at {@link #BED}.
 */
public final class LargeWeaponCaseShape {
    public static final float PIXEL=1/64F;
    public static final float LENGTH=2.70F,DEPTH=1.60F;
    /** Floor runners, foam bed top, lid seam and lid crown. */
    static final float FEET=.02F,BED=.30F,SEAM=.80F,CROWN=1.08F;
    public static final float HINGE_Z=DEPTH/2+.033F;
    public static final float[] LATCH_X={-.95F,-.33F,.33F,.95F};
    public static final float LATCH_Y=SEAM-.17F,LATCH_Z=-DEPTH/2-.033F;
    private static final float HL=LENGTH/2,HD=DEPTH/2,BODY=HL-.09F,WALL=.07F;

    private static int[] r(int x,int y,int w,int h) {return new int[]{x,y,w,h};}
    // Shell texels projected in model space so the gold lines meet across parts.
    static final FacetMesh.Material BASE=new FacetMesh.Material(r(0,0,176,52),r(0,52,176,52),r(176,0,104,52),r(0,104,176,104),SEAM);
    static final FacetMesh.Material LID=new FacetMesh.Material(r(0,208,176,20),r(0,228,176,20),r(176,52,104,20),r(0,248,176,104),CROWN+.02F);
    static final FacetMesh.Material CAP=new FacetMesh.Material(r(280,0,16,56),r(280,0,16,56),r(296,0,108,56),r(404,0,20,108),Float.NaN);
    static final FacetMesh.Material FOAM=FacetMesh.Material.uniform(0,352,176,104);
    static final FacetMesh.Material INNER=FacetMesh.Material.uniform(0,456,176,40);
    static final FacetMesh.Material GRIP_BAND=FacetMesh.Material.uniform(424,0,24,108);
    static final FacetMesh.Material LATCH=new FacetMesh.Material(r(448,0,10,18),r(448,0,10,18),r(458,0,8,18),r(448,18,10,6),Float.NaN);
    static final FacetMesh.Material HARDWARE=FacetMesh.Material.uniform(472,0,16,16);
    static final FacetMesh.Material METAL=FacetMesh.Material.uniform(488,0,8,8);
    static final FacetMesh.Material RUBBER=FacetMesh.Material.uniform(496,0,8,8);
    static final FacetMesh.Material HANDLE=FacetMesh.Material.uniform(472,16,32,12);
    static final FacetMesh.Material BADGE=FacetMesh.Material.uniform(448,40,18,14);

    private static float[] base,lid,latch;
    private LargeWeaponCaseShape() {}

    public static float[] base() { if(base==null) base=buildBase(); return base; }
    public static float[] lid() { if(lid==null) lid=buildLid(); return lid; }
    public static float[] latch() { if(latch==null) latch=buildLatch(); return latch; }

    private static float[] buildBase() {
        var m=new FacetMesh(PIXEL,512);
        for(float z:new float[]{-.5F,.5F}) m.chamfered(RUBBER,-BODY+.10F,0,z-.06F,BODY-.10F,FEET+.006F,z+.06F,.006F);
        // Open shell: floor, front and back walls between the solid end caps.
        m.chamfered(BASE,-BODY,FEET,-HD,BODY,BED-.06F,HD,.03F);
        m.chamfered(BASE,-BODY,FEET,-HD,BODY,SEAM,-HD+WALL,.02F);
        m.chamfered(BASE,-BODY,FEET,HD-WALL,BODY,SEAM,HD,.02F);
        m.chamfered(BASE,-BODY,SEAM-.03F,-HD-.008F,BODY,SEAM,-HD+WALL*.5F,.008F);
        m.chamfered(BASE,-BODY,SEAM-.03F,HD-WALL*.5F,BODY,SEAM,HD+.008F,.008F);
        // Black bumper end caps, each with a fold-flat side handle.
        for(float s:new float[]{-1,1}) {
            float x0=s>0?BODY-.045F:-HL,x1=s>0?HL:-BODY+.045F;
            m.chamfered(CAP,x0,FEET,-HD-.018F,x1,SEAM,HD+.018F,.04F);
            for(float z:new float[]{-.27F,.27F}) {
                float a=s*HL,b=s*(HL+.05F);
                m.chamfered(HARDWARE,Math.min(a,b),.46F,z-.035F,Math.max(a,b),.60F,z+.035F,.008F);
            }
            float a=s*(HL+.035F),b=s*(HL+.075F);
            m.chamfered(HANDLE,Math.min(a,b),.50F,-.30F,Math.max(a,b),.56F,.30F,.01F);
        }
        m.chamfered(FOAM,-BODY+.03F,BED-.06F,-HD+WALL,BODY-.03F,BED,HD-WALL,.008F);
        m.chamfered(INNER,-BODY+.03F,BED,-HD+WALL-.003F,BODY-.03F,SEAM-.01F,-HD+WALL+.003F,.001F);
        m.chamfered(INNER,-BODY+.03F,BED,HD-WALL-.003F,BODY-.03F,SEAM-.01F,HD-WALL+.003F,.001F);
        // Raised latch housings on the front, a keeper under each latch.
        for(float x:LATCH_X) {
            m.chamfered(BASE,x-.10F,FEET+.05F,-HD-.024F,x+.10F,SEAM-.006F,-HD+.015F,.018F);
            m.chamfered(HARDWARE,x-.075F,LATCH_Y-.13F,-HD-.039F,x+.075F,LATCH_Y-.07F,-HD-.015F,.009F);
        }
        // Centre carry handle between the middle latches, on two moulded posts.
        for(float x:new float[]{-.17F,.17F})
            m.chamfered(BASE,x-.04F,.38F,-HD-.06F,x+.04F,.58F,-HD+.006F,.015F);
        m.rodX(HANDLE,-.21F,.21F,.44F,-HD-.078F,.032F,.032F,8);
        // Lower hinge leaves and the hinge pins along the back seam.
        for(float x:new float[]{-.90F,-.30F,.30F,.90F}) {
            m.chamfered(HARDWARE,x-.10F,SEAM-.10F,HD-.006F,x+.10F,SEAM-.008F,HD+.03F,.008F);
            m.rodX(METAL,x-.11F,x+.11F,SEAM,HINGE_Z,.016F,.016F,6);
        }
        return m.finish();
    }

    private static float[] buildLid() {
        var m=new FacetMesh(PIXEL,512);
        float top=CROWN-.026F;
        m.chamfered(LID,-BODY,SEAM,-HD,BODY,top,HD,.024F);
        // Raised panels with recessed rubber grip bands between them.
        float[][] panels={{-BODY+.03F,-.56F},{-.42F,.42F},{.56F,BODY-.03F}};
        for(var p:panels) m.chamfered(LID,p[0],top-.009F,-HD+.05F,p[1],CROWN,HD-.05F,.018F);
        for(float x:new float[]{-.49F,.49F}) m.chamfered(GRIP_BAND,x-.065F,top-.006F,-HD+.07F,x+.065F,top+.009F,HD-.07F,.004F);
        for(float s:new float[]{-1,1}) {
            float x0=s>0?BODY-.045F:-HL,x1=s>0?HL:-BODY+.045F;
            m.chamfered(CAP,x0,SEAM,-HD-.018F,x1,CROWN+.018F,HD+.018F,.04F);
        }
        for(float x:LATCH_X) m.chamfered(LID,x-.10F,SEAM+.006F,-HD-.024F,x+.10F,top-.006F,-HD+.015F,.015F);
        m.chamfered(BADGE,-.13F,SEAM+.03F,-HD-.014F,.13F,top-.03F,-HD+.006F,.004F);
        for(float x:new float[]{-.90F,-.30F,.30F,.90F})
            m.chamfered(HARDWARE,x-.10F,SEAM+.008F,HD-.006F,x+.10F,SEAM+.085F,HD+.03F,.008F);
        // Egg-crate foam under the lid, hidden inside the shell when closed.
        m.chamfered(FOAM,-BODY+.045F,SEAM-.018F,-HD+WALL+.006F,BODY-.045F,SEAM+.003F,HD-WALL-.006F,.006F);
        return m.finish();
    }

    /** One draw latch around its pivot: it hangs over the seam and hooks onto the lid catch. */
    private static float[] buildLatch() {
        var m=new FacetMesh(PIXEL,512);
        m.chamfered(LATCH,-.068F,-.018F,-.027F,.068F,.225F,.009F,.012F);
        m.chamfered(LATCH,-.052F,.195F,-.036F,.052F,.262F,.006F,.009F);
        m.rodX(METAL,-.075F,.075F,0,-.009F,.015F,.015F,6);
        return m.finish();
    }
}
