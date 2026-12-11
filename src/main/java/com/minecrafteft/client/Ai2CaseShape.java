package com.minecrafteft.client;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import java.util.ArrayList;
import java.util.List;

/**
 * AI-2 kit model: the orange individual first aid case, built like the
 * Salewa kit (faceted solids, flat-shaded faces, planar pixel texels from {@code ai2_case_atlas.png}).
 * Pure geometry (JOML only).
 * <p>
 * Case space matches the old model so a motion can swap it in: origin at the case centre, +Y up, +Z the lid
 * face with the embossed cross and lettering, case about .29 wide, .33 tall, .084 deep (thinner than the old one; hinge unchanged). The lid hinges on the
 * top edge at {@link #HINGE} (same as {@code Ai2Motion.HINGE_Y/Z}) and swings up and back, like the old one.
 * <ul>
 * <li>{@link Part#BASE}: the case body with hinge knuckles, latch catch and four compartments;</li>
 * <li>{@link Part#LID}: the cover with its emboss outside and a padded inner face with an elastic band;</li>
 * <li>{@link Part#PACKS}: the medicine packs in the base (round pill cases, boxes, ampoules);</li>
 * <li>{@link Part#LID_PACKS}: flat foil packets held by the lid band (draw with {@link #lid});</li>
 * <li>syringe: {@link Part#SYRINGE} (barrel, flange, hub and needle), {@link Part#PLUNGER} (slides by
 * {@link #plunger}) and {@link Part#CAP} (pulled off along -X). Built along X with the needle at -X, origin
 * at the barrel centre; it lies in the top compartment at {@link #stowed}.</li>
 * </ul>
 * {@link #layout} places everything for an opening amount: 0 closed, 1 lid fully open.
 * Stages: unlatch (lid lifts 6 degrees) [0, .15], swing the lid up [.15, 1].
 */
public final class Ai2CaseShape {
    public static final float PIXEL=.0085F,FINE=.0045F,ATLAS=128;
    public static final float W=.144F,H=.166F,R=.016F,WALL=.007F;
    /** Case back, the seam between case and lid, and the lid face. */
    public static final float BACK=-.004F,SEAM=.052F,FACE=.080F;
    public static final Vector3f HINGE=new Vector3f(0,.173F,.057F);
    public static final float LID_ANGLE=-125,PLUNGER_TRAVEL=.058F;

    public enum Part {BASE,LID,PACKS,LID_PACKS,SYRINGE,PLUNGER,CAP}
    public record Placed(Part part,Matrix4f transform) {}

    private static final FacetMesh.Material CASE=new FacetMesh.Material(r(0,0,36,40),r(36,0,36,40),r(72,0,16,40),r(88,0,36,16),H+.006F);
    private static final FacetMesh.Material INNER=FacetMesh.Material.uniform(0,40,36,40);
    private static final FacetMesh.Material EMBOSS=FacetMesh.Material.uniform(36,40,16,16);
    private static final FacetMesh.Material TEXT=FacetMesh.Material.uniform(52,40,28,8);
    private static final FacetMesh.Material TEXT2=FacetMesh.Material.uniform(52,48,28,8);
    private static final FacetMesh.Material LINE=FacetMesh.Material.uniform(80,40,24,4);
    private static final FacetMesh.Material DIVIDER=FacetMesh.Material.uniform(80,44,24,8);
    private static final FacetMesh.Material HINGE_MAT=FacetMesh.Material.uniform(104,40,12,12);
    private static final FacetMesh.Material WHITE_CASE=FacetMesh.Material.uniform(88,16,12,12);
    private static final FacetMesh.Material RED_CASE=FacetMesh.Material.uniform(100,16,12,12);
    private static final FacetMesh.Material TEAL_BOX=FacetMesh.Material.uniform(112,16,12,12);
    private static final FacetMesh.Material WHITE_BOX=FacetMesh.Material.uniform(88,28,12,12);
    private static final FacetMesh.Material AMPOULE=FacetMesh.Material.uniform(100,28,12,12);
    private static final FacetMesh.Material ELASTIC=FacetMesh.Material.uniform(112,28,16,8);
    private static final FacetMesh.Material PACKET=FacetMesh.Material.uniform(36,56,24,16);
    private static final FacetMesh.Material BARREL=FacetMesh.Material.uniform(0,80,24,12);
    private static final FacetMesh.Material ROD=FacetMesh.Material.uniform(24,80,24,8);
    private static final FacetMesh.Material STEEL=FacetMesh.Material.uniform(48,80,8,8);
    private static final FacetMesh.Material CAP_MAT=FacetMesh.Material.uniform(56,80,16,8);
    private static final FacetMesh.Material THUMB=FacetMesh.Material.uniform(72,80,12,12);
    private static final FacetMesh.Material FLANGE=FacetMesh.Material.uniform(84,80,12,8);
    private static int[] r(int x,int y,int w,int h) {return new int[]{x,y,w,h};}

    private static float[][] meshes;

    private Ai2CaseShape() {}

    public static synchronized float[] mesh(Part part) {
        if(meshes==null) {
            meshes=new float[Part.values().length][];
            meshes[Part.BASE.ordinal()]=base();
            meshes[Part.LID.ordinal()]=lidMesh();
            meshes[Part.PACKS.ordinal()]=packs();
            meshes[Part.LID_PACKS.ordinal()]=lidPacks();
            meshes[Part.SYRINGE.ordinal()]=syringe();
            meshes[Part.PLUNGER.ordinal()]=plungerMesh();
            meshes[Part.CAP.ordinal()]=cap();
        }
        return meshes[part.ordinal()];
    }

    /** All parts for an opening amount (0 closed, 1 open); the syringe stays stowed, capped and full. */
    public static List<Placed> layout(float open) {
        open=Math.max(0,Math.min(1,open));

        var out=new ArrayList<Placed>();
        out.add(new Placed(Part.BASE,new Matrix4f()));
        out.add(new Placed(Part.PACKS,new Matrix4f()));
        var syringe=stowed();
        out.add(new Placed(Part.SYRINGE,syringe));
        out.add(new Placed(Part.PLUNGER,new Matrix4f(syringe).mul(plunger(0))));
        out.add(new Placed(Part.CAP,new Matrix4f(syringe)));
        var lid=opening(open);
        out.add(new Placed(Part.LID,lid));
        out.add(new Placed(Part.LID_PACKS,new Matrix4f(lid)));
        return out;
    }

    static Matrix4f opening(float open) {
        float angle=6*ease(open,0,.15F)+(-LID_ANGLE-6)*ease(open,.15F,1);
        return lidAt(-angle);
    }

    /** Lid transform for a fold amount 0..1 of the full {@link #LID_ANGLE} swing. */
    public static Matrix4f lid(float fold) {return lidAt(LID_ANGLE*fold);}
    private static Matrix4f lidAt(float degrees) {
        return new Matrix4f().translate(HINGE).rotateX((float)Math.toRadians(degrees)).translate(-HINGE.x,-HINGE.y,-HINGE.z);
    }
    /** Syringe (barrel centre, needle to -X) lying in the top compartment. */
    public static Matrix4f stowed() {return new Matrix4f().translate(-.004F,.124F,.020F);}
    /** Plunger relative to the barrel for a press amount 0..1 (0 drawn back with a full dose). */
    public static Matrix4f plunger(float press) {return new Matrix4f().translate(-PLUNGER_TRAVEL*Math.max(0,Math.min(1,press)),0,0);}
    /** Cap relative to the barrel, pulled off along the needle by {@code distance} blocks. */
    public static Matrix4f cap(float distance) {return new Matrix4f().translate(-distance,0,0);}

    private static float[] base() {
        var m=new FacetMesh(PIXEL,ATLAS);
        m.tray(CASE,INNER,W,H,R,WALL,.010F,BACK,SEAM);
        // Hinge knuckles on both ends of the top edge, the latch catch at the bottom.
        for(int side=-1;side<=1;side+=2) {
            float x0=side<0?-.110F:.058F,x1=side<0?-.058F:.110F;
            m.chamfered(HINGE_MAT,x0,H-.006F,.034F,x1,H+.004F,SEAM,.002F);
            m.rodX(HINGE_MAT,x0,x1,HINGE.y,HINGE.z,.008F,.008F,8);
        }
        m.chamfered(HINGE_MAT,-.030F,-H-.007F,.026F,.030F,-H+.004F,.046F,.003F);
        // Floor tray and the dividers between the four compartments.
        float floor=BACK+WALL;
        for(float y:new float[]{.086F,.006F,-.074F})
            m.chamfered(DIVIDER,-W+WALL,y-.003F,floor,W-WALL,y+.003F,.038F,.0015F);
        // Syringe cradle: two notched blocks in the top compartment.
        for(float x:new float[]{-.050F,.044F}) {
            m.chamfered(DIVIDER,x-.007F,.098F,floor,x+.007F,.150F,.010F,.002F);
        }
        return m.finish();
    }

    private static float[] lidMesh() {
        var m=new FacetMesh(PIXEL,ATLAS);
        m.tray(CASE,INNER,W+.002F,H+.002F,R,WALL,.012F,FACE,SEAM);
        // Embossed lid face: ring with a cross, two lettering bands and four ruled lines.
        m.disc(EMBOSS,0,.092F,FACE-.001F,FACE+.004F,.040F,16,.0015F);
        m.chamfered(EMBOSS,-.008F,.066F,FACE+.001F,.008F,.118F,FACE+.008F,.002F);
        m.chamfered(EMBOSS,-.026F,.084F,FACE+.001F,.026F,.100F,FACE+.008F,.002F);
        m.chamfered(TEXT,-.098F,.015F,FACE-.001F,.098F,.040F,FACE+.004F,.0015F);
        m.chamfered(TEXT2,-.106F,-.022F,FACE-.001F,.106F,-.004F,FACE+.003F,.0012F);
        float[][] lines={{-.098F,.098F,-.052F},{-.098F,.098F,-.074F},{-.098F,.098F,-.096F},{-.098F,.060F,-.118F}};
        for(var l:lines) m.chamfered(LINE,l[0],l[2]-.003F,FACE-.001F,l[1],l[2]+.003F,FACE+.0035F,.0012F);
        // Lid knuckle in the middle of the hinge, the latch tab hanging over the catch.
        m.chamfered(HINGE_MAT,-.054F,H-.006F,SEAM,.054F,H+.006F,.070F,.002F);
        m.rodX(HINGE_MAT,-.054F,.054F,HINGE.y,HINGE.z,.0085F,.0085F,8);
        m.chamfered(HINGE_MAT,-.026F,-H-.012F,.046F,.026F,-H+.010F,.062F,.003F);
        // Elastic band across the inside of the lid.
        m.chamfered(ELASTIC,-W+WALL,-.020F,.061F,W-WALL,-.004F,.065F,.0015F);
        return m.finish();
    }

    /** Medicine in the base: row 2 round pill cases and the red antidote case, row 3 boxes, row 4 ampoules. */
    private static float[] packs() {
        var m=new FacetMesh(PIXEL,ATLAS);
        float floor=BACK+WALL;
        m.disc(WHITE_CASE,-.094F,.046F,floor,.030F,.031F,12,.003F);
        m.disc(WHITE_CASE,-.026F,.046F,floor,.026F,.031F,12,.003F);
        m.chamfered(RED_CASE,.020F,.016F,floor,.124F,.076F,.034F,.006F);
        for(int i=0;i<5;i++) {
            float x=-.112F+.046F*i;
            m.chamfered(i==3?TEAL_BOX:WHITE_BOX,x,-.064F,floor,x+.040F,-.004F,.032F,.004F);
        }
        for(int i=0;i<4;i++) {
            float x=-.118F+.060F*i;
            m.rodX(AMPOULE,x,x+.040F,-.114F,floor+.012F,.011F,.011F,8);
            m.rodX(AMPOULE,x+.040F,x+.052F,-.114F,floor+.012F,.006F,.004F,8);
        }
        return m.finish();
    }

    /** Three foil packets under the lid band (lid space, closed). */
    private static float[] lidPacks() {
        var m=new FacetMesh(PIXEL,ATLAS);
        for(int i=0;i<3;i++) {
            float x=-.110F+.076F*i;
            m.chamfered(PACKET,x,-.090F,.065F,x+.066F,.060F,.073F,.003F);
        }
        return m.finish();
    }

    /** Barrel with graduations, finger flange, hub and needle. */
    private static float[] syringe() {
        var m=new FacetMesh(FINE,ATLAS);
        m.rodX(BARREL,-.040F,.040F,0,0,.0095F,.0095F,8);
        m.chamfered(FLANGE,.038F,-.019F,-.005F,.045F,.019F,.005F,.002F);
        m.rodX(BARREL,-.047F,-.040F,0,0,.0055F,.0045F,8);
        m.rodX(STEEL,-.074F,-.047F,0,0,.0013F,.0013F,4);
        return m.finish();
    }

    /** Plunger rod with its rubber tip inside the barrel and the thumb press. */
    private static float[] plungerMesh() {
        var m=new FacetMesh(FINE,ATLAS);
        m.rodX(ROD,.028F,.034F,0,0,.0085F,.0085F,8);
        m.rodX(ROD,.034F,.090F,0,0,.0045F,.0045F,6);
        m.rodX(THUMB,.090F,.096F,0,0,.0150F,.0150F,8);
        return m.finish();
    }

    private static float[] cap() {
        var m=new FacetMesh(FINE,ATLAS);
        m.rodX(CAP_MAT,-.088F,-.043F,0,0,.0050F,.0066F,8);
        return m.finish();
    }

    private static float ease(float t,float start,float end) {
        float u=Math.max(0,Math.min(1,(t-start)/(end-start)));
        return u*u*(3-2*u);
    }
}
