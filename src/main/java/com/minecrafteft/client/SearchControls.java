package com.minecrafteft.client;

import com.minecrafteft.inventory.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

final class SearchControls {
    private SearchControls() {}
    static void button(GuiGraphics g,ManualSearch s,int area,boolean available,int x,int y,int w) {
        boolean active=s.region()==area,enabled=active || available && s.mayStart(area);
        InventoryFrame.panel(g,x,y,w,11);
        String text=Component.translatable(active?"loadout.minecrafteft.search_stop":"loadout.minecrafteft.search").getString();
        int color=enabled?(active?0xFFFFCA86:0xFFDBE9D9):0xFF708383;
        g.renderOutline(x+3,y+2,4,4,color);g.fill(x+7,y+6,x+9,y+8,color);
        LoadoutPanel.small(g,text,x+11,y+2,Math.min(.7F,(w-13F)/Math.max(1,Minecraft.getInstance().font.width(text))),color);
    }
    static void click(ManualSearch s,int area,boolean available) {
        var mc=Minecraft.getInstance();
        if(s.region()==area || s.mayStart(area) && available)
            mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId,ManualSearch.BUTTON+area);
    }
    static void cover(GuiGraphics g,ManualSearch s,int region,int cell,int x,int y,int w,int h) {
        g.blit(SupplyCrateScreen.HATCH,x+1,y+1,w-2,h-2,0,0,w-2,h-2,8,8);
        if(s!=null && s.region()==region && s.cell()==cell)
            SupplyCrateScreen.sweep(g,x+1,y+1,w-2,h-2,(s.ticks()+Minecraft.getInstance().getFrameTime())/ManualSearch.DURATION);
    }
    static void grid(GuiGraphics g,EquipmentGrid grid,ManualSearch s,int region,int x,int y) {
        var size=grid.size();
        for(int i=0;i<size.cells();i++) if(grid.hidden(i))
        {
            int col=i%size.width(),row=i/size.width();
            int w=Math.min(grid.hiddenWidth(i),size.width()-col),h=Math.min(grid.hiddenHeight(i),size.height()-row);
            if(w>0 && h>0) cover(g,s,region,i,x+col*18,y+row*18,w*18,h*18);
        }
    }
}
