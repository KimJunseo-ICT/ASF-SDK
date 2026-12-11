package com.minecrafteft.client;

import com.minecrafteft.phone.PhoneItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/** Draws a phone from {@link PhoneShape}: origin at the body centre, portrait, screen toward +Z. */
public final class PhoneModel {
    private static final ResourceLocation TACTICAL=ResourceLocation.fromNamespaceAndPath("minecrafteft","textures/item/tactical_phone_atlas.png");
    private static final ResourceLocation SOPPO=ResourceLocation.fromNamespaceAndPath("minecrafteft","textures/item/soppo_phone_atlas.png");
    private static final ResourceLocation CHARM=ResourceLocation.fromNamespaceAndPath("minecrafteft","textures/item/soppo_phone_charm.png");
    private PhoneModel() {}

    public static void render(PoseStack p,MultiBufferSource buffers,int light) { render(p,buffers,light,PhoneItem.Model.TACTICAL,0,0); }
    /**
     * {@code hang} turns the keyring (Soppo) about its ring in degrees, so it can keep hanging down when the phone
     * itself is rolled; {@code depth} swings it about X (both from {@link KeyringSway}).
     */
    public static void render(PoseStack p,MultiBufferSource buffers,int light,PhoneItem.Model model,float hang,float depth) {
        render(p,buffers,light,model,hang,depth,0);
    }
    /** {@code fold} opens the foldable models, in degrees (0 closed, 180 flat); the bar phones ignore it. */
    public static void render(PoseStack p,MultiBufferSource buffers,int light,PhoneItem.Model model,float hang,float depth,float fold) {
        if(model.fold) {
            foldable(p,buffers,model.soppo,light,hang,depth,fold);
            return;
        }
        if(!model.soppo) {
            Ai2CaseModel.draw(p,buffers.getBuffer(RenderType.entityCutoutNoCull(TACTICAL)),PhoneShape.mesh(),light);
            return;
        }
        var atlas=buffers.getBuffer(RenderType.entityCutoutNoCull(SOPPO));
        Ai2CaseModel.draw(p,atlas,PhoneShape.mesh(),light);
        Ai2CaseModel.draw(p,atlas,PhoneShape.lug(),light);
        keyring(p,buffers,atlas,light,hang,depth,0);
    }
    /** Soppo keyring: the strap, ring and charm swinging about the top of the strap (the caller draws the lug). */
    private static void keyring(PoseStack p,MultiBufferSource buffers,com.mojang.blaze3d.vertex.VertexConsumer atlas,int light,float hang,float depth,float fold) {
        p.pushPose();
        // Swing about the top of the strap where it leaves the lug (in front of the bumper, at the strap's depth),
        // so the strap never comes away from the lug.
        p.translate(PhoneShape.PIVOT_X,PhoneShape.PIVOT_Y,PhoneShape.CHARM_Z);
        // Apply gravity in the handset frame, then restore the cover orientation.
        // This keeps the strap continuous when the cover passes through 90 degrees.
        if(fold!=0) p.mulPose(Axis.YP.rotationDegrees(fold));
        if(hang!=0) p.mulPose(Axis.ZP.rotationDegrees(hang));
        if(fold!=0) p.mulPose(Axis.YP.rotationDegrees(-fold));
        if(depth!=0) p.mulPose(Axis.XP.rotationDegrees(depth));
        p.translate(0,0,-PhoneShape.CHARM_Z);
        Ai2CaseModel.draw(p,atlas,PhoneShape.hanger(),light);
        // The acrylic charm is drawn unshaded (text render type: no diffuse lighting) so it stays bright and does not
        // flash as it swings; that type culls back faces, so both windings are sent.
        var charm=PhoneShape.charm();
        var consumer=buffers.getBuffer(RenderType.text(CHARM));
        var pose=p.last().pose();
        for(int pass=0;pass<2;pass++) for(int k=0;k<4;k++) {
            int i=(pass==0?k:3-k)*8;
            consumer.vertex(pose,charm[i],charm[i+1],charm[i+2]).color(255,255,255,255).uv(charm[i+3],charm[i+4]).uv2(light).endVertex();
        }
        p.popPose();
    }
    /**
     * Foldable: the back half stays, the front half turns about the hinge by {@code fold} degrees and the spine by half
     * of that, so it always covers the outside of the bend. The hinge is on the left edge, so the cover opens from the
     * right edge toward the left (negative Y turn); the phone is shifted right as it opens to stay centred on the
     * origin. The Soppo keyring hangs from a red arm sticking out left from the top corner of the hinge barrel, drawn with the front half
     * so it rides along with the cover.
     */
    private static void foldable(PoseStack p,MultiBufferSource buffers,boolean soppo,int light,float hang,float depth,float fold) {
        var atlas=buffers.getBuffer(RenderType.entityCutoutNoCull(soppo?SOPPO:TACTICAL));
        p.pushPose();
        p.translate(-PhoneShape.HINGE_X*fold/180F,0,0);
        Ai2CaseModel.draw(p,atlas,PhoneShape.foldBack(),light);
        for(int part=0;part<2;part++) {
            p.pushPose();
            p.translate(PhoneShape.HINGE_X,0,PhoneShape.HINGE_Z);
            p.mulPose(Axis.YP.rotationDegrees(part==0?-fold/2:-fold));
            p.translate(-PhoneShape.HINGE_X,0,-PhoneShape.HINGE_Z);
            Ai2CaseModel.draw(p,atlas,part==0?PhoneShape.hinge():PhoneShape.foldFront(),light);
            if(part==1 && soppo) {
                // A red arm sticks out to the left from the top corner of the hinge barrel; the keyring (a plain shift
                // of the bar phone's one) hangs from its tip, riding with the cover.
                Ai2CaseModel.draw(p,atlas,PhoneShape.foldArm(),light);
                p.pushPose();
                p.translate(PhoneShape.FOLD_LUG_DX,PhoneShape.FOLD_LUG_DY,PhoneShape.FOLD_LUG_DZ);
                keyring(p,buffers,atlas,light,hang,depth,fold);
                p.popPose();
            }
            p.popPose();
        }
        p.popPose();
    }
}
