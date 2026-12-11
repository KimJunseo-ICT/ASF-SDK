package com.minecrafteft.stash;

import com.minecrafteft.block.WeaponCaseKind;
import com.minecrafteft.inventory.EquipmentGrid;
import com.minecrafteft.inventory.StorageEquipment;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandlerModifiable;
import java.util.Arrays;

/**
 * One of the stash screen's popup windows: a weapon case or a backpack opened from the stash grid, or a backpack
 * packed inside another backpack (stash or equipped). The server owns which windows are open and sends them with
 * {@link CaseWindowSyncPacket}; each window has its own block of hidden menu slots for the contents.
 */
public final class CaseWindow {
    /** Hidden menu slots per window: enough for the biggest backpack and for a weapon case. */
    public static final int SLOTS = Math.max(StorageEquipment.MAX_CELLS, WeaponCaseInventory.SLOTS);
    /** {@link #root()} value for the backpack the player wears. */
    public static final int LOADOUT_ROOT = -1;

    final StashMenu menu;
    final int id;
    final CasePopupHandler handler;
    int slotStart;
    boolean open;
    int seq;
    int root;
    int[] path = new int[0];
    boolean bag;
    int bagColumns, bagRows;
    WeaponCaseKind kind = WeaponCaseKind.LARGE;
    /** Server: the exact host stack at open time; the window closes once its path no longer leads to it. */
    ItemStack host = ItemStack.EMPTY;
    WeaponCaseInventory caseInventory;

    CaseWindow(StashMenu menu, int id) {
        this.menu = menu;
        this.id = id;
        this.handler = new CasePopupHandler(menu, this);
    }

    public int id() { return id; }
    public boolean isOpen() { return open; }
    /** Open order; the oldest window closes first when an 11th opens. */
    public int seq() { return seq; }
    public boolean isBackpack() { return open && bag; }
    public int root() { return root; }
    public int depth() { return path.length; }
    public int pathAt(int depth) { return path[depth]; }
    public boolean targets(int root, int[] path) { return open && this.root == root && Arrays.equals(this.path, path); }
    public int columns() { return bag ? bagColumns : 10; }
    public int rows() { return bag ? bagRows : kind.rows(); }
    public int cells() { return open ? columns() * rows() : 0; }
    public WeaponCaseKind kind() { return kind; }
    public ItemStack stack(int index) { return handler.getStackInSlot(index); }
    public Slot slot(int index) { return menu.slots.get(slotStart + index); }
    public boolean canPlace(int index, ItemStack stack) { return open && handler.isItemValid(index, stack); }
    public boolean ownsSlot(int menuIndex) { return menuIndex >= slotStart && menuIndex < slotStart + SLOTS; }

    /** Backpack contents (also on the client, read from the synced host item for search overlays). */
    public EquipmentGrid bagGrid() { return isBackpack() ? menu.grid(root, path, path.length) : null; }
    /** The opened item itself, as this side sees it. */
    public ItemStack hostStack() {
        if (!open) return ItemStack.EMPTY;
        if (bag) return bagGrid().equipment();
        return menu.isClientView() ? menu.stashStackAtStorageIndex(root) : host;
    }
    public boolean accepts(ItemStack stack) {
        if (!open) return false;
        return bag ? EquipmentGrid.accepts(hostStack(), stack) : WeaponCaseInventory.accepts(stack);
    }

    IItemHandlerModifiable inventory() {
        if (!open) return null;
        return bag ? bagGrid() : caseInventory;
    }

    void clear() {
        open = false;
        bag = false;
        path = new int[0];
        host = ItemStack.EMPTY;
        caseInventory = null;
    }
}
