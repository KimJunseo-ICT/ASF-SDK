package com.minecrafteft.client;

import com.minecrafteft.MinecraftEFTMod;
import com.minecrafteft.status.StatusProvider;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

@Mod.EventBusSubscriber(modid = MinecraftEFTMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class TunnelVisionOverlay {
    private static final int SEGMENTS = 64;
    private static final int FADE_BANDS = 12;
    private static final float PULSE_TICKS = 80F;
    private static final float DARK_RADIUS = 1.10F;
    private static final float OUTER_RADIUS = 1.50F;

    private TunnelVisionOverlay() { }

    @SubscribeEvent
    public static void register(RegisterGuiOverlaysEvent event) {
        event.registerBelowAll("tunnel_vision", (gui, graphics, partialTick, width, height) -> {
            var player = Minecraft.getInstance().player;
            if (player == null || !player.isAlive()) return;
            var state = StatusProvider.of(player);
            if (state != null && state.tunnelVisionTicks() > 0) {
                float partial = Mth.clamp(partialTick, 0F, 1F);
                render(graphics, width, height, state.tunnelVisionAge() + partial, state.tunnelVisionTicks() - partial);
            }
        });
    }

    private static void render(GuiGraphics graphics, int width, int height, float elapsed, float remaining) {
        float fade = smoothStep(elapsed / 12F) * smoothStep(remaining / 16F);
        if (fade <= 0F) return;

        float pulse = (1F - Mth.cos(elapsed * Mth.TWO_PI / PULSE_TICKS)) * .5F;
        // Radius is measured in fractions of the two screen half-axes. Even at peak
        // darkness the central 27% of the width and height stays fully transparent.
        float clearRadius = Mth.lerp(pulse, .55F, .27F);
        float opacity = fade * Mth.lerp(pulse, .67F, .96F);

        graphics.flush();
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        try {
            var builder = Tesselator.getInstance().getBuilder();
            builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            var pose = graphics.pose().last().pose();
            float centerX = width / 2F;
            float centerY = height / 2F;
            for (int band = 0; band <= FADE_BANDS; band++) {
                float start = band / (float) FADE_BANDS;
                float end = Math.min(1F, (band + 1F) / FADE_BANDS);
                float inner = Mth.lerp(start, clearRadius, DARK_RADIUS);
                float outer = band == FADE_BANDS ? OUTER_RADIUS : Mth.lerp(end, clearRadius, DARK_RADIUS);
                int innerAlpha = Math.round(255F * opacity * smoothStep(start));
                int outerAlpha = Math.round(255F * opacity * smoothStep(end));
                for (int segment = 0; segment < SEGMENTS; segment++) {
                    float angle = Mth.TWO_PI * segment / SEGMENTS;
                    float next = Mth.TWO_PI * ((segment + 1) % SEGMENTS) / SEGMENTS;
                    float x = Mth.cos(angle) * centerX;
                    float y = Mth.sin(angle) * centerY;
                    float nextX = Mth.cos(next) * centerX;
                    float nextY = Mth.sin(next) * centerY;
                    vertex(builder, pose, centerX + x * inner, centerY + y * inner, innerAlpha);
                    vertex(builder, pose, centerX + nextX * inner, centerY + nextY * inner, innerAlpha);
                    vertex(builder, pose, centerX + nextX * outer, centerY + nextY * outer, outerAlpha);
                    vertex(builder, pose, centerX + x * outer, centerY + y * outer, outerAlpha);
                }
            }
            BufferUploader.drawWithShader(builder.end());
        } finally {
            RenderSystem.disableBlend();
            RenderSystem.enableDepthTest();
        }
    }

    private static float smoothStep(float value) {
        float t = Mth.clamp(value, 0F, 1F);
        return t * t * (3F - 2F * t);
    }

    private static void vertex(BufferBuilder builder, Matrix4f pose, float x, float y, int alpha) {
        builder.vertex(pose, x, y, 0).color(0, 0, 0, alpha).endVertex();
    }
}
