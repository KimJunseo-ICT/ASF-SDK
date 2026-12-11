package com.minecrafteft.client;

import com.minecrafteft.MinecraftEFTMod;
import com.minecrafteft.farming.DrawerBlock;
import com.minecrafteft.farming.DrawerEntity;
import com.minecrafteft.registry.ModContent;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Draws a drawer stack: each unit's shell, its sliding drawer, and the top trim on the highest unit. */
@Mod.EventBusSubscriber(modid=MinecraftEFTMod.MOD_ID,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class DrawerRenderer implements BlockEntityRenderer<DrawerEntity> {
    private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("minecrafteft","textures/block/drawer_atlas.png");
    public DrawerRenderer(BlockEntityRendererProvider.Context ctx) { }
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModContent.DRAWER_ENTITY.get(),DrawerRenderer::new);
    }
    @Override public void render(DrawerEntity drawer,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay) {
        var state=drawer.getBlockState();
        float angle=switch(state.getValue(DrawerBlock.FACING)) {case EAST->-90;case SOUTH->180;case WEST->90;default->0;};
        var v=buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        int count=state.getValue(DrawerBlock.COUNT);
        pose.pushPose();
        pose.translate(.5,0,.5);
        pose.mulPose(Axis.YP.rotationDegrees(angle));
        for(int k=0;k<count;k++) {
            pose.pushPose();
            pose.translate(0,k*DrawerBlock.UNIT,0);
            unit(pose,v,drawer.slide(k,partial),k==count-1,light);
            pose.popPose();
        }
        pose.popPose();
    }
    static void unit(PoseStack pose,VertexConsumer v,float slide,boolean top,int light) {
        Ai2CaseModel.draw(pose,v,DrawerShape.carcass(),light);
        if(top) Ai2CaseModel.draw(pose,v,DrawerShape.cap(),light);
        pose.pushPose();
        // Ease out so the drawer glides to a stop.
        float t=1-(1-slide)*(1-slide);
        pose.translate(0,0,-DrawerShape.TRAVEL*t);
        Ai2CaseModel.draw(pose,v,DrawerShape.drawer(),light);
        pose.popPose();
    }
    @Override public boolean shouldRenderOffScreen(DrawerEntity drawer) { return true; }

    /** Held, dropped and inventory drawer: one closed unit. */
    public static final class Item extends BlockEntityWithoutLevelRenderer {
        private static Item instance;
        private Item() { super(Minecraft.getInstance().getBlockEntityRenderDispatcher(),Minecraft.getInstance().getEntityModels()); }
        public static Item instance() { if(instance==null) instance=new Item(); return instance; }
        @Override public void renderByItem(ItemStack stack,ItemDisplayContext context,PoseStack pose,MultiBufferSource buffers,int light,int overlay) {
            pose.pushPose();
            pose.translate(.5,.26,.5);
            unit(pose,buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)),0,true,light);
            pose.popPose();
        }
    }
}
