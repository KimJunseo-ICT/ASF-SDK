package com.minecrafteft.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.joml.Vector3f;

/** Draws the phone model and the holding arms in screen space for the phone HUD and the messenger. */
final class PhoneRender {
    private PhoneRender() { }
    /** GUI pixels per block for a given texel size. */
    static float scale(float texel) { return texel/PhoneShape.PIXEL; }

    /** Width and length are GUI pixels per texel along the short and long edges respectively. */
    static void phone(GuiGraphics g,float cx,float cy,float z,float width,float length,float roll) { phone(g,cx,cy,z,width,length,roll,0); }
    /** {@code fold}: how far the foldable model is opened, in degrees (ignored by the others). */
    static void phone(GuiGraphics g,float cx,float cy,float z,float width,float length,float roll,float fold) {
        var pose=g.pose();
        pose.pushPose();
        try {
            pose.translate(cx,cy,z);
            pose.mulPose(Axis.ZP.rotationDegrees(roll));
            pose.scale(scale(width),-scale(length),scale(width));
            RenderSystem.enableDepthTest();
            Lighting.setupFor3DItems();
            // Account for the screen Y flip so the charm hangs down as the handset turns.
            var sway=KeyringSway.angles(Minecraft.getInstance().player,KeyringSway.partial());
            PhoneModel.render(pose,g.bufferSource(),LightTexture.FULL_BRIGHT,PhoneClient.model(),roll-sway[0],-sway[1],fold);
            g.flush();
        } finally {
            pose.popPose();
        }
    }
    /**
     * Z of the page for a phone drawn at {@code z}: just in front of the screen plate (front at 1.2 texels past the
     * body) but behind the corner bumpers (1.8), so the depth test lets the bumpers cover the page corners.
     */
    static float pageZ(float z,float texel) { return z+(PhoneShape.HD+1.5F*PhoneShape.PIXEL)*scale(texel); }
    /** Page just in front of the opened foldable's inner display (nothing stands in front of it). */
    static float foldPageZ(float z,float texel) { return z+(PhoneShape.FOLD_SCREEN_Z+.4F*PhoneShape.PIXEL)*scale(texel); }

    /** The phone's lift is mirrored for left-handed players, but the right hand always opens the cover. */
    static void hands(GuiGraphics g,PhoneMotion.Pose frame,float cx,float cy,float roll,float tx,float ty,float z,boolean fold) {
        var player=Minecraft.getInstance().player;
        if(player==null || player.isInvisible()) return;
        if(!(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)) return;
        var arms=Ai2FirstPersonRenderer.bindings(player);
        boolean slim="slim".equals(player.getModelName());
        float spread=(fold?PhoneShape.FOLD_BODY_H*.5F:PhoneShape.BODY_H*.5F-1)*tx;
        float corner=fold?PhoneShape.FOLD_BODY_W*.5F-4:PhoneShape.BODY_W*.5F-3;
        var leftPalm=new Vector3f(-spread,corner*ty,0);
        var rightPalm=new Vector3f(spread,corner*ty,0);
        if(fold) followCover(frame,corner,tx,ty,leftPalm,rightPalm);
        var rotation=Axis.ZP.rotationDegrees(roll);
        float unit=g.guiHeight()*.91F*frame.size();
        var pose=g.pose();
        try {
            Lighting.setupForEntityInInventory();
            RenderSystem.enableDepthTest();
            for(int side=-1;side<=1;side+=2) {
                boolean left=side<0;
                var palm=rotation.transform(left?leftPalm:rightPalm);
                float y=cy+palm.y;
                // Anchor at the wrist. Keep natural proportions at the corners and only
                // extend far enough to hide the upper end when the grip is high.
                float reach=Math.max(.75F*Ai2Motion.ARM_SCALE,(g.guiHeight()*1.05F-y)/(unit*.92F));
                pose.pushPose();
                try {
                    pose.translate(cx+palm.x,y,z+6*ty+palm.z);
                    pose.scale(unit,-unit,unit);
                    pose.mulPose(Axis.ZP.rotationDegrees(side*22));
                    pose.mulPose(Axis.XP.rotationDegrees(-8));
                    pose.mulPose(Axis.YP.rotationDegrees(side*15));
                    Ai2FirstPersonRenderer.renderAtPalm(pose,g.bufferSource(),LightTexture.FULL_BRIGHT,
                            player,renderer,left,slim,arms,reach);
                } finally {
                    pose.popPose();
                }
            }
            g.flush();
        } finally {
            Lighting.setupFor3DItems();
        }
    }

    private static void followCover(PhoneMotion.Pose frame,float corner,float tx,float ty,
                                    Vector3f left,Vector3f right) {
        // The right palm rides the cover, sliding out to its lower bumper as it turns.
        float progress=frame.degrees()/180F;
        float half=-PhoneShape.HINGE_X/PhoneShape.PIXEL;
        float hingeY=half*(1-progress);
        float radius=half+(corner-half)*MotionCurve.ease(progress,.32F,1);
        double angle=Math.toRadians(frame.degrees());
        float sin=(float)Math.sin(angle),cos=(float)Math.cos(angle);
        float land=MotionCurve.ease(progress,.75F,1);
        right.y=((hingeY-radius*cos+5*sin)*(1-land)+corner*land)*ty;
        right.z=radius*sin*ty;

        // Clear the hinge on the way from the left midpoint to the bottom corner.
        float slide=frame.leftSlide();
        float arc=4*slide*(1-slide);
        left.x-=2*arc*tx;
        left.y=corner*slide*ty;
        left.z=3*arc*ty;
    }
}
