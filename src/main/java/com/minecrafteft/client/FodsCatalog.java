package com.minecrafteft.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import java.util.*;
import org.lwjgl.glfw.GLFW;

/** Uses creative tab entries, including mod-provided variants with different item NBT. */
final class FodsCatalog {
    static final int COLS=9,ROWS=7,PITCH=23;
    private final Minecraft mc=Minecraft.getInstance();
    private final List<CreativeModeTab> tabs;
    private List<ItemStack> items=List.of();
    private EditBox search;
    private int tab,row,x,y;
    FodsCatalog() {
        CreativeModeTabs.tryRebuildTabContents(mc.level.enabledFeatures(),mc.player.canUseGameMasterBlocks(),mc.level.registryAccess());
        tabs=CreativeModeTabs.tabs().stream().filter(t->t.getType()==CreativeModeTab.Type.CATEGORY).toList();
    }
    private static Component label(String key) {return Component.translatable("farming.minecrafteft."+key);}
    void layout(int x,int y) {
        String query=search==null?"":search.getValue();
        this.x=x;this.y=y;
        search=new EditBox(mc.font,x+2,y+23,COLS*PITCH-5,14,label("search"));
        search.setHint(label("search"));search.setMaxLength(90);search.setResponder(this::filter);search.setValue(query);
        filter(query);
    }
    void moveTo(int x,int y) {
        this.x=x;this.y=y;search.setX(x+2);search.setY(y+23);
    }
    private void filter(String query) {
        Collection<ItemStack> source=tab==0?CreativeModeTabs.searchTab().getDisplayItems():tabs.get(tab-1).getDisplayItems();
        String key=query.strip().toLowerCase(Locale.ROOT);
        items=source.stream().filter(s->key.isEmpty() || s.getHoverName().getString().toLowerCase(Locale.ROOT).contains(key)
                || BuiltInRegistries.ITEM.getKey(s.getItem()).toString().contains(key)).toList();
        row=0;
    }
    private int maxRow() {return Math.max(0,(items.size()+COLS-1)/COLS-ROWS);}
    ItemStack at(double px,double py) {
        if(px<x || px>=x+PITCH*COLS || py<y+43 || py>=y+43+PITCH*ROWS) return ItemStack.EMPTY;
        int i=(row+(int)(py-y-43)/PITCH)*COLS+(int)(px-x)/PITCH;
        return i<items.size()?items.get(i):ItemStack.EMPTY;
    }
    boolean scroll(double px,double py,double d) {
        if(px<x || px>x+COLS*PITCH+8 || py<y || py>y+43+PITCH*ROWS) return false;
        row=Math.max(0,Math.min(maxRow(),row-(int)Math.signum(d)));return true;
    }
    boolean click(double px,double py,int b) {
        boolean field=search.isMouseOver(px,py);
        search.setFocused(field);
        if(field) {search.mouseClicked(px,py,b);return true;}
        int width=PITCH*COLS;
        if(b==0 && py>=y && py<y+17 && px>=x && px<x+width && (px<x+19 || px>=x+width-19)) {
            tab=Math.floorMod(tab+(px<x+19?-1:1),tabs.size()+1);filter(search.getValue());return true;
        }
        if(b==0 && px>=x+width && px<=x+width+7 && py>=y+43 && py<y+43+ROWS*PITCH) {
            row=Math.max(0,Math.min(maxRow(),(int)Math.round((py-y-43)/(ROWS*PITCH)*maxRow())));return true;
        }
        return false;
    }
    void draw(GuiGraphics g,int mx,int my,float partial) {
        int width=PITCH*COLS;
        InventoryFrame.panel(g,x-5,y-5,width+17,ROWS*PITCH+55);
        InventoryFrame.panel(g,x,y,18,17);InventoryFrame.panel(g,x+width-18,y,18,17);
        g.drawString(mc.font,"‹",x+6,y+4,0xFFE2EBEB,false);
        g.drawString(mc.font,"›",x+width-11,y+4,0xFFE2EBEB,false);
        String title=(tab==0?label("all"):tabs.get(tab-1).getDisplayName()).getString();
        LoadoutPanel.centered(g,title,x+width/2F,y+4,Math.min(1,(width-48F)/Math.max(1,mc.font.width(title))),0xFFE2EBEB);
        search.render(g,mx,my,partial);
        for(int i=0;i<ROWS*COLS;i++) {
            int left=x+i%COLS*PITCH,top=y+43+i/COLS*PITCH,index=row*COLS+i;
            InventoryFrame.panel(g,left,top,PITCH-1,PITCH-1);
            if(index<items.size()) {
                var item=items.get(index);g.renderItem(item,left+3,top+3);
                if(mx>=left && mx<left+PITCH && my>=top && my<top+PITCH) g.fill(left+1,top+1,left+PITCH-2,top+PITCH-2,0x4485C6BD);
            }
        }
        int h=ROWS*PITCH,thumb=Math.max(9,h*ROWS/(ROWS+maxRow())),top=y+43+(maxRow()==0?0:(h-thumb)*row/maxRow());
        g.fill(x+width+1,y+43,x+width+5,y+43+h,0xFF283D42);
        g.fill(x+width+1,top,x+width+5,top+thumb,0xFF94AEA5);
    }
    boolean key(int key,int scan,int mods) {
        if(!search.isFocused()) return false;
        if(key==GLFW.GLFW_KEY_ESCAPE || key==GLFW.GLFW_KEY_ENTER) search.setFocused(false);
        else search.keyPressed(key,scan,mods);
        return true;
    }
    boolean typed(char c,int mods) {return search.isFocused() && search.charTyped(c,mods);}
    void tick() {search.tick();}
}
