package com.minecrafteft.stash;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.ItemStackHandler;

/** Hidden menu slots carry authoritative window contents over the normal inventory protocol. */
final class CasePopupHandler implements IItemHandlerModifiable {
    private final StashMenu menu;
    private final CaseWindow window;
    private final ItemStackHandler mirror = new ItemStackHandler(CaseWindow.SLOTS);
    CasePopupHandler(StashMenu menu, CaseWindow window) { this.menu = menu; this.window = window; }
    net.minecraft.nbt.CompoundTag snapshot() { return mirror.serializeNBT(); }
    @Override public int getSlots() { return CaseWindow.SLOTS; }
    @Override public ItemStack getStackInSlot(int slot) {
        if (menu.isClientView()) return mirror.getStackInSlot(slot);
        var inventory = window.inventory();
        return inventory == null || slot >= inventory.getSlots() ? ItemStack.EMPTY : inventory.getStackInSlot(slot);
    }
    @Override public int getSlotLimit(int slot) { return slot < window.cells() ? (window.isBackpack() ? 64 : 1) : 0; }
    @Override public boolean isItemValid(int slot, ItemStack stack) {
        if (!window.accepts(stack)) return false;
        int columns = window.columns();
        int w = StashMenu.footprintWidth(stack), h = StashMenu.footprintHeight(stack);
        int x = slot % columns, y = slot / columns;
        if (slot < 0 || slot >= window.cells() || x + w > columns || y + h > window.rows()) return false;
        var bag = window.bagGrid();
        if (bag != null) {
            if (!menu.isClientView()) return bag.canPlace(slot, stack);
            for (int dy = 0; dy < h; dy++) for (int dx = 0; dx < w; dx++) {
                int anchor = bag.anchorAt(slot + dx + dy * columns);
                if (anchor >= 0 && bag.hidden(anchor)) return false;
            }
        }
        if (window.isBackpack() && !getStackInSlot(slot).isEmpty()
                && !com.minecrafteft.inventory.EquipmentGrid.canMergeSupplies(getStackInSlot(slot), stack)) return false;
        for (int i = 0; i < window.cells(); i++) {
            if (i == slot) continue;
            ItemStack other = getStackInSlot(i);
            if (!other.isEmpty() && x < i % columns + StashMenu.footprintWidth(other) && x + w > i % columns
                    && y < i / columns + StashMenu.footprintHeight(other) && y + h > i / columns) return false;
        }
        return true;
    }
    @Override public void setStackInSlot(int slot, ItemStack stack) {
        if (menu.isClientView()) { mirror.setStackInSlot(slot, stack); return; }
        var inventory = window.inventory();
        if (inventory != null && slot < inventory.getSlots()) inventory.setStackInSlot(slot, stack);
    }
    @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (!isItemValid(slot, stack)) return stack;
        return menu.isClientView() ? mirror.insertItem(slot, stack, simulate)
                : window.inventory().insertItem(slot, stack, simulate);
    }
    @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (slot >= window.cells()) return ItemStack.EMPTY;
        return menu.isClientView() ? mirror.extractItem(slot, amount, simulate)
                : window.inventory().extractItem(slot, amount, simulate);
    }
}
