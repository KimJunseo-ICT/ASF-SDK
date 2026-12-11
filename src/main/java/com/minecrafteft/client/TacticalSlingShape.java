package com.minecrafteft.client;

import org.joml.Vector3f;

/**
 * Tactical sling bag (Khaki), Bag01: a small teardrop sling bag worn high on the back, built like the Takedown
 * (faceted solids, flat-shaded faces, planar pixel texels from {@code tactical_sling_atlas.png}; it reuses
 * {@link TakedownBagShape.Mesh}, so one texel is {@link TakedownBagShape#PIXEL}). Pure geometry (JOML only).
 * <p>
 * Bag space, in blocks: origin at the body centre, +Y the top (it narrows into the strap root), +Z the outer
 * face with the pockets, -Z the ventilated back panel. Body about .27 wide, .50 tall, .14 deep; well under the
 * Takedown (.82 long), it covers the upper half of the back.
 * <ul>
 * <li>{@link Part#BODY} the bag: lower MOLLE pocket, upper organiser pocket with shock cord, D-rings, back panel;</li>
 * <li>{@link Part#LOOP_STRAP} the padded sling rising from the top and coming down the left side to the
 * bottom-left anchor, for item views only;</li>
 * <li>{@link #wornSling} the sling worn: from the bag top over the right shoulder, across the chest to the left
 * hip and back to the bag bottom, in the worn frame of {@code BackpackLayer}.</li>
 * </ul>
 */
public final class TacticalSlingShape {
    /** Worn placement: bag centre below the shoulder line and behind the torso centre; tilt, top to the right shoulder. */
    public static final float WORN_DOWN=.26F,WORN_BACK=.215F,WORN_ROLL=-32;
    /** Worn bag is drawn 1.12x and sits .05 toward the wearer's right, its top just under the right shoulder (as in the reference). */
    public static final float WORN_SCALE=1.12F,WORN_RIGHT=.050F;
    /** Centre of the item view (bag plus the loop) in bag space, so item views can centre it. */
    public static final Vector3f ITEM_CENTRE=new Vector3f(-.025F,.080F,0);

    public enum Part {BODY,LOOP_STRAP}

    private static final TakedownBagShape.Material SHELL=new TakedownBagShape.Material(r(0,0,24,44),r(24,0,24,44),r(48,0,12,44),r(60,0,24,12),.28F);
    private static final TakedownBagShape.Material WEB=uniform(r(60,12,32,8));
    private static final TakedownBagShape.Material STRAP=uniform(r(92,12,8,36));
    private static final TakedownBagShape.Material BUCKLE=uniform(r(100,12,16,8));
    private static final TakedownBagShape.Material SLING=uniform(r(116,12,12,64));
    private static final TakedownBagShape.Material POCKET=uniform(r(0,44,24,24));
    private static final TakedownBagShape.Material CORD=uniform(r(24,44,24,16));
    private static final TakedownBagShape.Material PANEL=uniform(r(48,44,24,40));
    private static final TakedownBagShape.Material VELCRO=uniform(r(72,44,8,8));
    private static final TakedownBagShape.Material METAL=uniform(r(80,44,8,8));
    private static int[] r(int x,int y,int w,int h) {return new int[]{x,y,w,h};}
    private static TakedownBagShape.Material uniform(int[] region) {return new TakedownBagShape.Material(region,region,region,region,Float.NaN);}

    // Body sections: height, half width, half depth. Rounded bottom, straight lower walls, teardrop top.
    private static final float[][] BODY={
            {-.235F,.095F,.042F},{-.225F,.122F,.058F},{-.205F,.134F,.066F},{.000F,.136F,.068F},{.090F,.130F,.066F},
            {.150F,.114F,.060F},{.195F,.090F,.052F},{.230F,.060F,.040F},{.255F,.030F,.026F}};
    // Item-view sling: up from the top, over to the left and down the left side (x, y, z, normal).
    private static final float[][] LOOP={
            {0,.250F,-.012F, 0,0,1},{-.010F,.320F,-.016F, 0,0,1},{-.040F,.385F,-.020F, 0,0,1},{-.095F,.410F,-.024F, 0,0,1},
            {-.145F,.380F,-.028F, 0,0,1},{-.172F,.300F,-.032F, 0,0,1},{-.182F,.160F,-.034F, 0,0,1},{-.178F,.010F,-.034F, 0,0,1},
            {-.165F,-.120F,-.032F, 0,0,1},{-.135F,-.205F,-.030F, 0,0,1}};
    /**
     * Worn sling in the worn frame with the bag tilt undone: +X the wearer's right, +Y up, +Z behind, origin at
     * the torso's bag point (the bag itself sits {@link #WORN_RIGHT} to the right of it). The vanilla torso spans
     * x ±.25, y .26 (shoulders) to -.49, z -.34 (chest) to -.09 (back). The first and last points sit on the
     * tilted, scaled bag (top and bottom-left anchor).
     */
    private static final float[][] WORN={
            {.198F,.237F,-.030F, .3F,.5F,.6F},{.182F,.262F,-.085F, 0,1,.3F},{.175F,.286F,-.200F, 0,1,0},
            {.165F,.230F,-.348F, 0,.3F,-1},{.050F,.020F,-.352F, 0,0,-1},{-.120F,-.220F,-.352F, 0,0,-1},
            {-.220F,-.370F,-.344F, -.3F,0,-1},{-.272F,-.385F,-.240F, -1,0,0},{-.266F,-.358F,-.130F, -1,0,0},
            {-.250F,-.250F,-.075F, -.8F,0,.5F},{-.198F,-.122F,-.040F, -.6F,0,.8F}};

    private static float[][] meshes;
    private static final float[][] worn=new float[2][];

    private TacticalSlingShape() {}

    public static synchronized float[] mesh(Part part) {
        if(meshes==null) meshes=new float[][]{body(),loop()};
        return meshes[part.ordinal()];
    }

    /** Worn sling, the part around the body pushed out by {@code armor} along its normals when a chestplate is worn. */
    public static synchronized float[] wornSling(boolean armor) {
        int i=armor?1:0;
        if(worn[i]==null) {
            var path=new float[WORN.length][];
            for(int k=0;k<WORN.length;k++) {
                var p=WORN[k].clone();
                var n=new Vector3f(p[3],p[4],p[5]).normalize();
                if(armor && k>0 && k<WORN.length-2) {p[0]+=n.x*.050F;p[1]+=n.y*.050F;p[2]+=n.z*.050F;}
                path[k]=p;
            }
            var m=new TakedownBagShape.Mesh();
            m.strap(SLING,path,.024F,.006F);
            // Adjuster buckle on the chest.
            m.chamfered(BUCKLE,.010F,.080F,-.366F,.060F,.110F,-.352F,.004F);
            worn[i]=m.finish();
        }
        return worn[i];
    }

    private static float[] body() {
        var m=new TakedownBagShape.Mesh();
        m.loft(SHELL,BODY);
        // Lower pocket with three MOLLE rows and a zipper pull.
        m.chamfered(POCKET,-.115F,-.215F,.040F,.115F,-.010F,.104F,.020F);
        for(int i=0;i<3;i++) {
            float y=-.175F+.055F*i;
            m.chamfered(WEB,-.104F,y-.008F,.098F,.104F,y+.008F,.110F,.003F);
        }
        m.chamfered(STRAP,.080F,-.040F,.098F,.090F,-.004F,.110F,.002F);
        // Upper organiser pocket with the shock-cord X lacing, and its pull.
        m.chamfered(CORD,-.098F,-.002F,.040F,.098F,.150F,.090F,.020F);
        m.chamfered(STRAP,-.070F,.130F,.084F,-.060F,.165F,.094F,.002F);
        // Strap root webbing tab on the top.
        m.chamfered(STRAP,-.030F,.235F,-.022F,.030F,.275F,.022F,.004F);
        // D-rings: both bottom corners and the left side.
        for(int side=-1;side<=1;side+=2)
            m.chamfered(METAL,side*.118F-.012F,-.250F,-.010F,side*.118F+.012F,-.226F,.010F,.003F);
        m.chamfered(METAL,-.146F,.040F,-.012F,-.134F,.070F,.012F,.003F);
        // Bottom-left sling anchor with its buckle, behind the body.
        m.chamfered(BUCKLE,-.150F,-.225F,-.050F,-.110F,-.195F,-.030F,.003F);
        // Ventilated back panel with a velcro tab low down.
        m.chamfered(PANEL,-.108F,-.205F,-.080F,.108F,.165F,-.060F,.030F);
        m.chamfered(VELCRO,-.022F,-.170F,-.086F,.022F,-.110F,-.078F,.003F);
        return m.finish();
    }

    private static float[] loop() {
        var m=new TakedownBagShape.Mesh();
        m.strap(SLING,LOOP,.024F,.006F);
        m.chamfered(BUCKLE,-.075F,.420F,-.040F,-.035F,.450F,-.010F,.004F);
        return m.finish();
    }
}
