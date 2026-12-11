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
 * Salewa roll-top first aid bag, built like a hand-made block model: faceted octagonal sections
 * with flat-shaded faces and planar pixel-art texturing (one texel = {@link #PIXEL}).
 * <p>
 * Separate parts so a later motion can go from closed to open: the static {@link Part#BODY},
 * the two {@link Part#ROLL} folds, the unrolled {@link Part#COLLAR}, each strap with its buckle half
 * ({@link Part#STRAP_LEFT} female, {@link Part#STRAP_RIGHT} male) and the {@link Part#CONTENTS}.
 * {@link #render} places them for an opening amount: 0 buckled and rolled, 1 unbuckled, unrolled
 * with the mouth open. Stages: unbuckle [0,.25], unroll [.2,.7], open the mouth [.6,1].
 * Size: 1.8x the IFAK front height (.60 tall), bag centre at the origin, +Z is the printed front.
 */
final class SalewaKitModel {
    private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("minecrafteft","textures/item/salewa_atlas.png");
    static final float PIXEL=.3F/32,ATLAS=128;
    static final float HEIGHT=.60F,NECK=.197F,ROLL_Y=.222F;
    /** Front-to-back thickness of every fabric section relative to the authored rows. */
    static final float DEPTH=1.3F;
    /** Strap anchors at the roll ends, closed and opened, and the hanging angle once released. */
    private static final float ANCHOR_X=.140F,ANCHOR_X_OPEN=.153F,ANCHOR_CLOSED=.245F,ANCHOR_OPEN=.312F,HANG=215;

    enum Part {BODY,ROLL,COLLAR,STRAP_LEFT,STRAP_RIGHT,CONTENTS,BANDAGE}

    /**
     * Texture regions in atlas texels {x,y,w,h} for faces facing ±Z, ±X and ±Y. {@code top} is the
     * part-local height of the first texel row for side faces; NaN centres the projection.
     */
    record Material(int[] z,int[] back,int[] x,int[] y,float top) {}
    static final Material FABRIC=new Material(new int[]{0,0,32,56},new int[]{32,0,32,56},new int[]{64,0,16,56},new int[]{80,0,32,16},.225F);
    static final Material ROLL=uniform(new int[]{0,56,40,16},new int[]{40,56,10,16},new int[]{50,56,40,10});
    static final Material STRAP=uniform(new int[]{90,56,16,16},new int[]{90,56,16,16},new int[]{90,56,16,16});
    static final Material BUCKLE=uniform(new int[]{106,56,16,16},new int[]{106,56,16,16},new int[]{106,56,16,16});
    static final Material COLLAR=uniform(new int[]{0,76,40,16},new int[]{40,76,10,16},new int[]{0,76,40,16});
    static final Material LINING=uniform(new int[]{50,76,40,16},new int[]{50,76,40,16},new int[]{50,76,40,16});
    static final Material GAUZE=uniform(new int[]{90,76,16,24},new int[]{90,76,16,24},new int[]{90,76,16,24});
    static final Material PACK=uniform(new int[]{106,76,16,24},new int[]{106,76,16,24},new int[]{106,100,16,16});
    static final Material BANDAGE=uniform(new int[]{0,100,16,16},new int[]{16,100,16,16},new int[]{0,100,16,16});
    private static Material uniform(int[] z,int[] x,int[] y) {return new Material(z,z,x,y,Float.NaN);}

    private static float[][] parts;

    private SalewaKitModel() {}

    /** Closed bag for inventory, ground and held views. */
    static void bag(PoseStack p,MultiBufferSource buffers,int light) {render(p,buffers,light,0);}

    static void render(PoseStack p,MultiBufferSource buffers,int light,float open) {
        render(p,buffers,light,open,true);
    }

    static void performance(PoseStack p, MultiBufferSource buffers, int light, SalewaMotion.Pose pose,
                            boolean mirror, float radius) {
        p.pushPose();
        if (mirror) p.scale(-1,1,1);
        p.pushPose();
        place(p,pose.bag(),SalewaMotion.BAG_SCALE);
        render(p,buffers,light,pose.open(),pose.wrap()==null);
        p.popPose();
        if (pose.wrap()!=null) {
            var wrap = pose.wrap();
            if (wrap.coverage()>.001F) {
                IfakKitModel.gauze(p,buffers,light,wrap.center(),wrap.arm(),wrap.coverage(),
                        wrap.angle(),pose.tool().position(),wrap.feeding(),radius);
            }
            p.pushPose();
            place(p,pose.tool(),wrap.rollScale());
            bandage(p,buffers,light);
            p.popPose();
        } else if (pose.tool()!=null) {
            syringe(p,buffers,light,pose.tool(),pose.capOff(),pose.pressed(),pose.looseCap());
        }
        p.popPose();
    }

    static void syringe(PoseStack p, MultiBufferSource buffers, int light, SalewaMotion.Transform tool,
                        float capOff, float pressed, SalewaMotion.Transform looseCap) {
        p.pushPose();
        place(p,tool,SalewaMotion.SYRINGE_SCALE);
        SalewaSyringeModel.render(p,buffers,light,capOff,pressed);
        p.popPose();
        if (looseCap!=null) {
            p.pushPose();
            place(p,looseCap,SalewaMotion.SYRINGE_SCALE);
            SalewaSyringeModel.looseCap(p,buffers,light);
            p.popPose();
        }
    }

    static void place(PoseStack p, SalewaMotion.Transform transform, float scale) {
        var pos = transform.position();
        p.translate(pos.x,pos.y,pos.z);
        p.mulPose(transform.rotation());
        p.scale(scale,scale,scale);
    }

    static void bandage(PoseStack p,MultiBufferSource buffers,int light) {
        if(parts==null) parts=build();
        draw(p,buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)),Part.BANDAGE,light);
    }

    private static void render(PoseStack p,MultiBufferSource buffers,int light,float open,boolean hasBandage) {
        if(parts==null) parts=build();
        var v=buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        open=Math.max(0,Math.min(1,open));
        float buckle=ease(open,0,.25F),unroll=ease(open,.2F,.7F),mouth=ease(open,.6F,1),hang=ease(open,.20F,.80F);
        draw(p,v,Part.BODY,light);
        if(unroll<.97F) {
            // The folds flatten into the neck as the top unrolls.
            p.pushPose();
            p.translate(0,NECK,0);
            p.scale(1,1-unroll,1);
            p.translate(0,ROLL_Y-NECK,0);
            draw(p,v,Part.ROLL,light);
            p.popPose();
        }
        if(unroll>.03F) {
            p.pushPose();
            p.translate(0,NECK,0);
            p.scale(1,unroll,.48F+.52F*mouth);
            draw(p,v,Part.COLLAR,light);
            p.popPose();
        }
        float anchorY=ANCHOR_CLOSED+(ANCHOR_OPEN-ANCHOR_CLOSED)*unroll;
        for(int side=-1;side<=1;side+=2) {
            p.pushPose();
            p.translate(side*(ANCHOR_X+(ANCHOR_X_OPEN-ANCHOR_X)*unroll),anchorY,0);
            // Clear the mouth above the rim first, then let each half fall outside its anchor.
            p.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(-side*HANG*hang));
            p.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-14*hang));
            p.translate(side*.018F*buckle*(1-hang),0,0);
            draw(p,v,side<0?Part.STRAP_LEFT:Part.STRAP_RIGHT,light);
            p.popPose();
        }
        if(mouth>.02F) {
            p.pushPose();
            p.translate(0,-.07F*(1-mouth),0);
            draw(p,v,Part.CONTENTS,light);
            if (hasBandage) {
                p.translate(.099F,.290F,0);
                draw(p,v,Part.BANDAGE,light);
            }
            p.popPose();
        }
    }

    private static void draw(PoseStack p,VertexConsumer consumer,Part part,int light) {
        float[] mesh=parts[part.ordinal()];
        var pose=p.last();
        for(int i=0;i<mesh.length;i+=8)
            consumer.vertex(pose.pose(),mesh[i],mesh[i+1],mesh[i+2]).color(255,255,255,255)
                    .uv(mesh[i+3],mesh[i+4]).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                    .normal(pose.normal(),mesh[i+5],mesh[i+6],mesh[i+7]).endVertex();
    }

    static float[][] build() {
        var out=new float[Part.values().length][];
        out[Part.BODY.ordinal()]=body();
        out[Part.ROLL.ordinal()]=roll();
        out[Part.COLLAR.ordinal()]=collar();
        out[Part.STRAP_LEFT.ordinal()]=strap(-1);
        out[Part.STRAP_RIGHT.ordinal()]=strap(1);
        out[Part.CONTENTS.ordinal()]=contents();
        var bandage=new Mesh();
        bandage.octagonX(BANDAGE,-.027F,.027F,0,0,.020F);
        out[Part.BANDAGE.ordinal()]=bandage.finish();
        return out;
    }

    // Body sections: height, half width, half depth. Padded belly, folded bottom, pinched neck.
    private static final float[][] BODY={
            {-.300F,.126F,.030F},{-.291F,.140F,.044F},{-.276F,.147F,.052F},{-.268F,.150F,.054F},
            {-.150F,.151F,.057F},{-.030F,.150F,.056F},{.080F,.147F,.049F},{.150F,.144F,.037F},{NECK,.141F,.024F}};

    private static float[] body() {
        var m=new Mesh();
        m.loft(FABRIC,BODY,true,true);
        // Welted seam where the bottom gusset meets the walls.
        m.loft(FABRIC,new float[][]{{-.274F,.152F,.056F},{-.266F,.153F,.057F}},false,false);
        return m.finish();
    }

    /** Two rolled folds and the raised ears where the strap is sewn in. Centred on {@link #ROLL_Y}. */
    private static float[] roll() {
        var m=new Mesh();
        m.loft(ROLL,new float[][]{{-.026F,.148F,.027F},{-.018F,.152F,.032F},{-.004F,.152F,.032F},{.002F,.150F,.029F}},true,true);
        m.loft(ROLL,new float[][]{{-.002F,.146F,.025F},{.008F,.149F,.029F},{.019F,.148F,.028F},{.026F,.143F,.022F}},true,true);
        for(int side=-1;side<=1;side+=2) {
            float x0=side*.117F,x1=side*.151F;
            m.chamfered(ROLL,Math.min(x0,x1),.018F,-.030F,Math.max(x0,x1),.036F,.030F,.007F);
        }
        return m.finish();
    }

    /** Unrolled mouth, height 1 per unit of {@link #render} scale, rooted at the neck. */
    private static float[] collar() {
        var m=new Mesh();
        float[][] outer={{0,.141F,.024F},{.045F,.143F,.040F},{.118F,.145F,.050F}};
        float[][] inner=new float[outer.length][];
        for(int i=0;i<outer.length;i++) inner[i]=new float[]{outer[i][0],outer[i][1]-.007F,outer[i][2]-.007F};
        m.loft(COLLAR,outer,false,false);
        m.inward=true;
        m.loft(LINING,inner,false,false);
        m.inward=false;
        // Folded lip joining the two walls.
        float[][] lip={outer[2],inner[2]};
        var a=ring(lip[0]);var b=ring(lip[1]);
        for(int j=0;j<8;j++) m.quad(LINING,new Vector3f(0,1,0),a[j],a[(j+1)%8],b[(j+1)%8],b[j]);
        return m.finish();
    }

    /** One strap with its buckle half, from the anchor at the roll end to the middle of the handle. */
    private static float[] strap(int side) {
        var m=new Mesh();
        // Authored in bag space for the closed pose, then moved so the anchor is the part origin.
        float ax=side*ANCHOR_X;
        float[][] path={{0,0},{-.035F,.040F},{-.088F,.053F}};
        for(int i=0;i<path.length-1;i++)
            m.beam(STRAP,side*path[i][0],path[i][1],side*path[i+1][0],path[i+1][1],.006F,.014F);
        // Webbing loop through the buckle bar.
        m.chamfered(STRAP,Math.min(side*.046F,side*.058F)-ax,.044F,-.012F,Math.max(side*.046F,side*.058F)-ax,.062F,.012F,.002F);
        if(side<0) {
            // Female half: hollow-looking socket that takes the prongs, centred on the handle.
            m.chamfered(BUCKLE,-.050F-ax,.040F,-.015F,-.002F-ax,.066F,.015F,.004F);
        } else {
            // Male half: a body with two prongs that slot into the female when buckled.
            m.chamfered(BUCKLE,.020F-ax,.041F,-.013F,.048F-ax,.065F,.013F,.003F);
            m.chamfered(BUCKLE,-.004F-ax,.043F,-.0045F,.021F-ax,.049F,.0045F,.0015F);
            m.chamfered(BUCKLE,-.004F-ax,.057F,-.0045F,.021F-ax,.063F,.0045F,.0015F);
        }
        return m.finish();
    }

    /** Dressing packets and a bandage roll packed upright; their tops show through the open mouth. */
    private static float[] contents() {
        var m=new Mesh();
        m.chamfered(GAUZE,-.122F,.150F,-.020F,-.024F,.300F,.017F,.005F);
        m.chamfered(PACK,-.018F,.150F,-.018F,.066F,.328F,.021F,.004F);
        return m.finish();
    }

    /** Clockwise octagon around Y with chamfered corners. Row: y, half width, half depth. */
    private static Vector3f[] ring(float[] row) {
        float y=row[0],w=row[1],d=row[2]*DEPTH,c=Math.min(d*.62F,.032F);
        return new Vector3f[]{
                new Vector3f(w-c,y,d),new Vector3f(-w+c,y,d),new Vector3f(-w,y,d-c),new Vector3f(-w,y,-d+c),
                new Vector3f(-w+c,y,-d),new Vector3f(w-c,y,-d),new Vector3f(w,y,-d+c),new Vector3f(w,y,d-c)};
    }

    private static float ease(float t,float start,float end) {
        float u=Math.max(0,Math.min(1,(t-start)/(end-start)));
        return u*u*(3-2*u);
    }

    /** Flat-shaded quads with planar texel projection, so the pixel grid stays square on every face. */
    static final class Mesh {
        private final ArrayList<Float> data=new ArrayList<>();
        /** Model units per texel; small props use a finer grid than the bag. */
        float pixel=PIXEL;
        /** Lofts face their inside (linings). */
        boolean inward;
        /** Centre of the current solid; textures without a fixed top are centred on it. */
        private final Vector3f origin=new Vector3f();
        float[] finish() {
            float[] out=new float[data.size()];
            for(int i=0;i<out.length;i++) out[i]=data.get(i);
            return out;
        }
        /** Stack of octagon sections; caps optional. Normals face away from the section's axis. */
        void loft(Material mat,float[][] rows,boolean bottom,boolean top) {
            var rings=new Vector3f[rows.length][];
            for(int i=0;i<rows.length;i++) rings[i]=ring(rows[i]);
            origin.set(0,(rows[0][0]+rows[rows.length-1][0])/2,0);
            for(int i=0;i<rows.length-1;i++) for(int j=0;j<8;j++) {
                var a=rings[i][j];var b=rings[i][(j+1)%8];var c=rings[i+1][(j+1)%8];var d=rings[i+1][j];
                var mid=new Vector3f(a).add(b).add(c).add(d).mul(.25F);
                var out=new Vector3f(mid.x,0,mid.z);
                quad(mat,inward?out.negate():out,a,b,c,d);
            }
            if(bottom) cap(mat,rings[0],-1);
            if(top) cap(mat,rings[rows.length-1],1);
        }
        private void cap(Material mat,Vector3f[] r,int dir) {
            var n=new Vector3f(0,dir,0);
            for(int j=0;j<8;j+=2) quad(mat,n,new Vector3f(0,r[0].y,0),r[j],r[j+1],r[(j+2)%8]);
        }
        /** Box with all twelve edges bevelled by {@code c}. */
        void chamfered(Material mat,float x0,float y0,float z0,float x1,float y1,float z1,float c) {
            float cy=(y0+y1)/2,hw=(x1-x0)/2,hd=(z1-z0)/2,cx=(x0+x1)/2,cz=(z0+z1)/2;
            float[][] rows={{y0,hw-c,hd-c},{y0+c,hw,hd},{y1-c,hw,hd},{y1,hw-c,hd-c}};
            origin.set(cx,cy,cz);
            var rings=new Vector3f[4][];
            for(int i=0;i<4;i++) {
                var r=ringChamfer(rows[i],c);
                for(var v:r) v.add(cx,0,cz);
                rings[i]=r;
            }
            for(int i=0;i<3;i++) for(int j=0;j<8;j++) {
                var a=rings[i][j];var b=rings[i][(j+1)%8];var cc=rings[i+1][(j+1)%8];var d=rings[i+1][j];
                var mid=new Vector3f(a).add(b).add(cc).add(d).mul(.25F);
                quad(mat,new Vector3f(mid).sub(cx,cy,cz),a,b,cc,d);
            }
            capAt(mat,rings[0],new Vector3f(cx,y0,cz),-1);
            capAt(mat,rings[3],new Vector3f(cx,y1,cz),1);
        }
        private static Vector3f[] ringChamfer(float[] row,float c) {
            float y=row[0],w=row[1],d=row[2];
            c=Math.min(c,Math.min(w,d)*.9F);
            return new Vector3f[]{
                    new Vector3f(w-c,y,d),new Vector3f(-w+c,y,d),new Vector3f(-w,y,d-c),new Vector3f(-w,y,-d+c),
                    new Vector3f(-w+c,y,-d),new Vector3f(w-c,y,-d),new Vector3f(w,y,-d+c),new Vector3f(w,y,d-c)};
        }
        private void capAt(Material mat,Vector3f[] r,Vector3f centre,int dir) {
            var n=new Vector3f(0,dir,0);
            for(int j=0;j<8;j+=2) quad(mat,n,centre,r[j],r[j+1],r[(j+2)%8]);
        }
        /** Flat strap from (x0,y0) to (x1,y1) in the XY plane; thickness 2*t, width 2*w along Z. */
        void beam(Material mat,float x0,float y0,float x1,float y1,float t,float w) {
            float dx=x1-x0,dy=y1-y0,len=(float)Math.hypot(dx,dy);
            float nx=-dy/len*t,ny=dx/len*t;
            Vector3f[] c={new Vector3f(x0+nx,y0+ny,w),new Vector3f(x0-nx,y0-ny,w),new Vector3f(x0-nx,y0-ny,-w),new Vector3f(x0+nx,y0+ny,-w),
                    new Vector3f(x1+nx,y1+ny,w),new Vector3f(x1-nx,y1-ny,w),new Vector3f(x1-nx,y1-ny,-w),new Vector3f(x1+nx,y1+ny,-w)};
            var centre=new Vector3f(x0+x1,y0+y1,0).mul(.5F);
            origin.set(centre);
            int[][] faces={{0,1,5,4},{1,2,6,5},{2,3,7,6},{3,0,4,7},{0,3,2,1},{4,5,6,7}};
            for(var f:faces) {
                var mid=new Vector3f(c[f[0]]).add(c[f[1]]).add(c[f[2]]).add(c[f[3]]).mul(.25F);
                quad(mat,mid.sub(centre),c[f[0]],c[f[1]],c[f[2]],c[f[3]]);
            }
        }
        /** Octagonal cylinder along X: a rolled bandage. */
        void octagonX(Material mat,float x0,float x1,float y,float z,float r) {
            var a=new Vector3f[8];var b=new Vector3f[8];
            origin.set((x0+x1)/2,y,z);
            for(int i=0;i<8;i++) {
                double t=Math.PI/8+i*Math.PI/4;
                float cy=y+(float)Math.cos(t)*r,cz=z+(float)Math.sin(t)*r;
                a[i]=new Vector3f(x0,cy,cz);b[i]=new Vector3f(x1,cy,cz);
            }
            for(int i=0;i<8;i++) {
                int j=(i+1)%8;
                var mid=new Vector3f(a[i]).add(a[j]).mul(.5F);
                quad(mat,new Vector3f(0,mid.y-y,mid.z-z),a[i],a[j],b[j],b[i]);
            }
            for(int i=0;i<8;i+=2) {
                quad(mat,new Vector3f(-1,0,0),new Vector3f(x0,y,z),a[i],a[i+1],a[(i+2)%8]);
                quad(mat,new Vector3f(1,0,0),new Vector3f(x1,y,z),b[i],b[i+1],b[(i+2)%8]);
            }
        }
        /** Quad with the face normal, flipped to agree with {@code outward}; UV from the dominant axis. */
        void quad(Material mat,Vector3f outward,Vector3f a,Vector3f b,Vector3f c,Vector3f d) {
            var n=new Vector3f(c).sub(a).cross(new Vector3f(d).sub(b));
            if(n.lengthSquared()<1e-12F) n=new Vector3f(b).sub(a).cross(new Vector3f(c).sub(a));
            if(n.lengthSquared()<1e-12F) return;
            n.normalize();
            if(n.dot(outward)<0) n.negate();
            for(var v:new Vector3f[]{a,b,c,d}) vertex(mat,v,n);
        }
        private void vertex(Material mat,Vector3f point,Vector3f n) {
            boolean fixed=!Float.isNaN(mat.top());
            // Fixed materials (the printed body) project in bag space; the rest centre on their solid.
            var v=fixed?point:new Vector3f(point).sub(origin);
            float ax=Math.abs(n.x),ay=Math.abs(n.y),az=Math.abs(n.z);
            int[] region;float u,w;
            if(ay>=ax && ay>=az) {
                region=mat.y();u=v.x/pixel+region[2]/2F;w=(n.y>0?-v.z:v.z)/pixel+region[3]/2F;
            } else {
                boolean sideways=ax>az;
                region=sideways?mat.x():n.z>=0?mat.z():mat.back();
                float across=sideways?(n.x>0?-v.z:v.z):(n.z>=0?v.x:-v.x);
                u=across/pixel+region[2]/2F;
                w=fixed?(mat.top()-v.y)/pixel:-v.y/pixel+region[3]/2F;
            }
            v=point;
            u=Math.max(.02F,Math.min(region[2]-.02F,u));w=Math.max(.02F,Math.min(region[3]-.02F,w));
            data.add(v.x);data.add(v.y);data.add(v.z);
            data.add((region[0]+u)/ATLAS);data.add((region[1]+w)/ATLAS);
            data.add(n.x);data.add(n.y);data.add(n.z);
        }
    }
}
