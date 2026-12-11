package com.minecrafteft.client;

import com.minecrafteft.MinecraftEFTMod;
import com.minecrafteft.network.*;
import com.minecrafteft.skills.*;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import static com.minecrafteft.network.SkillActionPacket.Action.*;

@Mod.EventBusSubscriber(modid=MinecraftEFTMod.MOD_ID,value=Dist.CLIENT)
public final class SkillClient {
    private static long start=-1;
    private static net.minecraft.client.player.LocalPlayer owner;
    private static boolean held;
    private SkillClient() {}
    static void icon(GuiGraphics g,String id,int x,int y,int size,float alpha) {
        var texture=ResourceLocation.fromNamespaceAndPath("minecrafteft","textures/gui/skills/"+id+".png");
        RenderSystem.enableBlend();g.setColor(1,1,1,alpha);
        g.blit(texture,x,y,size,size,0,0,128,128,128,128);
        g.setColor(1,1,1,1);RenderSystem.disableBlend();
    }
    static void send(SkillActionPacket.Action action) {ModNetwork.CHANNEL.sendToServer(new SkillActionPacket(action,0,0,0));}
    @SubscribeEvent public static void press(InputEvent.Key e) {
        var mc=Minecraft.getInstance();
        if(mc.player!=null && mc.screen==null && e.getAction()==1 && mc.options.keySprint.matches(e.getKey(),e.getScanCode())) sprintTap();
    }
    @SubscribeEvent public static void mouse(InputEvent.MouseButton.Post e) {
        var mc=Minecraft.getInstance();
        if(mc.player!=null && mc.screen==null && e.getAction()==1 && mc.options.keySprint.matchesMouse(e.getButton())) sprintTap();
    }
    private static void sprintTap() {
        if(SkillState.of(Minecraft.getInstance().player).elite(Skill.ENDURANCE,0)) send(SPRINT);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void charge(MovementInputUpdateEvent e) {
        var mc=Minecraft.getInstance();var p=mc.player;
        if(owner!=p) {start=-1;held=false;owner=p;}
        if(p==null) return;
        var input=e.getInput();boolean down=input.jumping;
        boolean allowed=mc.screen==null && input.shiftKeyDown && SkillState.of(p).elite(Skill.STRENGTH,1)
                && p.isAlive() && !p.isSpectator() && p.onGround() && !p.isPassenger() && !p.getAbilities().flying && !p.isUsingItem();
        if(start>=0 && !allowed) {send(CANCEL);start=-1;}
        if(allowed && down && !held) {start=p.level().getGameTime();send(CHARGE);}
        if(start>=0) {
            input.jumping=false;
            if(!down) {send(RELEASE);start=-1;}
        }
        held=down;
    }
    @SubscribeEvent public static void bar(RenderGuiOverlayEvent.Pre e) {
        if(start<0 || !e.getOverlay().id().equals(VanillaGuiOverlay.EXPERIENCE_BAR.id())) return;
        var mc=Minecraft.getInstance();if(mc.player!=owner || mc.player==null || mc.options.hideGui) return;
        e.setCanceled(true);drawCharge(e.getGuiGraphics(),mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight(),e.getPartialTick());
    }
    static void drawCharge(GuiGraphics g,int w,int h,float partial) {
        int x=w/2-91,y=h-32;
        float progress=Math.max(0,Math.min(1,(owner.level().getGameTime()-start+partial)/20F));
        g.fill(x,y,x+182,y+5,0xFF142431);g.fill(x+1,y+1,x+1+(int)(180*progress),y+4,0xFF398DE4);
    }
}
