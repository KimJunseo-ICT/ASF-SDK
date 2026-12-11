package com.minecrafteft.corpse;

import com.minecrafteft.inventory.EquipmentGrid;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;

/** Indices 0..40 match vanilla Inventory so legacy creative inventories retain their contents too. */
public final class CorpseInventory {
    public static final int DOGTAG=41, BAG=42, POUCH=43, RECOVERY=44, CURSOR=80, CRAFT=81, SIZE=85;
    public final ItemStackHandler items=new ItemStackHandler(SIZE);
    public final EquipmentGrid bag=new EquipmentGrid(()->items.getStackInSlot(BAG),()->{});
    public final EquipmentGrid pouch=new EquipmentGrid(()->items.getStackInSlot(POUCH),()->{});

    public static final int[] POCKET_ORDER={3,4,5,6,7,8,40};
    private final CompoundTag concealed=new CompoundTag();
    public int mask() {
        int bits=0;
        for(int i=0;i<POCKET_ORDER.length;i++) if(hidden(POCKET_ORDER[i])) bits|=1<<i;
        return bits;
    }
    public boolean hidden(int slot) { return concealed.contains(Integer.toString(slot)); }
    public int nextPocket() {
        for(int slot:POCKET_ORDER) if(hidden(slot)) return slot;
        return -1;
    }
    public void conceal() {
        for(int slot:POCKET_ORDER) {
            var item=items.getStackInSlot(slot);
            if(item.isEmpty()) continue;
            concealed.put(Integer.toString(slot),item.save(new CompoundTag()));
            items.setStackInSlot(slot,ItemStack.EMPTY);
        }
        bag.concealContents();
    }
    public void revealPocket(int slot) {
        String key=Integer.toString(slot);
        if(!concealed.contains(key)) return;
        items.setStackInSlot(slot,ItemStack.of(concealed.getCompound(key)));
        concealed.remove(key);
    }
    public CompoundTag save() {
        bag.flush();
        pouch.flush();
        var tag=items.serializeNBT();tag.put("UnsearchedPockets",concealed.copy());return tag;
    }
    public void load(CompoundTag tag) {
        items.deserializeNBT(tag);
        concealed.merge(tag.getCompound("UnsearchedPockets"));
        if(!tag.contains("UnsearchedPockets")) conceal();
    }
    void copy(int slot, ItemStack stack) {
        if (!stack.isEmpty()) items.setStackInSlot(slot,stack.copy());
    }
}
