package com.minecrafteft.client;

import com.minecrafteft.network.CreativeCatalogPacket;
import com.minecrafteft.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

final class CreativeCatalogWindow {
    private static final int WIDTH=225,HEIGHT=234;
    private final FodsCatalog catalog=new FodsCatalog();
    private int x,y,grabX,grabY;
    private boolean dragging;
    CreativeCatalogWindow(int x,int y) {this.x=x;this.y=y;catalog.layout(x+6,y+21);}
    static String title() {return Component.translatable("loadout.minecrafteft.creative_catalog").getString();}
    boolean contains(double px,double py) {return px>=x && px<x+WIDTH && py>=y && py<y+HEIGHT;}
    void draw(GuiGraphics g,int mx,int my,float partial) {
        g.flush();g.pose().pushPose();g.pose().translate(0,0,1000);
        g.fill(x,y,x+WIDTH,y+HEIGHT,0xFF14242C);g.renderOutline(x,y,WIDTH,HEIGHT,0xFF879B91);
        g.fill(x+1,y+1,x+WIDTH-1,y+15,0xFF344C4D);
        LoadoutPanel.small(g,title(),x+6,y+4,.8F,0xFFE1EBD9);
        catalog.draw(g,mx,my,partial);g.flush();g.pose().popPose();
    }
    boolean click(double px,double py,int button,AbstractContainerMenu menu,boolean fullStack) {
        if(!contains(px,py)) return false;
        if(py<y+15 && button==0) {grabX=(int)px-x;grabY=(int)py-y;dragging=true;return true;}
        if(catalog.click(px,py,button)) return true;
        var sample=catalog.at(px,py);
        if(!sample.isEmpty() && (button==0 || button==1)) {
            var result=CreativeCatalogPacket.picked(menu.getCarried(),sample,fullStack);
            if(!result.isEmpty()) {
                ModNetwork.CHANNEL.sendToServer(new CreativeCatalogPacket(menu.containerId,sample,fullStack));
                menu.setCarried(result);
            }
        }
        return true;
    }
    boolean drag(double px,double py,int left,int top,int right,int bottom) {
        if(!dragging) return false;
        x=Mth.clamp((int)px-grabX,left,Math.max(left,right-WIDTH));
        y=Mth.clamp((int)py-grabY,top,Math.max(top,bottom-HEIGHT));
        catalog.moveTo(x+6,y+21);return true;
    }
    boolean release() {boolean was=dragging;dragging=false;return was;}
    ItemStack hover(double px,double py) {return catalog.at(px,py);}
    void scroll(double px,double py,double d) {catalog.scroll(px,py,d);}
    boolean key(int k,int scan,int mods) {return catalog.key(k,scan,mods);}
    boolean typed(char c,int mods) {return catalog.typed(c,mods);}
    void tick() {catalog.tick();}
}
