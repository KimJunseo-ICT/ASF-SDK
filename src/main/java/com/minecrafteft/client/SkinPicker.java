package com.minecrafteft.client;

import com.minecrafteft.network.*;
import com.minecrafteft.profile.SkinUnlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.List;

/**
 * Equipment tab look picker for the dogtag or the phone slot: a popup over the slot, five looks a row, scrolled.
 * Survival lists only unlocked looks; creative lists every look of the mod with a checkbox (top right of each cell)
 * that grants it to survival. Clicking a look wears it. See {@link SkinUnlocks}.
 */
final class SkinPicker {
    static final int COLUMNS=5,CELL=22,ROWS=2,PAD=4,HEADER=13;
    static final int WIDTH=PAD*2+COLUMNS*CELL,HEIGHT=HEADER+ROWS*CELL+PAD;
    final SkinUnlocks.Kind kind;
    private int x,y,scroll;

    SkinPicker(SkinUnlocks.Kind kind) { this.kind=kind; }

    private static boolean creative(Player player) { return player.isCreative(); }
    private List<Item> looks(Player player) {
        var all=SkinUnlocks.all(kind);
        if(creative(player)) return all;
        var row=ProfileView.data(player);
        return all.stream().filter(item->SkinUnlocks.unlocked(row,kind,item)).toList();
    }
    private int maxScroll(Player player) { return Math.max(0,(looks(player).size()+COLUMNS-1)/COLUMNS-ROWS); }
    boolean contains(double mx,double my) { return mx>=x && mx<x+WIDTH && my>=y && my<y+HEIGHT; }

    /** Draws the popup with its top-left at (x, y); {@code worn} is the look in the slot. */
    void draw(GuiGraphics g,int x,int y,int mx,int my,Player player,Item worn,double scale,double ox,double oy) {
        this.x=x;this.y=y;
        var looks=looks(player);var row=ProfileView.data(player);boolean creative=creative(player);
        scroll=Math.min(scroll,maxScroll(player));
        g.pose().pushPose();g.pose().translate(0,0,900);
        g.fill(x-1,y-1,x+WIDTH+1,y+HEIGHT+1,0xFF24BCE9);
        InventoryFrame.panel(g,x,y,WIDTH,HEIGHT);
        LoadoutPanel.small(g,Component.translatable("loadout.minecrafteft.skins_"+kind.key.toLowerCase(java.util.Locale.ROOT)).getString(),x+PAD,y+4,.6F,0xFFE5EDF3);
        int top=y+HEADER;
        // Top edge rounded down so the first row keeps its top border.
        g.enableScissor((int)Math.ceil(ox+x*scale),(int)Math.floor(oy+top*scale),(int)Math.floor(ox+(x+WIDTH)*scale),(int)Math.floor(oy+(top+ROWS*CELL)*scale));
        try {
            for(int i=0;i<looks.size();i++) {
                int line=i/COLUMNS-scroll;if(line<0 || line>=ROWS) continue;
                Item look=looks.get(i);int cx=x+PAD+i%COLUMNS*CELL,cy=top+line*CELL;
                boolean on=look==worn,hover=mx>=cx && mx<cx+CELL-2 && my>=cy && my<cy+CELL-2;
                g.fill(cx,cy,cx+CELL-2,cy+CELL-2,on?0xFF7CBA8D:0xFF5B6871);
                g.fill(cx+1,cy+1,cx+CELL-3,cy+CELL-3,hover?0xFF31404B:0xFF182931);
                LoadoutPanel.stack(g,new ItemStack(look),cx+2,cy+3,CELL-6,CELL-7);
                if(creative) checkbox(g,cx+CELL-9,cy+1,SkinUnlocks.unlocked(row,kind,look),look==kind.base());
            }
        } finally { g.disableScissor(); }
        int max=maxScroll(player);
        if(max>0) {
            int track=ROWS*CELL-2,thumb=Math.max(6,track*ROWS/(ROWS+max)),ty=top+(track-thumb)*scroll/max;
            g.fill(x+WIDTH-3,top,x+WIDTH-2,top+track,0xFF3A4853);g.fill(x+WIDTH-3,ty,x+WIDTH-2,ty+thumb,0xFF8BABB9);
        }
        g.pose().popPose();
    }
    /** Grant checkbox: green tick when survival may use the look; the always-unlocked base look is greyed. */
    private static void checkbox(GuiGraphics g,int x,int y,boolean on,boolean fixed) {
        g.pose().pushPose();g.pose().translate(0,0,300);
        g.fill(x,y,x+7,y+7,fixed?0xFF6B747A:0xFFB8C4CE);g.fill(x+1,y+1,x+6,y+6,0xFF11232F);
        if(on) {
            int c=fixed?0xFF8E989E:0xFF7CE08D;
            g.fill(x+1,y+3,x+2,y+4,c);g.fill(x+2,y+4,x+3,y+5,c);g.fill(x+3,y+3,x+4,y+4,c);g.fill(x+4,y+2,x+5,y+3,c);g.fill(x+5,y+1,x+6,y+2,c);
        }
        g.pose().popPose();
    }
    private int index(double mx,double my,Player player) {
        int top=y+HEADER;
        if(mx<x+PAD || mx>=x+PAD+COLUMNS*CELL || my<top || my>=top+ROWS*CELL) return -1;
        int col=(int)(mx-x-PAD)/CELL,line=(int)(my-top)/CELL;
        if(mx-x-PAD-col*CELL>=CELL-2 || my-top-line*CELL>=CELL-2) return -1;
        int i=(line+scroll)*COLUMNS+col;
        return i<looks(player).size()?i:-1;
    }
    /** Look under the mouse, for the tooltip. */
    ItemStack hover(double mx,double my,Player player) {
        int i=index(mx,my,player);return i<0?ItemStack.EMPTY:new ItemStack(looks(player).get(i));
    }
    /** Whether the mouse is on a creative grant checkbox, for its tooltip. */
    boolean overCheckbox(double mx,double my,Player player) {
        int i=index(mx,my,player);if(i<0 || !creative(player)) return false;
        int top=y+HEADER,cx=x+PAD+i%COLUMNS*CELL,cy=top+(i/COLUMNS-scroll)*CELL;
        return mx>=cx+CELL-10 && my<cy+9;
    }
    void click(double mx,double my,Player player) {
        int i=index(mx,my,player);if(i<0) return;
        Item look=looks(player).get(i);var id=ForgeRegistries.ITEMS.getKey(look);if(id==null) return;
        if(overCheckbox(mx,my,player)) {
            if(look==kind.base()) return;
            boolean next=!SkinUnlocks.unlocked(ProfileView.data(player),kind,look);
            ModNetwork.CHANNEL.sendToServer(new SkinPacket(kind.ordinal(),true,id,next));
        } else ModNetwork.CHANNEL.sendToServer(new SkinPacket(kind.ordinal(),false,id,false));
    }
    void scroll(double delta,Player player) { scroll=Math.max(0,Math.min(maxScroll(player),scroll-(int)Math.signum(delta))); }

    /** The blue swap button (two opposite arrows) drawn in a slot's top-right corner, 7x7 like the status button. */
    static void button(GuiGraphics g,int x,int y,boolean open) {
        g.fill(x,y,x+7,y+7,0xFF24BCE9);g.fill(x+1,y+1,x+6,y+6,open?0xFF1E5A73:0xFF11232F);
        int c=0xFF24BCE9;
        g.fill(x+4,y+1,x+5,y+2,c);g.fill(x+1,y+2,x+6,y+3,c);
        g.fill(x+1,y+4,x+6,y+5,c);g.fill(x+2,y+5,x+3,y+6,c);
    }
}
