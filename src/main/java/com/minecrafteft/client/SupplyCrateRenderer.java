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
            if(mc.level.getBlockEntity(pos) instanceof SupplyCrateEntity crate && crate.inReach(mc.player))
                g.drawCenteredString(mc.font,net.minecraft.network.chat.Component.translatable("farming.minecrafteft.interact"),w/2,h/2+12,0xFFE1EBE6);
        });
    }
    @Override public void render(SupplyCrateEntity crate,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay) {
        var mc=Minecraft.getInstance();var state=crate.getBlockState();
        var renderer=mc.getBlockRenderer().getModelRenderer();
        var vertex=buffers.getBuffer(Sheets.cutoutBlockSheet());
        pose.pushPose();
        pose.translate(.5,0,.5);
        float angle=switch(state.getValue(CaseStructureBlock.FACING)) {case EAST->-90;case SOUTH->180;case WEST->90;default->0;};
        pose.mulPose(Axis.YP.rotationDegrees(angle));pose.translate(-.5,0,-.5);
        renderer.renderModel(pose.last(),vertex,state,mc.getModelManager().getModel(BODY),1,1,1,light,overlay);
        pose.translate(0,16.0/16,24.5/16);
        pose.mulPose(Axis.XP.rotationDegrees(103*crate.lid(partial)));
        pose.translate(0,-16.0/16,-24.5/16);
        renderer.renderModel(pose.last(),vertex,state,mc.getModelManager().getModel(LID),1,1,1,light,overlay);
        pose.popPose();
    }
}
