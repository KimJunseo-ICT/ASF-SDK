package com.minecrafteft.client;

/**
 * Common weapon case (Case_M01): a mass-produced black polymer rifle case with orange accent lines,
 * four draw latches, a centre carry handle and three rear hinges. Salewa-style flat facets and pixel atlas
 * ({@code textures/block/common_weapon_case_atlas.png}, 256x256 texels written x2, generator
 * {@code tools/GenerateCommonWeaponCaseAtlas.java}). Pure JOML, no game classes.
 * <p>
 * Units are blocks. Origin is the centre of the bottom, +Y up, -Z the front (latches, handle), +Z the back
 * (hinges). The outline matches {@code SmallWeaponCaseModel}: {@link #LENGTH} x {@link #DEPTH} with the
 * lid seam at {@link #SEAM} and the hinge axis at ({@link #SEAM}, {@link #HINGE_Z}), so stored guns, the
 * two-block footprint and the opening animation work unchanged.
 * <p>
 * Parts: {@link #base()} (shell, foam bed, handle, latch keepers, lower hinge leaves), {@link #lid()}
 * (closed position; rotate about the hinge axis to open) and {@link #latch()} (one latch, origin on its
 * pivot; place at {@link #LATCH_X} / {@link #LATCH_Y} / {@link #LATCH_Z} and tip forward to open).
 */
public final class CommonWeaponCaseShape {
    public static final float PIXEL=1/64F;
    public static final float LENGTH=1.70F,DEPTH=.80F,HEIGHT=.38F;
    /** Floor runners, foam bed top, lid seam and lid crown. */
    static final float FEET=.012F,BED=.10F,SEAM=.28F,CROWN=.365F;
    public static final float HINGE_Z=DEPTH/2+.022F;
    public static final float[] LATCH_X={-.62F,-.19F,.19F,.62F};
    public static final float LATCH_Y=.165F,LATCH_Z=-DEPTH/2-.022F;
    private static final float HL=LENGTH/2,HD=DEPTH/2,BODY=HL-.055F,WALL=.045F;

    private static int[] r(int x,int y,int w,int h) {return new int[]{x,y,w,h};}
    // Shell texels projected in model space (FacetMesh.Material.top) so the orange lines meet across parts.
    static final FacetMesh.Material BASE=new FacetMesh.Material(r(0,0,112,20),r(0,20,112,20),r(112,0,56,20),r(0,40,112,56),SEAM);
    static final FacetMesh.Material LID=new FacetMesh.Material(r(0,96,112,8),r(0,104,112,8),r(112,72,56,8),r(0,112,112,56),CROWN+.02F);
    // Caps are centred on their own solids: their faces lie outside the shell projection.
    static final FacetMesh.Material CAP=new FacetMesh.Material(r(112,20,56,26),r(112,20,56,26),r(112,46,56,26),r(168,0,24,56),Float.NaN);
    static final FacetMesh.Material FOAM=FacetMesh.Material.uniform(0,168,104,48);
    static final FacetMesh.Material INNER=FacetMesh.Material.uniform(0,216,104,24);
    static final FacetMesh.Material GRIP_BAND=FacetMesh.Material.uniform(192,0,32,56);
    static final FacetMesh.Material LATCH=new FacetMesh.Material(r(224,0,12,20),r(224,0,12,20),r(236,0,8,20),r(224,20,12,6),Float.NaN);
    static final FacetMesh.Material HARDWARE=FacetMesh.Material.uniform(224,32,16,16);
    static final FacetMesh.Material METAL=FacetMesh.Material.uniform(240,32,8,8);
    static final FacetMesh.Material HANDLE=FacetMesh.Material.uniform(168,56,32,12);
    static final FacetMesh.Material BADGE=FacetMesh.Material.uniform(168,68,32,10);
    static final FacetMesh.Material RUBBER=FacetMesh.Material.uniform(248,32,8,8);

    private static float[] base,lid,latch;
    private CommonWeaponCaseShape() {}

    public static float[] base() { if(base==null) base=buildBase(); return base; }
    public static float[] lid() { if(lid==null) lid=buildLid(); return lid; }
    public static float[] latch() { if(latch==null) latch=buildLatch(); return latch; }

    private static float[] buildBase() {
        var m=new FacetMesh(PIXEL,256);
        // Two runners under the floor.
        for(float z:new float[]{-.25F,.25F}) m.chamfered(RUBBER,-BODY+.06F,0,z-.04F,BODY-.06F,FEET+.004F,z+.04F,.004F);
        // Open shell: floor, front and back walls between the solid end caps.
        m.chamfered(BASE,-BODY,FEET,-HD,BODY,BED-.035F,HD,.022F);
        m.chamfered(BASE,-BODY,FEET,-HD,BODY,SEAM,-HD+WALL,.014F);
        m.chamfered(BASE,-BODY,FEET,HD-WALL,BODY,SEAM,HD,.014F);
        // A thin rim lip the lid closes onto.
        m.chamfered(BASE,-BODY,SEAM-.022F,-HD-.006F,BODY,SEAM,-HD+WALL*.5F,.006F);
        m.chamfered(BASE,-BODY,SEAM-.022F,HD-WALL*.5F,BODY,SEAM,HD+.006F,.006F);
        // Chunky bumper end caps: they are the end walls and stand a little proud of the body.
        for(float s:new float[]{-1,1}) {
            float x0=s>0?BODY-.03F:-HL,x1=s>0?HL:-BODY+.03F;
            m.chamfered(CAP,x0,FEET,-HD-.012F,x1,SEAM,HD+.012F,.026F);
        }
        // Foam bed and the dark inner face of the walls above it.
        m.chamfered(FOAM,-BODY+.02F,BED-.04F,-HD+WALL,BODY-.02F,BED,HD-WALL,.006F);
        m.chamfered(INNER,-BODY+.02F,BED,-HD+WALL-.002F,BODY-.02F,SEAM-.006F,-HD+WALL+.002F,.001F);
        m.chamfered(INNER,-BODY+.02F,BED,HD-WALL-.002F,BODY-.02F,SEAM-.006F,HD-WALL+.002F,.001F);
        // Raised latch housings on the front, a keeper under each latch.
        for(float x:LATCH_X) {
            m.chamfered(BASE,x-.07F,FEET+.03F,-HD-.016F,x+.07F,SEAM-.004F,-HD+.01F,.012F);
            m.chamfered(HARDWARE,x-.05F,.085F,-HD-.026F,x+.05F,.125F,-HD-.010F,.006F);
        }
        // Centre carry handle between the middle latches, on two moulded posts.
        for(float x:new float[]{-.105F,.105F})
            m.chamfered(BASE,x-.025F,.10F,-HD-.040F,x+.025F,.215F,-HD+.004F,.010F);
        m.rodX(HANDLE,-.13F,.13F,.115F,-HD-.052F,.020F,.020F,8);
        // Lower hinge leaves and the hinge pins along the back seam.
        for(float x:new float[]{-.55F,0,.55F}) {
            m.chamfered(HARDWARE,x-.07F,SEAM-.07F,HD-.004F,x+.07F,SEAM-.006F,HD+.020F,.006F);
            m.rodX(METAL,x-.075F,x+.075F,SEAM,HINGE_Z,.011F,.011F,6);
        }
        return m.finish();
    }

    private static float[] buildLid() {
        var m=new FacetMesh(PIXEL,256);
        float top=CROWN-.018F;
        m.chamfered(LID,-BODY,SEAM,-HD,BODY,top,HD,.016F);
        // Raised panels with recessed rubber grip bands between them.
        float[][] panels={{-BODY+.02F,-.36F},{-.27F,.27F},{.36F,BODY-.02F}};
        for(var p:panels) m.chamfered(LID,p[0],top-.006F,-HD+.035F,p[1],CROWN,HD-.035F,.012F);
        for(float x:new float[]{-.315F,.315F}) m.chamfered(GRIP_BAND,x-.045F,top-.004F,-HD+.05F,x+.045F,top+.006F,HD-.05F,.003F);
        // End caps continue the base bumpers.
        for(float s:new float[]{-1,1}) {
            float x0=s>0?BODY-.03F:-HL,x1=s>0?HL:-BODY+.03F;
            m.chamfered(CAP,x0,SEAM,-HD-.012F,x1,CROWN+.012F,HD+.012F,.026F);
        }
        // Lid latch catches above each housing, and the plain maker's badge over the handle.
        for(float x:LATCH_X) m.chamfered(LID,x-.07F,SEAM+.004F,-HD-.016F,x+.07F,top-.004F,-HD+.01F,.010F);
        m.chamfered(BADGE,-.085F,SEAM+.018F,-HD-.009F,.085F,top-.016F,-HD+.004F,.003F);
        // Upper hinge leaves.
        for(float x:new float[]{-.55F,0,.55F})
            m.chamfered(HARDWARE,x-.07F,SEAM+.006F,HD-.004F,x+.07F,SEAM+.058F,HD+.020F,.006F);
        // Egg-crate foam under the lid, hidden inside the shell when closed.
        m.chamfered(FOAM,-BODY+.03F,SEAM-.012F,-HD+WALL+.004F,BODY-.03F,SEAM+.002F,HD-WALL-.004F,.004F);
        return m.finish();
    }

    /** One draw latch around its pivot: it hangs over the seam and hooks onto the lid catch. */
    private static float[] buildLatch() {
        var m=new FacetMesh(PIXEL,256);
        m.chamfered(LATCH,-.045F,-.012F,-.018F,.045F,.150F,.006F,.008F);
        m.chamfered(LATCH,-.035F,.130F,-.024F,.035F,.175F,.004F,.006F);
        m.rodX(METAL,-.05F,.05F,0,-.006F,.010F,.010F,6);
        return m.finish();
    }
}
