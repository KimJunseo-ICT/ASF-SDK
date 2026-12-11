package com.minecrafteft.client;

import com.minecrafteft.medical.InjectorItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import java.util.EnumMap;

/**
 * Draws any injector from the shared {@link InjectorShape}; each kind only swaps its atlas
 * ({@code textures/item/injector/<kind>.png}). Origin is the pen's centre, needle and cap toward +Y.
 */
public final class InjectorModel {
    private static final EnumMap<InjectorItem.Kind,ResourceLocation> TEXTURES=new EnumMap<>(InjectorItem.Kind.class);
    static {
        for(var kind:InjectorItem.Kind.values()) TEXTURES.put(kind,ResourceLocation.fromNamespaceAndPath("minecrafteft",
                "textures/item/injector/"+kind.name().toLowerCase(java.util.Locale.ROOT)+".png"));
    }
    private InjectorModel() {}

    /** Capped pen, as in the inventory. */
    public static void closed(PoseStack p,MultiBufferSource buffers,int light,InjectorItem.Kind kind) {render(p,buffers,light,kind,true,true);}

    /** {@code body} the open pen (dial, body, needle), {@code cap} the cap; both together make the closed pen. */
    public static void render(PoseStack p,MultiBufferSource buffers,int light,InjectorItem.Kind kind,boolean body,boolean cap) {
        var v=buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURES.get(kind)));
        if(body) Ai2CaseModel.draw(p,v,InjectorShape.body(),light);
        if(cap) Ai2CaseModel.draw(p,v,InjectorShape.cap(),light);
    }
}
