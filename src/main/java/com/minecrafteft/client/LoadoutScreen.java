package com.minecrafteft.client;

import com.minecrafteft.inventory.LoadoutMenu;
import com.minecrafteft.network.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

public final class LoadoutScreen extends AbstractContainerScreen<LoadoutMenu> {
    private final LoadoutPanel panel;
    private CreativeCatalogWindow catalog;
    private LoadoutMotion motion;
    void lift() { motion=new LoadoutMotion(); }
    boolean hasTablet() { return motion!=null; }
    void finishLift() { if(motion!=null) motion.finishLift(); }
    @Override public void onClose() {
        try {
            if(motion!=null && minecraft.screen==this) motion.lower(minecraft,width,height);
        } finally {
            super.onClose();
        }
    }
    private boolean showToggle() {return selected==1 && minecraft.player.isCreative();}
    private int toggleX() {return leftPos+565;}
    private int toggleY() {return topPos+12;}
    private boolean toggleHit(double x,double y) {return x>=toggleX() && x<toggleX()+18 && y>=toggleY() && y<toggleY()+18;}
    private boolean destroyHit(double x,double y) {
        return x>=toggleX() && x<toggleX()+18 && y>=toggleY()+20 && y<toggleY()+38;
    }
    private boolean overCatalog(double x,double y) {return showToggle() && (toggleHit(x,y) || destroyHit(x,y) || catalog!=null && catalog.contains(x,y));}
    private void drawCatalog(GuiGraphics g,float partial) {
        int x=toggleX(),y=toggleY();
        g.pose().pushPose();g.pose().translate(0,0,700);
        g.fill(x,y,x+18,y+18,0xFF253939);g.renderOutline(x,y,18,18,catalog!=null?0xFFCBDDB5:0xFF819491);
        for(int r=0;r<3;r++) for(int c=0;c<3;c++) g.fill(x+4+c*4,y+4+r*4,x+6+c*4,y+6+r*4,0xFFBACBB4);
        int binY=y+20;
        g.fill(x,binY,x+18,binY+18,0xFF382A2C);
        g.renderOutline(x,binY,18,18,destroyHit(mx,my)?0xFFFFAAA1:0xFF987B78);
        int ink=0xFFDFADA8;
        g.fill(x+4,binY+5,x+14,binY+6,ink);g.fill(x+7,binY+3,x+11,binY+5,ink);
        g.renderOutline(x+5,binY+7,8,7,ink);g.fill(x+8,binY+8,x+9,binY+12,ink);
        g.flush();g.pose().popPose();
        if(catalog!=null) catalog.draw(g,mx,my,partial);
    }
    private final SkillsView skills=new SkillsView();
    private final ProfileView profile=new ProfileView();
    private static final String[] TABS={"overview","equipment","health","skills","quests","achievements","notes"};
    private static final int NOTES=TABS.length-1;
    private final SurvivalNotesView notes=new SurvivalNotesView();
    private int selected=1;
    private double scale=1,ox,oy;
    private int mx,my;
    private boolean consumed;
    public LoadoutScreen(LoadoutMenu menu,Inventory inventory,Component title) {
        super(menu,inventory,title);panel=new LoadoutPanel(menu.loadout);imageWidth=616;imageHeight=282;
    }
    private String switchLabel() { return Component.translatable("loadout.minecrafteft.vanilla").getString(); }
    @Override protected void init() {
        super.init();
        catalog=null;
        notes.init(font,InventoryFrame.content(width,height,true));
    }
    @Override protected void containerTick() {
        super.containerTick();if(catalog!=null) catalog.tick();
        if(selected==NOTES) notes.tick();
    }
    private InventoryFrame.Bounds switchBounds() {
        var glass=InventoryFrame.glass(width,height);
        int w=Math.min(glass.width()/4,(int)Math.ceil(font.width(switchLabel())*.8)+12);
        return new InventoryFrame.Bounds(glass.right()-w-3,glass.top()+3,w,13);
    }
    private double ux(double x) { return (x-ox)/scale; }
    private double uy(double y) { return (y-oy)/scale; }
    @Override protected void renderBg(GuiGraphics g,float partial,int mouseX,int mouseY) { }
    @Override protected void renderLabels(GuiGraphics g,int mouseX,int mouseY) { }
    @Override protected void renderTooltip(GuiGraphics g,int mouseX,int mouseY) { }
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float partial) {
        if(motion!=null && motion.drawLift(g,width,height)) {
            // LoadoutPanel builds slot and scroll hitboxes while drawing. Keep them live at
            // their normal coordinates even when the moving tablet's display is still dark.
            g.enableScissor(0,0,0,0);
            try { renderInventory(g,mouseX,mouseY,partial); }
            finally { g.disableScissor(); }
            return;
        }
        renderBackground(g);
        renderInventory(g,mouseX,mouseY,partial);
        if(motion!=null) motion.illuminate(g,width,height);
    }
    private void renderInventory(GuiGraphics g,int mouseX,int mouseY,float partial) {
        InventoryFrame.draw(g,width,height);
        if(selected==NOTES) notes.render(g,mouseX,mouseY,partial);
        var placement=InventoryFrame.fit(InventoryFrame.content(width,height,true),imageWidth,imageHeight,leftPos,topPos);
        scale=placement.scale();ox=placement.offsetX();oy=placement.offsetY();mx=(int)ux(mouseX);my=(int)uy(mouseY);
        ItemStack carried=menu.getCarried();menu.setCarried(ItemStack.EMPTY);
        g.pose().pushPose();g.pose().translate(ox,oy,0);g.pose().scale((float)scale,(float)scale,1);
        try { if(inventoryTab()) super.render(g,mx,my,partial); } finally { menu.setCarried(carried); }
        if(inventoryTab()) { panel.renewed(selected==2);panel.draw(g,leftPos+4,topPos+2,mx,my,scale,ox,oy,carried); }
        else if(selected==3) skills.draw(g,leftPos+10,topPos+8,mx,my,scale,ox,oy);
        else if(selected==0) profile.draw(g,leftPos+4,topPos+2,mx,my,scale,ox,oy);
        else if(selected!=NOTES) {
            String developing=Component.translatable("menu.minecrafteft.developing").getString();
            LoadoutPanel.small(g,developing,leftPos+imageWidth/2-font.width(developing)/2,topPos+imageHeight/2,1,0xFFCCD8E3);
        }
        if(showToggle()) drawCatalog(g,partial);
        if(!carried.isEmpty()) { g.pose().pushPose();g.pose().translate(0,0,1500);InventoryItemPreview.carried(g,carried,mx,my);g.flush();g.pose().popPose(); }
        g.pose().popPose();drawTabs(g,mouseX,mouseY);hoveredSlot=getSlotUnderMouse();
        if(showToggle() && destroyHit(mx,my) && (catalog==null || !catalog.contains(mx,my))) {
            InventoryTooltipLayer.draw(g,()->g.renderTooltip(font,Component.translatable("loadout.minecrafteft.destroy"),mouseX,mouseY));
        } else if(carried.isEmpty() && showToggle() && overCatalog(mx,my)) {
            var sample=catalog==null?ItemStack.EMPTY:catalog.hover(mx,my);
            if(!sample.isEmpty()) InventoryTooltipLayer.draw(g,()->g.renderTooltip(font,sample,mouseX,mouseY));
            else if(toggleHit(mx,my)) InventoryTooltipLayer.draw(g,()->g.renderTooltip(font,Component.literal(CreativeCatalogWindow.title()),mouseX,mouseY));
        }
        var lookTip=carried.isEmpty() && inventoryTab()?panel.pickerTooltip(mx,my):java.util.List.<Component>of();
        if(!lookTip.isEmpty()) InventoryTooltipLayer.draw(g,()->g.renderTooltip(font,lookTip,java.util.Optional.empty(),mouseX,mouseY));
        if(carried.isEmpty() && hoveredSlot!=null && hoveredSlot.hasItem()) InventoryTooltipLayer.draw(g,()->g.renderTooltip(font,getTooltipFromContainerItem(hoveredSlot.getItem()),hoveredSlot.getItem().getTooltipImage(),hoveredSlot.getItem(),mouseX,mouseY));
    }
    @Override public boolean mouseClicked(double x,double y,int button) {
        if(button==0 && minecraft.player.isCreative() && switchBounds().contains(x,y)) { LoadoutClient.vanilla();return true; }
        int tab=tabAt(x,y);
        if(button==0 && tab>=0) { notes.blur();if(selected!=tab) catalog=null;selected=tab;panel.release();panel.clearHits();profile.release();hoveredSlot=null;return true; }
        double px=ux(x),py=uy(y);
        if(showToggle()) {
            if(catalog!=null && catalog.click(px,py,button,menu,hasShiftDown())) return true;
            if(destroyHit(px,py)) {
                if(button==0 && !menu.getCarried().isEmpty()) {
                    minecraft.gameMode.handleInventoryButtonClick(menu.containerId,LoadoutMenu.DESTROY_CARRIED);
                    menu.setCarried(ItemStack.EMPTY);
                }
                consumed=true;
                return true;
            }
            if(toggleHit(px,py)) {
                if(button==0) catalog=catalog==null?new CreativeCatalogWindow(leftPos+40,topPos+19):null;
                return true;
            }
        }
        if(selected==NOTES && notes.click(x,y,button)) return true;
        if(!inventoryTab()) {
            if(selected==3 && button==0 && skills.click(px,py,menu.containerId)) return true;
            if(selected==0 && button==0 && profile.click(px,py)) return true;
            if(InventoryFrame.bounds(width,height).contains(x,y)) return true;
            return super.mouseClicked(px,py,button);
        }
        if(panel.pickerClick(px,py,button)) { consumed=true;return true; }
        if(button==0 && panel.beginDrag(px,py)) return true;
        if(button==0 && panel.toggleAt(px,py)) { minecraft.gameMode.handleInventoryButtonClick(menu.containerId,0);return true; }
        Slot slot=panel.slotAt(px,py,menu.getCarried());
        if(slot!=null && (button==0 || button==1)) { slotClicked(slot,slot.index,button,hasShiftDown()?ClickType.QUICK_MOVE:ClickType.PICKUP);consumed=true;return true; }
        return super.mouseClicked(px,py,button);
    }
    @Override protected boolean hasClickedOutside(double x,double y,int left,int top,int button) {
        return !InventoryFrame.bounds(width,height).contains(ox+x*scale,oy+y*scale);
    }
    @Override public boolean mouseReleased(double x,double y,int button) { if(catalog!=null && (catalog.release() || catalog.contains(ux(x),uy(y)))) return true;notes.release();profile.release();skills.release();if(!inventoryTab()) return true;if(panel.release() || consumed) { consumed=false;return true; }return super.mouseReleased(ux(x),uy(y),button); }
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy) {
        if(catalog!=null && catalog.drag(ux(x),uy(y),leftPos,topPos,leftPos+imageWidth,topPos+imageHeight)) return true;
        if(selected==NOTES) return button==0 && notes.drag(y);
        if(selected==0) return button==0 && profile.drag(dx/scale);
        return inventoryTab() && (panel.drag(ux(x),uy(y)) || super.mouseDragged(ux(x),uy(y),button,dx/scale,dy/scale));
    }
    @Override public boolean mouseScrolled(double x,double y,double delta) {
        finishLift();
        if(catalog!=null && catalog.contains(ux(x),uy(y))) {catalog.scroll(ux(x),uy(y),delta);return true;}
        if(selected==3) return skills.scroll(ux(x),uy(y),delta);
        if(selected==NOTES) return notes.scroll(x,y,delta);
        return selected==0?profile.scroll(ux(x),uy(y),delta):inventoryTab() && panel.scroll(ux(x),uy(y),delta);
    }
    @Override public Slot getSlotUnderMouse() { return inventoryTab() && !overCatalog(mx,my)?panel.slotAt(mx,my,menu.getCarried()):null; }
    @Override public boolean charTyped(char value,int modifiers) {
        return catalog!=null && catalog.typed(value,modifiers) || selected==NOTES && notes.charTyped(value,modifiers) || super.charTyped(value,modifiers);
    }
    @Override public boolean keyPressed(int key,int scan,int modifiers) {
        // Repeating movement keys must not cut the lift short.
        if(motion!=null && inventoryTab()) {
            var keys=minecraft.options;
            if(keys.keyDrop.matches(key,scan) || keys.keyPickItem.matches(key,scan)
                    || keys.keySwapOffhand.matches(key,scan) || key==GLFW.GLFW_KEY_R) finishLift();
            for(var slot:keys.keyHotbarSlots) if(slot.matches(key,scan)) finishLift();
        }
        if(catalog!=null && catalog.key(key,scan,modifiers)) return true;
        if(selected==NOTES && notes.keyPressed(key,scan,modifiers)) return true;
        hoveredSlot=getSlotUnderMouse();
        if(inventoryTab() && key==GLFW.GLFW_KEY_R && com.minecrafteft.stash.StashMenu.isGridItem(menu.getCarried())) { minecraft.gameMode.handleInventoryButtonClick(menu.containerId,1);return true; }
        return super.keyPressed(key,scan,modifiers);
    }
    private boolean inventoryTab() { return selected==1 || selected==2; }
    private int tabWidth() {
        var glass=InventoryFrame.glass(width,height);
        int available=(minecraft.player.isCreative()?switchBounds().left()-3:glass.right())-glass.left()-3;
        return Math.max(1,Math.min(available/TABS.length,Math.max(52,glass.width()/11)));
    }
    private int tabAt(double x,double y) {
        var glass=InventoryFrame.glass(width,height);
        int start=glass.left()+3;
        if(y<glass.top()+3 || y>=glass.top()+16 || x<start || x>=start+TABS.length*tabWidth()) return -1;
        return (int)(x-start)/tabWidth();
    }
    private void drawTabs(GuiGraphics g,int mx,int my) {
        var frame=InventoryFrame.glass(width,height);int size=tabWidth(),hovered=tabAt(mx,my);
        String[][] icons={
                {"0011100","0100010","1001001","1000001","1001001","1001001","0111110"},
                {"1100011","1111111","0111110","0111110","0111110","0111110","0111110"},
                {"0011100","0011100","1111111","1111111","1111111","0011100","0011100"},
                {"0001000","1001001","0111110","0011100","0111110","0100010","1000001"},
                {"1111100","1001010","1001111","1010101","1000001","1011101","1111111"},
                {"1111111","1011101","1011101","0111110","0011100","0001000","0011100"},
                {"1111110","1010001","1011101","1010001","1011101","1010001","1111110"}};
        g.pose().pushPose();g.pose().translate(0,0,1800);
        for(int i=0;i<TABS.length;i++) {
            int left=frame.left()+3+i*size,top=frame.top()+3;boolean active=i==selected;
            g.fill(left,top,left+size-2,top+13,active?0xFFBED2AC:0xFF5D7474);
            g.fill(left+1,top+1,left+size-3,top+12,active?0xFFAFC2A0:i==hovered?0xFF344A4D:0xFF1A2A32);
            int foreground=active?0xFF172821:0xFFD3E1EA;
            for(int row=0;row<7;row++) for(int col=0;col<7;col++) if(icons[i][row].charAt(col)=='1') g.fill(left+4+col,top+3+row,left+5+col,top+4+row,foreground);
            String label=Component.translatable("menu.minecrafteft."+TABS[i]).getString();
            float labelScale=Math.min(.8F,(size-17F)/Math.max(1,font.width(label)));
            LoadoutPanel.small(g,label,left+14,top+4,labelScale,foreground);
        }
        if(minecraft.player.isCreative()) {
            var b=switchBounds();
            g.fill(b.left(),b.top(),b.right(),b.bottom(),0xFF67807B);
            g.fill(b.left()+1,b.top()+1,b.right()-1,b.bottom()-1,b.contains(mx,my)?0xFF364A4D:0xFF192B31);
            float s=Math.min(.8F,(b.width()-8F)/Math.max(1,font.width(switchLabel())));
            LoadoutPanel.small(g,switchLabel(),b.left()+4,b.top()+4,s,0xFFDFE8E0);
        }
        g.pose().popPose();
    }
}
