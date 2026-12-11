package com.minecrafteft.client;

import com.minecrafteft.MinecraftEFTMod;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** Display the supplied colored category cards without changing their pixels or aspect ratio. */
final class CategoryArtwork {
    private CategoryArtwork() { }
    static void draw(GuiGraphics graphics,String name,int x,int y,int size) {
        var texture=ResourceLocation.fromNamespaceAndPath(MinecraftEFTMod.MOD_ID,"textures/gui/categories/guide_"+name+".png");
        boolean bag=name.equals("bag");
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();graphics.setColor(1,1,1,1);
        graphics.blit(texture,x,y,size,size,bag?416:304,bag?112:304,bag?544:416,bag?544:416,bag?1376:1024,bag?768:1024);
        RenderSystem.disableBlend();
    }
}
