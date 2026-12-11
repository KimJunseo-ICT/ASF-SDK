package com.minecrafteft.client;

import com.minecrafteft.block.SecureContainerBlock;
import com.minecrafteft.block.SecureContainerBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** Placed secure container: the model's front (+Z) turned to the block's facing. */
public final class SecureContainerRenderer implements BlockEntityRenderer<SecureContainerBlockEntity> {
    public SecureContainerRenderer(BlockEntityRendererProvider.Context context) { }
    @Override public void render(SecureContainerBlockEntity entity,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay) {
        float angle=switch(entity.getBlockState().getValue(SecureContainerBlock.FACING)) {
            case NORTH -> 180; case EAST -> 90; case WEST -> -90; default -> 0;
        };
        pose.pushPose();
        pose.translate(.5,0,.5);
        pose.mulPose(Axis.YP.rotationDegrees(angle));
        SecureContainerModel.render(pose,buffers,light);
        pose.popPose();
    }
}
