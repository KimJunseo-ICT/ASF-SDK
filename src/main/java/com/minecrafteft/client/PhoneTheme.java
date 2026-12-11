package com.minecrafteft.client;

import com.minecrafteft.phone.PhoneItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import com.minecrafteft.MinecraftEFTMod;
import com.mojang.blaze3d.systems.RenderSystem;

/**
 * Colours and small decorations of the phone pages (HUD home and the apps), per phone model. The tactical phone keeps
 * its navy/mint look; the Soppo edition uses the character's colours from the reference sheets in
 * resource/Phone/SoppoPhone: near-black panels, crimson title bars with a checker underline and black hatching,
 * hot pink selection, cyan sparks for badges and online dots, cream for highlights.
 */
record PhoneTheme(boolean soppo,int page,int pattern,int status,int statusInk,int clock,int header,int headerLine,
                  int title,int text,int dim,int accent,int button,int buttonHover,int buttonText,int bar,int dark,
                  int rowSelected,int rowHover,int gold,int online,int offline,int offlineText,int badge,int badgeText,
                  int cellFrame,int cell,int label,int hint,int empty,int scroll) {
    static final PhoneTheme TACTICAL=new PhoneTheme(false,
            0xFF0E1A27,0xFF132235,0xFF132235,0xFF8FC9B2,0xFFCFE3DA,0xFF1C3A4A,0xFF4E8577,
            0xFFE3F2EC,0xFFE3F2EC,0xFF6F8C84,0xFF8FC9B2,0xFF4E8577,0xFF5F9A8B,0xFF0E1A27,0xFF132235,0xFF0A131D,
            0xFF27505A,0xFF1A3341,0xFFF2C36B,0xFF3BD25A,0xFF5B6871,0xFF9FB2BC,0xFFD83A35,0xFFFFFFFF,
            0xFF8FC9B2,0xFF16303D,0xFFCFE3DA,0xFF8FC9B2,0x40132235,0xFF1A2B3E);
    static final PhoneTheme SOPPO=new PhoneTheme(true,
            0xFF0F0C11,0xFF17121A,0xFF070608,0xFFFF6F8E,0xFFFFFFFF,0xFFB81A3A,0xFFFF6F8E,
            0xFFFFFFFF,0xFFF4ECEE,0xFF9A7A84,0xFFFF6F8E,0xFF8E1430,0xFFB51F40,0xFF16070C,0xFF070608,0xFF0A0709,
            0xFF4A1424,0xFF2A1219,0xFFF2D27A,0xFF46D8E6,0xFF5E4A50,0xFFA8939A,0xFF46D8E6,0xFF07161A,
            0xFFFF6F8E,0xFF3A0F1C,0xFFF4E4E8,0xFFFF8FA6,0,0xFF2A1219);

    /** Foldable app rail: frame of the open app while the rail has the keyboard (the Soppo cyan, a sky blue on the tactical). */
    int railFocus() { return soppo?online:0xFF6FC3E8; }
    /** Theme of the phone the player carries. */
    static PhoneTheme current() { return PhoneClient.model().soppo?SOPPO:TACTICAL; }

    /** Page background; the Soppo edition adds faint scanlines. */
    void background(GuiGraphics g,int x,int y,int w,int h) {
        g.fill(x,y,x+w,y+h,page);
        if(soppo) for(int r=y+2;r<y+h;r+=3) g.fill(x,r,x+w,r+1,pattern);
    }
    /** Title bar band {@code h} tall: tactical gets a teal rule; Soppo black hatching at the right end and a checker strip. */
    void header(GuiGraphics g,int x,int y,int w,int h) {
        g.fill(x,y,x+w,y+h,header);
        if(!soppo) { g.fill(x,y+h,x+w,y+h+1,headerLine);return; }
        for(int r=0;r<h;r++) for(int k=0;k<4;k++) {
            int sx=x+w-6-k*5-(h-1-r)/2-2;
            g.fill(sx,y+r,sx+2,y+r+1,0xFF16070C);
        }
        checker(g,x,y+h,w,2,1);
    }
    /** Red/black checker strip {@code rows} cells tall. */
    void checker(GuiGraphics g,int x,int y,int w,int rows,int cell) {
        for(int r=0;r<rows;r++) for(int i=0;i*cell<w;i++)
            if((i+r)%2==0) g.fill(x+i*cell,y+r*cell,Math.min(x+w,x+(i+1)*cell),y+(r+1)*cell,header);
            else g.fill(x+i*cell,y+r*cell,Math.min(x+w,x+(i+1)*cell),y+(r+1)*cell,0xFF16070C);
    }
    /** Diagonal red/black hazard stripes. */
    void hazard(GuiGraphics g,int x,int y,int w,int h) {
        for(int r=0;r<h;r++) for(int i=-h;i<w;i++) {
            if(Math.floorMod(i+r,6)<3) continue;
            int px=x+i;
            if(px>=x && px<x+w) g.fill(px,y+r,px+1,y+r+1,0xFF6E1026);
        }
    }
    private static final ResourceLocation AR_TEAM=ResourceLocation.fromNamespaceAndPath(MinecraftEFTMod.MOD_ID,"textures/gui/phone/arteam_soppo.png");
    private static final java.util.Set<ResourceLocation> SMOOTH=new java.util.HashSet<>();
    /**
     * Whole image drawn into a w x h box with linear filtering and alpha blending: the icons and the logo are
     * stored larger than they are shown (128 px icons), and nearest sampling at uneven scales made them look smeared.
     */
    static void image(GuiGraphics g,ResourceLocation id,float x,float y,float w,float h) {
        if(SMOOTH.add(id)) Minecraft.getInstance().getTextureManager().getTexture(id).setFilter(true,false);
        RenderSystem.enableBlend();
        g.pose().pushPose();
        g.pose().translate(x,y,0);
        g.pose().scale(w/256F,h/256F,1);
        g.blit(id,0,0,0,0,256,256,256,256);
        g.pose().popPose();
        RenderSystem.disableBlend();
    }
    /** Soppo home watermark in the empty lower part of the home page (canvas units): AR Team logo, model name, star. */
    void homeWatermark(GuiGraphics g,int w,int top,int bottom) {
        if(!soppo) return;
        var font=Minecraft.getInstance().font;
        int mid=(top+bottom)/2;
        float lw=w-16,lh=lw*79/256F,lx=(w-lw)/2,ly=mid-lh/2-6;
        image(g,AR_TEAM,lx,ly,lw,lh);
        var model=Component.literal("M4 SOPMOD II");
        PhoneClient.text(g,model,w/2F-font.width(model)*.8F/2,ly+lh+4,.8F,0xFF7A2A3E);
        PhoneClient.text(g,Component.literal("★"),lx+lw-3,ly-6,.9F,0xFF46D8E6);
        hazard(g,4,bottom-6,w-8,4);
    }
}
