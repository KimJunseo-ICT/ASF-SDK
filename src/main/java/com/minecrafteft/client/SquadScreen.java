package com.minecrafteft.client;

import com.minecrafteft.network.ModNetwork;
import com.minecrafteft.social.SocialActionPacket;
import com.minecrafteft.social.SocialData;
import com.minecrafteft.social.SocialSyncPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import java.util.List;

/**
 * Squad app: the squad (yourself included) as a list, with "transfer lead", "pending" (squad invites) and "kick"
 * at the bottom. Transfer and kick ask for a member, then a confirmation. Picking yourself in kick mode leaves.
 */
final class SquadScreen extends PhoneAppScreen {
    private enum Mode { LIST,LEADER,KICK,INVITES }
    private Mode mode=Mode.LIST;
    private SocialSyncPacket.Entry pending;
    private int[] box;
    private int scroll;
    /**
     * Foldable keyboard: the bottom buttons (barSel) or, in a pick/invite mode, the list (rowSel, and for invites
     * btnSel 0 accept / 1 decline); a confirmation takes Left/Right and Enter.
     */
    private boolean onList;
    private int barSel,rowSel=-1,btnSel;

    SquadScreen(float homeShown) { super(Component.translatable("phone.minecrafteft.app.squad"),homeShown); }

    @Override protected boolean back() {
        if(pending!=null) { pending=null;keyConfirm=-1;return true; }
        if(mode!=Mode.LIST) { mode=Mode.LIST;scroll=0;toBar();return true; }
        return false;
    }
    @Override protected void onFocusApp() { barSel=0;toBar(); }
    @Override protected void onFocusRail() { onList=false;rowSel=-1; }
    private void toBar() { onList=false;rowSel=-1;keyBar=appFocused() && fold()?barSel:-1; }
    private void toList() {
        if(rows().isEmpty() || mode==Mode.LIST) { toBar();return; }
        onList=true;rowSel=Math.max(0,Math.min(rowSel,rows().size()-1));btnSel=0;keyBar=-1;
    }
    private int keyRow() { return onList && appFocused()?rowSel:-1; }
    private List<SocialSyncPacket.Entry> rows() { var s=SocialClient.state();return mode==Mode.INVITES?s.invites():s.members(); }
    private int listLeft() { return sx()+cornerX(); }
    private int listRight() { return sx()+sw()-cornerX(); }
    private int listTop() { return contentTop()+12; }
    private int visible() { return Math.max(1,(barTop()-2-listTop())/ROW_H); }
    private int rowAt(double mx,double my) {
        if(mx<listLeft() || mx>=listRight() || my<listTop()) return -1;
        int i=(int)((my-listTop())/ROW_H);
        return i<visible() && i+scroll<rows().size()?i+scroll:-1;
    }

    @Override protected void page(GuiGraphics g,int mx,int my,float partial) {
        var state=SocialClient.state();
        var self=minecraft.player.getUUID();
        int left=listLeft(),right=listRight();
        // Sub-header: what the list is and what a click does.
        Component heading=switch(mode) {
            case LIST -> Component.translatable("phone.minecrafteft.squad.members",state.members().size(),SocialData.SQUAD_MAX);
            case LEADER -> Component.translatable("phone.minecrafteft.squad.pick_leader");
            case KICK -> Component.translatable("phone.minecrafteft.squad.pick_kick");
            case INVITES -> Component.translatable("phone.minecrafteft.squad.invites_hint");
        };
        PhoneClient.text(g,heading,left+2,contentTop()+2,.75F,mode==Mode.LIST?theme.accent():theme.gold());
        var rows=rows();
        scroll=Math.max(0,Math.min(scroll,rows.size()-visible()));
        int hover=pending==null?rowAt(mx,my):-1;
        if(onList) scroll=follow(scroll,rowSel,visible());
        if(rows.isEmpty()) g.drawCenteredString(font,Component.translatable(mode==Mode.INVITES?"phone.minecrafteft.squad.no_invites":"phone.minecrafteft.squad.alone"),
                sx()+sw()/2,(listTop()+barTop())/2-4,theme.dim());
        for(int i=scroll;i<Math.min(rows.size(),scroll+visible());i++) {
            var entry=rows.get(i);int y=listTop()+(i-scroll)*ROW_H;
            boolean pickable=mode!=Mode.LEADER || !entry.id().equals(self);
            personRow(g,left,y,right-left,entry.name(),entry.online(),(hover==i || keyRow()==i) && pickable && mode!=Mode.LIST,false);
            int tagX=left+13+font.width(entry.name())+4;
            if(mode==Mode.INVITES) {
                PhoneClient.text(g,Component.translatable("phone.minecrafteft.squad.invite_size",entry.size(),SocialData.SQUAD_MAX),tagX,y+3.5F,.6F,theme.dim());
                button(g,right-72,y+1,34,ROW_H-3,Component.translatable("phone.minecrafteft.accept"),hover==i && mx>=right-72 && mx<right-38 || keyRow()==i && btnSel==0,false);
                button(g,right-36,y+1,34,ROW_H-3,Component.translatable("phone.minecrafteft.decline"),hover==i && mx>=right-36 && mx<right-2 || keyRow()==i && btnSel==1,false);
                continue;
            }
            if(entry.id().equals(state.leader())) { g.drawString(font,"★",tagX,y+2,theme.gold(),false);tagX+=10; }
            if(entry.id().equals(self)) PhoneClient.text(g,Component.translatable("phone.minecrafteft.squad.you"),tagX,y+3.5F,.6F,theme.dim());
        }
        bar(g,mx,my,new Component[]{Component.translatable("phone.minecrafteft.squad.leader"),
                pendingLabel(state.invites().size()),Component.translatable("phone.minecrafteft.squad.kick")},
                switch(mode) { case LEADER -> 0;case INVITES -> 1;case KICK -> 2;default -> -1; });
        box=null;
        if(pending!=null) {
            String key=mode==Mode.LEADER?"phone.minecrafteft.squad.confirm_leader":pending.id().equals(self)?"phone.minecrafteft.squad.confirm_leave":"phone.minecrafteft.squad.confirm_kick";
            box=confirmBox(g,Component.translatable(key,pending.name()),mx,my);
        }
    }
    static Component pendingLabel(int count) {
        var label=Component.translatable("phone.minecrafteft.pending");
        return count>0?label.copy().append(" ("+count+")"):label;
    }

    @Override public boolean mouseClicked(double mx,double my,int button) {
        if(!ready || button!=0) return true;
        if(railClicked(mx,my)) return true;
        if(!appFocused()) return true;
        if(pending!=null) {
            int hit=confirmHit(box,mx,my);
            if(hit>=0) confirm(hit==1);
            return true;
        }
        int tab=barButton(mx,my,3);
        if(tab>=0) { pressBar(tab);if(fold()) { barSel=tab;toBar(); }return true; }
        int row=rowAt(mx,my);
        if(row<0) return true;
        int right=listRight();
        pickRow(row,mx>=right-72 && mx<right-38?0:mx>=right-36 && mx<right-2?1:-1);
        return true;
    }
    /** Bottom button {@code tab}: toggles its mode (transfer lead, invites, kick); false when not allowed. */
    private boolean pressBar(int tab) {
        Mode next=tab==0?Mode.LEADER:tab==1?Mode.INVITES:Mode.KICK;
        if(next!=Mode.INVITES && !SocialClient.state().inSquad()) { notice("phone.minecrafteft.squad.no_squad");return false; }
        if(next==Mode.LEADER && !SocialClient.leader()) { notice("social.minecrafteft.leader_only");return false; }
        mode=mode==next?Mode.LIST:next;scroll=0;
        return true;
    }
    /** A row picked in the current mode; {@code button} is 0 accept / 1 decline for invites (-1 elsewhere on the row). */
    private void pickRow(int row,int button) {
        var entry=rows().get(row);
        var self=minecraft.player.getUUID();
        switch(mode) {
            case LEADER -> { if(!entry.id().equals(self)) pending=entry; }
            case KICK -> {
                if(entry.id().equals(self) || SocialClient.leader()) pending=entry;
                else notice("social.minecrafteft.leader_only");
            }
            case INVITES -> {
                if(button==0) { send(SocialActionPacket.SQUAD_ACCEPT,entry);mode=Mode.LIST; }
                else if(button==1) send(SocialActionPacket.SQUAD_DECLINE,entry);
            }
            default -> { }
        }
    }
    private void confirm(boolean yes) {
        if(yes) send(mode==Mode.LEADER?SocialActionPacket.SQUAD_LEADER:SocialActionPacket.SQUAD_KICK,pending);
        pending=null;mode=Mode.LIST;keyConfirm=-1;toBar();
    }
    /**
     * Foldable keys inside the app. Bottom buttons: Left/Right choose (Left past the first goes back to the rail),
     * Enter presses, and a pick mode moves onto the list. List: Up/Down choose a member (Down past the last returns
     * to the buttons), Left/Right choose accept/decline on an invite, Enter picks. Confirmation: Left/Right, Enter.
     */
    @Override protected boolean readyKey(int key,int scan,int modifiers) {
        if(!fold()) return super.readyKey(key,scan,modifiers);
        boolean enter=key==GLFW.GLFW_KEY_ENTER || key==GLFW.GLFW_KEY_KP_ENTER;
        if(pending!=null) {
            if(keyConfirm<0) keyConfirm=0;
            if(key==GLFW.GLFW_KEY_LEFT || key==GLFW.GLFW_KEY_RIGHT) keyConfirm=1-keyConfirm;
            else if(enter) confirm(keyConfirm==0);
            return true;
        }
        var rows=rows();
        if(onList && rowSel>=rows.size()) { if(rows.isEmpty()) toBar();else rowSel=rows.size()-1; }
        if(!onList) {
            switch(key) {
                case GLFW.GLFW_KEY_LEFT -> { if(barSel==0) leftEdge();else barSel--; }
                case GLFW.GLFW_KEY_RIGHT -> barSel=Math.min(2,barSel+1);
                case GLFW.GLFW_KEY_UP -> { rowSel=rows.size()-1;toList(); }
                default -> { if(enter && pressBar(barSel)) { rowSel=0;toList(); } }
            }
            if(!onList) toBar();
            return true;
        }
        switch(key) {
            case GLFW.GLFW_KEY_UP -> rowSel=Math.max(0,rowSel-1);
            case GLFW.GLFW_KEY_DOWN -> { if(rowSel>=rows.size()-1) toBar();else rowSel++; }
            case GLFW.GLFW_KEY_LEFT -> { if(mode==Mode.INVITES && btnSel==1) btnSel=0;else toBar(); }
            case GLFW.GLFW_KEY_RIGHT -> { if(mode==Mode.INVITES) btnSel=1; }
            default -> {
                if(enter) {
                    pickRow(rowSel,mode==Mode.INVITES?btnSel:-1);
                    if(pending!=null) keyConfirm=0;
                    else if(mode==Mode.LIST) toBar();
                }
            }
        }
        return true;
    }
    @Override public boolean mouseScrolled(double mx,double my,double delta) { if(!ready) return true;scroll-=(int)Math.signum(delta);return true; }
    private static void send(int action,SocialSyncPacket.Entry entry) { ModNetwork.CHANNEL.sendToServer(SocialActionPacket.of(action,entry.id())); }
    private void notice(String key) { minecraft.player.displayClientMessage(Component.translatable(key),true); }
}
