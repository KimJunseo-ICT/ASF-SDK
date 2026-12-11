package com.minecrafteft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws the Hazard 4 Takedown sling bag from {@link TakedownBagShape}, in bag space (blocks, centre origin,
 * +Y top, +Z outer face).
 * <ul>
 * <li>{@link #item} bag with its strap hanging as a loop, for inventory, ground and held views;</li>
 * <li>{@link #worn} bag plus the strap across the chest, in the frame {@code BackpackLayer} sets up.</li>
 * </ul>
 */
public final class TakedownBagModel {
    private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("minecrafteft","textures/item/takedown_atlas.png");

    private TakedownBagModel() {}

    public static void item(PoseStack p,MultiBufferSource buffers,int light) {
        var v=buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        draw(p,v,TakedownBagShape.mesh(TakedownBagShape.Part.BODY),light);
        draw(p,v,TakedownBagShape.mesh(TakedownBagShape.Part.LOOP_STRAP),light);
    }

    /**
     * Worn view. Expects the pose at the bag centre with +X the wearer's right, +Y up and +Z behind the wearer
     * (see {@code BackpackLayer}); applies the tilt itself. {@code chestStrap} adds the strap across a vanilla
     * torso (YSM bodies have their own shapes, so they get the bag only).
     */
    public static void worn(PoseStack p,MultiBufferSource buffers,int light,boolean armor,boolean chestStrap) {
        var v=buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        if(chestStrap) draw(p,v,TakedownBagShape.wornSling(armor),light);
        p.pushPose();
        p.translate(0,0,TakedownBagShape.WORN_PUSH);
        p.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(TakedownBagShape.WORN_ROLL));
        p.scale(TakedownBagShape.WORN_SCALE,TakedownBagShape.WORN_SCALE,TakedownBagShape.WORN_SCALE);
        draw(p,v,TakedownBagShape.mesh(TakedownBagShape.Part.BODY),light);
        p.popPose();
    }

    private static void draw(PoseStack p,VertexConsumer consumer,float[] mesh,int light) {
        var pose=p.last();
        for(int i=0;i<mesh.length;i+=8)
            consumer.vertex(pose.pose(),mesh[i],mesh[i+1],mesh[i+2]).color(255,255,255,255)
                    .uv(mesh[i+3],mesh[i+4]).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                    .normal(pose.normal(),mesh[i+5],mesh[i+6],mesh[i+7]).endVertex();
    }
}
