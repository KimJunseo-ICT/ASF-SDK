package com.minecrafteft.client;

import com.minecrafteft.inventory.*;
import com.minecrafteft.stash.StashMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import java.util.*;

/** Shared equipment surface for E-inventory and the left side of personal storage. */
public final class LoadoutPanel {
    public static final int WIDTH=438,HEIGHT=276;
    private static final int RENEWED_BOTTOM=268,VITAL_TOP=180,VITAL_HEIGHT=RENEWED_BOTTOM-VITAL_TOP;
    private final LoadoutSlots slots;
    private final boolean compact;
    private boolean renewed,healthMode;
    private final List<Hit> hits=new ArrayList<>();
    private final List<GridArea> grids=new ArrayList<>();
    private int scroll,maxScroll,x,y;
    private boolean dragging;
    private boolean statusOpen;
    /** Open dogtag/phone look picker (equipment tab only), and where its slot sits: x, y, width. */
    private SkinPicker picker;
    private int pickerSlotX,pickerSlotY,pickerSlotW;
    private int statusScroll,healthMouseX,healthMouseY;
    private double scale=1,offsetX,offsetY;
    private record Hit(Slot slot,int x,int y,int w,int h) { boolean contains(double px,double py) { return px>=x && px<x+w && py>=y && py<y+h; } }
    private record GridArea(EquipmentGrid grid,List<Slot> slots,int x,int y) { }
    public LoadoutPanel(LoadoutSlots slots) { this(slots,false); }
    public LoadoutPanel(LoadoutSlots slots,boolean compact) { this.slots=slots;this.compact=compact; }
    public void renewed(boolean health) { renewed=true;healthMode=health; }
    public void clearHits() { hits.clear();grids.clear();picker=null; }
    private int panelWidth() { return renewed?608:compact?WIDTH-54:WIDTH; }
    private int rightX() { return x+(renewed?86:compact?-54:0); }
    private int rightWidth() { return renewed?282:204; }
    private int viewportTop() { return renewed?5:29; }
    private int bottom() { return renewed?267:263; }
    public void draw(GuiGraphics g,int x,int y,int mouseX,int mouseY,double scale,double ox,double oy,ItemStack carried) {
        healthMouseX=mouseX;healthMouseY=mouseY;
        this.x=x;this.y=y;this.scale=scale;offsetX=ox;offsetY=oy;hits.clear();grids.clear();
        g.pose().pushPose();g.pose().translate(0,0,210);
        InventoryFrame.grid(g,x+4,y+22,panelWidth()-4,HEIGHT-26);
        if(renewed) drawRenewed(g,mouseX,mouseY);
        else {
        int characterX=x+(compact?12:98),characterWidth=compact?104:74,characterCenter=characterX+characterWidth/2;
        InventoryFrame.panel(g,characterX,y+28,characterWidth,144);scissor(g,characterX+1,y+29,characterX+characterWidth-1,y+171);
        try { InventoryScreen.renderEntityInInventoryFollowsMouse(g,characterCenter,y+165,59,characterCenter-mouseX,y+88-mouseY,slots.player); }
        finally { g.disableScissor(); }
        if(!compact) {
            fixed(g,slots.dogtag,x+52,y+28,42,42,"identity_tag",mouseX,mouseY);
            health(g,x+12,y+73);
        }
        String[] armor={"head","chest","legs","feet"};
        for(int i=0;i<4;i++) fixed(g,slots.armor.get(i),x+(compact?128:176),y+28+i*37,compact?36:42,33,armor[i],mouseX,mouseY);
        fixed(g,slots.hotbar.get(1),x+12,y+188,compact?104:126,34,"primary1",mouseX,mouseY);
        fixed(g,slots.hotbar.get(2),x+12,y+230,compact?104:126,34,"primary2",mouseX,mouseY);
        fixed(g,slots.hotbar.get(0),x+(compact?128:150),y+188,compact?36:68,34,"sidearm",mouseX,mouseY);
        fixed(g,slots.melee,x+(compact?128:150),y+230,compact?36:68,34,"melee",mouseX,mouseY);
        }
        int rx=rightX();
        InventoryFrame.panel(g,rx+228,y+viewportTop()-1,rightWidth(),bottom()-viewportTop()+2);
        var state=LoadoutState.of(slots.player);int bagHeight=state.backpack.size().height()*18;
        int bagTop=bagTop();
        int secureTop=bagTop+Math.max(state.backpack.size().cells()>0?52:38,bagHeight)+6;
        int recoveryTop=secureTop+Math.max(42,state.secure.size().height()*18)+18;
        boolean recovery=slots.recovery.stream().anyMatch(Slot::hasItem);
        maxScroll=Math.max(0,(recovery?recoveryTop+91:secureTop+Math.max(38,state.secure.size().height()*18))-bottom());
        scroll=Math.min(scroll,maxScroll);
        scissor(g,rx+230,y+viewportTop(),rx+228+rightWidth()-5,y+bottom());
        try {
            text(g,"pockets",rx+236,y+(renewed?12:35)-scroll,.8F,0xFFB8C4CE);
            for(int i=0;i<6;i++) {
                int pitch=renewed?38:29;
                int slotTop=renewed?27:49;
                Slot slot=slots.hotbar.get(i+3);cell(g,slot,rx+236+i*pitch,y+slotTop-scroll,renewed?34:26,renewed?27:23,mouseX,mouseY);
                small(g,Integer.toString(i+4),rx+238+i*pitch,y+slotTop+1-scroll,.55F,0xFF97A6B4);
            }
            // The off hand holds only the phone (label "phone"); F shows it in the left hand. The equipment tab shows
            // it with the dogtag under the weapons instead.
            if(!equipmentTab()) fixed(g,slots.offhand,rx+236,y+(renewed?68:82)-scroll,renewed?36:32,30,"phone",mouseX,mouseY);
            int toggleY=y+toggleTop()-scroll;
            g.fill(rx+236,toggleY,rx+246,toggleY+8,state.hideBackpack?0xFF7CBA8D:0xFF48525C);
            text(g,"backpack_visibility",rx+250,toggleY,.65F,0xFFAFBCC6);
            fixed(g,slots.bag,rx+236,y+bagTop-scroll,36,38,"backpack",mouseX,mouseY);
            if(bagHeight>0) SearchControls.button(g,slots.search,ManualSearch.OWN,state.backpack.nextHidden()>=0,rx+236,y+bagTop+39-scroll,36);
            grid(g,state.backpack,slots.backpack,rx+278,y+bagTop-scroll,mouseX,mouseY,carried);
            fixed(g,slots.pouch,rx+236,y+secureTop-scroll,36,38,"secure",mouseX,mouseY);
            grid(g,state.secure,slots.secure,rx+278,y+secureTop-scroll,mouseX,mouseY,carried);
            if(recovery) {
                text(g,"recovery",rx+236,y+recoveryTop-scroll,.7F,0xFFDFC17E);
                for(int i=0;i<36;i++) cell(g,slots.recovery.get(i),rx+236+i%10*18,y+recoveryTop+13+i/10*18-scroll,16,16,mouseX,mouseY);
            }
        } finally { g.disableScissor(); }
        int trackTop=viewportTop()+2,track=bottom()-trackTop-2,barX=rx+228+rightWidth()-4;
        g.fill(barX,y+trackTop,barX+2,y+trackTop+track,0xFF29343E);
        int visible=bottom()-viewportTop();
        int thumb=maxScroll==0?track:Math.max(18,track*visible/(visible+maxScroll));
        int thumbY=y+trackTop+(maxScroll==0?0:(track-thumb)*scroll/maxScroll);
        g.fill(barX,thumbY,barX+2,thumbY+thumb,0xFF91A5B0);
        if(picker!=null) drawPicker(g,mouseX,mouseY);
        g.pose().popPose();
    }
    /** The renewed equipment tab (not the health tab, which keeps its own layout). */
    private boolean equipmentTab() { return renewed && !healthMode; }
    /** Equipment tab: the phone left the pockets panel, so the backpack section sits higher there. */
    private int bagShift() { return equipmentTab()?44:0; }
    private int toggleTop() { return (renewed?111:119)-bagShift(); }
    private int bagTop() { return (renewed?120:128)-bagShift(); }
    // Vitals box under the portrait: the health tab keeps its old box; the equipment tab's spans portrait and armor.
    private int vitalX() { return healthMode?176:162; }
    private int vitalTop() { return healthMode?VITAL_TOP:176; }
    private int vitalWidth() { return healthMode?124:138; }
    private int vitalHeight() { return RENEWED_BOTTOM-vitalTop(); }
    // Equipment tab dogtag and phone slots, side by side under the sidearm and melee slots.
    private static final int TAG_X=12,PHONE_X=87,SKIN_Y=204,SKIN_W=69,SKIN_H=63;
    private void drawEquipment(GuiGraphics g,int mx,int my) {
        fixed(g,slots.hotbar.get(1),x+12,y+4,144,70,"primary1",mx,my);
        fixed(g,slots.hotbar.get(2),x+12,y+80,144,68,"primary2",mx,my);
        fixed(g,slots.hotbar.get(0),x+12,y+154,86,44,"sidearm",mx,my);
        fixed(g,slots.melee,x+104,y+154,52,44,"melee",mx,my);
        fixed(g,slots.dogtag,x+TAG_X,y+SKIN_Y,SKIN_W,SKIN_H,"identity_tag",mx,my,10);
        fixed(g,slots.offhand,x+PHONE_X,y+SKIN_Y,SKIN_W,SKIN_H,"phone",mx,my,10);
        boolean tagOpen=picker!=null && picker.kind==com.minecrafteft.profile.SkinUnlocks.Kind.DOGTAG;
        SkinPicker.button(g,swapX("identity_tag",x+TAG_X,SKIN_W),y+SKIN_Y+2,tagOpen);
        SkinPicker.button(g,swapX("phone",x+PHONE_X,SKIN_W),y+SKIN_Y+2,picker!=null && !tagOpen);
        InventoryFrame.panel(g,x+162,y+4,96,166);scissor(g,x+163,y+5,x+257,y+169);
        try { InventoryScreen.renderEntityInInventoryFollowsMouse(g,x+210,y+163,68,x+210-mx,y+88-my,slots.player); }
        finally { g.disableScissor(); }
        String[] armor={"head","chest","legs","feet"};
        for(int i=0;i<4;i++) fixed(g,slots.armor.get(i),x+262,y+4+i*42,38,40,armor[i],mx,my);
        if(statusOpen) {
            StatusPresentation.list(g,com.minecrafteft.status.StatusProvider.of(slots.player),x+vitalX(),y+vitalTop(),vitalWidth(),vitalHeight(),statusScroll,mx,my,scale,offsetX,offsetY,true);
        } else {
            MenuVitals.draw(g,slots.player,x+vitalX(),y+vitalTop(),vitalWidth(),vitalHeight(),false);
            StatusPresentation.button(g,x+vitalX()+vitalWidth()-10,y+vitalTop()+4,false);
        }
        var font=Minecraft.getInstance().font;
        if(picker==null && overSwap(mx,my)!=null) g.renderTooltip(font,Component.translatable("loadout.minecrafteft.skin_swap"),mx,my);
        else if(!statusOpen && mx>=x+vitalX()+vitalWidth()-10 && mx<x+vitalX()+vitalWidth()-3 && my>=y+vitalTop()+4 && my<y+vitalTop()+11)
            g.renderTooltip(font,Component.translatable("screen.minecrafteft.status_details"),mx,my);
    }
    /** The look picker opened by a slot's swap button sits just above that slot, inside the weapons column. */
    private void drawPicker(GuiGraphics g,int mx,int my) {
        var kind=picker.kind;
        var worn=kind==com.minecrafteft.profile.SkinUnlocks.Kind.DOGTAG?slots.dogtag.getItem()
                :!slots.offhand.getItem().isEmpty()?slots.offhand.getItem():slots.phone.getItem();
        int px=kind==com.minecrafteft.profile.SkinUnlocks.Kind.DOGTAG?x+TAG_X:x+PHONE_X+SKIN_W-SkinPicker.WIDTH;
        picker.draw(g,px,y+SKIN_Y-SkinPicker.HEIGHT-3,mx,my,slots.player,worn.getItem(),scale,offsetX,offsetY);
    }
    /** Swap button under the mouse: the kind it opens, or null. */
    private com.minecrafteft.profile.SkinUnlocks.Kind overSwap(double mx,double my) {
        if(!equipmentTab() || my<y+SKIN_Y+2 || my>=y+SKIN_Y+9) return null;
        int tag=swapX("identity_tag",x+TAG_X,SKIN_W),phone=swapX("phone",x+PHONE_X,SKIN_W);
        if(mx>=tag && mx<tag+7) return com.minecrafteft.profile.SkinUnlocks.Kind.DOGTAG;
        if(mx>=phone && mx<phone+7) return com.minecrafteft.profile.SkinUnlocks.Kind.PHONE;
        return null;
    }
    /**
     * Clicks for the look picker, before anything else: a swap button opens or closes its picker; with a picker open,
     * a click inside it picks or ticks, and any click outside just closes it.
     */
    public boolean pickerClick(double mx,double my,int button) {
        var kind=button==0?overSwap(mx,my):null;
        if(kind!=null) { picker=picker!=null && picker.kind==kind?null:new SkinPicker(kind);return true; }
        if(picker==null) return false;
        if(picker.contains(mx,my)) { if(button==0) picker.click(mx,my,slots.player);return true; }
        picker=null;return true;
    }
    /** Tooltip under the mouse inside the open picker: the look, or the grant checkbox hint. */
    public java.util.List<Component> pickerTooltip(double mx,double my) {
        if(picker==null || !picker.contains(mx,my)) return java.util.List.of();
        if(picker.overCheckbox(mx,my,slots.player)) return java.util.List.of(Component.translatable("loadout.minecrafteft.skin_grant"));
        var look=picker.hover(mx,my,slots.player);
        return look.isEmpty()?java.util.List.of():java.util.List.of(look.getHoverName());
    }
    private void drawRenewed(GuiGraphics g,int mx,int my) {
        if(!healthMode) { drawEquipment(g,mx,my);return; }
        picker=null;
        if(healthMode) MenuVitals.draw(g,slots.player,x+12,y+4,160,RENEWED_BOTTOM-4,true);
        else {
            fixed(g,slots.hotbar.get(1),x+12,y+4,160,72,"primary1",mx,my);
            fixed(g,slots.hotbar.get(2),x+12,y+84,160,70,"primary2",mx,my);
            fixed(g,slots.hotbar.get(0),x+12,y+162,98,42,"sidearm",mx,my);
            fixed(g,slots.melee,x+116,y+162,56,42,"melee",mx,my);
        }
        fixed(g,slots.dogtag,x+270,y+4,30,32,"identity_tag",mx,my);
        InventoryFrame.panel(g,x+176,y+4,92,168);scissor(g,x+177,y+5,x+267,y+171);
        try { InventoryScreen.renderEntityInInventoryFollowsMouse(g,x+222,y+165,68,x+222-mx,y+88-my,slots.player); }
        finally { g.disableScissor(); }
        String[] armor={"head","chest","legs","feet"};
        // The dogtag/head gap is six pixels; armor gaps are two. All four end at the portrait border.
        for(int i=0;i<4;i++) fixed(g,slots.armor.get(i),x+270,y+42+i*33,30,31,armor[i],mx,my);
        if(healthMode || statusOpen) {
            StatusPresentation.list(g,com.minecrafteft.status.StatusProvider.of(slots.player),x+176,y+VITAL_TOP,124,VITAL_HEIGHT,statusScroll,mx,my,scale,offsetX,offsetY,!healthMode);
        } else {
            MenuVitals.draw(g,slots.player,x+176,y+VITAL_TOP,124,VITAL_HEIGHT,false);
            StatusPresentation.button(g,x+290,y+VITAL_TOP+4,false);
            if(mx>=x+290 && mx<x+297 && my>=y+VITAL_TOP+4 && my<y+VITAL_TOP+11)
                g.renderTooltip(Minecraft.getInstance().font,Component.translatable("screen.minecrafteft.status_details"),mx,my);
        }
    }
    private void scissor(GuiGraphics g,int left,int top,int right,int bottom) {
        g.enableScissor((int)Math.ceil(offsetX+left*scale),(int)Math.ceil(offsetY+top*scale),
                (int)Math.floor(offsetX+right*scale),(int)Math.floor(offsetY+bottom*scale));
    }
    private void fixed(GuiGraphics g,Slot slot,int x,int y,int w,int h,String label,int mx,int my) { fixed(g,slot,x,y,w,h,label,mx,my,0); }
    /** {@code reserve}: room for a button at the top-right, left of the key badge when there is one (caption shrinks). */
    private void fixed(GuiGraphics g,Slot slot,int x,int y,int w,int h,String label,int mx,int my,int reserve) {
        // Enlarging a weapon slot must keep its original solid equipment background.
        g.fill(x,y,x+w,y+h,0xFF637A7B);
        g.fill(x+1,y+1,x+w-1,y+h-1,0xFF182931);
        String caption=Component.translatable("loadout.minecrafteft."+label).getString();
        String key=keyFor(label);
        var font=Minecraft.getInstance().font;
        int keyWidth=badgeWidth(key,w);
        small(g,caption,x+3,y+2,Math.min(.65F,(w-6F-reserve-(keyWidth==0?0:keyWidth+3))/Math.max(1,font.width(caption))),0xFFB8C4CE);
        if(keyWidth>0) {
            int keyX=x+w-keyWidth;
            g.fill(keyX,y+1,keyX+keyWidth-1,y+10,0xFF35424E);
            float keyScale=Math.min(.55F,(keyWidth-4F)/Math.max(1,font.width(key)));
            // Centred in the badge both ways (capital glyphs are 7 font pixels tall).
            g.pose().pushPose();
            g.pose().translate(keyX+(keyWidth-1)/2F-font.width(key)*keyScale/2,y+5.5F-7*keyScale/2,2);g.pose().scale(keyScale,keyScale,1);
            g.drawString(font,key,0,0,0xFFE3ECF1,false);
            g.pose().popPose();
        }
        Hit hit=new Hit(slot,x+1,y+11,w-2,h-12);hits.add(hit);
        if(hit.contains(mx,my)) g.fill(x+1,y+11,x+w-1,y+h-1,0x404D7081);
        stack(g,slot.getItem(),x+3,y+12,w-6,h-14);
    }
    /** Width of a slot's key badge (0 without a key). */
    private static int badgeWidth(String key,int w) {
        return key.isEmpty()?0:Math.max(9,Math.min(w/2,(int)Math.ceil(Minecraft.getInstance().font.width(key)*.55F)+5));
    }
    /** Left edge of a slot's swap button: the top-right corner, or just left of the key badge when the slot has one. */
    private static int swapX(String label,int slotX,int w) {
        int badge=badgeWidth(keyFor(label),w);
        return badge==0?slotX+w-9:slotX+w-badge-9;
    }
    private static String keyFor(String label) {
        var options=Minecraft.getInstance().options;
        return switch(label) {
            case "primary1" -> options.keyHotbarSlots[1].getTranslatedKeyMessage().getString();
            case "primary2" -> options.keyHotbarSlots[2].getTranslatedKeyMessage().getString();
            case "sidearm" -> options.keyHotbarSlots[0].getTranslatedKeyMessage().getString();
            case "melee" -> LoadoutClient.MELEE.getTranslatedKeyMessage().getString();
            case "offhand","phone" -> options.keySwapOffhand.getTranslatedKeyMessage().getString();
            default -> "";
        };
    }
    private void cell(GuiGraphics g,Slot slot,int x,int y,int w,int h,int mx,int my) {
        InventoryFrame.panel(g,x-1,y-1,w+2,h+2);Hit hit=new Hit(slot,x,y,w,h);hits.add(hit);
        if(hit.contains(mx,my)) g.fill(x,y,x+w,y+h,0x405A8095);
        stack(g,slot.getItem(),x+1,y+1,w-2,h-2);
    }
    private void grid(GuiGraphics g,EquipmentGrid grid,List<Slot> cells,int gx,int gy,int mx,int my,ItemStack carried) {
        var size=grid.size();if(size.cells()==0) return;
        grids.add(new GridArea(grid,cells,gx,gy));
        for(int i=0;i<size.cells();i++) {
            int cx=gx+i%size.width()*18,cy=gy+i/size.width()*18;InventoryFrame.panel(g,cx-1,cy-1,18,18);
            hits.add(new Hit(cells.get(i),cx,cy,16,16));
        }
        for(int i=0;i<size.cells();i++) {
            ItemStack item=grid.getStackInSlot(i);if(item.isEmpty()) continue;
            int cx=gx+i%size.width()*18,cy=gy+i/size.width()*18;
            int w=StashMenu.footprintWidth(item)*18-2,h=StashMenu.footprintHeight(item)*18-2;
            InventoryFrame.panel(g,cx-1,cy-1,w+2,h+2);
            if (StashMenu.isGridItem(item)) InventoryItemPreview.footprint(g,item,cx+1,cy+1,w-2,h-2,false);
            else stack(g,item,cx+1,cy+1,w-2,h-2);hits.add(new Hit(cells.get(i),cx,cy,w,h));
        }
        SearchControls.grid(g,grid,slots.search,ManualSearch.OWN,gx-1,gy-1);
        if(!carried.isEmpty() && mx>=gx && mx<gx+size.width()*18 && my>=gy && my<gy+size.height()*18) {
            var target=StashDragPlacement.target(mx,my,gx,gy,StashMenu.footprintWidth(carried),StashMenu.footprintHeight(carried));
            int col=target.column(),row=target.row(),index=target.index(size.width());
            int w=StashMenu.footprintWidth(carried)*18-2,h=StashMenu.footprintHeight(carried)*18-2;
            boolean fits=target.inside(StashMenu.footprintWidth(carried),StashMenu.footprintHeight(carried),size.width(),size.height()) && grid.canPlace(index,carried);
            int under=moneyTarget(grid,carried,target,size);
            if(under>=0) {
                // Held 마인 over a bundle with room: blue across that bundle.
                int ux=gx+under%size.width()*18,uy=gy+under/size.width()*18;
                g.fill(ux-1,uy-1,ux+17,uy+17,0xAA378BFF);
            } else g.fill(gx+col*18-1,gy+row*18-1,gx+col*18+w+1,gy+row*18+h+1,fits?0xAA39FF65:0xAACD3737);
        }
    }
    /** Anchor of a 마인 bundle under a held bundle that it can merge into, or -1. */
    private static int moneyTarget(com.minecrafteft.inventory.EquipmentGrid grid,ItemStack carried,StashDragPlacement.Target target,com.minecrafteft.inventory.StorageEquipment.Size size) {
        if(!com.minecrafteft.economy.MoneyItem.is(carried) || !target.inside(1,1,size.width(),size.height())) return -1;
        int anchor=grid.anchorAt(target.index(size.width()));
        return anchor>=0 && com.minecrafteft.economy.MoneyItem.canMerge(grid.getStackInSlot(anchor))?anchor:-1;
    }
    public Slot slotAt(double mx,double my,ItemStack carried) {
        if(picker!=null && picker.contains(mx,my)) return null;
        if(mx>=rightX()+228 && !insideViewport(mx,my)) return null;
        if(!carried.isEmpty() && insideViewport(mx,my)) for(GridArea area:grids) {
            var size=area.grid.size();
            if(mx>=area.x && mx<area.x+size.width()*18 && my>=area.y && my<area.y+size.height()*18)
            {
                var target=StashDragPlacement.target(mx,my,area.x,area.y,StashMenu.footprintWidth(carried),StashMenu.footprintHeight(carried));
                int merge=moneyTarget(area.grid,carried,target,size);
                if(merge>=0) return area.slots.get(merge);
                return target.inside(StashMenu.footprintWidth(carried),StashMenu.footprintHeight(carried),size.width(),size.height())
                        && area.grid.canPlace(target.index(size.width()),carried)?area.slots.get(target.index(size.width())):null;
            }
        }
        for(int i=hits.size()-1;i>=0;i--) if(hits.get(i).contains(mx,my)) return hits.get(i).slot;
        return null;
    }
    public boolean inside(double mx,double my) { return mx>=x+4 && mx<x+panelWidth() && my>=y+(renewed?4:22) && my<y+HEIGHT; }
    public boolean insideViewport(double mx,double my) { return mx>=rightX()+230 && mx<rightX()+228+rightWidth() && my>=y+viewportTop() && my<y+bottom(); }
    public boolean scroll(double mx,double my,double delta) {
        if(picker!=null && picker.contains(mx,my)) { picker.scroll(delta,slots.player);return true; }
        if(!compact && (statusOpen || healthMode) && overHealth(mx,my)) {
            int max=Math.max(0,StatusPresentation.rows(com.minecrafteft.status.StatusProvider.of(slots.player)).size()*23-(renewed?vitalHeight()-19:80));
            statusScroll=Math.max(0,Math.min(max,statusScroll-(int)Math.signum(delta)*23));return true;
        }
        if(!insideViewport(mx,my)) return false;scroll=Math.max(0,Math.min(maxScroll,scroll-(int)Math.signum(delta)*18));return true;
    }
    private boolean overHealth(double mx,double my) { return renewed?mx>=x+vitalX() && mx<x+vitalX()+vitalWidth() && my>=y+vitalTop() && my<y+RENEWED_BOTTOM:mx>=x+12 && mx<x+94 && my>=y+73 && my<y+172; }
    public boolean toggleAt(double mx,double my) { int top=y+toggleTop()-scroll;return insideViewport(mx,my) && mx>=rightX()+236 && mx<rightX()+270 && my>=top && my<top+8; }
    public boolean beginDrag(double mx,double my) {
        int searchTop=y+bagTop()+39-scroll;
        if(insideViewport(mx,my) && mx>=rightX()+236 && mx<rightX()+272 && my>=searchTop && my<searchTop+11
                && LoadoutState.of(slots.player).backpack.nextHidden()>=0) {
            SearchControls.click(slots.search,ManualSearch.OWN,true);return true;
        }
        if(!compact && overHealth(mx,my)) {
            int bx=x+(renewed?vitalX()+vitalWidth()-10:84),by=y+(renewed?vitalTop()+4:77);
            if(!healthMode && mx>=bx && mx<bx+7 && my>=by && my<by+7) { statusOpen=!statusOpen;statusScroll=0; }
            return true;
        }
        if(mx<rightX()+228+rightWidth()-6 || mx>=rightX()+228+rightWidth()+2 || my<y+viewportTop() || my>=y+bottom()) return false;
        dragging=true;drag(mx,my);return true;
    }
    public boolean drag(double mx,double my) { if(!dragging) return false;int top=viewportTop()+2;scroll=(int)(Math.max(0,Math.min(1,(my-y-top)/(bottom()-top-2)))*maxScroll);return true; }
    public boolean release() { boolean was=dragging;dragging=false;return was; }
    public static void stack(GuiGraphics g,ItemStack stack,int x,int y,int w,int h) {
        if(stack.isEmpty() || w<=0 || h<=0) return;
        if((StashMenu.isTaczGun(stack) || StashMenu.isWeaponCase(stack)) && TaczGunPreviewRenderer.render(g,stack,x,y,w,h,false)) return;
        float s=Math.min(w,h)/16F;g.pose().pushPose();g.pose().translate(x+(w-16*s)/2,y+(h-16*s)/2,120);g.pose().scale(s,s,1);
        g.renderItem(stack,0,0);g.renderItemDecorations(Minecraft.getInstance().font,stack,0,0);g.pose().popPose();
    }
    public static void box(GuiGraphics g,int x,int y,int w,int h) {
        g.fill(x,y,x+w,y+h,0xFF5B6871);g.fill(x+1,y+1,x+w-1,y+h-1,0xFF202B34);
    }
    public static void small(GuiGraphics g,String value,int x,int y,float scale,int color) {
        g.pose().pushPose();g.pose().translate(x,y,2);g.pose().scale(scale,scale,1);g.drawString(Minecraft.getInstance().font,value,0,0,color,false);g.pose().popPose();
    }
    static void centered(GuiGraphics g,String value,float centerX,int y,float scale,int color) {
        small(g,value,Math.round(centerX-Minecraft.getInstance().font.width(value)*scale/2),y,scale,color);
    }
    private static void text(GuiGraphics g,String key,int x,int y,float scale,int color) { small(g,Component.translatable("loadout.minecrafteft."+key).getString(),x,y,scale,color); }
    private void health(GuiGraphics g,int x,int y) {
        if(statusOpen) { StatusPresentation.list(g,com.minecrafteft.status.StatusProvider.of(slots.player),x,y,statusScroll,healthMouseX,healthMouseY,scale,offsetX,offsetY);return; }
        var vitals=slots.player.getCapability(com.minecrafteft.vitals.VitalProvider.CAPABILITY).resolve().orElse(null);
        double hp=vitals==null?100:vitals.health(),energy=vitals==null?100:vitals.energy(),hydration=vitals==null?100:vitals.hydration();
        double maximum=vitals==null?100:vitals.maxHealth(),fraction=Math.max(0,Math.min(1,hp/maximum));
        int color=fraction>.5?0xFFB8D9BD:fraction>.2?0xFFE5C86B:0xFFEF615A;
        int innerWidth=74;
        InventoryFrame.panel(g,x,y,82,99);g.fill(x+4,y+4,x+78,y+44,0xFF152029);
        String status=switch(InventoryVitalWaveform.severity(fraction)) { case 0 -> "stable";case 1 -> "caution";default -> "danger"; };
        small(g,Component.translatable("screen.minecrafteft.vital_"+status).getString(),x+6,y+6,.55F,color);
        double now=net.minecraft.Util.getMillis()/1000D;
        int previous=0;
        for(int pixel=0;pixel<innerWidth;pixel++) {
            double start=now-InventoryVitalWaveform.WINDOW_SECONDS*(innerWidth-pixel)/innerWidth;
            double end=start+InventoryVitalWaveform.WINDOW_SECONDS/innerWidth;
            var range=InventoryVitalWaveform.range(fraction,start,end);
            int py=y+27-(int)Math.round(14*range.last());
            int top=y+27-(int)Math.round(14*range.maximum()),bottom=y+27-(int)Math.round(14*range.minimum());
            if(pixel==0) previous=py;
            g.fill(x+4+pixel,Math.min(top,previous),x+5+pixel,Math.max(bottom,previous)+1,color);previous=py;
        }
        // Current/max HP belongs between the waveform and health bar.
        centered(g,String.format(java.util.Locale.ROOT,"%.1f / %.0f",hp,maximum),x+41,y+49,.7F,0xFFD3DEE5);
        VitalHud.gauge(g,x+5,y+60,72,8,fraction,color);
        centered(g,(int)Math.ceil(fraction*100)+"%",x+41,y+61,.65F,0xFFFFFFFF);
        vitalRow(g,"energy",energy,x,y+77,energy<=10?0xFFFF625C:0xFFE7CE77);
        vitalRow(g,"hydration",hydration,x,y+89,hydration<=10?0xFFFF625C:0xFF71C5FF);
        StatusPresentation.button(g,x+72,y+4,false);
        if(healthMouseX>=x+72 && healthMouseX<x+79 && healthMouseY>=y+4 && healthMouseY<y+11)
            g.renderTooltip(Minecraft.getInstance().font,Component.translatable("screen.minecrafteft.status_details"),healthMouseX,healthMouseY);
    }
    private static void vitalRow(GuiGraphics g,String icon,double value,int x,int y,int color) {
        g.setColor(1,1,1,1);
        VitalHud.icon(g,VitalHud.statusIcon(icon),x+4,y-2,10);
        VitalHud.gauge(g,x+20,y,57,6,Math.max(0,Math.min(1,value/100)),color);
        centered(g,(int)Math.ceil(value)+"%",x+48.5F,y,.55F,0xFFFFFFFF);
    }
}
