package com.minecrafteft.client;

import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Banknote bundle of the 마인 currency: a wad of folded notes (rounded fold at the bottom), a few loose sheets fanned
 * out at the top, a dog-eared top right corner and four green rubber bands. Salewa-style flat facets and pixel atlas
 * ({@code textures/item/money_atlas.png}, 256x256 texels written x2, generator {@code tools/GenerateMoneyAtlas.java}).
 * Pure JOML, no game classes. Units are blocks; origin is the centre of the wad, +Y up, the printed face looks at +Z.
 */
public final class MoneyShape {
    public static final float PIXEL=1/160F;
    public static final float WIDTH=64*PIXEL,HEIGHT=90*PIXEL,THICK=.12F;
    private static final float HW=WIDTH/2,HH=HEIGHT/2,HT=THICK/2;

    private static int[] r(int x,int y,int w,int h) {return new int[]{x,y,w,h};}
    static final FacetMesh.Material WAD=new FacetMesh.Material(r(0,0,64,90),r(64,0,64,90),r(128,0,20,90),r(148,0,64,20),Float.NaN);
    static final FacetMesh.Material FOLD=FacetMesh.Material.uniform(148,24,64,20);
    static final FacetMesh.Material SHEET=FacetMesh.Material.uniform(212,0,16,16);
    static final FacetMesh.Material BAND=FacetMesh.Material.uniform(212,16,16,8);
    static final FacetMesh.Material EAR=FacetMesh.Material.uniform(212,24,16,16);
    private static final float[][] BANDS={{.022F,-2.5F},{-.018F,1.5F},{-.058F,-1F},{-.098F,2F}};

    private static float[] mesh;
    private MoneyShape() {}
    public static float[] mesh() { if(mesh==null) mesh=build(); return mesh; }

    private static float[] build() {
        var m=new FacetMesh(PIXEL,256);
        // Wad, and the rounded fold along its bottom.
        m.chamfered(WAD,-HW,-HH+HT,-HT,HW,HH,HT,.004F);
        m.rodX(FOLD,-HW,HW,-HH+HT,0,HT,HT,10);
        // Loose sheets standing a little proud of the top, each slightly skewed.
        float[][] sheets={{-.035F,.012F,-.006F,2.5F},{.0F,.028F,.004F,-1.5F},{.035F,.018F,.010F,1F}};
        for(float[] s:sheets) {
            int from=m.size();
            m.chamfered(SHEET,-HW+.012F,-.06F,-.0025F,HW-.012F,0,.0025F,.001F);
            m.transform(from,new Matrix4f().translate(s[2],HH+s[1],s[0]).rotateZ((float)Math.toRadians(s[3])));
        }
        // Rubber bands: thin loops just outside the wad, a little off square.
        for(float[] b:BANDS) {
            int from=m.size();
            m.chamfered(BAND,-HW-.005F,-.007F,-HT-.005F,HW+.005F,.007F,HT+.005F,.003F);
            m.transform(from,new Matrix4f().translate(0,b[0],0).rotateZ((float)Math.toRadians(b[1])));
        }
        // Dog-eared top right corner of the front note, curling towards the viewer.
        float e=.085F,z=HT+.0015F;
        var a=new Vector3f(HW-e,HH,z);var b=new Vector3f(HW,HH-e,z);var c=new Vector3f(HW-e*.8F,HH-e*.8F,z+.03F);
        m.quad(EAR,new Vector3f(0,0,1),a,b,c,c);
        return m.finish();
    }
}
