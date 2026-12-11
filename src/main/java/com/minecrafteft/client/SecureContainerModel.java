package com.minecrafteft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/** Draws the secure container from {@link SecureContainerShape}: origin at the bottom centre, front toward +Z. */
public final class SecureContainerModel {
    private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("minecrafteft","textures/item/secure_container_atlas.png");
    private SecureContainerModel() {}

    public static void render(PoseStack p,MultiBufferSource buffers,int light) {
        Ai2CaseModel.draw(p,buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)),SecureContainerShape.mesh(),light);
    }
}
