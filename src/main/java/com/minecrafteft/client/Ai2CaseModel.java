package com.minecrafteft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * AI-2 case and detachable syringe.
 * <ul>
 * <li>{@link #kit} closed case; {@link #render} the case for an opening amount (0 closed, 1 open);</li>
 * <li>{@link #syringe} the syringe on its own (barrel origin, needle to -X) with plunger press and cap
 * distance, for the part of a motion where it is out of the case;</li>
 * <li>{@link #part} any single part at its own origin.</li>
 * </ul>
 */
public final class Ai2CaseModel {
    private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("minecrafteft","textures/item/ai2_case_atlas.png");

    private Ai2CaseModel() {}

    public static void kit(PoseStack p,MultiBufferSource buffers,int light) {render(p,buffers,light,0);}

    public static void render(PoseStack p,MultiBufferSource buffers,int light,float open) {
        render(p,buffers,light,open,true);
    }

    public static void render(PoseStack p,MultiBufferSource buffers,int light,float open,boolean stowed) {
        var v=buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        for(var placed:Ai2CaseShape.layout(open)) {
            var part=placed.part();
            if (!stowed && (part==Ai2CaseShape.Part.SYRINGE || part==Ai2CaseShape.Part.PLUNGER
                    || part==Ai2CaseShape.Part.CAP)) continue;
            p.pushPose();
            p.mulPoseMatrix(placed.transform());
            draw(p,v,Ai2CaseShape.mesh(placed.part()),light);
            p.popPose();
        }
    }

    /** Syringe alone: {@code press} 0..1 pushes the plunger in, {@code capOff} moves the cap along -X (blocks; skip it past .08). */
    public static void syringe(PoseStack p,MultiBufferSource buffers,int light,float press,float capOff,boolean drawCap) {
        var v=buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        draw(p,v,Ai2CaseShape.mesh(Ai2CaseShape.Part.SYRINGE),light);
        p.pushPose();p.mulPoseMatrix(Ai2CaseShape.plunger(press));draw(p,v,Ai2CaseShape.mesh(Ai2CaseShape.Part.PLUNGER),light);p.popPose();
        if(drawCap) {p.pushPose();p.mulPoseMatrix(Ai2CaseShape.cap(capOff));draw(p,v,Ai2CaseShape.mesh(Ai2CaseShape.Part.CAP),light);p.popPose();}
    }

    public static void part(PoseStack p,MultiBufferSource buffers,int light,Ai2CaseShape.Part part) {
        draw(p,buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)),Ai2CaseShape.mesh(part),light);
    }

    static void draw(PoseStack p,VertexConsumer consumer,float[] mesh,int light) {
        var pose=p.last();
        for(int i=0;i<mesh.length;i+=8)
            consumer.vertex(pose.pose(),mesh[i],mesh[i+1],mesh[i+2]).color(255,255,255,255)
                    .uv(mesh[i+3],mesh[i+4]).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                    .normal(pose.normal(),mesh[i+5],mesh[i+6],mesh[i+7]).endVertex();
    }
}
