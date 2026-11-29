package com.minecrafteft.farming;

import com.minecrafteft.block.CaseStructureBlock;
import com.minecrafteft.inventory.EquipmentGrid;
import com.minecrafteft.inventory.InventoryGridGeometry;
import com.minecrafteft.registry.ModContent;
import com.minecrafteft.stash.StashMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.sounds.*;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import java.util.*;

public final class SupplyCrateEntity extends BlockEntity {
    public static final int WIDTH=6,HEIGHT=5,SIZE=WIDTH*HEIGHT,SEARCH_TICKS=40;
    private final ItemStack[] stacks=new ItemStack[SIZE];
    private final BitSet hidden=new BitSet(SIZE);
    // Insertion order is the search queue. Editors keep the lid open but never participate.
    private final LinkedHashSet<SupplyCrateMenu> viewers=new LinkedHashSet<>();
    private int searching=-1,progress;
    private float lid,previousLid;
    public SupplyCrateEntity(BlockPos pos,BlockState state) {
        super(ModContent.SUPPLY_CRATE_ENTITY.get(),pos,state);
        Arrays.fill(stacks,ItemStack.EMPTY);
    }
    public boolean inReach(Player p) {
        BlockPos far=CaseStructureBlock.at(worldPosition,getBlockState(),2,0,1);
        BlockPos near=CaseStructureBlock.at(worldPosition,getBlockState(),0,0,0);
        var bounds=new AABB(near).minmax(new AABB(far));
        return p.level()==level && bounds.distanceToSqr(p.getEyePosition())<=2.5*2.5;
    }
    public void open(SupplyCrateMenu menu) { viewers.add(menu);updateLid(); }
    public void close(SupplyCrateMenu menu) {
        viewers.remove(menu);
        if(firstSearcher()==null) resetSearch();
        updateLid();
    }
    private SupplyCrateMenu firstSearcher() {
        for(var menu:viewers) if(!menu.editor) return menu;
        return null;
    }
    public boolean ownsSearch(SupplyCrateMenu menu) { return firstSearcher()==menu; }
    private void updateLid() {
        if(level==null || isRemoved() || level.getBlockEntity(worldPosition)!=this) return;
        boolean open=!viewers.isEmpty();
        if(getBlockState().getValue(CaseStructureBlock.OPEN)==open) return;
        level.setBlock(worldPosition,getBlockState().setValue(CaseStructureBlock.OPEN,open),3);
        level.playSound(null,worldPosition,open?SoundEvents.CHEST_OPEN:SoundEvents.CHEST_CLOSE,SoundSource.BLOCKS,.6F,.85F);
    }
    public void tick() {
        if(level.isClientSide) {
            previousLid=lid;
            lid=Mth.clamp(lid+(getBlockState().getValue(CaseStructureBlock.OPEN)?.12F:-.12F),0,1);
            return;
        }
        viewers.removeIf(m->m.player.containerMenu!=m || !m.stillValid(m.player));
        updateLid();
        if(firstSearcher()==null) { resetSearch();return; }
        if(searching<0 || !hidden.get(searching)) { searching=hidden.nextSetBit(0);progress=0; }
        if(searching>=0 && ++progress>=SEARCH_TICKS) {
            hidden.clear(searching);setChanged();resetSearch();
        }
    }
    private void resetSearch() { searching=-1;progress=0; }
    public int searching() { return searching; }
    public int progress() { return progress; }
    public float lid(float partial) { return Mth.lerp(partial,previousLid,lid); }
    public ItemStack item(int i) { return stacks[i]; }
    public boolean hidden(int i) { return hidden.get(i); }
    public void conceal(int i) { if(!stacks[i].isEmpty()) {hidden.set(i);setChanged();} }
    public int anchor(int cell) {
        int x=cell%WIDTH,y=cell/WIDTH;
        for(int i=0;i<SIZE;i++) if(!stacks[i].isEmpty()) {
            int left=i%WIDTH,top=i/WIDTH;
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
            if(!InventoryGridGeometry.fits(WIDTH,HEIGHT,cell,StashMenu.footprintWidth(source),StashMenu.footprintHeight(source),this::anchor)) return 0;
            stacks[cell]=source.copyWithCount(count);
            hidden.clear(cell);
        }
        setChanged();return count;
    }
    public ItemStack take(int i,int count,boolean editor) {
        if(i<0 || count<=0 || stacks[i].isEmpty() || hidden.get(i) && !editor) return ItemStack.EMPTY;
        var result=stacks[i].split(count);
        if(stacks[i].isEmpty()) {stacks[i]=ItemStack.EMPTY;hidden.clear(i);if(searching==i) resetSearch();}
        setChanged();return result;
    }
    public boolean empty() { for(var stack:stacks) if(!stack.isEmpty()) return false;return true; }
    public void readContents(CompoundTag tag) {
        Arrays.fill(stacks,ItemStack.EMPTY);hidden.clear();resetSearch();
        for(var entry:tag.getList("Items",Tag.TAG_COMPOUND)) {
            var row=(CompoundTag)entry;int cell=row.getInt("Cell");
            var stack=ItemStack.of(row);
            if(stack.isEmpty() || !InventoryGridGeometry.fits(WIDTH,HEIGHT,cell,StashMenu.footprintWidth(stack),StashMenu.footprintHeight(stack),this::anchor)) continue;
            stacks[cell]=stack;hidden.set(cell,row.getBoolean("Unknown"));
        }
        setChanged();
    }
    private CompoundTag contents() {
        var list=new ListTag();
        for(int i=0;i<SIZE;i++) if(!stacks[i].isEmpty()) {
            var row=stacks[i].save(new CompoundTag());row.putInt("Cell",i);row.putBoolean("Unknown",hidden.get(i));list.add(row);
        }
        var tag=new CompoundTag();tag.put("Items",list);return tag;
    }
    public ItemStack asItem() {
        var stack=new ItemStack(ModContent.SUPPLY_CRATE.get());
        if(!empty()) stack.getOrCreateTag().put("SupplyCrate",contents());
        return stack;
    }
    @Override public void load(CompoundTag tag) { super.load(tag);readContents(tag.getCompound("SupplyCrate")); }
    @Override protected void saveAdditional(CompoundTag tag) { super.saveAdditional(tag);tag.put("SupplyCrate",contents()); }
    @Override public CompoundTag getUpdateTag() { return new CompoundTag(); }
    @Override public AABB getRenderBoundingBox() { return new AABB(worldPosition).inflate(3); }
}
