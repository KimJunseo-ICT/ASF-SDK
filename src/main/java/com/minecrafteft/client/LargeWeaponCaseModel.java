package com.minecrafteft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws {@link LargeWeaponCaseShape} in the large-case corner frame (corner origin, 2.70 x 1.60, front at z=0),
 * which the block, item and stored-gun display share.
 */
final class LargeWeaponCaseModel {
    private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("minecrafteft","textures/block/large_weapon_case_atlas.png");
    private LargeWeaponCaseModel() {}

    static void render(PoseStack p,MultiBufferSource buffers,float open,int light) {
        var v=buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        p.pushPose();
        p.translate(LargeWeaponCaseShape.LENGTH/2,0,LargeWeaponCaseShape.DEPTH/2);
        Ai2CaseModel.draw(p,v,LargeWeaponCaseShape.base(),light);
        for(float x:LargeWeaponCaseShape.LATCH_X) {
            p.pushPose();
            p.translate(x,LargeWeaponCaseShape.LATCH_Y,LargeWeaponCaseShape.LATCH_Z);
            p.mulPose(Axis.XP.rotationDegrees(-28*Math.min(1,open*3)));
            Ai2CaseModel.draw(p,v,LargeWeaponCaseShape.latch(),light);
            p.popPose();
        }
        p.translate(0,LargeWeaponCaseShape.SEAM,LargeWeaponCaseShape.HINGE_Z);
        p.mulPose(Axis.XP.rotationDegrees(open*100));
        p.translate(0,-LargeWeaponCaseShape.SEAM,-LargeWeaponCaseShape.HINGE_Z);
        Ai2CaseModel.draw(p,v,LargeWeaponCaseShape.lid(),light);
        p.popPose();
    }
}
