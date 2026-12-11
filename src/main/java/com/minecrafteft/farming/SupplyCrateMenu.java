package com.minecrafteft.farming;

import com.minecrafteft.inventory.*;
import com.minecrafteft.registry.ModContent;
import com.minecrafteft.stash.StashMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

/** Search/loot screen for any {@link LootInventory} (supply crate, drawers). The grid size travels in the open packet. */
public final class SupplyCrateMenu extends AbstractContainerMenu {
    public final boolean editor;
    public final Player player;
    public final LoadoutSlots loadout;
    public final int width,height;
    private final int SIZE;
    private final LootInventory crate;
    // Ordinary menu sync contains only revealed stacks. Unknown anchors send dimensions, never item identity.
    private final SimpleContainer visible;
    private final ContainerData data;
    public SupplyCrateMenu(int id,Inventory inv,FriendlyByteBuf buf) { this(id,inv,null,buf.readBoolean(),buf.readByte(),buf.readByte()); }
    public SupplyCrateMenu(int id,Inventory inv,LootInventory crate,boolean editor) { this(id,inv,crate,editor,crate.width,crate.height); }
    private SupplyCrateMenu(int id,Inventory inv,LootInventory crate,boolean editor,int width,int height) {
        super(ModContent.SUPPLY_CRATE_MENU.get(),id);
        this.player=inv.player;this.crate=crate;this.editor=editor;
        this.width=width;this.height=height;this.SIZE=width*height;
        visible=new SimpleContainer(SIZE);data=new SimpleContainerData(SIZE+3);
        for(int i=0;i<SIZE;i++) addSlot(new Slot(visible,i,-10000,-10000) {
            @Override public boolean mayPlace(ItemStack stack) {return false;}
            @Override public boolean mayPickup(Player p) {return false;}
        });
        addDataSlots(data);
        LoadoutState.of(player).restoreMelee(player);
        loadout=new LoadoutSlots(inv,this::addSlot,null);
        addDataSlots(loadout.search);
        refresh();
    }
    private void refresh() {
        if(crate==null) return;
        for(int i=0;i<SIZE;i++) {
            var item=crate.item(i);
            boolean hidden=crate.hidden(i);
            var shown=hidden && !editor?ItemStack.EMPTY:item;
            if(!ItemStack.matches(visible.getItem(i),shown)) visible.setItem(i,shown.copy());
            data.set(i,item.isEmpty()?0:StashMenu.footprintWidth(item)|(StashMenu.footprintHeight(item)<<4)|(hidden?256:0));
        }
        data.set(SIZE,crate.searching()+1);data.set(SIZE+1,crate.progress());data.set(SIZE+2,crate.ownsSearch(this)?1:0);
    }
    @Override public void broadcastChanges() { refresh();super.broadcastChanges(); }
    public LootInventory crate() { return crate; }
    public int size() { return SIZE; }
    /** Writes what the client constructor reads. */
    public static void writeOpen(FriendlyByteBuf buf,LootInventory inventory,boolean editor) {
        buf.writeBoolean(editor);buf.writeByte(inventory.width);buf.writeByte(inventory.height);
    }
    public int widthAt(int i) { return data.get(i)&15; }
    public int heightAt(int i) { return (data.get(i)>>4)&15; }
    public boolean unknown(int i) { return (data.get(i)&256)!=0; }
    public int searching() { return data.get(SIZE)-1; }
    public int progress() { return data.get(SIZE+1); }
    public boolean automaticSearchActive() {
        if(crate!=null) return crate.ownsSearch(this) && crate.hasUnknown();
        if(ownsSearch()) for(int i=0;i<SIZE;i++) if(unknown(i)) return true;
        return false;
    }
    public boolean ownsSearch() { return data.get(SIZE+2)!=0; }
    public ItemStack shown(int i) { return visible.getItem(i); }
    public int anchor(int cell) {
        int x=cell%width,y=cell/width;
        for(int i=0;i<SIZE;i++) if(x>=i%width && x<i%width+widthAt(i) && y>=i/width && y<i/width+heightAt(i)) return i;
        return -1;
    }
    @Override public boolean stillValid(Player p) {
        return player==p && p.isAlive() && !p.isSpectator() && (!editor || SupplyCrateBlock.editingTool(p))
                && (crate==null || crate.valid(p));
    }
    @Override public void removed(Player p) { if(crate!=null) crate.close(this);super.removed(p); }
    @Override public void clicked(int slot,int button,ClickType type,Player p) {
        if((slot>=0 && slot<SIZE) || !stillValid(p) || LoadoutSlots.blockedClick(this,slot,button,type,p)) return;
        super.clicked(slot,button,type,p);
    }
    @Override public boolean clickMenuButton(Player p,int button) {
        if(button>=81 && button<=83) return loadout.search.toggle(this,button-com.minecrafteft.inventory.ManualSearch.BUTTON);
        if(!stillValid(p)) return false;
        if(button==0) { var s=LoadoutState.of(p);s.hideBackpack=!s.hideBackpack;s.dirty=true;return true; }
        if(button==1 && StashMenu.isGridItem(getCarried())) {setCarried(StashMenu.rotatedCopy(getCarried()));return true;}
        return false;
    }
    @Override public ItemStack quickMoveStack(Player p,int index) {
        if(crate==null || !stillValid(p) || index<SIZE || index>=slots.size()) return ItemStack.EMPTY;
        var slot=slots.get(index);
        if(!slot.isActive() || !slot.mayPickup(p) || !slot.hasItem()) return ItemStack.EMPTY;
        if(com.minecrafteft.inventory.LoadoutRules.phone(slot.getItem())) return ItemStack.EMPTY;
        var rest=slot.getItem().copy();int before=rest.getCount();
        for(int i=0;i<SIZE && !rest.isEmpty();i++) rest.shrink(crate.put(i,rest,rest.getCount()));
        if(rest.getCount()==before) return ItemStack.EMPTY;
        var original=slot.getItem().copy();slot.set(rest);slot.setChanged();return original;
    }
    public void act(CrateActionPacket msg) {
        if(crate==null || !stillValid(player)) return;
        int cell=msg.cell();
        if(cell<0 || cell>=SIZE) return;
        int anchor=crate.anchor(cell);
        var carried=getCarried();
        switch(msg.action()) {
            case CONCEAL_ALL -> { if(editor) for(int i=0;i<SIZE;i++) crate.conceal(i); }
            case CONCEAL -> { if(editor && anchor>=0) crate.conceal(anchor); }
            case CATALOG -> {
                ItemStack item=msg.catalog();
                if(editor && carried.isEmpty() && !item.isEmpty() && item.getItem().isEnabled(player.level().enabledFeatures())
                        && (!(item.getItem() instanceof net.minecraft.world.item.GameMasterBlockItem) || player.canUseGameMasterBlocks()))
                    crate.put(cell,item,item.getCount());
            }
            case TRANSFER -> {
                if(anchor<0 || crate.hidden(anchor) && !editor) return;
                var rest=crate.item(anchor).copy();int before=rest.getCount();
                LoadoutInventory.insert(player,rest);
                crate.take(anchor,before-rest.getCount(),editor);
            }
            case PICKUP, HALF -> {
                boolean half=msg.action()==CrateActionPacket.Action.HALF;
                if(carried.isEmpty()) {
                    if(anchor>=0) {
                        int count=crate.item(anchor).getCount();
                        setCarried(crate.take(anchor,half?(count+1)/2:count,editor));
                    }
                } else if(!com.minecrafteft.inventory.LoadoutRules.phone(carried) || editor) {
                    carried.shrink(crate.put(cell,carried,half?1:carried.getCount()));
                    if(carried.isEmpty()) setCarried(ItemStack.EMPTY);
                }
            }
        }
        broadcastChanges();
    }
}
