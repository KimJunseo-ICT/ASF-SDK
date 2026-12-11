package com.minecrafteft.client;

import com.minecrafteft.MinecraftEFTMod;
import com.minecrafteft.inventory.LoadoutProvider;
import com.minecrafteft.inventory.LoadoutState;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/**
 * Tactical phone on the client: raised with the phone key (default Up arrow) into the lower right of the screen.
 * While raised the player can still walk (sprinting lowers it), the cursor is free to pick an app, arrows move the
 * selection, Enter or a click opens it and ESC lowers the phone before the pause menu. Enter with the phone down
 * raises it straight into the messenger. The vanilla chat box is hidden: chat is read in the messenger.
 * Separately, the swap-offhand key (F) moves the phone item itself into the left hand (server side, see
 * {@code LoadoutInventory.togglePhone}); that is the vanilla off-hand item, rendered by vanilla.
 */
@Mod.EventBusSubscriber(modid=MinecraftEFTMod.MOD_ID,value=Dist.CLIENT)
public final class PhoneClient {
    public static final KeyMapping PHONE=new KeyMapping("key.minecrafteft.phone",KeyConflictContext.IN_GAME,InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_UP,"key.categories.minecrafteft");
    public static final KeyMapping MESSENGER=new KeyMapping("key.minecrafteft.messenger",KeyConflictContext.IN_GAME,InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_ENTER,"key.categories.minecrafteft");

    /** Apps on the home page, in grid order. Add new apps here. */
    enum App {
        MESSENGER("messenger","message"),SQUAD("squad","squad"),CONTACTS("contacts","contact");
        final String id;
        final ResourceLocation icon,soppoIcon;
        App(String id,String icon) {
            this.id=id;
            this.icon=ResourceLocation.fromNamespaceAndPath(MinecraftEFTMod.MOD_ID,"textures/gui/phone/"+icon+".png");
            this.soppoIcon=ResourceLocation.fromNamespaceAndPath(MinecraftEFTMod.MOD_ID,"textures/gui/phone/"+icon+"_soppo.png");
        }
        /** Home icon for the carried phone's edition. */
        ResourceLocation icon(PhoneTheme theme) { return theme.soppo()?soppoIcon:icon; }
        /** Red badge count on the home page icon. */
        int badge() {
            return switch(this) {
                case MESSENGER -> PhoneMessages.unread();
                case SQUAD -> SocialClient.state().invites().size();
                case CONTACTS -> SocialClient.state().requests().size();
            };
        }
        Component title() { return Component.translatable("phone.minecrafteft.app."+id); }
    }
    static final int COLUMNS=3,ROWS=4;
    /** Home page canvas, in canvas units (90 x 160 = the 36 x 64 texel screen). */
    static final int CANVAS_W=90,CANVAS_H=160,GRID_X=3,GRID_Y=30,CELL_W=28,CELL_H=30,CORNER_X=4;
    private static final int LIFT_TICKS=5;

    private static boolean raised;
    private static int selected;
    private static float lift,previousLift;
    private PhoneClient() { }

    /** True while the player has a phone in the loadout phone slot or in the left hand. */
    public static boolean hasPhone() {
        var mc=Minecraft.getInstance();var player=mc.player;
        return player!=null && player.isAlive() && !player.isSpectator() && player.getCapability(LoadoutProvider.CAPABILITY).isPresent()
                && (com.minecrafteft.phone.PhoneItem.is(LoadoutState.of(player).equipment.getStackInSlot(LoadoutState.PHONE))
                || com.minecrafteft.phone.PhoneItem.is(player.getOffhandItem()));
    }
    public static boolean raised() { return raised; }
    /** Look of the phone the player carries: the off-hand one first, then the loadout phone slot. */
    public static com.minecrafteft.phone.PhoneItem.Model model() {
        var player=Minecraft.getInstance().player;
        if(player==null) return com.minecrafteft.phone.PhoneItem.Model.TACTICAL;
        if(com.minecrafteft.phone.PhoneItem.is(player.getOffhandItem())) return com.minecrafteft.phone.PhoneItem.model(player.getOffhandItem());
        return player.getCapability(LoadoutProvider.CAPABILITY).isPresent()
                ?com.minecrafteft.phone.PhoneItem.model(LoadoutState.of(player).equipment.getStackInSlot(LoadoutState.PHONE))
                :com.minecrafteft.phone.PhoneItem.Model.TACTICAL;
    }

    /** Showing the phone on screen puts the left-hand phone down (F toggle off), via the vanilla swap action. */
    private static void lowerHeldPhone() {
        var player=Minecraft.getInstance().player;
        if(player==null || !com.minecrafteft.phone.PhoneItem.raised(player.getOffhandItem())) return;
        player.connection.send(new net.minecraft.network.protocol.game.ServerboundPlayerActionPacket(
                net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND,net.minecraft.core.BlockPos.ZERO,net.minecraft.core.Direction.DOWN));
    }
    static void raise() {
        var player=Minecraft.getInstance().player;
        if(!hasPhone() || player.isSprinting()) return;
        lowerHeldPhone();
        raised=true;
        var mc=Minecraft.getInstance();
        if(mc.screen==null && mc.mouseHandler.isMouseGrabbed()) mc.mouseHandler.releaseMouse();
    }
    static void lower() {
        raised=false;
        var mc=Minecraft.getInstance();
        if(mc.screen==null && !mc.mouseHandler.isMouseGrabbed()) mc.mouseHandler.grabMouse();
    }
    private static float homeShown(float partial) {
        return (previousLift+(lift-previousLift)*partial)/LIFT_TICKS;
    }
    /** Normally starts fully below the edge. Early cancellation can restore a partially lowered home. */
    static void returnFromApp(float shown) {
        raised=hasPhone();
        previousLift=lift=raised?shown*LIFT_TICKS:0;
    }
    static void open(App app) { Minecraft.getInstance().setScreen(screen(app,homeShown(Minecraft.getInstance().getFrameTime()))); }
    /** The messenger from its shortcut key: ready to type at once, also on the foldable (no stop on the app rail). */
    private static PhoneAppScreen messenger() { return screen(App.MESSENGER,homeShown(Minecraft.getInstance().getFrameTime())).typing(); }
    /**
     * Foldable app rail: straight to another app while the phone is held up. A large negative "home shown" starts the
     * new screen's timeline already past the lift, so the phone stays put.
     */
    static void switchTo(App app) { Minecraft.getInstance().setScreen(screen(app,-10)); }
    private static PhoneAppScreen screen(App app,float shown) {
        raised=true;lowerHeldPhone();
        return switch(app) {
            case MESSENGER -> { PhoneMessages.markRead();yield new MessengerScreen(shown); }
            case SQUAD -> new SquadScreen(shown);
            case CONTACTS -> new ContactsScreen(shown);
        };
    }

    // ---- Layout of the raised phone (lower right) ----
    record Layout(float cx,float cy,float texel) {
        float screenLeft() { return cx-PhoneShape.PAGE_W/2F*texel; }
        float screenTop() { return cy-PhoneShape.PAGE_H/2F*texel; }
        /** GUI pixels per canvas unit. */
        float unit() { return PhoneShape.PAGE_W*texel/CANVAS_W; }
    }
    static Layout layout(int width,int height,float shown) {
        // Body and antenna (about 93 texels tall) fill roughly the lower-right three quarters of the screen height.
        float texel=Math.max(1.2F,Math.min(width*.22F/48,height*.73F/93));
        float bodyW=48*texel,bodyH=84*texel;
        float cx=width-4-bodyW/2,rest=height-3-bodyH/2;
        float e=shown*shown*(3-2*shown);
        return new Layout(cx,rest+(1-e)*(bodyH+Math.max(30,10*texel+4)),texel);
    }
    private static int cellAt(Layout l,double mx,double my) {
        double u=(mx-l.screenLeft())/l.unit(),v=(my-l.screenTop())/l.unit();
        if(u<GRID_X || v<GRID_Y) return -1;
        int col=(int)((u-GRID_X)/CELL_W),row=(int)((v-GRID_Y)/CELL_H);
        if(col>=COLUMNS || row>=ROWS) return -1;
        int index=row*COLUMNS+col;
        return index<App.values().length?index:-1;
    }
    private static double[] mouse() {
        var mc=Minecraft.getInstance();var w=mc.getWindow();
        return new double[]{mc.mouseHandler.xpos()*w.getGuiScaledWidth()/w.getScreenWidth(),mc.mouseHandler.ypos()*w.getGuiScaledHeight()/w.getScreenHeight()};
    }

    // ---- Input ----
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if(event.phase!=TickEvent.Phase.END) return;
        var mc=Minecraft.getInstance();
        previousLift=lift;
        boolean messenger=mc.screen instanceof PhoneAppScreen;
        if(raised && (!hasPhone() || mc.player.isSprinting() || mc.screen!=null && !messenger)) {
            // lower() takes the cursor back (and the camera with it) when no other screen is open.
            if(messenger) { raised=false;mc.setScreen(null); }
            else lower();
        }
        lift=Math.max(0,Math.min(LIFT_TICKS,lift+(raised && !messenger?1:-1)));
        if(messenger) lift=previousLift=0;
        if(mc.player==null || mc.screen!=null) return;
        if(raised && mc.mouseHandler.isMouseGrabbed()) mc.mouseHandler.releaseMouse();
        while(PHONE.consumeClick()) {
            if(!raised) raise();
            else if(!arrow(PHONE.getKey().getValue())) lower();
        }
        while(MESSENGER.consumeClick()) {
            App app=App.values()[Math.min(selected,App.values().length-1)];
            if(raised && app!=App.MESSENGER) open(app);
            else if(hasPhone()) Minecraft.getInstance().setScreen(messenger());
        }
    }
    private static boolean arrow(int key) { return key==GLFW.GLFW_KEY_UP || key==GLFW.GLFW_KEY_DOWN || key==GLFW.GLFW_KEY_LEFT || key==GLFW.GLFW_KEY_RIGHT; }
    @SubscribeEvent public static void key(InputEvent.Key event) {
        var mc=Minecraft.getInstance();
        // F raises the left-hand phone (server side); the on-screen phone goes down for it.
        if(raised && mc.screen==null && event.getAction()==GLFW.GLFW_PRESS && mc.options.keySwapOffhand.matches(event.getKey(),event.getScanCode())
                && com.minecrafteft.phone.PhoneItem.is(mc.player.getOffhandItem()) && !com.minecrafteft.phone.PhoneItem.raised(mc.player.getOffhandItem())) { lower();return; }
        if(!raised || mc.screen!=null || event.getAction()==GLFW.GLFW_RELEASE || !arrow(event.getKey())) return;
        int apps=App.values().length,col=selected%COLUMNS,row=selected/COLUMNS;
        switch(event.getKey()) {
            case GLFW.GLFW_KEY_LEFT -> col--;
            case GLFW.GLFW_KEY_RIGHT -> col++;
            case GLFW.GLFW_KEY_UP -> row--;
            default -> row++;
        }
        int next=row*COLUMNS+col;
        if(col>=0 && col<COLUMNS && row>=0 && next<apps) selected=next;
    }
    @SubscribeEvent public static void mouse(InputEvent.MouseButton.Pre event) {
        var mc=Minecraft.getInstance();
        if(!raised || mc.screen!=null || event.getAction()!=GLFW.GLFW_PRESS) return;
        // Swallow every press: no attack/use while the phone is up, and no re-grab of the cursor.
        event.setCanceled(true);
        if(event.getButton()!=GLFW.GLFW_MOUSE_BUTTON_LEFT) return;
        double[] m=mouse();
        int cell=cellAt(layout(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight(),homeShown(mc.getFrameTime())),m[0],m[1]);
        if(cell>=0) { selected=cell;open(App.values()[cell]); }
    }
    @SubscribeEvent public static void scroll(InputEvent.MouseScrollingEvent event) { if(raised && Minecraft.getInstance().screen==null) event.setCanceled(true); }
    @SubscribeEvent public static void interaction(InputEvent.InteractionKeyMappingTriggered event) {
        if(raised && Minecraft.getInstance().screen==null) { event.setCanceled(true);event.setSwingHand(false); }
    }
    @SubscribeEvent public static void opening(ScreenEvent.Opening event) {
        var mc=Minecraft.getInstance();
        if(mc.player==null || mc.screen!=null) return;
        var next=event.getNewScreen();
        // ESC with the phone up lowers the phone first; the pause menu needs a second ESC.
        if(next instanceof PauseScreen && raised && InputConstants.isKeyDown(mc.getWindow().getWindow(),GLFW.GLFW_KEY_ESCAPE)) {
            event.setCanceled(true);lower();return;
        }
        // The command key opens a line that only takes commands; the chat key opens the messenger instead.
        if(next!=null && next.getClass()==ChatScreen.class && mc.options.keyCommand.isDown()) { event.setNewScreen(new CommandLineScreen());return; }
        if(next!=null && next.getClass()==ChatScreen.class) {
            if(hasPhone()) event.setNewScreen(messenger());
            else {
                event.setCanceled(true);
                mc.player.displayClientMessage(Component.translatable("phone.minecrafteft.no_phone"),true);
            }
        }
    }
    @SubscribeEvent public static void hideChat(RenderGuiOverlayEvent.Pre event) {
        if(event.getOverlay().id().equals(VanillaGuiOverlay.CHAT_PANEL.id()) && !(Minecraft.getInstance().screen instanceof ChatScreen)) event.setCanceled(true);
    }
    @SubscribeEvent public static void loggedOut(ClientPlayerNetworkEvent.LoggingOut event) { raised=false;lift=previousLift=0;selected=0; }

    // ---- HUD ----
    static void renderHud(GuiGraphics g,float partial,int width,int height) {
        var mc=Minecraft.getInstance();
        if(mc.player==null || mc.options.hideGui || mc.screen instanceof PhoneAppScreen) return;
        drawHome(g,width,height,homeShown(partial));
    }
    static void drawHome(GuiGraphics g,int width,int height,float shown) {
        if(shown<=0) return;
        var l=layout(width,height,shown);
        float z=60;
        PhoneRender.phone(g,l.cx,l.cy,z,l.texel,l.texel,0);
        if(raised && Minecraft.getInstance().screen==null) {
            double[] m=mouse();
            int hover=cellAt(l,m[0],m[1]);
            if(hover>=0) selected=hover;
        }
        home(g,l,PhoneRender.pageZ(z,l.texel));
    }
    /** Home page: status row, title bar and the app grid. */
    private static void home(GuiGraphics g,Layout l,float z) {
        var font=Minecraft.getInstance().font;
        var pose=g.pose();
        pose.pushPose();
        pose.translate(l.screenLeft(),l.screenTop(),z);
        pose.scale(l.unit(),l.unit(),1);
        var t=PhoneTheme.current();
        if(t.soppo()) t.background(g,0,0,CANVAS_W,CANVAS_H);
        else {
            g.fill(0,0,CANVAS_W,CANVAS_H,t.page());
            for(int x=6;x<CANVAS_W;x+=8) g.fill(x,12,x+1,CANVAS_H,t.pattern());
            for(int y=20;y<CANVAS_H;y+=8) g.fill(0,y,CANVAS_W,y+1,t.pattern());
        }
        // The bumpers stop at the screen edges, so the whole canvas is visible; CORNER_X is just a margin.
        statusRow(g,CANVAS_W,0,CORNER_X);
        t.header(g,0,12,CANVAS_W,14);
        var title=App.values()[Math.min(selected,App.values().length-1)].title();
        text(g,title,CANVAS_W/2F-font.width(title)*.75F/2,15.5F,.75F,t.title());
        int rowsUsed=(App.values().length+COLUMNS-1)/COLUMNS;
        t.homeWatermark(g,CANVAS_W,GRID_Y+rowsUsed*CELL_H,CANVAS_H-9);
        for(int i=0;i<COLUMNS*ROWS;i++) {
            int x=GRID_X+i%COLUMNS*CELL_W,y=GRID_Y+i/COLUMNS*CELL_H;
            if(i>=App.values().length) { if(t.empty()!=0) g.fill(x+5,y+3,x+23,y+21,t.empty());continue; }
            var app=App.values()[i];
            if(i==selected) {
                g.fill(x,y,x+CELL_W-1,y+CELL_H-1,t.cellFrame());
                g.fill(x+1,y+1,x+CELL_W-2,y+CELL_H-2,t.cell());
                // Soppo: a cyan spark on the selected cell's corner.
                if(t.soppo()) { g.fill(x+CELL_W-4,y+1,x+CELL_W-2,y+2,t.online());g.fill(x+CELL_W-3,y+1,x+CELL_W-2,y+3,t.online()); }
            }
            // 128 px icons drawn smooth (linear filter) so they stay sharp at any GUI scale.
            PhoneTheme.image(g,app.icon(t),x+4,y+2,20,20);
            if(app.badge()>0) {
                String count=Integer.toString(app.badge());
                int bw=Math.max(7,(int)Math.ceil(font.width(count)*.55F)+3);
                g.fill(x+24-bw,y+1,x+25,y+8,t.badge());
                text(g,Component.literal(count),x+24.5F-bw/2F-font.width(count)*.55F/2,y+2,.55F,t.badgeText());
            }
            var name=app.title();
            text(g,name,x+CELL_W/2F-.5F-font.width(name)*.55F/2,y+23.5F,.55F,t.label());
        }
        var hint=Component.translatable("phone.minecrafteft.controls");
        float hs=Math.min(.45F,(CANVAS_W-2F*CORNER_X)/Math.max(1,font.width(hint)));
        g.fill(0,CANVAS_H-9,CANVAS_W,CANVAS_H,t.bar());
        if(t.soppo()) g.fill(0,CANVAS_H-9,CANVAS_W,CANVAS_H-8,t.header());
        text(g,hint,CANVAS_W/2F-font.width(hint)*hs/2,CANVAS_H-7F,hs,t.hint(),CANVAS_W-2F*CORNER_X);
        pose.popPose();
    }
    /** Clock (world time), signal bars and battery, drawn across a row {@code width} wide at {@code top}. */
    static void statusRow(GuiGraphics g,int width,int top,int inset) {
        var mc=Minecraft.getInstance();
        var t=PhoneTheme.current();
        g.fill(0,top,width,top+11,t.status());
        long time=mc.level==null?0:mc.level.getDayTime()%24000;
        String clock=String.format(java.util.Locale.ROOT,"%02d:%02d",(time/1000+6)%24,time%1000*60/1000);
        text(g,Component.literal(clock),inset,top+2.5F,.65F,t.clock());
        int r=width-inset,ink=t.statusInk();
        g.fill(r-9,top+3,r,top+8,ink);g.fill(r-8,top+4,r-1,top+7,t.status());g.fill(r-8,top+4,r-3,top+7,t.soppo()?t.online():ink);g.fill(r,top+4,r+1,top+7,ink);
        for(int i=0;i<4;i++) g.fill(r-22+i*3,top+7-i,r-20+i*3,top+8,ink);
    }
    static void text(GuiGraphics g,Component value,float x,float y,float scale,int color) { text(g,value,x,y,scale,color,Float.MAX_VALUE); }
    /**
     * Small text that stays sharp: the scale is moved to a whole number of real screen pixels per font pixel (an even
     * number for Korean and other wide glyphs, which are drawn with half pixels) and the start is put on a real pixel.
     * The text keeps its centre; {@code maxWidth} (local units) caps how far the scale may grow.
     */
    static void text(GuiGraphics g,Component value,float x,float y,float scale,int color,float maxWidth) {
        var mc=Minecraft.getInstance();var font=mc.font;
        var m=g.pose().last().pose();
        float gui=(float)mc.getWindow().getGuiScale(),w=font.width(value);
        if(Math.abs(m.m01())<1e-4F && Math.abs(m.m10())<1e-4F && m.m00()>0 && m.m11()>0) {
            float unit=m.m00()*gui,px=scale*unit;
            boolean wide=value.getString().chars().anyMatch(c->c>=0x80);
            float fit=Math.min(maxWidth,Float.MAX_VALUE)/Math.max(1,w)*unit;
            float snapped=-1;
            for(float step:wide?new float[]{2,1}:new float[]{1}) {
                float s=Math.max(step,Math.round(px/step)*step);
                while(s>step && s>fit) s-=step;
                if(s<=fit || maxWidth==Float.MAX_VALUE) { snapped=s;break; }
            }
            if(snapped>0) {
                float s2=snapped/unit;
                x+=w*(scale-s2)/2;y+=font.lineHeight*(scale-s2)/2;scale=s2;
                var o=m.transformPosition(new org.joml.Vector3f(x,y,0));
                x+=(Math.round(o.x*gui)/gui-o.x)/m.m00();
                y+=(Math.round(o.y*gui)/gui-o.y)/m.m11();
            }
        }
        g.pose().pushPose();g.pose().translate(x,y,0);g.pose().scale(scale,scale,1);
        g.drawString(font,value,0,0,color,false);g.pose().popPose();
    }

    @Mod.EventBusSubscriber(modid=MinecraftEFTMod.MOD_ID,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
    public static final class PhoneRegistration {
        @SubscribeEvent public static void phoneKeys(RegisterKeyMappingsEvent event) { event.register(PHONE);event.register(MESSENGER); }
        @SubscribeEvent public static void phoneOverlay(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("tactical_phone",(gui,g,partial,width,height)->renderHud(g,partial,width,height));
        }
    }
}
