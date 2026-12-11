package com.minecrafteft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * Car kit and the three tools used by the first-person performance.
 * <ul>
 * <li>{@link #kit} closed pouch; {@link #render} the pouch for an opening amount (0 closed, 1 open), every
 * tool stowed; {@link #render(PoseStack, MultiBufferSource, int, float, boolean, boolean, boolean)} the same
 * with chosen tools left out (the ones a motion has taken out and draws itself);</li>
 * <li>{@link #syringe} the syringe alone (barrel origin, needle to -X) with plunger press and cap distance;</li>
 * <li>{@link #bandage} the gauze roll alone; {@link #pills} the carton with its blister slid out;</li>
 * <li>{@link #part} any single part at its own origin.</li>
 * </ul>
 */
public final class CarKitModel {
    private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("minecrafteft","textures/item/car_kit_atlas.png");

    private CarKitModel() {}

    static void performance(PoseStack p, MultiBufferSource buffers, int light, CarMotion.Pose pose,
                            CarMotion.Variant variant, boolean mirror, float radius) {
        p.pushPose();
        try {
            if (mirror) p.scale(-1,1,1);
            p.pushPose();
            SalewaKitModel.place(p,pose.bag(),1);
            boolean full = pose.tool() == null;
            render(p,buffers,light,pose.open(),full || variant != CarMotion.Variant.INJECT,
                    full || variant != CarMotion.Variant.WRAP,full || variant != CarMotion.Variant.PILLS);
            p.popPose();
            if (full) return;
            var wrap = pose.wrap();
            if (wrap != null && wrap.coverage() > .001F) {
                IfakKitModel.gauze(p,buffers,light,wrap.center(),wrap.arm(),wrap.coverage(),
                        wrap.angle(),pose.tool().position(),wrap.feeding(),radius);
            }
            p.pushPose();
            SalewaKitModel.place(p,pose.tool(),1);
            switch (variant) {
                case INJECT -> syringe(p,buffers,light,pose.press(),pose.capSlide(),pose.capSlide() < .059F);
                case WRAP -> bandage(p,buffers,light);
                case PILLS -> pills(p,buffers,light,pose.blister(),true);
            }
            p.popPose();
            if (pose.looseCap() != null) {
                SalewaKitModel.place(p,pose.looseCap(),1);
                part(p,buffers,light,CarKitShape.Part.CAP);
            }
            if (pose.pill() != null) {
                SalewaKitModel.place(p,pose.pill(),.74F);
                AnalginModel.pill(p,buffers,light);
            }
        } finally {
            p.popPose();
        }
    }

    public static void kit(PoseStack p,MultiBufferSource buffers,int light) {render(p,buffers,light,0);}

    public static void render(PoseStack p,MultiBufferSource buffers,int light,float open) {render(p,buffers,light,open,true,true,true);}

    /** Pouch for an opening amount; tools whose flag is false are left out. */
    public static void render(PoseStack p,MultiBufferSource buffers,int light,float open,boolean syringe,boolean bandage,boolean pills) {
        var v=buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        for(var placed:CarKitShape.layout(open)) {
            var part=placed.part();
            if(!syringe && (part==CarKitShape.Part.SYRINGE || part==CarKitShape.Part.PLUNGER || part==CarKitShape.Part.CAP)) continue;
            if(!bandage && part==CarKitShape.Part.BANDAGE) continue;
            if(!pills && (part==CarKitShape.Part.PILL_BOX || part==CarKitShape.Part.BLISTER)) continue;
            p.pushPose();
            p.mulPoseMatrix(placed.transform());
            Ai2CaseModel.draw(p,v,placed.mesh(),light);
            p.popPose();
        }
    }

    /** Syringe alone: {@code press} 0..1 pushes the plunger in, {@code capOff} moves the cap along -X (skip it past .08). */
    public static void syringe(PoseStack p,MultiBufferSource buffers,int light,float press,float capOff,boolean drawCap) {
        var v=buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        Ai2CaseModel.draw(p,v,CarKitShape.mesh(CarKitShape.Part.SYRINGE),light);
        p.pushPose();p.mulPoseMatrix(CarKitShape.plunger(press));Ai2CaseModel.draw(p,v,CarKitShape.mesh(CarKitShape.Part.PLUNGER),light);p.popPose();
        if(drawCap) {p.pushPose();p.mulPoseMatrix(CarKitShape.cap(capOff));Ai2CaseModel.draw(p,v,CarKitShape.mesh(CarKitShape.Part.CAP),light);p.popPose();}
    }

    public static void bandage(PoseStack p,MultiBufferSource buffers,int light) {part(p,buffers,light,CarKitShape.Part.BANDAGE);}

    /** Carton with the blister strip slid out of its +X end by {@code out} 0..1; {@code box} false draws the strip alone. */
    public static void pills(PoseStack p,MultiBufferSource buffers,int light,float out,boolean box) {
        var v=buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        if(box) Ai2CaseModel.draw(p,v,CarKitShape.mesh(CarKitShape.Part.PILL_BOX),light);
        p.pushPose();p.mulPoseMatrix(CarKitShape.blister(out));Ai2CaseModel.draw(p,v,CarKitShape.mesh(CarKitShape.Part.BLISTER),light);p.popPose();
    }

    public static void part(PoseStack p,MultiBufferSource buffers,int light,CarKitShape.Part part) {
        Ai2CaseModel.draw(p,buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)),CarKitShape.mesh(part),light);
    }
}
