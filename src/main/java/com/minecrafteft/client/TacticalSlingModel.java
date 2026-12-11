package com.minecrafteft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws the tactical sling bag (Khaki) from {@link TacticalSlingShape}.
 * <ul>
 * <li>{@link #item} bag with its sling as a loop, centred on {@link TacticalSlingShape#ITEM_CENTRE};</li>
 * <li>{@link #worn} bag tilted plus the sling across the chest, in the frame {@code BackpackLayer} sets up.</li>
 * </ul>
 */
public final class TacticalSlingModel {
    private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("minecrafteft","textures/item/tactical_sling_atlas.png");

    private TacticalSlingModel() {}

    public static void item(PoseStack p,MultiBufferSource buffers,int light) {
        var v=buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        var c=TacticalSlingShape.ITEM_CENTRE;
        p.pushPose();
        p.translate(-c.x,-c.y,-c.z);
        Ai2CaseModel.draw(p,v,TacticalSlingShape.mesh(TacticalSlingShape.Part.BODY),light);
        Ai2CaseModel.draw(p,v,TacticalSlingShape.mesh(TacticalSlingShape.Part.LOOP_STRAP),light);
        p.popPose();
    }

    /**
     * Worn view. Expects the pose at the bag centre with +X the wearer's right, +Y up and +Z behind the wearer
     * (see {@code BackpackLayer}); applies the tilt itself. {@code chestStrap} adds the sling across a vanilla torso.
     */
    public static void worn(PoseStack p,MultiBufferSource buffers,int light,boolean armor,boolean chestStrap) {
        var v=buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        if(chestStrap) Ai2CaseModel.draw(p,v,TacticalSlingShape.wornSling(armor),light);
        p.pushPose();
        p.translate(TacticalSlingShape.WORN_RIGHT,0,0);
        p.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(TacticalSlingShape.WORN_ROLL));
        p.scale(TacticalSlingShape.WORN_SCALE,TacticalSlingShape.WORN_SCALE,TacticalSlingShape.WORN_SCALE);
        Ai2CaseModel.draw(p,v,TacticalSlingShape.mesh(TacticalSlingShape.Part.BODY),light);
        p.popPose();
    }
}
