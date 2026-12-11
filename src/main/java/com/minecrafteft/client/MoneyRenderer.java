package com.minecrafteft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Banknote bundle item ({@link MoneyShape}); the item JSON display angles it like a loot icon. */
public final class MoneyRenderer extends BlockEntityWithoutLevelRenderer {
    private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("minecrafteft","textures/item/money_atlas.png");
    private static MoneyRenderer instance;
    private MoneyRenderer() { super(Minecraft.getInstance().getBlockEntityRenderDispatcher(),Minecraft.getInstance().getEntityModels()); }
    public static MoneyRenderer instance() { if(instance==null) instance=new MoneyRenderer(); return instance; }
    @Override public void renderByItem(ItemStack stack,ItemDisplayContext context,PoseStack pose,MultiBufferSource buffers,int light,int overlay) {
        pose.pushPose();
        pose.translate(.5,.5,.5);
        // About .9 of a slot tall in the GUI.
        float s=context==ItemDisplayContext.GUI?1.55F:1.2F;
        pose.scale(s,s,s);
        Ai2CaseModel.draw(pose,buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)),MoneyShape.mesh(),light);
        pose.popPose();
    }
}
