package com.minecrafteft.client;

import com.minecrafteft.MinecraftEFTMod;
import com.minecrafteft.block.CaseStructureBlock;
import com.minecrafteft.block.WeaponCasePartBlock;
import com.minecrafteft.farming.SupplyCrateEntity;
import com.minecrafteft.registry.ModContent;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=MinecraftEFTMod.MOD_ID,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class SupplyCrateRenderer implements BlockEntityRenderer<SupplyCrateEntity> {
    private static final ResourceLocation BODY=ResourceLocation.fromNamespaceAndPath("minecrafteft","block/supply_crate_body");
    private static final ResourceLocation LID=ResourceLocation.fromNamespaceAndPath("minecrafteft","block/supply_crate_lid");
    public SupplyCrateRenderer(BlockEntityRendererProvider.Context ctx) { }
    @SubscribeEvent public static void registerSupplyCrateModels(ModelEvent.RegisterAdditional event) {
        event.register(BODY);event.register(LID);
    }
    @SubscribeEvent public static void registerSupplyCrateRenderer(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModContent.SUPPLY_CRATE_ENTITY.get(),SupplyCrateRenderer::new);
    }
    @SubscribeEvent public static void registerSupplyCrateOverlay(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("supply_crate_interaction",(gui,g,partial,w,h)->{
            var mc=Minecraft.getInstance();
            if(mc.player==null || mc.player.isSpectator() || mc.screen!=null || mc.options.hideGui
                    || !(mc.hitResult instanceof BlockHitResult hit) || hit.getType()!=net.minecraft.world.phys.HitResult.Type.BLOCK) return;
            var pos=hit.getBlockPos();var state=mc.level.getBlockState(pos);
            if(state.getBlock() instanceof WeaponCasePartBlock) pos=WeaponCasePartBlock.anchor(pos,state);
            if(state.getBlock() instanceof com.minecrafteft.farming.DrawerPartBlock) {
                var base=com.minecrafteft.farming.DrawerPartBlock.base(mc.level,pos);
                if(base!=null) pos=base;
            }
            var root=mc.level.getBlockState(pos);var face=hit.getDirection();
            var be=mc.level.getBlockEntity(pos);
            // Only on the faces that open the container (crate top and front, drawer front, LootBoxBlock.interactive).
            boolean reach=be instanceof SupplyCrateEntity crate && com.minecrafteft.farming.SupplyCrateBlock.interactive(root,face) && crate.inReach(mc.player)
                    || be instanceof com.minecrafteft.farming.DrawerEntity drawer && com.minecrafteft.farming.DrawerBlock.interactive(root,face) && drawer.inReach(mc.player)
                    || be instanceof com.minecrafteft.farming.LootBoxEntity box && com.minecrafteft.farming.LootBoxBlock.interactive(root,face) && box.inReach(mc.player);
            if(reach) {
                g.pose().pushPose();
                g.pose().translate(w/2F,h/2F+12,0);g.pose().scale(.7F,.7F,1);
                g.drawCenteredString(mc.font,net.minecraft.network.chat.Component.translatable("farming.minecrafteft.interact"),0,0,0xFFE1EBE6);
                g.pose().popPose();
            }
        });
    }
    private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("minecrafteft","textures/block/supply_crate_atlas.png");
    @Override public void render(SupplyCrateEntity crate,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay) {
        var state=crate.getBlockState();
        pose.pushPose();
        pose.translate(.5,0,.5);
        float angle=switch(state.getValue(CaseStructureBlock.FACING)) {case EAST->-90;case SOUTH->180;case WEST->90;default->0;};
        pose.mulPose(Axis.YP.rotationDegrees(angle));pose.translate(-.5,0,-.5);
        // Centred on the root cell along X, 1.56 deep from the front edge (same footprint as before).
        pose.translate(.5,0,.80);
        draw(pose,buffers,crate.lid(partial),light,marking(state.getBlock()));
        pose.popPose();
    }
    /** Crate in its own frame (origin bottom centre, -Z front), lid opened by {@code lid} 0..1. */
    static void draw(PoseStack pose,MultiBufferSource buffers,float lid,int light,com.minecrafteft.farming.CrateMarking marking) {
        var v=buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        Ai2CaseModel.draw(pose,v,SupplyCrateShape.base(),light);
        pose.pushPose();
        pose.translate(0,SupplyCrateShape.SEAM,SupplyCrateShape.HINGE_Z);
        pose.mulPose(Axis.XP.rotationDegrees(103*lid));
        pose.translate(0,-SupplyCrateShape.SEAM,-SupplyCrateShape.HINGE_Z);
        Ai2CaseModel.draw(pose,v,SupplyCrateShape.lid(),light);
        pose.popPose();
        // Last: asking for the decal's buffer can close the crate batch, so nothing may be written to v after this.
        if(!marking.texture().isEmpty()) marking(pose,buffers,marking.texture(),light);
    }
    static com.minecrafteft.farming.CrateMarking marking(net.minecraft.world.level.block.Block block) {
        return block instanceof com.minecrafteft.farming.SupplyCrateBlock crate?crate.marking():com.minecrafteft.farming.CrateMarking.NONE;
    }
    /** Stencil decal on the viewer's right front panel (between the -X end stile and the stile at x=-.44). */
    private static void marking(PoseStack pose,MultiBufferSource buffers,String texture,int light) {
        var v=buffers.getBuffer(RenderType.entityCutoutNoCull(ResourceLocation.fromNamespaceAndPath(
                "minecrafteft","textures/block/markings/"+texture+".png")));
        float z=-SupplyCrateShape.DEPTH/2-.004F,left=-.52F,right=-1.18F,top=.74F,bottom=top-(left-right)*.75F;
        var m=pose.last();
        decal(m,v,left,bottom,z,0,1,light);
        decal(m,v,right,bottom,z,1,1,light);
        decal(m,v,right,top,z,1,0,light);
        decal(m,v,left,top,z,0,0,light);
    }
    private static void decal(PoseStack.Pose m,com.mojang.blaze3d.vertex.VertexConsumer v,float x,float y,float z,float u,float t,int light) {
        v.vertex(m.pose(),x,y,z).color(255,255,255,255).uv(u,t).overlayCoords(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
                .uv2(light).normal(m.normal(),0,0,-1).endVertex();
    }
    @Override public boolean shouldRenderOffScreen(SupplyCrateEntity crate) { return true; }

    /** Held, dropped and inventory crate. */
    public static final class Item extends BlockEntityWithoutLevelRenderer {
        private static Item instance;
        private Item() { super(Minecraft.getInstance().getBlockEntityRenderDispatcher(),Minecraft.getInstance().getEntityModels()); }
        public static Item instance() { if(instance==null) instance=new Item(); return instance; }
        @Override public void renderByItem(net.minecraft.world.item.ItemStack stack,net.minecraft.world.item.ItemDisplayContext context,
                                           PoseStack pose,MultiBufferSource buffers,int light,int overlay) {
            pose.pushPose();
            pose.translate(.5,.29,.5);
            pose.scale(.36F,.36F,.36F);
            draw(pose,buffers,0,light,marking(net.minecraft.world.level.block.Block.byItem(stack.getItem())));
            pose.popPose();
        }
    }
}
