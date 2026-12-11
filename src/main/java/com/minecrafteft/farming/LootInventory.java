package com.minecrafteft.farming;

import com.minecrafteft.inventory.EquipmentGrid;
import com.minecrafteft.inventory.InventoryGridGeometry;
import com.minecrafteft.stash.StashMenu;
import net.minecraft.nbt.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import java.util.*;
import java.util.function.Predicate;

/**
 * One searchable loot grid (the supply crate's 6x5, each drawer's 2x2). Holds the stacks, the unknown marks, the
 * viewers and the shared search: the first ordinary viewer searches one hidden item at a time for
 * {@link #SEARCH_TICKS}; editors (FODS) never take part. The owning block entity ticks it on the server, saves it and
 * reacts to {@link #viewed()} changes (lid / drawer animation).
 */
public final class LootInventory {
    public static final int SEARCH_TICKS=40;
    public final int width,height,size;
    private final ItemStack[] stacks;
    private final BitSet hidden;
    // Insertion order is the search queue. Editors keep the container open but never participate.
    private final LinkedHashSet<SupplyCrateMenu> viewers=new LinkedHashSet<>();
    private final Runnable changed,viewersChanged;
    private final Predicate<Player> valid;
    private int searching=-1,progress;

    /**
     * @param changed        marks the owner dirty
     * @param viewersChanged called after a viewer opens or leaves
     * @param valid          the owner still exists and the player is in reach
     */
    public LootInventory(int width,int height,Runnable changed,Runnable viewersChanged,Predicate<Player> valid) {
        this.width=width;this.height=height;this.size=width*height;
        this.changed=changed;this.viewersChanged=viewersChanged;this.valid=valid;
        stacks=new ItemStack[size];hidden=new BitSet(size);
        Arrays.fill(stacks,ItemStack.EMPTY);
    }
    public boolean valid(Player p) { return valid.test(p); }
    public void open(SupplyCrateMenu menu) { viewers.add(menu);viewersChanged.run(); }
    public void close(SupplyCrateMenu menu) {
        viewers.remove(menu);
        if(firstSearcher()==null) resetSearch();
        viewersChanged.run();
    }
    public boolean viewed() { return !viewers.isEmpty(); }
    private SupplyCrateMenu firstSearcher() {
        for(var menu:viewers) if(!menu.editor) return menu;
        return null;
    }
    public boolean hasUnknown() {return !hidden.isEmpty();}
    public boolean ownsSearch(SupplyCrateMenu menu) { return firstSearcher()==menu; }
    /** Server tick: drops stale viewers and advances the search. */
    public void tick() {
        int before=viewers.size();
        viewers.removeIf(m->m.player.containerMenu!=m || !m.stillValid(m.player));
        if(viewers.size()!=before) viewersChanged.run();
        var searcher=firstSearcher();
        if(searcher==null) { resetSearch();return; }
        if(searcher.loadout.search.region()!=0) return;
        if(searching<0 || !hidden.get(searching)) { searching=hidden.nextSetBit(0);progress=0; }
        if(searching>=0 && ++progress>=SEARCH_TICKS) {
            hidden.clear(searching);changed.run();resetSearch();
        }
    }
    private void resetSearch() { searching=-1;progress=0; }
    public int searching() { return searching; }
    public int progress() { return progress; }
    public ItemStack item(int i) { return stacks[i]; }
    public boolean hidden(int i) { return hidden.get(i); }
    public void conceal(int i) { if(!stacks[i].isEmpty()) {hidden.set(i);changed.run();} }
    public int anchor(int cell) {
        int x=cell%width,y=cell/width;
        for(int i=0;i<size;i++) if(!stacks[i].isEmpty()) {
            int left=i%width,top=i/width;
            if(x>=left && x<left+StashMenu.footprintWidth(stacks[i]) && y>=top && y<top+StashMenu.footprintHeight(stacks[i])) return i;
        }
        return -1;
    }
    public int put(int cell,ItemStack source,int wanted) {
        if(source.isEmpty() || wanted<=0) return 0;
        int occupied=anchor(cell);
        int count=Math.min(Math.min(wanted,source.getCount()),source.getMaxStackSize());
        if(occupied>=0) {
            if(hidden.get(occupied) || !EquipmentGrid.canMergeSupplies(stacks[occupied],source)) return 0;
            count=Math.min(count,stacks[occupied].getMaxStackSize()-stacks[occupied].getCount());
            stacks[occupied].grow(count);
        } else {
            if(!InventoryGridGeometry.fits(width,height,cell,StashMenu.footprintWidth(source),StashMenu.footprintHeight(source),this::anchor)) return 0;
            stacks[cell]=source.copyWithCount(count);
            hidden.clear(cell);
        }
        changed.run();return count;
    }
    public ItemStack take(int i,int count,boolean editor) {
        if(i<0 || count<=0 || stacks[i].isEmpty() || hidden.get(i) && !editor) return ItemStack.EMPTY;
        var result=stacks[i].split(count);
        if(stacks[i].isEmpty()) {stacks[i]=ItemStack.EMPTY;hidden.clear(i);if(searching==i) resetSearch();}
        changed.run();return result;
    }
    public boolean empty() { for(var stack:stacks) if(!stack.isEmpty()) return false;return true; }
    public void read(CompoundTag tag) {
        Arrays.fill(stacks,ItemStack.EMPTY);hidden.clear();resetSearch();
        for(var entry:tag.getList("Items",Tag.TAG_COMPOUND)) {
            var row=(CompoundTag)entry;int cell=row.getInt("Cell");
            if(cell<0 || cell>=size) continue;
            var stack=ItemStack.of(row);
            if(stack.isEmpty() || !InventoryGridGeometry.fits(width,height,cell,StashMenu.footprintWidth(stack),StashMenu.footprintHeight(stack),this::anchor)) continue;
            stacks[cell]=stack;hidden.set(cell,row.getBoolean("Unknown"));
        }
        changed.run();
    }
    public CompoundTag write() {
        var list=new ListTag();
        for(int i=0;i<size;i++) if(!stacks[i].isEmpty()) {
            var row=stacks[i].save(new CompoundTag());row.putInt("Cell",i);row.putBoolean("Unknown",hidden.get(i));list.add(row);
        }
        var tag=new CompoundTag();tag.put("Items",list);return tag;
    }
}
