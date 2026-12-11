package com.minecrafteft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Small disposable syringe from the Salewa kit, in the same pixel style as the bag (finer texel grid).
 * Lies along X with the needle towards -X; the origin is the middle of the barrel.
 * Separate parts for a later motion: the {@link Part#BODY} (barrel, finger flange, hub, needle),
 * the {@link Part#PLUNGER} (slides -X by up to {@link #STROKE} when pressed) and the red needle
 * {@link Part#CAP} (pulled off along -X before injecting).
 */
final class SalewaSyringeModel {
    private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("minecrafteft","textures/item/salewa_atlas.png");
    static final float PIXEL=.002F,STROKE=.018F,NEEDLE_TIP=-.060F;

    enum Part {BODY,PLUNGER,CAP}

    static final SalewaKitModel.Material BARREL=new SalewaKitModel.Material(new int[]{32,100,32,8},new int[]{32,100,32,8},
            new int[]{64,100,8,8},new int[]{32,100,32,8},Float.NaN);
    static final SalewaKitModel.Material ROD=uniform(new int[]{72,100,16,8});
    static final SalewaKitModel.Material CAP=uniform(new int[]{88,100,16,8});
    static final SalewaKitModel.Material NEEDLE=uniform(new int[]{32,108,16,4});
    static final SalewaKitModel.Material HUB=uniform(new int[]{48,108,16,8});
    private static SalewaKitModel.Material uniform(int[] r) {return new SalewaKitModel.Material(r,r,r,r,Float.NaN);}

    private static float[][] parts;

    private SalewaSyringeModel() {}

    /**
     * @param capOff 0 capped, 1 cap pulled {@code .05} clear of the needle (hidden once fully off)
     * @param pressed 0 plunger drawn, 1 pushed through the stroke
     */
    static void render(PoseStack p,MultiBufferSource buffers,int light,float capOff,float pressed) {
        if(parts==null) parts=build();
        var v=buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        draw(p,v,Part.BODY,light);
        p.pushPose();
        p.translate(-STROKE*Math.max(0,Math.min(1,pressed)),0,0);
        draw(p,v,Part.PLUNGER,light);
        p.popPose();
        if(capOff<1) {
            p.pushPose();
            p.translate(-.05F*Math.max(0,capOff),0,0);
            draw(p,v,Part.CAP,light);
            p.popPose();
        }
    }

    static void looseCap(PoseStack p,MultiBufferSource buffers,int light) {
        p.translate(.047F,0,0);
        draw(p,buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)),Part.CAP,light);
    }

    private static void draw(PoseStack p,VertexConsumer consumer,Part part,int light) {
        float[] mesh=parts[part.ordinal()];
        var pose=p.last();
        for(int i=0;i<mesh.length;i+=8)
            consumer.vertex(pose.pose(),mesh[i],mesh[i+1],mesh[i+2]).color(255,255,255,255)
                    .uv(mesh[i+3],mesh[i+4]).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                    .normal(pose.normal(),mesh[i+5],mesh[i+6],mesh[i+7]).endVertex();
    }

    static float[][] build() {
        var out=new float[Part.values().length][];
        var body=mesh();
        body.octagonX(NEEDLE,NEEDLE_TIP,-.036F,0,0,.0008F);
        body.octagonX(HUB,-.037F,-.029F,0,0,.0032F);
        body.octagonX(BARREL,-.030F,.028F,0,0,.0058F);
        // Finger flange: a flat oval plate across the barrel end.
        body.chamfered(HUB,.026F,-.0125F,-.0045F,.0305F,.0125F,.0045F,.0018F);
        out[Part.BODY.ordinal()]=body.finish();

        var plunger=mesh();
        // Cross-section rod and the round thumb press.
        plunger.chamfered(ROD,.028F,-.0036F,-.0011F,.049F,.0036F,.0011F,.0004F);
        plunger.chamfered(ROD,.028F,-.0011F,-.0036F,.049F,.0011F,.0036F,.0004F);
        plunger.octagonX(ROD,.048F,.0515F,0,0,.0076F);
        out[Part.PLUNGER.ordinal()]=plunger.finish();

        var cap=mesh();
        // Long tapered needle cover with a wider collar gripping the hub.
        cap.octagonX(CAP,-.064F,-.040F,0,0,.0031F);
        cap.octagonX(CAP,-.041F,-.030F,0,0,.0040F);
        out[Part.CAP.ordinal()]=cap.finish();
        return out;
    }
    private static SalewaKitModel.Mesh mesh() {
        var m=new SalewaKitModel.Mesh();
        m.pixel=PIXEL;
        return m;
    }
}
