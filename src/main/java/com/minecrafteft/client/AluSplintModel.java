package com.minecrafteft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * Shared aluminium splint for the item and the unrolling motion.
 * <ul>
 * <li>{@link #rolled} the rolled splint centred on its roll, for item views;</li>
 * <li>{@link #render} the strip for an unroll (0 rolled, 1 flat) and trough (0 flat, 1 curled channel)
 * amount, in strip space: origin at the free end held by the hand, flat part along +X.</li>
 * </ul>
 */
public final class AluSplintModel {
    private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("minecrafteft","textures/item/alu_splint_atlas.png");

    private AluSplintModel() {}

    public static void rolled(PoseStack p,MultiBufferSource buffers,int light) {
        var c=AluSplintShape.rollCentre(0);
        p.pushPose();
        p.translate(-c.x,-c.y,-c.z);
        render(p,buffers,light,0,0);
        p.popPose();
    }

    public static void render(PoseStack p,MultiBufferSource buffers,int light,float unroll,float trough) {
        Ai2CaseModel.draw(p,buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)),AluSplintShape.strip(unroll,trough),light);
    }
}
