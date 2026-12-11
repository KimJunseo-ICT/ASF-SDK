package com.minecrafteft.inventory;

import com.minecrafteft.registry.ModContent;
import com.minecrafteft.stash.StashMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;
import java.util.ArrayList;
import java.util.List;

/**
 * The held bag remains in its real hand slot and carries every content change in its NBT. A placed secure
 * container ({@link #PLACED}) works the same way on the stack its block entity holds; the client edits a copy
 * sent when the menu opens.
 */
public final class PortableBackpackMenu extends AbstractContainerMenu {
    public static final int PLACED=-2;
    public final int sourceSlot;
    /** Position of the placed container, null for a held bag. */
    public final net.minecraft.core.BlockPos block;
    public final EquipmentGrid contents;
    public final LoadoutSlots loadout;
    public final List<Slot> bagSlots=new ArrayList<>();
    private final Inventory inventory;
    private final ItemStack host;
    public PortableBackpackMenu(int id,Inventory inventory,FriendlyByteBuf data) { this(id,inventory,data.readVarInt(),data); }
    private PortableBackpackMenu(int id,Inventory inventory,int sourceSlot,FriendlyByteBuf data) {
        this(id,inventory,sourceSlot,sourceSlot==PLACED?data.readBlockPos():null,sourceSlot==PLACED?data.readItem():ItemStack.EMPTY);
    }
    public PortableBackpackMenu(int id,Inventory inventory,int sourceSlot) { this(id,inventory,sourceSlot,null,ItemStack.EMPTY); }
    public PortableBackpackMenu(int id,Inventory inventory,net.minecraft.core.BlockPos block) { this(id,inventory,PLACED,block,ItemStack.EMPTY); }
    private PortableBackpackMenu(int id,Inventory inventory,int sourceSlot,net.minecraft.core.BlockPos block,ItemStack clientCopy) {
        super(ModContent.PORTABLE_BACKPACK_MENU.get(),id);
        if(block==null && (sourceSlot<0 || (sourceSlot>8 && sourceSlot!=40))) throw new IllegalArgumentException("Invalid held bag slot");
        if(block!=null && sourceSlot!=PLACED) throw new IllegalArgumentException("Invalid placed container");
        this.inventory=inventory;this.sourceSlot=sourceSlot;this.block=block;
        var level=inventory.player.level();
        if(block==null) {
            host=inventory.getItem(sourceSlot);
            contents=new EquipmentGrid(()->inventory.getItem(sourceSlot),inventory::setChanged);
        } else if(level.isClientSide) {
            host=clientCopy;
            contents=new EquipmentGrid(()->clientCopy,()->{});
        } else {
            host=ItemStack.EMPTY;
            contents=new EquipmentGrid(()->level.getBlockEntity(block) instanceof com.minecrafteft.block.SecureContainerBlockEntity c?c.stored():ItemStack.EMPTY,
                    ()->{ if(level.getBlockEntity(block) instanceof com.minecrafteft.block.SecureContainerBlockEntity c) c.setChanged(); });
        }
        for(int i=0;i<StorageEquipment.MAX_CELLS;i++) {
            final int cell=i;
            bagSlots.add(addSlot(new SlotItemHandler(contents,cell,-10000,-10000) {
                @Override public void setChanged() { contents.flush();super.setChanged(); }
            }));
        }
        LoadoutState.of(inventory.player).restoreMelee(inventory.player);
        loadout=new LoadoutSlots(inventory,this::addSlot,null,block==null?sourceSlot:-1);
        addDataSlots(loadout.search);
    }
    @Override public boolean stillValid(Player player) {
        if(!player.isAlive() || player.isSpectator()) return false;
        if(block!=null) return player.level().getBlockEntity(block) instanceof com.minecrafteft.block.SecureContainerBlockEntity c
                && !c.stored().isEmpty() && player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(block))<=64;
        return inventory.getItem(sourceSlot)==host && host.getCount()==1 && host.getItem() instanceof StorageEquipment;
    }
    @Override public void clicked(int slot,int button,ClickType type,Player player) {
        if(type==ClickType.SWAP && block==null && button==sourceSlot) return;
        if(LoadoutSlots.blockedClick(this,slot,button,type,player)) return;
        super.clicked(slot,button,type,player);
        contents.flush();
    }
    @Override public boolean clickMenuButton(Player player,int button) {
        if(button>=81 && button<=83) return loadout.search.toggle(this,button-com.minecrafteft.inventory.ManualSearch.BUTTON);
        if(button==0) { var state=LoadoutState.of(player);state.hideBackpack=!state.hideBackpack;state.dirty=true;return true; }
        if(button==1 && StashMenu.isGridItem(getCarried())) { setCarried(StashMenu.rotatedCopy(getCarried()));return true; }
        return false;
    }
    @Override public ItemStack quickMoveStack(Player player,int index) {
        if(index<0 || index>=slots.size()) return ItemStack.EMPTY;
        Slot slot=slots.get(index);if(!slot.mayPickup(player) || !slot.isActive() || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack moving=slot.getItem(),original=moving.copy();slot.set(ItemStack.EMPTY);
        if(bagSlots.contains(slot)) LoadoutInventory.insert(player,moving,contents);
        else { ItemStack rest=contents.insert(moving);moving.setCount(rest.getCount()); }
        slot.set(moving);slot.setChanged();contents.flush();
        return moving.getCount()==original.getCount()?ItemStack.EMPTY:original;
    }
    @Override public void broadcastChanges() { contents.flush();super.broadcastChanges(); }
    @Override public void removed(Player player) { contents.flush();super.removed(player); }
}
