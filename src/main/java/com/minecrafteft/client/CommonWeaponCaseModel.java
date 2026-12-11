package com.minecrafteft.client;

import com.minecrafteft.block.WeaponCaseKind;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws {@link CommonWeaponCaseShape} for every small weapon case kind, in the small-case corner frame (corner
 * origin, front at z=0, rear hinge at z=.80) used by the block, item and stored-gun display.
 * {@link WeaponCaseKind#COMMON} uses the black atlas; the special cases use the white/gold/black atlas and keep their
 * lid marking.
 */
final class CommonWeaponCaseModel {
    private static final ResourceLocation COMMON=ResourceLocation.fromNamespaceAndPath("minecrafteft","textures/block/common_weapon_case_atlas.png");
    private static final ResourceLocation SPECIAL=ResourceLocation.fromNamespaceAndPath("minecrafteft","textures/block/special_weapon_case_atlas.png");
    private CommonWeaponCaseModel() {}

    static void render(PoseStack p,MultiBufferSource buffers,WeaponCaseKind kind,float open,int light) {
        var v=buffers.getBuffer(RenderType.entityCutoutNoCull(kind==WeaponCaseKind.COMMON?COMMON:SPECIAL));
        p.pushPose();
        p.translate(CommonWeaponCaseShape.LENGTH/2,0,CommonWeaponCaseShape.DEPTH/2);
        Ai2CaseModel.draw(p,v,CommonWeaponCaseShape.base(),light);
        // Draw latches tip forward off their catches as the lid opens.
        for(float x:CommonWeaponCaseShape.LATCH_X) {
            p.pushPose();
            p.translate(x,CommonWeaponCaseShape.LATCH_Y,CommonWeaponCaseShape.LATCH_Z);
            p.mulPose(Axis.XP.rotationDegrees(-28*Math.min(1,open*3)));
            Ai2CaseModel.draw(p,v,CommonWeaponCaseShape.latch(),light);
            p.popPose();
        }
        p.translate(0,CommonWeaponCaseShape.SEAM,CommonWeaponCaseShape.HINGE_Z);
        p.mulPose(Axis.XP.rotationDegrees(open*100));
        p.translate(0,-CommonWeaponCaseShape.SEAM,-CommonWeaponCaseShape.HINGE_Z);
        Ai2CaseModel.draw(p,v,CommonWeaponCaseShape.lid(),light);
        if(!kind.marking().isEmpty()) marking(p,buffers,kind.marking(),light);
        p.popPose();
    }

    /** Original transparent PNG laid on the centre lid panel, turned 15 degrees like the earlier special case. */
    private static void marking(PoseStack p,MultiBufferSource buffers,String marking,int light) {
        VertexConsumer mark=buffers.getBuffer(RenderType.entityCutoutNoCull(ResourceLocation.fromNamespaceAndPath(
                "minecrafteft","textures/block/markings/"+marking+".png")));
        p.pushPose();
        p.translate(0,CommonWeaponCaseShape.CROWN+.002F,0);
        p.mulPose(Axis.YP.rotationDegrees(15));
        vertex(p,mark,-.18F,-.18F,1,1,light);
        vertex(p,mark,.18F,-.18F,0,1,light);
        vertex(p,mark,.18F,.18F,0,0,light);
        vertex(p,mark,-.18F,.18F,1,0,light);
        p.popPose();
    }
    private static void vertex(PoseStack p,VertexConsumer v,float x,float z,float u,float uvY,int light) {
        v.vertex(p.last().pose(),x,0,z).color(255,255,255,255).uv(u,uvY)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(p.last().normal(),0,1,0).endVertex();
    }
}
