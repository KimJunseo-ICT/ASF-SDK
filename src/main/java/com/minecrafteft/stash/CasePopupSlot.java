package com.minecrafteft.stash;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;

final class CasePopupSlot extends SlotItemHandler {
    private final StashMenu menu;
    final CaseWindow window;
    CasePopupSlot(StashMenu menu, CaseWindow window, int index) {
        super(window.handler, index, -1000, -1000);
        this.menu = menu;
        this.window = window;
    }
    @Override public void setChanged() {
        if (!menu.isClientView() && window.isBackpack()) window.bagGrid().flush();
        super.setChanged();
    }
    @Override public boolean isActive() { return false; }
    /** A real cell of an open window (the rest of the block is padding). */
    boolean interactive() { return window.isOpen() && getSlotIndex() < window.cells(); }
    @Override public boolean mayPlace(ItemStack stack) { return interactive() && super.mayPlace(stack); }
    @Override public boolean mayPickup(Player player) { return interactive() && super.mayPickup(player); }
}
