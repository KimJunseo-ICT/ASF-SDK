package com.minecrafteft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.minecrafteft.medical.MedikitType;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import static com.minecrafteft.client.KitMesh.*;

final class IfakKitModel {
    private static final int GAUZE = 9;
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("minecrafteft","textures/item/ifak_atlas.png");
    private static final Vertex[] DRESSING = dressing();

    private IfakKitModel() {}

    static void performance(PoseStack p, MultiBufferSource buffers, int light, IfakMotion.Pose motion,
                            IfakMotion.Variant variant, MedikitType type, boolean mirror, float radius) {
        p.pushPose();
        if (mirror) p.scale(-1,1,1);
        p.pushPose();
        translate(p,motion.pouch());
        p.mulPose(motion.rotation());
        p.scale(IfakMotion.SCALE,IfakMotion.SCALE,IfakMotion.SCALE);
        if (type == MedikitType.AFAK) {
            AfakKitModel.render(p,buffers,light,motion.open());
        } else {
            IfakPouchModel.render(p,buffers,light,motion.open());
        }
        p.popPose();
        if (motion.wrapCoverage()>.001F) {
            gauze(p,buffers,light,motion.contact(),motion.armRotation(),motion.wrapCoverage(),
                    motion.angle(),motion.tool(),motion.treatment()<1,radius);
        }
        if (motion.toolVisible()) {
            if (variant == IfakMotion.Variant.WRAP) {
                p.pushPose();
                translate(p,motion.tool());
                p.mulPose(motion.toolRotation());
                p.scale(IfakMotion.ROLL_SCALE,IfakMotion.ROLL_SCALE,IfakMotion.ROLL_SCALE);
                SalewaKitModel.bandage(p,buffers,light);
                p.popPose();
            } else {
                var tool = new SalewaMotion.Transform(motion.tool(),motion.toolRotation());
                SalewaKitModel.syringe(p,buffers,light,tool,motion.capOff(),motion.treatment(),motion.looseCap());
            }
        }
        p.popPose();
    }

    private static void translate(PoseStack p,Vector3f point) { p.translate(point.x,point.y,point.z); }

    static void gauze(PoseStack p, MultiBufferSource buffers, int light, Vector3f center, Quaternionf axis,
                      float coverage, float angle, Vector3f roll, boolean feeding, float radius) {
        var v=buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        p.pushPose();
        translate(p,center);
        p.mulPose(axis);
        // The square inner section fits over a block-model arm as well as rounded sleeves.
        float outer=radius+.004F;
        p.scale(outer,.008F+.085F*coverage,outer);
        draw(p,v,DRESSING,light);
        p.popPose();
        if (!feeding) return;
        var normal=axis.transform(new Vector3f((float)Math.cos(angle),0,(float)Math.sin(angle)));
        var width=axis.transform(new Vector3f(0,.021F,0));
        float x=(float)Math.cos(angle-.58F), z=(float)Math.sin(angle-.58F);
        float edge=(radius+.005F)/Math.max(Math.abs(x),Math.abs(z));
        var start=axis.transform(new Vector3f(x*edge,0,z*edge)).add(center);
        var end=new Vector3f(roll).fma(-.021F,normal);
        ribbonVertex(p,v,light,start,width,-1,0,normal);
        ribbonVertex(p,v,light,start,width,1,0,normal);
        ribbonVertex(p,v,light,end,width,1,1,normal);
        ribbonVertex(p,v,light,end,width,-1,1,normal);
    }

    private static void ribbonVertex(PoseStack p,VertexConsumer v,int light,Vector3f point,Vector3f width,
                                    int side,int along,Vector3f normal) {
        v.vertex(p.last().pose(),point.x+side*width.x,point.y+side*width.y,point.z+side*width.z)
                .color(246,246,246,255).uv((1.03F+.94F*along)/4,(2.5F+.46F*side)/4)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                .normal(p.last().normal(),normal.x,normal.y,normal.z).endVertex();
    }

    private static Vertex[] dressing() {
        Mesh m=new Mesh();
        // Three overlapping turns break up the silhouette of the gauze cuff.
        for (int i=0;i<3;i++) {
            float y=-.5F+i*.32F, w=i==1?1.035F:1F;
            m.box(-w,y,-w,w,y+.36F,w,GAUZE);
        }
        return m.finish();
    }
}
