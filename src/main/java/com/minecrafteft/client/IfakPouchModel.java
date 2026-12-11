package com.minecrafteft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws the IFAK pouch from {@link IfakPouchShape} in item and first-person views.
 * <ul>
 * <li>{@link #kit} zipped pouch for inventory, ground and held views;</li>
 * <li>{@link #render} the whole kit for an opening amount (0 zipped, 1 lid folded open);</li>
 * <li>{@link #part} one part at its own origin, for motions that move a part on their own
 * (for example a tool pulled out of the kit: draw it with {@code IfakPouchShape.stowed(tool)} first).</li>
 * </ul>
 */
public final class IfakPouchModel {
    private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("minecrafteft","textures/item/ifak_pouch_atlas.png");

    private IfakPouchModel() {}

    public static void kit(PoseStack p,MultiBufferSource buffers,int light) {render(p,buffers,light,0);}

    public static void render(PoseStack p,MultiBufferSource buffers,int light,float open) {
        var v=buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        for(var placed:IfakPouchShape.layout(open)) {
            p.pushPose();
            p.mulPoseMatrix(placed.transform());
            p.last().normal().mul(new org.joml.Matrix3f(placed.transform()));
            draw(p,v,IfakPouchShape.mesh(placed.part()),light);
            p.popPose();
        }
    }

    public static void part(PoseStack p,MultiBufferSource buffers,int light,IfakPouchShape.Part part) {
        draw(p,buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)),IfakPouchShape.mesh(part),light);
    }

    private static void draw(PoseStack p,VertexConsumer consumer,float[] mesh,int light) {
        var pose=p.last();
        for(int i=0;i<mesh.length;i+=8)
            consumer.vertex(pose.pose(),mesh[i],mesh[i+1],mesh[i+2]).color(255,255,255,255)
                    .uv(mesh[i+3],mesh[i+4]).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                    .normal(pose.normal(),mesh[i+5],mesh[i+6],mesh[i+7]).endVertex();
    }
}
