package com.minecrafteft.client;

import com.minecrafteft.network.ModNetwork;
import com.minecrafteft.social.SocialActionPacket;
import com.minecrafteft.social.SocialSyncPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Contacts app: the contact list, with "add contact" (search players on the server by name and send a request),
 * "pending" (incoming requests) and "delete contact" at the bottom. Clicking a contact opens a small menu at the
 * click point with "squad invite".
 */
final class ContactsScreen extends PhoneAppScreen {
    private enum Mode { LIST,ADD,REQUESTS,DELETE }
    private static final int MENU_W=64,MENU_H=14;
    private Mode mode=Mode.LIST;
    private EditBox search;
    private SocialSyncPacket.Entry pending,menuFor;
    private int menuX,menuY,scroll;
    private int[] box;
    /**
     * Foldable keyboard: the bottom buttons (barSel) or the list (rowSel; -1 = the search box in "add contact"; btnSel
     * 0 accept / 1 decline on a request). The invite menu and the confirmation take Enter (and Left/Right).
     */
    private boolean onList,menuKey;
    private int barSel,rowSel=-1,btnSel;

    ContactsScreen(float homeShown) { super(Component.translatable("phone.minecrafteft.app.contacts"),homeShown); }

    @Override protected void init() {
        String typed=search==null?"":search.getValue();
        search=new EditBox(font,0,0,100,12,Component.translatable("phone.minecrafteft.contacts.search"));
        search.setMaxLength(16);search.setBordered(false);search.setTextColor(0xFFFFFF);
        search.setHint(Component.translatable("phone.minecrafteft.contacts.search").withStyle(s->s.withColor(0x6F8C84)));
        search.setValue(typed);
        search.visible=mode==Mode.ADD;
        addWidget(search);
        place();
    }
    @Override public void tick() { super.tick();search.tick();place(); }
    private void place() { search.setX(listLeft()+4);search.setY(contentTop()+3);search.setWidth(listRight()-listLeft()-8); }
    private void setMode(Mode next) {
        mode=mode==next?Mode.LIST:next;scroll=0;menuFor=null;pending=null;keyConfirm=-1;
        search.visible=mode==Mode.ADD;
        if(mode==Mode.ADD) { search.setValue("");setFocused(search);search.setFocused(true); }
        else { search.setFocused(false);setFocused(null); }
    }
    @Override protected boolean back() {
        if(pending!=null) { pending=null;keyConfirm=-1;return true; }
        if(menuFor!=null) { menuFor=null;return true; }
        if(mode!=Mode.LIST) { setMode(mode);toBar();return true; }
        return false;
    }
    @Override protected void onFocusApp() { barSel=0;toBar();if(mode==Mode.ADD) { setFocused(search);search.setFocused(true); } }
    @Override protected void onFocusRail() { onList=false;rowSel=-1;menuFor=null;search.setFocused(false);setFocused(null); }
    private void toBar() { onList=false;rowSel=-1;keyBar=appFocused() && fold()?barSel:-1; }
    /** Onto the list: the search box first in "add contact", else the first (or kept) row; nothing to pick stays on the buttons. */
    private void toList(int row) {
        if(mode==Mode.ADD) { onList=true;rowSel=Math.min(row,rows().size()-1);keyBar=-1;return; }
        if(rows().isEmpty()) { toBar();return; }
        onList=true;rowSel=Math.max(0,Math.min(row,rows().size()-1));btnSel=0;keyBar=-1;
    }
    private int keyRow() { return onList && appFocused()?rowSel:-1; }

    // ---- Lists ----
    /** Players on the server, other than yourself and existing contacts, whose name contains the search text. */
    private List<SocialSyncPacket.Entry> matches() {
        var out=new ArrayList<SocialSyncPacket.Entry>();
        var connection=minecraft.getConnection();
        if(connection==null) return out;
        String query=search.getValue().trim().toLowerCase(Locale.ROOT);
        var contacts=SocialClient.state().contacts();
        for(var info:connection.getOnlinePlayers()) {
            var profile=info.getProfile();
            if(profile.getId().equals(minecraft.player.getUUID())) continue;
            if(contacts.stream().anyMatch(c->c.id().equals(profile.getId()))) continue;
            if(!query.isEmpty() && !profile.getName().toLowerCase(Locale.ROOT).contains(query)) continue;
            out.add(new SocialSyncPacket.Entry(profile.getId(),profile.getName(),true,0));
        }
        out.sort((a,b)->a.name().compareToIgnoreCase(b.name()));
        return out;
    }
    private List<SocialSyncPacket.Entry> rows() {
        return switch(mode) {
            case ADD -> matches();
            case REQUESTS -> SocialClient.state().requests();
            default -> SocialClient.state().contacts();
        };
    }
    private int listLeft() { return sx()+cornerX(); }
    private int listRight() { return sx()+sw()-cornerX(); }
    private int listTop() { return contentTop()+(mode==Mode.ADD?17:12); }
    private int visible() { return Math.max(1,(barTop()-2-listTop())/ROW_H); }
    private int rowAt(double mx,double my) {
        if(mx<listLeft() || mx>=listRight() || my<listTop()) return -1;
        int i=(int)((my-listTop())/ROW_H);
        return i<visible() && i+scroll<rows().size()?i+scroll:-1;
    }

    // ---- Drawing ----
    @Override protected void page(GuiGraphics g,int mx,int my,float partial) {
        var state=SocialClient.state();
        int left=listLeft(),right=listRight();
        if(mode==Mode.ADD) {
            g.fill(left,contentTop()+1,right,contentTop()+14,theme.button());
            g.fill(left+1,contentTop()+2,right-1,contentTop()+13,theme.dark());
            search.render(g,mx,my,partial);
        } else {
            Component heading=switch(mode) {
                case REQUESTS -> Component.translatable("phone.minecrafteft.contacts.requests_hint");
                case DELETE -> Component.translatable("phone.minecrafteft.contacts.pick_delete");
                default -> Component.translatable("phone.minecrafteft.contacts.count",state.contacts().size());
            };
            PhoneClient.text(g,heading,left+2,contentTop()+2,.75F,mode==Mode.LIST?theme.accent():theme.gold());
        }
        var rows=rows();
        scroll=Math.max(0,Math.min(scroll,rows.size()-visible()));
        int hover=pending==null && menuFor==null?rowAt(mx,my):-1;
        if(onList) scroll=follow(scroll,rowSel,visible());
        if(rows.isEmpty()) {
            String key=switch(mode) { case ADD -> "phone.minecrafteft.contacts.no_match";case REQUESTS -> "phone.minecrafteft.contacts.no_requests";default -> "phone.minecrafteft.contacts.empty"; };
            g.drawCenteredString(font,Component.translatable(key),sx()+sw()/2,(listTop()+barTop())/2-4,theme.dim());
        }
        for(int i=scroll;i<Math.min(rows.size(),scroll+visible());i++) {
            var entry=rows.get(i);int y=listTop()+(i-scroll)*ROW_H;
            boolean key=keyRow()==i;
            personRow(g,left,y,right-left,entry.name(),entry.online(),hover==i || key,menuFor!=null && menuFor.id().equals(entry.id()));
            if(mode==Mode.REQUESTS) {
                button(g,right-72,y+1,34,ROW_H-3,Component.translatable("phone.minecrafteft.accept"),hover==i && mx>=right-72 && mx<right-38 || key && btnSel==0,false);
                button(g,right-36,y+1,34,ROW_H-3,Component.translatable("phone.minecrafteft.decline"),hover==i && mx>=right-36 && mx<right-2 || key && btnSel==1,false);
            } else if(mode==Mode.ADD) {
                button(g,right-38,y+1,36,ROW_H-3,Component.translatable("phone.minecrafteft.contacts.send"),hover==i && mx>=right-38 || key,false);
            }
        }
        bar(g,mx,my,new Component[]{Component.translatable("phone.minecrafteft.contacts.add"),
                SquadScreen.pendingLabel(state.requests().size()),Component.translatable("phone.minecrafteft.contacts.delete")},
                switch(mode) { case ADD -> 0;case REQUESTS -> 1;case DELETE -> 2;default -> -1; });
        if(menuFor!=null) {
            // Small menu at the click point, kept on the phone screen.
            g.pose().pushPose();g.pose().translate(0,0,5);
            g.fill(menuX-1,menuY-1,menuX+MENU_W+1,menuY+MENU_H+1,theme.accent());
            boolean over=inside(mx,my,menuX,menuY,MENU_W,MENU_H) || menuKey;
            g.fill(menuX,menuY,menuX+MENU_W,menuY+MENU_H,over?theme.rowSelected():theme.dark());
            g.drawString(font,Component.translatable("phone.minecrafteft.contacts.invite"),menuX+4,menuY+3,theme.text(),false);
            g.pose().popPose();
        }
        box=pending==null?null:confirmBox(g,Component.translatable("phone.minecrafteft.contacts.confirm_delete",pending.name()),mx,my);
    }

    // ---- Input ----
    @Override public boolean mouseClicked(double mx,double my,int button) {
        if(!ready || button!=0) return true;
        if(railClicked(mx,my)) return true;
        if(!appFocused()) return true;
        if(pending!=null) {
            int hit=confirmHit(box,mx,my);
            if(hit>=0) confirm(hit==1);
            return true;
        }
        if(menuFor!=null) {
            if(inside(mx,my,menuX,menuY,MENU_W,MENU_H)) send(SocialActionPacket.SQUAD_INVITE,menuFor);
            menuFor=null;
            return true;
        }
        int tab=barButton(mx,my,3);
        if(tab>=0) { setMode(tab==0?Mode.ADD:tab==1?Mode.REQUESTS:Mode.DELETE);if(fold()) { barSel=tab;toBar(); }return true; }
        if(mode==Mode.ADD && search.mouseClicked(mx,my,button)) { setFocused(search);return true; }
        int row=rowAt(mx,my);
        if(row<0) return true;
        var entry=rows().get(row);
        int right=listRight();
        switch(mode) {
            case LIST -> openMenu(entry,mx,my,false);
            case DELETE -> pending=entry;
            case REQUESTS -> {
                if(mx>=right-72 && mx<right-38) send(SocialActionPacket.CONTACT_ACCEPT,entry);
                else if(mx>=right-36 && mx<right-2) send(SocialActionPacket.CONTACT_DECLINE,entry);
            }
            case ADD -> { if(mx>=right-38) request(entry.name()); }
        }
        return true;
    }
    private void openMenu(SocialSyncPacket.Entry entry,double mx,double my,boolean key) {
        menuFor=entry;menuKey=key;
        menuX=(int)Math.max(sx()+2,Math.min(mx,sx()+sw()-MENU_W-2));
        menuY=(int)Math.max(sy()+2,Math.min(my,sy()+sh()-MENU_H-2));
    }
    private void confirm(boolean yes) {
        if(yes) send(SocialActionPacket.CONTACT_DELETE,pending);
        // Same as before: setMode toggles delete mode off, back to the contact list.
        pending=null;keyConfirm=-1;setMode(Mode.DELETE);
        if(fold()) toBar();
    }
    /**
     * Foldable keys inside the app, like the squad app: bottom buttons with Left/Right (Left past the first goes back
     * to the rail) and Enter; Up onto the list, Up/Down through it (Down past the last returns to the buttons).
     * Enter on a contact opens the invite menu (Enter again invites), on a request accepts or declines (Left/Right),
     * in delete mode asks to confirm (Left/Right, Enter). In "add contact" the search box takes typing and the cursor
     * keys, Down walks the matches and Enter sends the request to the chosen one (or as before from the box).
     */
    private boolean foldKey(int key,int scan,int modifiers) {
        boolean enter=key==GLFW.GLFW_KEY_ENTER || key==GLFW.GLFW_KEY_KP_ENTER;
        if(pending!=null) {
            if(keyConfirm<0) keyConfirm=0;
            if(key==GLFW.GLFW_KEY_LEFT || key==GLFW.GLFW_KEY_RIGHT) keyConfirm=1-keyConfirm;
            else if(enter) confirm(keyConfirm==0);
            return true;
        }
        if(menuFor!=null) {
            if(enter) send(SocialActionPacket.SQUAD_INVITE,menuFor);
            if(enter || key==GLFW.GLFW_KEY_LEFT) menuFor=null;
            return true;
        }
        var rows=rows();
        if(onList && rowSel>=rows.size()) rowSel=rows.size()-1;
        if(onList && mode!=Mode.ADD && rows.isEmpty()) toBar();
        if(!onList) {
            switch(key) {
                case GLFW.GLFW_KEY_LEFT -> { if(barSel==0) leftEdge();else barSel--; }
                case GLFW.GLFW_KEY_RIGHT -> barSel=Math.min(2,barSel+1);
                case GLFW.GLFW_KEY_UP -> toList(mode==Mode.ADD?-1:rows.size()-1);
                default -> {
                    if(enter) {
                        setMode(barSel==0?Mode.ADD:barSel==1?Mode.REQUESTS:Mode.DELETE);
                        if(mode!=Mode.LIST) toList(mode==Mode.ADD?-1:0);
                    }
                }
            }
            if(!onList) toBar();
            return true;
        }
        if(mode==Mode.ADD) {
            if(key==GLFW.GLFW_KEY_DOWN) { if(rowSel>=rows.size()-1) toBar();else rowSel++;return true; }
            if(key==GLFW.GLFW_KEY_UP) { rowSel=Math.max(-1,rowSel-1);return true; }
            if(enter && rowSel>=0) { request(rows.get(rowSel).name());rowSel=-1;return true; }
            return false;
        }
        switch(key) {
            case GLFW.GLFW_KEY_UP -> rowSel=Math.max(0,rowSel-1);
            case GLFW.GLFW_KEY_DOWN -> { if(rowSel>=rows.size()-1) toBar();else rowSel++; }
            case GLFW.GLFW_KEY_LEFT -> { if(mode==Mode.REQUESTS && btnSel==1) btnSel=0;else toBar(); }
            case GLFW.GLFW_KEY_RIGHT -> { if(mode==Mode.REQUESTS) btnSel=1; }
            default -> {
                if(!enter) break;
                var entry=rows.get(rowSel);
                switch(mode) {
                    case LIST -> openMenu(entry,listRight()-MENU_W-4,listTop()+(rowSel-scroll)*ROW_H+ROW_H-2,true);
                    case DELETE -> { pending=entry;keyConfirm=0; }
                    case REQUESTS -> send(btnSel==0?SocialActionPacket.CONTACT_ACCEPT:SocialActionPacket.CONTACT_DECLINE,entry);
                    default -> { }
                }
            }
        }
        return true;
    }
    @Override protected boolean readyKey(int key,int scan,int modifiers) {
        if(fold() && foldKey(key,scan,modifiers)) return true;
        if(mode==Mode.ADD) {
            if(key==GLFW.GLFW_KEY_ENTER || key==GLFW.GLFW_KEY_KP_ENTER) {
                // Enter sends to the exact name typed, or to the only match.
                var matches=matches();String typed=search.getValue().trim();
                if(matches.size()==1) request(matches.get(0).name());
                else if(!typed.isEmpty()) request(typed);
                return true;
            }
            return search.keyPressed(key,scan,modifiers) || search.canConsumeInput() || super.readyKey(key,scan,modifiers);
        }
        return super.readyKey(key,scan,modifiers);
    }
    @Override public boolean charTyped(char c,int modifiers) { return ready && appFocused() && mode==Mode.ADD && search.charTyped(c,modifiers); }
    @Override public boolean mouseScrolled(double mx,double my,double delta) { if(!ready) return true;scroll-=(int)Math.signum(delta);menuFor=null;return true; }
    private void request(String name) { ModNetwork.CHANNEL.sendToServer(SocialActionPacket.request(name));search.setValue(""); }
    private static void send(int action,SocialSyncPacket.Entry entry) { ModNetwork.CHANNEL.sendToServer(SocialActionPacket.of(action,entry.id())); }
}
