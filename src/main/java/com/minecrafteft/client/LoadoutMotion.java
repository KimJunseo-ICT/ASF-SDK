package com.minecrafteft.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/** The E menu is live at native size. Only the unlit case and the departing image move. */
final class LoadoutMotion {
    private static final float SETTLED=.34F, WAKE=.39F, LIT=.51F, STOWED=.31F;
    // Seconds, centre height, width in screen fractions, vertical foreshortening, roll in degrees.
    // Both hands already have the tablet at chest height when its top edge enters the frame.
    private static final float[][] LIFT={
            {0,       1.265F, .49F, .83F,  1.5F},
            {.06F,    1.115F, .52F, .86F,  1.1F},
            {.13F,     .827F, .58F, .91F,   .6F},
            {.187F,    .676F, .66F, .95F,   .3F},
            {.251F,    .552F, .83F, .987F,  .1F},
            {SETTLED,  .50F, 1,     1,      0}
    };
    private static final float[][] LOWER={
            {0,        .50F, 1,     1,      0},
            {.065F,    .528F, .93F, .99F,   .4F},
            {.127F,    .626F, .76F, .97F,  1.3F},
            {.186F,    .814F, .62F, .94F,  2.6F},
            {.252F,   1.122F, .55F, .89F,  3.6F},
            {STOWED,  1.36F,  .52F, .86F,  4}
    };

    private static LoadoutMotion closing;
    private long start=Util.getMillis();
    private float liftTime;
    private boolean skipLift;
    private int displayTexture;

    private float elapsed() { return (Util.getMillis()-start)*.001F; }
    void finishLift() { skipLift=true; }

    boolean drawLift(GuiGraphics g,int w,int h) {
        if(liftTime>=LIT) return false;
        liftTime=skipLift?LIT:elapsed();
        if(liftTime>=WAKE) return false;
        draw(g,w,h,true,liftTime);
        return true;
    }

    void illuminate(GuiGraphics g,int w,int h) {
        if(liftTime>=LIT) return;
        g.flush();
        g.pose().pushPose();
        g.pose().translate(0,0,4200);
        shade(g,InventoryFrame.glass(w,h),1-MotionCurve.ease(liftTime,WAKE,LIT));
        g.pose().popPose();
    }

    // No reference to the screen, menu or player survives the real container close.
    void lower(Minecraft mc,int w,int h) {
        if(liftTime<=0 || mc.player==null || !mc.player.isAlive() || mc.getOverlay()!=null) return;
        clearClosing();
        if(liftTime>=WAKE) displayTexture=copyDisplay(mc,InventoryFrame.glass(w,h));
        start=Util.getMillis();
        closing=this;
    }

    static boolean hidesHands(Minecraft mc) {
        return mc.screen instanceof LoadoutScreen screen && screen.hasTablet()
                || mc.screen==null && closing!=null;
    }

    static void clearClosing() {
        if(closing==null) return;
        if(closing.displayTexture!=0) TextureUtil.releaseTextureId(closing.displayTexture);
        closing=null;
    }

    // Also run from the client tick: the HUD can be hidden, or rendering interrupted by a disconnect.
    static void expire(Minecraft mc) {
        if(closing==null) return;
        float duration=closing.liftTime<SETTLED?closing.liftTime:STOWED;
        if(mc.screen!=null || mc.player==null || !mc.player.isAlive() || mc.player.isSpectator()
                || mc.getOverlay()!=null || closing.elapsed()>=duration) clearClosing();
    }

    static void drawClosing(GuiGraphics g) {
        expire(Minecraft.getInstance());
        if(closing==null) return;
        // If interrupted mid-lift, reverse from the last displayed position.
        boolean reverse=closing.liftTime<SETTLED;
        float t=reverse?closing.liftTime-closing.elapsed():closing.elapsed();
        closing.draw(g,g.guiWidth(),g.guiHeight(),reverse,t);
    }

    private void draw(GuiGraphics g,int w,int h,boolean lifting,float t) {
        var player=Minecraft.getInstance().player;
        if(player==null) return;
        boolean mirror=player.getMainArm()==HumanoidArm.LEFT;
        var keys=lifting?LIFT:LOWER;
        float y=MotionCurve.value(keys,1,t)*h;
        float size=MotionCurve.value(keys,2,t);
        float heightScale=MotionCurve.value(keys,3,t);
        float roll=MotionCurve.value(keys,4,t);
        float dim=lifting?MotionCurve.ease(t,0,SETTLED):1-MotionCurve.ease(t,0,STOWED);
        g.fillGradient(0,0,w,h,0x101010|(Math.round(192*dim)<<24),0x101010|(Math.round(208*dim)<<24));

        var pose=g.pose();
        pose.pushPose();
        try {
            // A flat projection keeps every point on a layer at the same depth. Tilting
            // coplanar GUI quads in 3D caused the housing to flicker through the glass.
            pose.translate(w*.5F,y,600);
            pose.mulPose(Axis.ZP.rotationDegrees(mirror?-roll:roll));
            pose.scale(size,size*heightScale,1);
            pose.translate(-w*.5F,-h*.5F,0);
            InventoryFrame.drawHousing(g,w,h);
            var glass=InventoryFrame.glass(w,h);
            float off=displayTexture==0?1:MotionCurve.ease(t,.095F,.235F);
            pose.translate(0,0,2);
            if(off<1) drawDisplay(g,glass);
            pose.translate(0,0,2);
            shade(g,glass,off);
            g.flush();
            if(!player.isInvisible() && size<1) drawGrip(g,player,mirror,w,h,size);
        } finally {
            pose.popPose();
        }
    }

    private static void drawGrip(GuiGraphics g,LocalPlayer player,
                                 boolean mirror,int w,int h,float size) {
        // Grip points live in the tablet's own coordinates. The supporting hand sits
        // slightly higher. As the tablet approaches, the wrists pass the sides of the view.
        float across=Math.max(1.25F*h,.88F*w);
        float unit=1.25F*h;
        float edge=.497F*w/across+.012F+.13F*MotionCurve.ease(size,.72F,1);
        var support=new Vector3f(-edge,.30F,-.34F);
        var main=new Vector3f(edge,.19F,-.34F);
        var pose=g.pose();
        pose.pushPose();
        try {
            pose.translate(w*.5F,h*.68F,120+unit*.34F);
            pose.scale(across,-unit,unit);
            Lighting.setupForEntityInInventory();
            RenderSystem.enableDepthTest();
            Ai2FirstPersonRenderer.renderArms(pose,g.bufferSource(),LightTexture.FULL_BRIGHT,player,true,
                    support,main,mirror,"slim".equals(player.getModelName()),Ai2FirstPersonRenderer.bindings(player));
            g.flush();
        } finally {
            pose.popPose();
            Lighting.setupFor3DItems();
        }
    }

    private static void shade(GuiGraphics g,InventoryFrame.Bounds b,float amount) {
        int alpha=Math.round(amount*255);
        if(alpha>0) g.fill(b.left(),b.top(),b.right(),b.bottom(),(alpha<<24)|0x05080B);
    }

    /** Copy just the lit glass once, GPU to GPU, before the menu is removed. */
    private static int copyDisplay(Minecraft mc,InventoryFrame.Bounds b) {
        var target=mc.getMainRenderTarget();
        double scale=mc.getWindow().getGuiScale();
        int x=(int)Math.round(b.left()*scale),y=target.viewHeight-(int)Math.round(b.bottom()*scale);
        int w=(int)Math.round(b.width()*scale),h=(int)Math.round(b.height()*scale);
        if(x<0 || y<0 || x+w>target.viewWidth || y+h>target.viewHeight) return 0;
        int previous=GlStateManager._getInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        int bound=GlStateManager._getInteger(GL11.GL_TEXTURE_BINDING_2D);
        int id=TextureUtil.generateTextureId();
        try {
            TextureUtil.prepareImage(id,w,h);
            RenderSystem.texParameter(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MIN_FILTER,GL11.GL_LINEAR);
            RenderSystem.texParameter(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MAG_FILTER,GL11.GL_LINEAR);
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,target.frameBufferId);
            GlStateManager._glCopyTexSubImage2D(GL11.GL_TEXTURE_2D,0,0,0,x,y,w,h);
            return id;
        } catch(RuntimeException failure) {
            TextureUtil.releaseTextureId(id);
            com.mojang.logging.LogUtils.getLogger().warn("Closing inventory with a dark tablet display",failure);
            return 0;
        } finally {
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,previous);
            RenderSystem.bindTexture(bound);
        }
    }

    private void drawDisplay(GuiGraphics g,InventoryFrame.Bounds b) {
        g.flush();
        int previous=RenderSystem.getShaderTexture(0);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0,displayTexture);
        try {
            var matrix=g.pose().last().pose();
            var buffer=Tesselator.getInstance().getBuilder();
            buffer.begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_TEX);
            buffer.vertex(matrix,b.left(),b.top(),0).uv(0,1).endVertex();
            buffer.vertex(matrix,b.left(),b.bottom(),0).uv(0,0).endVertex();
            buffer.vertex(matrix,b.right(),b.bottom(),0).uv(1,0).endVertex();
            buffer.vertex(matrix,b.right(),b.top(),0).uv(1,1).endVertex();
            BufferUploader.drawWithShader(buffer.end());
        } finally {
            RenderSystem.setShaderTexture(0,previous);
        }
    }
}
