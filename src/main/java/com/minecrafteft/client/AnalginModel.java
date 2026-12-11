package com.minecrafteft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;
import java.util.ArrayList;

/**
 * Analgin blister, in the same hand-made block-model style as the Salewa kit: faceted solids with
 * flat-shaded faces and planar pixel-art texturing ({@link #PIXEL} units per texel).
 * The card lies in the XY plane, oval domes face +Z; the origin is the card centre.
 * Parts: {@link #card}, ten {@link #CAVITIES} each drawn as a dome or a torn-open pocket, and a loose {@link #pill}.
 */
public final class AnalginModel {
    private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("minecrafteft","textures/item/analgin_atlas.png");
    public static final float PIXEL=.005F,ATLAS=128;
    public static final float HALF_WIDTH=.066F,HALF_HEIGHT=.128F,THICK=.0022F,DOME_X=.027F,DOME_Y=.021F,DOME_H=.011F;
    /** Cavity centres in push-out order, top row first. */
    public static final float[][] CAVITIES={{.031F,.098F},{-.031F,.098F},{.031F,.049F},{-.031F,.049F},{.031F,0},
            {-.031F,0},{.031F,-.049F},{-.031F,-.049F},{.031F,-.098F},{-.031F,-.098F}};

    /** Texture regions {x,y,w,h} in atlas texels for faces facing +Z, -Z, ±X and ±Y. */
    record Material(int[] front,int[] back,int[] x,int[] y,boolean centred) {}
    static final Material CARD=new Material(new int[]{0,0,28,56},new int[]{28,0,28,56},new int[]{56,0,8,56},new int[]{56,0,8,56},false);
    static final Material DOME=uniform(new int[]{64,0,16,16});
    static final Material TORN=uniform(new int[]{80,0,16,16});
    static final Material PILL=uniform(new int[]{96,0,16,16});
    private static Material uniform(int[] r) {return new Material(r,r,r,r,true);}

    private static float[] card,dome,torn,pill;

    private AnalginModel() {}

    /**
     * @param empty cavities below this index are already torn open
     * @param current cavity being pushed (-1 for none); {@code squash} 0..1 flattens its dome
     */
    public static void blister(PoseStack p,MultiBufferSource buffers,int light,int empty,int current,float squash) {
        build();
        var v=buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        draw(p,v,card,light);
        for(int i=0;i<CAVITIES.length;i++) {
            p.pushPose();
            p.translate(CAVITIES[i][0],CAVITIES[i][1],THICK);
            if(i<empty) draw(p,v,torn,light);
            else {
                if(i==current && squash>0) p.scale(1+.08F*squash,1+.08F*squash,1-.6F*Math.min(1,squash));
                draw(p,v,dome,light);
            }
            p.popPose();
        }
    }
    /** A loose tablet centred on the origin, flat in the XY plane. */
    public static void pill(PoseStack p,MultiBufferSource buffers,int light) {
        build();
        draw(p,buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)),pill,light);
    }

    private static void draw(PoseStack p,VertexConsumer consumer,float[] mesh,int light) {
        var pose=p.last();
        for(int i=0;i<mesh.length;i+=8)
            consumer.vertex(pose.pose(),mesh[i],mesh[i+1],mesh[i+2]).color(255,255,255,255)
                    .uv(mesh[i+3],mesh[i+4]).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                    .normal(pose.normal(),mesh[i+5],mesh[i+6],mesh[i+7]).endVertex();
    }

    static synchronized void build() {
        if(card!=null) return;
        var m=new Mesh();
        // Rounded rectangle card: three facets per corner.
        var outline=new ArrayList<float[]>();
        float r=.010F;
        float[][] corners={{HALF_WIDTH-r,HALF_HEIGHT-r,0},{-HALF_WIDTH+r,HALF_HEIGHT-r,90},{-HALF_WIDTH+r,-HALF_HEIGHT+r,180},{HALF_WIDTH-r,-HALF_HEIGHT+r,270}};
        for(var c:corners) for(int k=0;k<=3;k++) {
            double a=Math.toRadians(c[2]+30*k);
            outline.add(new float[]{c[0]+r*(float)Math.cos(a),c[1]+r*(float)Math.sin(a)});
        }
        m.prism(CARD,outline.toArray(float[][]::new),-THICK,THICK);
        card=m.finish();

        m=new Mesh();
        m.lens(DOME,new float[][]{{0,1,1},{.45F,.93F,.93F},{.78F,.72F,.72F},{1,.30F,.30F}},DOME_X,DOME_Y,DOME_H,true,false);
        dome=m.finish();

        m=new Mesh();
        // Pushed-through pocket: a low crumpled rim with alternating radius, open centre shown dark.
        m.lens(TORN,new float[][]{{0,1.02F,1.02F},{.6F,.86F,.80F},{1,.55F,.50F}},DOME_X,DOME_Y,.0035F,true,true);
        torn=m.finish();

        m=new Mesh();
        m.lens(PILL,new float[][]{{-1,.68F,.68F},{-.55F,1,1},{.55F,1,1},{1,.68F,.68F}},.0195F,.0135F,.0038F,true,false);
        pill=m.finish();
    }

    /** Flat-shaded quads with planar texel projection. */
    static final class Mesh {
        private final ArrayList<Float> data=new ArrayList<>();
        private final Vector3f origin=new Vector3f();
        float[] finish() {
            float[] out=new float[data.size()];
            for(int i=0;i<out.length;i++) out[i]=data.get(i);
            return out;
        }
        /** Extrudes a convex counter-clockwise outline between {@code z0} and {@code z1}. */
        void prism(Material mat,float[][] outline,float z0,float z1) {
            origin.set(0,0,(z0+z1)/2);
            int n=outline.length;
            var front=new Vector3f(0,0,1);var back=new Vector3f(0,0,-1);
            var centreFront=new Vector3f(0,0,z1);var centreBack=new Vector3f(0,0,z0);
            for(int i=0;i<n;i++) {
                float[] a=outline[i],b=outline[(i+1)%n];
                var a0=new Vector3f(a[0],a[1],z0);var b0=new Vector3f(b[0],b[1],z0);
                var a1=new Vector3f(a[0],a[1],z1);var b1=new Vector3f(b[0],b[1],z1);
                quad(mat,new Vector3f(a[0]+b[0],a[1]+b[1],0),a0,b0,b1,a1);
                quad(mat,front,centreFront,a1,b1,b1);
                quad(mat,back,centreBack,b0,a0,a0);
            }
        }
        /**
         * Oval cap or tablet along Z. Rows are {height fraction, x scale, y scale}; heights run from the
         * base (0) to the top (1), or -1..1 for a double-sided tablet. {@code jagged} crumples the rim.
         */
        void lens(Material mat,float[][] rows,float rx,float ry,float h,boolean capTop,boolean jagged) {
            int seg=12;
            origin.set(0,0,0);
            var rings=new Vector3f[rows.length][seg];
            for(int i=0;i<rows.length;i++) for(int j=0;j<seg;j++) {
                double a=2*Math.PI*j/seg;
                float wobble=jagged && i>0?(j%2==0?1.12F:.82F):1;
                rings[i][j]=new Vector3f((float)Math.cos(a)*rx*rows[i][1]*wobble,(float)Math.sin(a)*ry*rows[i][2]*wobble,rows[i][0]*h);
            }
            for(int i=0;i<rows.length-1;i++) for(int j=0;j<seg;j++) {
                var a=rings[i][j];var b=rings[i][(j+1)%seg];var c=rings[i+1][(j+1)%seg];var d=rings[i+1][j];
                var mid=new Vector3f(a).add(b).add(c).add(d).mul(.25F);
                quad(mat,new Vector3f(mid.x,mid.y,0).normalize().add(0,0,mid.z>=0?.2F:-.2F),a,b,c,d);
            }
            if(capTop) {
                var top=rings[rows.length-1];var centre=new Vector3f(0,0,top[0].z);
                for(int j=0;j<seg;j+=2) quad(mat,new Vector3f(0,0,1),centre,top[j],top[j+1],top[(j+2)%seg]);
            }
            if(rows[0][0]<0) {
                var bottom=rings[0];var centre=new Vector3f(0,0,bottom[0].z);
                for(int j=0;j<seg;j+=2) quad(mat,new Vector3f(0,0,-1),centre,bottom[(j+2)%seg],bottom[j+1],bottom[j]);
            }
        }
        void quad(Material mat,Vector3f outward,Vector3f a,Vector3f b,Vector3f c,Vector3f d) {
            var n=new Vector3f(c).sub(a).cross(new Vector3f(d).sub(b));
            if(n.lengthSquared()<1e-14F) n=new Vector3f(b).sub(a).cross(new Vector3f(c).sub(a));
            if(n.lengthSquared()<1e-14F) n=new Vector3f(outward);
            n.normalize();
            if(n.dot(outward)<0) n.negate();
            for(var v:new Vector3f[]{a,b,c,d}) vertex(mat,v,n);
        }
        private void vertex(Material mat,Vector3f point,Vector3f n) {
            var v=mat.centred()?new Vector3f(point).sub(origin):point;
            float ax=Math.abs(n.x),ay=Math.abs(n.y),az=Math.abs(n.z);
            int[] region;float u,w;
            if(az>=ax && az>=ay) {
                region=n.z>=0?mat.front():mat.back();
                u=(n.z>=0?v.x:-v.x)/PIXEL+region[2]/2F;w=-v.y/PIXEL+region[3]/2F;
            } else if(ax>=ay) {
                region=mat.x();u=(n.x>0?-v.z:v.z)/PIXEL+region[2]/2F;w=-v.y/PIXEL+region[3]/2F;
            } else {
                region=mat.y();u=v.x/PIXEL+region[2]/2F;w=(n.y>0?-v.z:v.z)/PIXEL+region[3]/2F;
            }
            u=Math.max(.02F,Math.min(region[2]-.02F,u));w=Math.max(.02F,Math.min(region[3]-.02F,w));
            data.add(point.x);data.add(point.y);data.add(point.z);
            data.add((region[0]+u)/ATLAS);data.add((region[1]+w)/ATLAS);
            data.add(n.x);data.add(n.y);data.add(n.z);
        }
    }
}
