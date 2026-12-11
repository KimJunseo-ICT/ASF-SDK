package com.minecrafteft.client;

import com.minecrafteft.MinecraftEFTMod;
import com.minecrafteft.farming.LootBoxBlock;
import com.minecrafteft.farming.LootBoxEntity;
import com.minecrafteft.farming.LootBoxKind;
import com.minecrafteft.registry.ModContent;
import com.mojang.blaze3d.vertex.PoseStack;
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

/**
 * Draws the single-block loot boxes. While looted the safe door stands ajar at {@link #SAFE_AJAR} degrees (swinging
 * left to right on its right-hand hinges), the toolbox lid at {@link ToolboxShape#ANGLE} and the ammo box lid at
 * {@link AmmoBoxShape#ANGLE}.
 */
@Mod.EventBusSubscriber(modid=MinecraftEFTMod.MOD_ID,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class LootBoxRenderer implements BlockEntityRenderer<LootBoxEntity> {
    static final float SAFE_AJAR=30;
    private static final ResourceLocation SAFE=texture("safe_atlas"),TOOLBOX=texture("toolbox_atlas"),AMMO_BOX=texture("ammo_box_atlas");
    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath("minecrafteft","textures/block/"+name+".png");
    }
    public LootBoxRenderer(BlockEntityRendererProvider.Context ctx) { }
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModContent.LOOT_BOX_ENTITY.get(),LootBoxRenderer::new);
    }
    @Override public void render(LootBoxEntity box,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay) {
        float angle=switch(box.getBlockState().getValue(LootBoxBlock.FACING)) {case EAST->-90;case SOUTH->180;case WEST->90;default->0;};
        pose.pushPose();
        pose.translate(.5,0,.5);
        pose.mulPose(Axis.YP.rotationDegrees(angle));
        float t=box.open(partial);
        draw(box.kind(),pose,buffers,1-(1-t)*(1-t),light);
        pose.popPose();
    }
    /** One box in its own frame (origin bottom centre, -Z front), opened {@code open} 0..1 of its looting angle. */
    static void draw(LootBoxKind kind,PoseStack pose,MultiBufferSource buffers,float open,int light) {
        switch(kind) {
            case SAFE->{
                var v=buffers.getBuffer(RenderType.entityCutoutNoCull(SAFE));
                Ai2CaseModel.draw(pose,v,SafeShape.carcass(),light);
                pose.pushPose();
                pose.translate(SafeShape.HINGE_X,0,SafeShape.HINGE_Z);
                pose.mulPose(Axis.YP.rotationDegrees(SAFE_AJAR*open));
                pose.translate(-SafeShape.HINGE_X,0,-SafeShape.HINGE_Z);
                Ai2CaseModel.draw(pose,v,SafeShape.door(),light);
                Ai2CaseModel.draw(pose,v,SafeShape.hardware(),light);
                pose.popPose();
            }
            case TOOLBOX->lidded(pose,buffers.getBuffer(RenderType.entityCutoutNoCull(TOOLBOX)),ToolboxShape.base(),ToolboxShape.lid(),
                    ToolboxShape.SEAM,ToolboxShape.HINGE_Z,ToolboxShape.ANGLE*open,light);
            case AMMO_BOX->lidded(pose,buffers.getBuffer(RenderType.entityCutoutNoCull(AMMO_BOX)),AmmoBoxShape.base(),AmmoBoxShape.lid(),
                    AmmoBoxShape.SEAM,AmmoBoxShape.HINGE_Z,AmmoBoxShape.ANGLE*open,light);
        }
    }
    private static void lidded(PoseStack pose,com.mojang.blaze3d.vertex.VertexConsumer v,float[] base,float[] lid,
                               float seam,float hingeZ,float degrees,int light) {
        Ai2CaseModel.draw(pose,v,base,light);
        pose.pushPose();
        pose.translate(0,seam,hingeZ);
        pose.mulPose(Axis.XP.rotationDegrees(degrees));
        pose.translate(0,-seam,-hingeZ);
        Ai2CaseModel.draw(pose,v,lid,light);
        pose.popPose();
    }
    @Override public boolean shouldRenderOffScreen(LootBoxEntity box) { return true; }

    /** Held, dropped and inventory box, closed. Low boxes are lifted towards the middle of the item frame. */
    public static final class Item extends BlockEntityWithoutLevelRenderer {
        private static Item instance;
        private Item() { super(Minecraft.getInstance().getBlockEntityRenderDispatcher(),Minecraft.getInstance().getEntityModels()); }
        public static Item instance() { if(instance==null) instance=new Item(); return instance; }
        @Override public void renderByItem(ItemStack stack,ItemDisplayContext context,PoseStack pose,MultiBufferSource buffers,int light,int overlay) {
            if(!(net.minecraft.world.level.block.Block.byItem(stack.getItem()) instanceof LootBoxBlock block)) return;
            var kind=block.kind();
            pose.pushPose();
            pose.translate(.5,(1-kind.top)/2,.5);
            draw(kind,pose,buffers,0,light);
            pose.popPose();
        }
    }
}
