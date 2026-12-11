package com.minecrafteft.client;

import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Shared two-handed landscape view. An app owns the transition until the phone is below the screen. */
abstract class PhoneAppScreen extends Screen {
    static final int HEADER=15,BAR=18;
    PhoneTheme theme=PhoneTheme.TACTICAL;
    private final PhoneMotion motion;
    protected boolean ready;
    /**
     * Foldable keyboard focus: on the app rail (the open app framed sky blue; Up/Down switch apps, Right or Enter
     * enters the app) or inside the app (framed in the usual colour; the app's own arrow controls, Left at its left
     * edge or Esc back to the rail). The bar phones are always inside the app.
     */
    private boolean railFocus=true;
    /** Keyboard choice drawn by the shared widgets: bottom bar button, confirmation button (0 confirm, 1 cancel); -1 none. */
    protected int keyBar=-1,keyConfirm=-1;

    PhoneAppScreen(Component title,float homeShown) {
        super(title);
        motion=new PhoneMotion(homeShown);
    }
    /** Called once when the lift ends and the page becomes interactive. */
    protected void onReady() { }
    protected abstract void page(GuiGraphics g,int mouseX,int mouseY,float partial);
    /** ESC inside the app (a popup or mode to leave first); false = back to the home page. */
    protected boolean back() { return false; }

    @Override public void removed() { ImeControl.english(); }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void renderBackground(GuiGraphics g) { }
    @Override public void tick() {
        if(!PhoneClient.hasPhone()) { minecraft.setScreen(null);return; }
        if(motion.stowed()) { returnHome(0);return; }
        if(!ready && motion.held(fold())) { ready=true;onReady(); }
    }
    private void returnHome(float shown) {
        PhoneClient.returnFromApp(shown);
        minecraft.setScreen(null);
    }
    @Override public void onClose() {
        if(motion.closing()) return;
        float shown=motion.homeShown();
        if(shown>0) { returnHome(shown);return; }
        ready=false;
        motion.lower(fold());
    }
    @Override public boolean keyPressed(int key,int scan,int modifiers) {
        if(motion.closing()) return true;
        if(key==GLFW.GLFW_KEY_ESCAPE) {
            // Inside a foldable app Esc first closes the app's popup or mode, then goes back to the rail.
            if(back()) return true;
            if(fold() && !railFocus && ready) { focusRail();return true; }
            onClose();return true;
        }
        if(!ready) return true;
        if(fold() && railFocus) return railKey(key);
        return readyKey(key,scan,modifiers);
    }
    /** Keys on the foldable's app rail: Up/Down switch apps, Right/Enter go into the app, Left folds the phone. */
    private boolean railKey(int key) {
        var apps=PhoneClient.App.values();int i=app().ordinal();
        switch(key) {
            case GLFW.GLFW_KEY_UP -> { if(i>0) PhoneClient.switchTo(apps[i-1]); }
            case GLFW.GLFW_KEY_DOWN -> { if(i<apps.length-1) PhoneClient.switchTo(apps[i+1]); }
            case GLFW.GLFW_KEY_RIGHT,GLFW.GLFW_KEY_ENTER,GLFW.GLFW_KEY_KP_ENTER -> focusApp();
            case GLFW.GLFW_KEY_LEFT -> onClose();
            default -> { }
        }
        return true;
    }
    /** Start inside the app rather than on the rail (the messenger shortcut). Before the screen opens. */
    PhoneAppScreen typing() { railFocus=false;return this; }
    /** True while the app itself takes keys and typing (always on the bar phones). */
    protected boolean appFocused() { return !fold() || !railFocus; }
    protected void focusApp() { if(!railFocus) return;railFocus=false;onFocusApp(); }
    protected void focusRail() { if(railFocus) return;railFocus=true;keyBar=-1;keyConfirm=-1;onFocusRail(); }
    /** Foldable: the app takes over the keys (set up its keyboard selection). */
    protected void onFocusApp() { }
    /** Foldable: back on the rail (drop the keyboard selection, stop typing). */
    protected void onFocusRail() { }
    /** Left at the app's left edge: back to the rail on the foldable. */
    protected boolean leftEdge() { if(!fold()) return false;focusRail();return true; }
    /** Keeps a keyboard row on screen. */
    static int follow(int scroll,int row,int visible) { return row<0?scroll:row<scroll?row:row>=scroll+visible?row-visible+1:scroll; }

    protected boolean readyKey(int key,int scan,int modifiers) { return super.keyPressed(key,scan,modifiers); }

    // ---- Layout ----
    static boolean fold() { return PhoneClient.model().fold; }

    // Both models share the same display width. Round one panel once so the
    // unfolded display has exactly twice its area at every GUI scale.
    private float panelTexel() {
        return Math.min(width*.72F/PhoneShape.FOLD_BODY_H,height*.8F/PhoneShape.FOLD_BODY_W);
    }
    int fullW() {
        float tx=Math.min(width*.72F/PhoneShape.FOLD_BODY_H,panelTexel()*1.12F);
        return Math.round(PhoneShape.FOLD_PAGE_H*tx);
    }
    int fullH() {
        int panel=Math.round(PhoneShape.FOLD_PAGE_W*.5F*panelTexel());
        return fold()?2*panel:panel;
    }
    private float texelX() { return fullW()/(float)(fold()?PhoneShape.FOLD_PAGE_H:PhoneShape.PAGE_H); }
    private float texelY() { return fullH()/(float)(fold()?PhoneShape.FOLD_PAGE_W:PhoneShape.PAGE_W); }
    private float centreY() { return height*PhoneMotion.CENTRE_Y; }
    int fullX() { return Math.round((width-fullW())*.5F); }
    int fullY() { return Math.round(centreY()-fullH()*.5F); }
    int rail() { return fold()?Math.max(24,Math.round(10.5F*texelX())):0; }
    int sx() { return fullX()+rail(); }
    int sy() { return fullY(); }
    int sw() { return fullW()-rail(); }
    int sh() { return fullH(); }
    int cornerX() { return Math.round(texelX()); }
    /** First pixel row under the title bar. */
    int contentTop() { return sy()+HEADER+12; }
    /** Top of the bottom bar (buttons or input). */
    int barTop() { return sy()+sh()-BAR; }

    // ---- Drawing ----
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float partial) {
        if(minecraft.player==null) return;
        float home=motion.homeShown();
        if(home>0) {
            PhoneClient.drawHome(g,width,height,home);
            return;
        }

        theme=PhoneTheme.current();
        boolean fold=fold();
        var frame=motion.pose(fold);
        boolean mirror=minecraft.player.getMainArm()==HumanoidArm.LEFT;
        float cx=width*(mirror?1-frame.x():frame.x()),cy=height*frame.y();
        float roll=mirror?-frame.roll():frame.roll();
        float tx=texelX()*frame.size(),ty=texelY()*frame.size(),z=100;
        PhoneRender.phone(g,cx,cy,z,ty,tx,-90+roll,frame.degrees());
        // A flat GUI across the hinge would float in mid-air while the cover is turning.
        if(frame.brightness()>0) {
            float pageZ=fold?PhoneRender.foldPageZ(z,ty):PhoneRender.pageZ(z,ty);
            renderDisplay(g,frame,cx,cy,roll,pageZ,mouseX,mouseY,partial);
        }
        PhoneRender.hands(g,frame,cx,cy,roll,tx,ty,z,fold);
    }

    private void renderDisplay(GuiGraphics g,PhoneMotion.Pose frame,float cx,float cy,float roll,float pageZ,
                               int mouseX,int mouseY,float partial) {
        var pose=g.pose();
        pose.pushPose();
        try {
            pose.translate(cx,cy,pageZ);
            pose.mulPose(Axis.ZP.rotationDegrees(roll));
            pose.scale(frame.size(),frame.size(),1);
            pose.translate(-width*.5F,-centreY(),0);
            drawPage(g,ready?mouseX:-1,ready?mouseY:-1,partial);
            int shade=Math.round(255*(1-frame.brightness()));
            if(shade>0) {
                pose.translate(0,0,10);
                g.fill(fullX(),fullY(),fullX()+fullW(),fullY()+fullH(),(shade<<24)|0x06080A);
            }
            g.flush();
        } finally {
            pose.popPose();
        }
    }

    private void drawPage(GuiGraphics g,int mouseX,int mouseY,float partial) {
        int x=sx(),y=sy(),w=sw(),h=sh();
        theme.background(g,fullX(),fullY(),fullW(),fullH());
        if(fold()) foldChrome(g,mouseX,mouseY);
        g.pose().pushPose();g.pose().translate(fullX(),fullY(),0);
        PhoneClient.statusRow(g,fullW(),0,cornerX());
        g.pose().popPose();
        theme.header(g,x,y+11,w,HEADER);
        g.drawString(font,title,x+cornerX()+2,y+15,theme.title(),false);
        page(g,mouseX,mouseY,partial);
    }

    // ---- Foldable: app rail and crease ----
    private PhoneClient.App app() {
        return this instanceof MessengerScreen?PhoneClient.App.MESSENGER:this instanceof SquadScreen?PhoneClient.App.SQUAD:PhoneClient.App.CONTACTS;
    }
    /** Rail cells: square, stacked under the status row. */
    private int railCell() { return rail()-8; }
    private int railCellY(int i) { return fullY()+11+6+i*(railCell()+6); }
    private int railHit(double mx,double my) {
        if(!fold()) return -1;
        var apps=PhoneClient.App.values();
        for(int i=0;i<apps.length;i++) if(inside(mx,my,fullX()+4,railCellY(i),railCell(),railCell())) return i;
        return -1;
    }
    /**
     * Rail click: another app switches to it (on the rail, sky blue); the open app toggles between the rail and the
     * app (pink). A click in the app area while on the rail goes into the app and is handled there. True when the
     * click was on the rail.
     */
    protected boolean railClicked(double mx,double my) {
        if(!fold()) return false;
        if(mx>=sx() || mx<fullX() || my<fullY()+11 || my>=fullY()+fullH()) {
            if(railFocus && inside(mx,my,sx(),sy(),sw(),sh())) focusApp();
            return false;
        }
        int i=railHit(mx,my);
        if(i<0) return true;
        if(PhoneClient.App.values()[i]!=app()) PhoneClient.switchTo(PhoneClient.App.values()[i]);
        else if(railFocus) focusApp();
        else focusRail();
        return true;
    }
    /**
     * The opened foldable's page: a faint crease across the middle of the display (the hinge is horizontal in this
     * view), and on the left an app rail under the status row with the three app icons (open one framed, badges as on
     * the home page) and a themed foot: tactical corner brackets and a unit tag, or the Soppo checker strip, cyan star
     * and hazard band.
     */
    private void foldChrome(GuiGraphics g,int mx,int my) {
        int fx=fullX(),rail=rail(),top=fullY()+11,bottom=fullY()+fullH(),mid=fullY()+fullH()/2;
        g.fill(fx+rail,mid,fx+fullW(),mid+1,theme.soppo()?0x30FF6F8E:0x308FC9B2);
        g.fill(fx,top,fx+rail,bottom,theme.dark());
        g.fill(fx+rail-1,top,fx+rail,bottom,theme.headerLine());
        var apps=PhoneClient.App.values();
        int cell=railCell(),hover=railHit(mx,my);
        for(int i=0;i<apps.length;i++) {
            int cx=fx+4,cy=railCellY(i);
            boolean open=apps[i]==app();
            if(open) {
                // Sky blue while choosing on the rail, the usual frame once inside the app.
                g.fill(cx-2,cy-2,cx+cell+2,cy+cell+2,railFocus?theme.railFocus():theme.cellFrame());
                g.fill(cx-1,cy-1,cx+cell+1,cy+cell+1,theme.cell());
            } else if(hover==i) g.fill(cx-1,cy-1,cx+cell+1,cy+cell+1,theme.rowHover());
            PhoneTheme.image(g,apps[i].icon(theme),cx,cy,cell,cell);
            int badge=apps[i].badge();
            if(badge>0) {
                String count=badge>9?"9+":String.valueOf(badge);
                int bw=Math.max(7,font.width(count)*2/3+3);
                g.pose().pushPose();g.pose().translate(0,0,2);
                g.fill(cx+cell-bw+2,cy-2,cx+cell+2,cy+5,theme.badge());
                PhoneClient.text(g,Component.literal(count),cx+cell-bw/2F+2-font.width(count)*.6F/2,cy-1,.6F,theme.badgeText());
                g.pose().popPose();
            }
            if(theme.soppo() && open) PhoneClient.text(g,Component.literal("✦"),cx+cell-1,cy+cell-4,.6F,theme.online());
        }
        int foot=bottom-6;
        if(theme.soppo()) {
            theme.hazard(g,fx+3,foot-2,rail-6,4);
            theme.checker(g,fx+3,foot-8,rail-6,2,1);
            PhoneClient.text(g,Component.literal("★"),fx+rail/2F-3,foot-20,.9F,theme.online());
        } else {
            int bx=fx+4,bw=rail-9,by=foot-14;
            for(int[] c:new int[][]{{bx,1},{bx+bw,-1}}) { g.fill(c[0],by,c[0]+1,by+4,theme.accent());g.fill(Math.min(c[0],c[0]+c[1]*3),by,Math.max(c[0]+1,c[0]+c[1]*3+1),by+1,theme.accent()); }
            PhoneClient.text(g,Component.literal("TAC"),fx+rail/2F-font.width("TAC")*.6F/2-1,by+4,.6F,theme.dim());
        }
    }

    // ---- Small widgets shared by the apps ----
    static boolean inside(double mx,double my,int x,int y,int w,int h) { return mx>=x && mx<x+w && my>=y && my<y+h; }
    void button(GuiGraphics g,int x,int y,int w,int h,Component label,boolean hover,boolean active) {
        g.fill(x,y,x+w,y+h,active?theme.accent():hover?theme.buttonHover():theme.button());
        int color=active?theme.buttonText():theme.text();
        float scale=Math.min(1,(w-4F)/Math.max(1,font.width(label)));
        PhoneClient.text(g,label,x+w/2F-font.width(label)*scale/2,y+(h-8*scale)/2F,scale,color,w-4F);
    }
    /** Three equal buttons across the bottom bar; returns the index under the mouse or -1. */
    int barButton(double mx,double my,int count) {
        int left=sx()+cornerX(),right=sx()+sw()-cornerX(),gap=3,each=(right-left-gap*(count-1))/count;
        for(int i=0;i<count;i++) if(inside(mx,my,left+i*(each+gap),barTop()+1,each,BAR-4)) return i;
        return -1;
    }
    void bar(GuiGraphics g,int mx,int my,Component[] labels,int active) {
        g.fill(sx(),barTop()-1,sx()+sw(),sy()+sh(),theme.bar());
        int left=sx()+cornerX(),right=sx()+sw()-cornerX(),gap=3,each=(right-left-gap*(labels.length-1))/labels.length;
        int hover=barButton(mx,my,labels.length);
        for(int i=0;i<labels.length;i++) {
            int bx=left+i*(each+gap);
            if(keyBar==i) g.fill(bx-1,barTop(),bx+each+1,barTop()+BAR-2,theme.cellFrame());
            button(g,bx,barTop()+1,each,BAR-4,labels[i],hover==i || keyBar==i,active==i);
        }
    }
    /** Online dot and name, the usual list row. */
    void personRow(GuiGraphics g,int x,int y,int w,String name,boolean online,boolean hover,boolean selected) {
        if(selected) g.fill(x,y,x+w,y+ROW_H-1,theme.rowSelected());
        else if(hover) g.fill(x,y,x+w,y+ROW_H-1,theme.rowHover());
        g.fill(x+3,y+4,x+7,y+8,online?theme.online():theme.offline());
        g.drawString(font,name,x+11,y+2,online?theme.text():theme.offlineText(),false);
    }
    static final int ROW_H=13;
    /** Centred confirmation box; returns its rectangle {x,y,w,h}. */
    int[] confirmBox(GuiGraphics g,Component message,int mx,int my) {
        int w=Math.min(sw()-2*cornerX()-10,Math.max(120,font.width(message)+16)),h=44;
        int x=sx()+sw()/2-w/2,y=sy()+sh()/2-h/2+4;
        g.pose().pushPose();g.pose().translate(0,0,5);
        g.fill(x-1,y-1,x+w+1,y+h+1,theme.accent());
        g.fill(x,y,x+w,y+h,theme.dark());
        var lines=font.split(message,w-10);
        for(int i=0;i<Math.min(2,lines.size());i++) g.drawString(font,lines.get(i),x+w/2-font.width(lines.get(i))/2,y+5+i*10,theme.text(),false);
        int bw=46;
        for(int k=0;k<2;k++) {
            int bx=k==0?x+w/2-bw-3:x+w/2+3;
            if(keyConfirm==k) g.fill(bx-1,y+h-17,bx+bw+1,y+h-2,theme.cellFrame());
            button(g,bx,y+h-16,bw,13,Component.translatable(k==0?"phone.minecrafteft.confirm":"phone.minecrafteft.cancel"),inside(mx,my,bx,y+h-16,bw,13) || keyConfirm==k,false);
        }
        g.pose().popPose();
        return new int[]{x,y,w,h};
    }
    /** 1 = confirm, 0 = cancel, -1 = elsewhere, for a box from {@link #confirmBox}. */
    static int confirmHit(int[] box,double mx,double my) {
        if(box==null) return -1;
        int bw=46,x=box[0],y=box[1],w=box[2],h=box[3];
        if(inside(mx,my,x+w/2-bw-3,y+h-16,bw,13)) return 1;
        if(inside(mx,my,x+w/2+3,y+h-16,bw,13)) return 0;
        return -1;
    }
}
