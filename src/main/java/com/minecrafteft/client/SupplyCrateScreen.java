package com.minecrafteft.client;

import com.minecrafteft.farming.*;
import com.minecrafteft.network.ModNetwork;
import com.minecrafteft.stash.StashMenu;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;
import static com.minecrafteft.farming.CrateActionPacket.Action.*;

public final class SupplyCrateScreen extends AbstractContainerScreen<SupplyCrateMenu> {
    private static final int CELL=28;
    static final ResourceLocation HATCH=ResourceLocation.fromNamespaceAndPath("minecrafteft","textures/gui/unknown_supply.png");
    private final LoadoutPanel panel;
    private FodsCatalog catalog;
    private boolean marking,pickedFromCatalog;
    private ItemStack sample=ItemStack.EMPTY;
    private double scale=1,ox,oy;
    private int mx,my;
    public SupplyCrateScreen(SupplyCrateMenu menu,Inventory inv,Component title) {
        super(menu,inv,title);imageWidth=608;imageHeight=284;
        panel=new LoadoutPanel(menu.loadout,true);
    }
    @Override protected void init() {
        super.init();
        if(menu.editor) {
            if(catalog==null) catalog=new FodsCatalog();
            catalog.layout(leftPos+78,topPos+39);
        }
    }
    @Override protected void containerTick() {super.containerTick();if(catalog!=null) catalog.tick();}
    private int gx() {return leftPos+409;}
    private int gy() {return topPos+74;}
    private int cell(double x,double y) {
        if(x<gx() || y<gy() || x>=gx()+menu.width*CELL || y>=gy()+menu.height*CELL) return -1;
        return (int)(y-gy())/CELL*menu.width+(int)(x-gx())/CELL;
    }
    private int placingCell(double x,double y,ItemStack item) {
        int w=StashMenu.footprintWidth(item),h=StashMenu.footprintHeight(item);
        int col=(int)Math.floor((x-gx())/CELL-(w-1)*.5),row=(int)Math.floor((y-gy())/CELL-(h-1)*.5);
        return col<0 || row<0 || col+w>menu.width || row+h>menu.height?-1:row*menu.width+col;
    }
    private boolean fits(int at,ItemStack item) {
        if(at<0) return false;
        int a=menu.anchor(at);
        if(a>=0) return !menu.unknown(a) && com.minecrafteft.inventory.EquipmentGrid.canMergeSupplies(menu.shown(a),item);
        for(int dy=0;dy<StashMenu.footprintHeight(item);dy++) for(int dx=0;dx<StashMenu.footprintWidth(item);dx++)
            if(menu.anchor(at+dy*menu.width+dx)>=0) return false;
        return true;
    }
    private ItemStack holding() {return sample.isEmpty()?menu.getCarried():sample;}
    private static String tr(String key) {return Component.translatable("farming.minecrafteft."+key).getString();}
    @Override protected void renderBg(GuiGraphics g,float partial,int x,int y) { }
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float partial) {
        renderBackground(g);InventoryFrame.draw(g,width,height);
        var p=InventoryFrame.fit(width,height,imageWidth,imageHeight,leftPos,topPos);
        scale=p.scale();ox=p.offsetX();oy=p.offsetY();
        mx=(int)Math.floor((mouseX-ox)/scale);my=(int)Math.floor((mouseY-oy)/scale);
        g.pose().pushPose();g.pose().translate(ox,oy,0);g.pose().scale((float)scale,(float)scale,1);
        if(menu.editor) {
            LoadoutPanel.small(g,tr("catalog"),leftPos+23,topPos+12,.95F,0xFFDCE7DA);
            catalog.draw(g,mx,my,partial);
            LoadoutPanel.small(g,tr("catalog_hint"),leftPos+76,topPos+252,.73F,0xFFAFBDB9);
        } else {
            LoadoutPanel.small(g,Component.translatable("container.minecrafteft.loadout").getString(),leftPos+12,topPos+10,.85F,0xFFE5EDF3);
            panel.draw(g,leftPos+4,topPos+2,mx,my,scale,ox,oy,menu.getCarried());
        }
        int x=gx(),y=gy();
        g.fill(x-19,topPos+12,x-18,topPos+268,0xFF617575);
        LoadoutPanel.small(g,title.getString(),x,topPos+13,.95F,0xFFE4ECE5);
        LoadoutPanel.small(g,menu.width+" × "+menu.height,x,topPos+29,.65F,0xFFADC1B7);
        if(menu.editor) {button(g,x,"mark",marking);button(g,x+86,"all_unknown",false);}
        for(int i=0;i<menu.size();i++) InventoryFrame.panel(g,x+i%menu.width*CELL,y+i/menu.width*CELL,CELL,CELL);
        for(int i=0;i<menu.size();i++) {
            int w=menu.widthAt(i)*CELL,h=menu.heightAt(i)*CELL;
            if(w==0 || h==0) continue;
            int left=x+i%menu.width*CELL,top=y+i/menu.width*CELL;
            InventoryFrame.panel(g,left,top,w,h);
            var item=menu.shown(i);
            if(!item.isEmpty()) {
                if(StashMenu.isGridItem(item)) InventoryItemPreview.footprint(g,item,left+2,top+2,w-4,h-4,false);
                else LoadoutPanel.stack(g,item,left+2,top+2,w-4,h-4);
            }
            if(menu.unknown(i)) {
                g.pose().pushPose();g.pose().translate(0,0,240);
                RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
                g.setColor(1,1,1,menu.editor?.42F:1F);
                g.blit(HATCH,left+1,top+1,w-2,h-2,0,0,w-2,h-2,8,8);
                g.setColor(1,1,1,1);RenderSystem.disableBlend();
                if(!menu.editor && menu.searching()==i) sweep(g,left+1,top+1,w-2,h-2,(menu.progress()+partial)/LootInventory.SEARCH_TICKS);
                g.pose().popPose();
            }
        }
        var held=holding();
        if(!held.isEmpty() && cell(mx,my)>=0) {
            int at=placingCell(mx,my,held);
            if(at>=0) {
                int left=x+at%menu.width*CELL,top=y+at/menu.width*CELL;
                g.fill(left,top,left+StashMenu.footprintWidth(held)*CELL,top+StashMenu.footprintHeight(held)*CELL,
                        fits(at,held)?0xAA39FF65:0xAACD3737);
            }
        }
        if(!menu.editor && menu.searching()>=0) LoadoutPanel.small(g,tr(menu.ownsSearch()?"searching":"observing"),x,y+menu.height*CELL+8,.78F,0xFFB1C8AD);
        if(!held.isEmpty()) {
            g.pose().pushPose();g.pose().translate(0,0,1500);InventoryItemPreview.carried(g,held,mx,my);g.flush();g.pose().popPose();
        }
        g.pose().popPose();
        hoveredSlot=getSlotUnderMouse();
        if(held.isEmpty()) {
            int c=cell(mx,my),a=c<0?-1:menu.anchor(c);
            ItemStack tip=a>=0?menu.shown(a):menu.editor?catalog.at(mx,my):hoveredSlot!=null?hoveredSlot.getItem():ItemStack.EMPTY;
            if(!tip.isEmpty()) InventoryTooltipLayer.draw(g,()->g.renderTooltip(font,getTooltipFromContainerItem(tip),tip.getTooltipImage(),tip,mouseX,mouseY));
        }
    }
    private void button(GuiGraphics g,int x,String key,boolean selected) {
        int top=topPos+45;
        InventoryFrame.panel(g,x,top,82,19);
        if(selected || mx>=x && mx<x+82 && my>=top && my<top+19) g.fill(x+1,top+1,x+81,top+18,selected?0xFF436553:0xFF33484C);
        var s=tr(key);LoadoutPanel.small(g,s,x+4,top+6,Math.min(.72F,74F/Math.max(1,font.width(s))),0xFFDFE8E0);
    }
    static void sweep(GuiGraphics g,int x,int y,int w,int h,float progress) {
        // A clockwise fan clipped to the item's rectangular footprint.
        g.flush();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        var v=Tesselator.getInstance().getBuilder();v.begin(VertexFormat.Mode.TRIANGLE_FAN,DefaultVertexFormat.POSITION_COLOR);
        var pose=g.pose().last().pose();
        float cx=x+w/2F,cy=y+h/2F;
        v.vertex(pose,cx,cy,2).color(186,215,205,115).endVertex();
        double end=Math.max(0,Math.min(1,progress))*Math.PI*2,corner=Math.atan2(w,h);
        for(double t:new double[]{0,corner,Math.PI-corner,Math.PI+corner,2*Math.PI-corner,2*Math.PI}) {
            double angle=Math.min(end,t),dx=Math.sin(angle),dy=-Math.cos(angle);
            double length=Math.min(w*.5/Math.max(.000001,Math.abs(dx)),h*.5/Math.max(.000001,Math.abs(dy)));
            v.vertex(pose,(float)(cx+dx*length),(float)(cy+dy*length),2).color(186,215,205,115).endVertex();
            if(t>=end) break;
        }
        BufferUploader.drawWithShader(v.end());RenderSystem.enableCull();RenderSystem.disableBlend();
    }
    private void send(int at,CrateActionPacket.Action action,ItemStack catalogItem) {
        ModNetwork.CHANNEL.sendToServer(new CrateActionPacket(menu.containerId,at,action,catalogItem));
    }
    private boolean gridClick(double x,double y,int b) {
        int at=cell(x,y);
        if(at<0) return false;
        if(b!=0 && b!=1) return true;
        var held=holding();
        if(marking) {send(at,CONCEAL,ItemStack.EMPTY);return true;}
        if(!held.isEmpty()) {
            at=placingCell(x,y,held);
            if(!fits(at,held)) return true;
            if(!sample.isEmpty()) {send(at,CATALOG,sample);sample=ItemStack.EMPTY;return true;}
        }
        send(at,hasShiftDown() && held.isEmpty()?TRANSFER:b==1?HALF:PICKUP,ItemStack.EMPTY);
        return true;
    }
    @Override public boolean mouseClicked(double sx,double sy,int b) {
        double x=(sx-ox)/scale,y=(sy-oy)/scale;
        pickedFromCatalog=false;
        if(menu.editor) {
            if(catalog.click(x,y,b)) return true;
            if(b==0 && y>=topPos+45 && y<topPos+64) {
                if(x>=gx() && x<gx()+82) {marking=!marking;sample=ItemStack.EMPTY;return true;}
                if(x>=gx()+86 && x<gx()+168) {send(0,CONCEAL_ALL,ItemStack.EMPTY);return true;}
            }
            var entry=catalog.at(x,y);
            if(b==0 && !entry.isEmpty() && menu.getCarried().isEmpty()) {
                sample=entry.copyWithCount(hasShiftDown()?entry.getMaxStackSize():1);
                marking=false;pickedFromCatalog=true;return true;
            }
        }
        if(gridClick(x,y,b)) return true;
        if(menu.editor) {
            if(!sample.isEmpty()) {sample=ItemStack.EMPTY;return true;}
            // Return actual items held by an editor through the normal menu close/drop path.
            if(!menu.getCarried().isEmpty() && !InventoryFrame.bounds(width,height).contains(sx,sy)) slotClicked(null,-999,b,ClickType.PICKUP);
            return true;
        }
        if(b==0 && panel.beginDrag(x,y)) return true;
        if(b==0 && panel.toggleAt(x,y)) {minecraft.gameMode.handleInventoryButtonClick(menu.containerId,0);return true;}
        Slot slot=panel.slotAt(x,y,menu.getCarried());
        if(slot!=null && (b==0 || b==1)) {slotClicked(slot,slot.index,b,hasShiftDown()?ClickType.QUICK_MOVE:ClickType.PICKUP);return true;}
        if(!InventoryFrame.bounds(width,height).contains(sx,sy) && (b==0 || b==1)) slotClicked(null,-999,b,ClickType.PICKUP);
        return true;
    }
    @Override public boolean mouseReleased(double x,double y,int button) {
        if(pickedFromCatalog && button==0 && !sample.isEmpty()) gridClick((x-ox)/scale,(y-oy)/scale,button);
        pickedFromCatalog=false;panel.release();return true;
    }
    @Override public boolean mouseDragged(double x,double y,int b,double dx,double dy) {return menu.editor || panel.drag((x-ox)/scale,(y-oy)/scale);}
    @Override public boolean mouseScrolled(double x,double y,double delta) {
        return menu.editor?catalog.scroll((x-ox)/scale,(y-oy)/scale,delta):panel.scroll((x-ox)/scale,(y-oy)/scale,delta);
    }
    @Override public boolean charTyped(char c,int mods) {return menu.editor && catalog.typed(c,mods) || super.charTyped(c,mods);}
    @Override public boolean keyPressed(int key,int scan,int mods) {
        if(menu.editor && catalog.key(key,scan,mods)) return true;
        if(key==GLFW.GLFW_KEY_R && StashMenu.isGridItem(holding())) {
            if(!sample.isEmpty()) sample=StashMenu.rotatedCopy(sample);
            else minecraft.gameMode.handleInventoryButtonClick(menu.containerId,1);
            return true;
        }
        hoveredSlot=getSlotUnderMouse();
        return super.keyPressed(key,scan,mods);
    }
    @Override public Slot getSlotUnderMouse() {return menu.editor?null:panel.slotAt(mx,my,menu.getCarried());}
}
