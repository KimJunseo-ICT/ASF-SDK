package com.minecrafteft.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;
import java.util.ArrayList;
import java.util.List;

/** Messenger app: chat as "name | message" with the input bar and a send button at the bottom of the screen. */
public final class MessengerScreen extends PhoneAppScreen {
    private static final int LINE=10;
    private static MessengerScreen open;
    private int scroll;
    private EditBox input;

    MessengerScreen(float homeShown) {
        super(Component.translatable("phone.minecrafteft.app.messenger"),homeShown);
    }
    /** A message arrived while the messenger is open: stay pinned to the newest line unless scrolled back. */
    static void messageAdded() { if(open!=null && open.scroll>0) open.scroll++; }

    @Override protected void init() {
        open=this;
        String typed=input==null?"":input.getValue();
        input=new EditBox(font,0,0,100,12,Component.translatable("phone.minecrafteft.messenger.hint"));
        input.setMaxLength(256);
        input.setBordered(false);
        input.setTextColor(0xFFFFFF);
        input.setHint(Component.translatable("phone.minecrafteft.messenger.hint").withStyle(s->s.withColor(0x6F8C84)));
        input.setValue(typed);
        input.visible=ready;
        addWidget(input);
        if(ready && appFocused()) setInitialFocus(input);
        place();
    }
    @Override protected void onReady() { input.visible=true;if(appFocused()) setInitialFocus(input); }
    /** Foldable: typing starts when the messenger is entered from the rail and stops when it goes back. */
    @Override protected void onFocusApp() { setFocused(input);input.setFocused(true); }
    @Override protected void onFocusRail() { input.setFocused(false);setFocused(null); }
    @Override public void removed() { if(open==this) open=null;super.removed(); }
    @Override public void tick() { super.tick();if(input!=null) { input.tick();place(); } }

    private void place() {
        if(input==null) return;
        input.setX(sx()+cornerX()+4);input.setY(barTop()+5);input.setWidth(sendLeft()-9-(sx()+cornerX()+4));
    }
    private int sendRight() { return sx()+sw()-cornerX(); }
    private int sendLeft() { return sendRight()-37; }
    private boolean overSend(double mx,double my) { return mx>=sendLeft() && mx<sendRight() && my>=barTop() && my<sy()+sh()-3; }

    @Override protected void page(GuiGraphics g,int mouseX,int mouseY,float partial) {
        int x=sx(),y=sy(),w=sw(),h=sh();
        // Messages, newest at the bottom.
        int top=contentTop()+2,bottom=barTop()-2,textWidth=w-12;
        var rows=rows(textWidth);
        int visible=Math.max(1,(bottom-top)/LINE);
        scroll=Math.max(0,Math.min(scroll,Math.max(0,rows.size()-visible)));
        // Scissors are axis-aligned. In flight, draw only complete rows on the rotating display.
        if(ready) g.enableScissor(x,top,x+w,bottom);
        if(rows.isEmpty()) g.drawCenteredString(font,Component.translatable("phone.minecrafteft.messenger.empty"),x+w/2,(top+bottom)/2-4,theme.dim());
        int end=rows.size()-scroll;
        int limit=ready?visible+1:visible;
        for(int i=end-1,row=0;i>=0 && row<limit;i--,row++)
            g.drawString(font,rows.get(i),x+6,bottom-LINE*(row+1)+1,0xFFFFFFFF,false);
        if(ready) g.disableScissor();
        if(rows.size()>visible) {
            int track=bottom-top,thumb=Math.max(8,track*visible/rows.size());
            int max=rows.size()-visible,ty=top+(track-thumb)*(max-scroll)/Math.max(1,max);
            g.fill(x+w-3,top,x+w-2,bottom,theme.scroll());g.fill(x+w-3,ty,x+w-2,ty+thumb,theme.accent());
        }
        // Input bar and send button.
        int barTop=barTop();
        g.fill(x,barTop-1,x+w,y+h,theme.bar());
        g.fill(x+cornerX(),barTop+1,sendLeft()-4,y+h-3,theme.button());
        g.fill(x+cornerX()+1,barTop+2,sendLeft()-5,y+h-4,theme.dark());
        input.render(g,mouseX,mouseY,partial);
        button(g,sendLeft(),barTop+1,sendRight()-sendLeft(),BAR-4,Component.translatable("phone.minecrafteft.messenger.send"),overSend(mouseX,mouseY),false);
    }
    /** Wrapped rows: "name | message" for chat, grey lines for notices. */
    private List<FormattedCharSequence> rows(int width) {
        var out=new ArrayList<FormattedCharSequence>();
        for(var line:PhoneMessages.lines()) {
            Component text;
            if(line.system()) text=Component.empty().append(line.text()).withStyle(Style.EMPTY.withColor(0x9FB2BC));
            else text=Component.empty().append(line.sender().copy().withStyle(s->s.withColor(0x8FC9B2)))
                    .append(Component.literal(" | ").withStyle(s->s.withColor(0x5F7A72)))
                    .append(line.text().copy().withStyle(s->s.withColor(0xFFFFFF)));
            out.addAll(font.split(text,width));
        }
        return out;
    }

    @Override protected boolean readyKey(int key,int scan,int modifiers) {
        if(key==GLFW.GLFW_KEY_ENTER || key==GLFW.GLFW_KEY_KP_ENTER) { send();return true; }
        // Foldable: Left with the cursor at the start of the input goes back to the rail; Up/Down scroll the chat.
        if(key==GLFW.GLFW_KEY_LEFT && input.getCursorPosition()==0 && leftEdge()) return true;
        if(fold() && key==GLFW.GLFW_KEY_UP) { scroll++;return true; }
        if(fold() && key==GLFW.GLFW_KEY_DOWN) { scroll=Math.max(0,scroll-1);return true; }
        if(key==GLFW.GLFW_KEY_PAGE_UP) { scroll+=5;return true; }
        if(key==GLFW.GLFW_KEY_PAGE_DOWN) { scroll=Math.max(0,scroll-5);return true; }
        return input.keyPressed(key,scan,modifiers) || input.canConsumeInput() || super.readyKey(key,scan,modifiers);
    }
    @Override public boolean charTyped(char c,int modifiers) { return ready && appFocused() && input.charTyped(c,modifiers); }
    @Override public boolean mouseClicked(double mx,double my,int button) {
        if(!ready) return true;
        if(button==0 && railClicked(mx,my)) return true;
        if(!appFocused()) return true;
        if(button==0 && overSend(mx,my)) { send();return true; }
        input.mouseClicked(mx,my,button);
        setFocused(input);input.setFocused(true);
        return true;
    }
    @Override public boolean mouseScrolled(double mx,double my,double delta) {
        if(ready) scroll=Math.max(0,scroll+(int)Math.signum(delta));
        return true;
    }
    private void send() {
        String text=net.minecraft.util.StringUtil.trimChatMessage(org.apache.commons.lang3.StringUtils.normalizeSpace(input.getValue().trim()));
        if(text.isEmpty()) return;
        minecraft.gui.getChat().addRecentChat(text);
        if(text.startsWith("/")) minecraft.player.connection.sendCommand(text.substring(1));
        else minecraft.player.connection.sendChat(text);
        input.setValue("");scroll=0;
    }
}
