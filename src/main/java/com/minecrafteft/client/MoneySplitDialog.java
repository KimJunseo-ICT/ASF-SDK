package com.minecrafteft.client;

import com.minecrafteft.MinecraftEFTMod;
import com.minecrafteft.economy.MoneyItem;
import com.minecrafteft.economy.MoneySplitPacket;
import com.minecrafteft.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/**
 * Ctrl + left click on a 마인 bundle of 2 or more (cursor empty) opens this window over any container screen: an amount
 * box (click to type), a slider across the bundle, 확인, and +/- rows of 1,000 / 5,000 / 10,000 / 50,000 / 100,000.
 * 확인 asks the server ({@link MoneySplitPacket}) to lift that amount onto the cursor. While open the window takes all
 * mouse and key input of the screen; Esc or X closes it.
 */
@Mod.EventBusSubscriber(modid=MinecraftEFTMod.MOD_ID,value=Dist.CLIENT)
public final class MoneySplitDialog {
    private static final int W=244,H=128,STEPS[]={1_000,5_000,10_000,50_000,100_000};
    private static final int PANEL=0xF2101C26,BORDER=0xFF6F8796,TEXT=0xFFE8EDF2,DIM=0xFF9EABB5,GOLD=0xFFE8C66A,
            BUTTON=0xFF1C2C38,BUTTON_HOVER=0xFF2A4152,FIELD=0xFF0B141B;
    private static Screen screen;
    private static int slot,total,value;
    private static boolean editing,dragging;
    private static String typed="";
    private MoneySplitDialog() {}

    private static boolean open(Screen s) { return screen!=null && screen==s; }
    private static void close() { screen=null;editing=dragging=false; }
    private static int x0() { return (screen.width-W)/2; }
    private static int y0() { return (screen.height-H)/2; }
    private static int clamp(int v) { return Math.max(1,Math.min(total-1,v)); }
    private static boolean in(double mx,double my,int x,int y,int w,int h) { return mx>=x && mx<x+w && my>=y && my<y+h; }
    private static int trackX() { return x0()+12; }
    private static int trackW() { return W-24; }
    private static int stepX(int i) { return x0()+22+i*44; }

    @SubscribeEvent public static void click(ScreenEvent.MouseButtonPressed.Pre event) {
        var s=event.getScreen();
        if(open(s)) { event.setCanceled(true);press(event.getMouseX(),event.getMouseY(),event.getButton());return; }
        if(screen!=null) close();
        if(event.getButton()!=0 || !Screen.hasControlDown() || !(s instanceof AbstractContainerScreen<?> container)
                || !container.getMenu().getCarried().isEmpty()) return;
        var under=container.getSlotUnderMouse();
        if(under==null || !MoneyItem.is(under.getItem()) || MoneyItem.amount(under.getItem())<2
                || Minecraft.getInstance().player==null || !under.mayPickup(Minecraft.getInstance().player)) return;
        screen=s;slot=under.index;total=MoneyItem.amount(under.getItem());
        value=clamp(total>=2_000?total/2/1_000*1_000:total/2);
        editing=dragging=false;typed="";
        event.setCanceled(true);
    }
    private static void press(double mx,double my,int button) {
        if(button!=0) return;
        int x=x0(),y=y0();
        if(editing && !in(mx,my,x+W/2-55,y+12,110,20)) commit();
        if(in(mx,my,x+W-17,y+4,13,13)) { close();return; }
        if(in(mx,my,x+W/2-55,y+12,110,20)) { editing=true;typed=Integer.toString(value);return; }
        if(in(mx,my,trackX()-4,y+36,trackW()+8,16)) { dragging=true;slide(mx);return; }
        if(in(mx,my,x+W/2-28,y+60,56,16)) { confirm();return; }
        for(int i=0;i<STEPS.length;i++) {
            if(in(mx,my,stepX(i),y+84,40,15)) value=clamp(value+STEPS[i]);
            if(in(mx,my,stepX(i),y+104,40,15)) value=clamp(value-STEPS[i]);
        }
    }
    private static void slide(double mx) {
        double t=Math.max(0,Math.min(1,(mx-trackX())/trackW()));
        // Rough split: whole thousands once the bundle is big enough.
        int v=(int)Math.round(t*total);
        if(total>=10_000) v=(int)Math.round(v/1_000.0)*1_000;
        value=clamp(v);
    }
    private static void commit() {
        if(!typed.isEmpty()) {
            try { value=clamp(Integer.parseInt(typed)); } catch(NumberFormatException ignored) { }
        }
        editing=false;
    }
    private static void confirm() {
        if(editing) commit();
        if(screen instanceof AbstractContainerScreen<?> container)
            ModNetwork.CHANNEL.sendToServer(new MoneySplitPacket(container.getMenu().containerId,slot,value));
        close();
    }
    @SubscribeEvent public static void release(ScreenEvent.MouseButtonReleased.Pre event) {
        if(!open(event.getScreen())) return;
        dragging=false;event.setCanceled(true);
    }
    @SubscribeEvent public static void drag(ScreenEvent.MouseDragged.Pre event) {
        if(!open(event.getScreen())) return;
        if(dragging) slide(event.getMouseX());
        event.setCanceled(true);
    }
    @SubscribeEvent public static void scroll(ScreenEvent.MouseScrolled.Pre event) {
        if(open(event.getScreen())) event.setCanceled(true);
    }
    @SubscribeEvent public static void key(ScreenEvent.KeyPressed.Pre event) {
        if(!open(event.getScreen())) return;
        event.setCanceled(true);
        switch(event.getKeyCode()) {
            case GLFW.GLFW_KEY_ESCAPE->{ if(editing) editing=false; else close(); }
            case GLFW.GLFW_KEY_ENTER,GLFW.GLFW_KEY_KP_ENTER->{ if(editing) commit(); else confirm(); }
            case GLFW.GLFW_KEY_BACKSPACE->{ if(editing && !typed.isEmpty()) typed=typed.substring(0,typed.length()-1); }
            default->{}
        }
    }
    @SubscribeEvent public static void type(ScreenEvent.CharacterTyped.Pre event) {
        if(!open(event.getScreen())) return;
        event.setCanceled(true);
        char c=event.getCodePoint();
        if(editing && c>='0' && c<='9' && typed.length()<7) typed=typed.equals("0")?String.valueOf(c):typed+c;
    }
    /** No item tooltips from the screen behind while the window is up. */
    /** Draw the screen behind as if the mouse were away, so no hover highlight or item tooltip shows through. */
    @SubscribeEvent public static void renderBehind(ScreenEvent.Render.Pre event) {
        if(!open(event.getScreen())) return;
        event.setCanceled(true);
        event.getScreen().renderWithTooltip(event.getGuiGraphics(),-10000,-10000,event.getPartialTick());
    }
    @SubscribeEvent public static void tooltip(net.minecraftforge.client.event.RenderTooltipEvent.Pre event) {
        if(screen!=null && Minecraft.getInstance().screen==screen) event.setCanceled(true);
    }
    @SubscribeEvent public static void closing(ScreenEvent.Closing event) { if(open(event.getScreen())) close(); }

    @SubscribeEvent public static void render(ScreenEvent.Render.Post event) {
        if(!open(event.getScreen())) return;
        // Drop the window if the bundle under it changed or the cursor picked something up.
        if(!(screen instanceof AbstractContainerScreen<?> container) || slot>=container.getMenu().slots.size()
                || !container.getMenu().getCarried().isEmpty()) { close();return; }
        var stack=container.getMenu().getSlot(slot).getItem();
        if(!MoneyItem.is(stack) || MoneyItem.amount(stack)<2) { close();return; }
        if(MoneyItem.amount(stack)!=total) { total=MoneyItem.amount(stack);value=clamp(value); }
        draw(event.getGuiGraphics(),event.getMouseX(),event.getMouseY());
    }
    private static void draw(GuiGraphics g,int mx,int my) {
        var font=Minecraft.getInstance().font;
        int x=x0(),y=y0();
        g.pose().pushPose();
        g.pose().translate(0,0,6000);
        g.fill(0,0,screen.width,screen.height,0x66000000);
        g.fill(x-1,y-1,x+W+1,y+H+1,BORDER);
        g.fill(x,y,x+W,y+H,PANEL);
        // Close cross.
        int cx=x+W-17,cy=y+4;
        boolean overClose=in(mx,my,cx,cy,13,13);
        for(int i=0;i<11;i++) {
            g.fill(cx+1+i,cy+1+i,cx+3+i,cy+2+i,overClose?GOLD:TEXT);
            g.fill(cx+10-i,cy+1+i,cx+12-i,cy+2+i,overClose?GOLD:TEXT);
        }
        // Amount box.
        int bx=x+W/2-55,by=y+12;
        g.fill(bx-1,by-1,bx+111,by+21,editing?GOLD:BORDER);
        g.fill(bx,by,bx+110,by+20,FIELD);
        String shown=editing?typed+((net.minecraft.Util.getMillis()/400&1)==0?"_":" "):String.format("%,d",value);
        g.drawString(font,shown,bx+55-font.width(shown)/2,by+6,editing?GOLD:TEXT,false);
        // Slider.
        int tx=trackX(),tw=trackW(),ty=y+42;
        g.fill(tx-1,ty-1,tx+tw+1,ty+5,BORDER);
        g.fill(tx,ty,tx+tw,ty+4,FIELD);
        int kx=tx+(int)Math.round((double)value/total*tw);
        g.fill(tx,ty,kx,ty+4,0xFF4F6B3A);
        g.fill(kx-4,ty-6,kx+4,ty+10,BORDER);
        g.fill(kx-3,ty-5,kx+3,ty+9,dragging?GOLD:TEXT);
        g.drawString(font,String.format("%,d",total),tx+tw-font.width(String.format("%,d",total)),ty+11,DIM,false);
        // Confirm.
        button(g,font,Component.translatable("money.minecrafteft.confirm").getString(),x+W/2-28,y+60,56,16,mx,my);
        // Step rows.
        g.drawString(font,"+",x+9,y+88,TEXT,false);
        g.drawString(font,"-",x+9,y+108,TEXT,false);
        for(int i=0;i<STEPS.length;i++) {
            String label=String.format("%,d",STEPS[i]);
            button(g,font,label,stepX(i),y+84,40,15,mx,my);
            button(g,font,label,stepX(i),y+104,40,15,mx,my);
        }
        g.pose().popPose();
    }
    private static void button(GuiGraphics g,net.minecraft.client.gui.Font font,String label,int x,int y,int w,int h,int mx,int my) {
        g.fill(x-1,y-1,x+w+1,y+h+1,BORDER);
        g.fill(x,y,x+w,y+h,in(mx,my,x,y,w,h)?BUTTON_HOVER:BUTTON);
        float scale=Math.min(1F,(w-4)/(float)Math.max(1,font.width(label)));
        g.pose().pushPose();
        g.pose().translate(x+w/2F-font.width(label)*scale/2,y+(h-8*scale)/2F+.5F,0);
        g.pose().scale(scale,scale,1);
        g.drawString(font,label,0,0,TEXT,false);
        g.pose().popPose();
    }
}
