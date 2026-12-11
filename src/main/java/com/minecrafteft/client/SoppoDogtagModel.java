package com.minecrafteft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * Marked dogtag (Soppo), see {@link SoppoDogtagShape}. Origin at the top of the chain. The whole thing swings about
 * that point by the {@link KeyringSway} angles; each hanging piece swings a little further about its own hanging point
 * by its {@link SoppoDogtagShape.Piece} factors, so the tags, the gas cylinder and the strap trail one another.
 */
public final class SoppoDogtagModel {
    private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("minecrafteft","textures/item/soppo_dogtag_atlas.png");
    private SoppoDogtagModel() { }

    /** {@code side} turns about Z (positive swings the tags toward +X), {@code depth} about X (positive: behind). */
    public static void render(PoseStack p,MultiBufferSource buffers,int light,float side,float depth) {
        var v=buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        p.pushPose();
        if(side!=0) p.mulPose(Axis.ZP.rotationDegrees(side));
        if(depth!=0) p.mulPose(Axis.XP.rotationDegrees(depth));
        Ai2CaseModel.draw(p,v,SoppoDogtagShape.chain(),light);
        for(var piece:SoppoDogtagShape.pieces()) {
            p.pushPose();
            p.translate(piece.x(),piece.y(),piece.z());
            p.mulPose(Axis.ZP.rotationDegrees(piece.tilt()+side*piece.side()));
            if(depth!=0) p.mulPose(Axis.XP.rotationDegrees(depth*piece.depth()));
            Ai2CaseModel.draw(p,v,piece.mesh(),light);
            p.popPose();
        }
        p.popPose();
    }
    /**
     * Inventory slot: the same composition as the basic dogtag. The item JSON's gui transform (rotation 7/-22/-15,
     * scale 1.02, copied from {@code basic_dogtag.json}) turns it; here the chain top sits near the top of the slot and
     * the whole hangs straight down, no swing.
     */
    public static void icon(PoseStack p,MultiBufferSource buffers,int light) {
        p.pushPose();
        p.translate(0,.45F,0);
        p.scale(1.15F,1.15F,1.15F);
        render(p,buffers,light,0,0);
        p.popPose();
    }
}
