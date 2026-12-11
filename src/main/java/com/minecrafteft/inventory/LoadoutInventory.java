package com.minecrafteft.inventory;

import com.minecrafteft.phone.PhoneItem;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class LoadoutInventory {
    private LoadoutInventory() { }
    /** Mutates the supplied stack, just as vanilla menu transfers do. */
    public static boolean insert(Player player,ItemStack stack) {
        return insert(player,stack,null);
    }
    static boolean insert(Player player,ItemStack stack,EquipmentGrid source) {
        int initial=stack.getCount();var inventory=player.getInventory();var state=LoadoutState.of(player);
        if(LoadoutRules.phone(stack)) {
            var inv=player.getInventory();
            if(inv.getItem(40).isEmpty()) { var one=stack.copyWithCount(1);PhoneItem.setRaised(one,false);inv.setItem(40,one);stack.shrink(1); }
            return stack.getCount()!=initial;
        }
        for(int pass=0;pass<2;pass++) for(int i=0;i<9 && !stack.isEmpty();i++) {
            if(state.meleeHost==i || !LoadoutRules.hotbar(i,stack)) continue;
            ItemStack target=inventory.getItem(i);
            if(pass==0 && !target.isEmpty() && ItemStack.isSameItemSameTags(target,stack)) {
                int count=Math.min(stack.getCount(),Math.max(0,target.getMaxStackSize()-target.getCount()));target.grow(count);stack.shrink(count);
            } else if(pass==1 && target.isEmpty()) { int count=Math.min(stack.getCount(),stack.getMaxStackSize());inventory.setItem(i,stack.copyWithCount(count));stack.shrink(count); }
        }
        if(!stack.isEmpty() && LoadoutRules.melee(stack) && state.meleeHost<0 && state.equipment.getStackInSlot(LoadoutState.MELEE).isEmpty()) {
            state.equipment.setStackInSlot(LoadoutState.MELEE,stack.copyWithCount(1));stack.shrink(1);
        }
        for(EquipmentGrid grid:new EquipmentGrid[]{state.backpack,state.secure}) if(grid!=source && !stack.isEmpty()) {
            ItemStack rest=grid.insert(stack);stack.setCount(rest.getCount());
        }
        inventory.setChanged();return stack.getCount()!=initial;
    }
    public static void normalize(ServerPlayer player) {
        var state=LoadoutState.of(player);var inv=player.getInventory();
        boolean migration=!state.migrated || state.pocketRules<LoadoutState.CURRENT_POCKET_RULES;
        if(state.meleeHost<0) {
            ItemStack displaced=state.equipment.getStackInSlot(LoadoutState.MELEE);
            if(!displaced.isEmpty() && !LoadoutRules.melee(displaced)) {
                state.equipment.setStackInSlot(LoadoutState.MELEE,ItemStack.EMPTY);insert(player,displaced);
                if(!displaced.isEmpty()) player.drop(displaced,false);
            }
        }
        for(int i=0;i<36;i++) {
            if(i<9 && (i==state.meleeHost || LoadoutRules.hotbar(i,inv.getItem(i)))) continue;
            ItemStack stack=inv.getItem(i);if(stack.isEmpty()) continue;
            inv.setItem(i,ItemStack.EMPTY);insert(player,stack);
            recoverOrDrop(player,stack,migration);
        }
        // The phone lives in the off hand; one parked in the loadout phone slot (death, older saves) moves back there.
        ItemStack parked=state.equipment.getStackInSlot(LoadoutState.PHONE);
        if(LoadoutRules.phone(parked) && inv.getItem(40).isEmpty()) {
            state.equipment.setStackInSlot(LoadoutState.PHONE,ItemStack.EMPTY);PhoneItem.setRaised(parked,false);inv.setItem(40,parked);
        }
        // The phone slot is locked to the chosen look: an empty one gets that phone again.
        if(inv.getItem(40).isEmpty() && state.equipment.getStackInSlot(LoadoutState.PHONE).isEmpty())
            inv.setItem(40,new ItemStack(com.minecrafteft.profile.SkinUnlocks.issue(player,com.minecrafteft.profile.SkinUnlocks.Kind.PHONE)));
        // A weapon in hand or a treatment in progress lowers the held phone; F raises it again.
        ItemStack held=inv.getItem(40);
        if(PhoneItem.raised(held) && (LoadoutRules.weapon(player.getMainHandItem()) || treating(player))) lowerPhone(player);
        ItemStack offhand=inv.getItem(40);
        if(!LoadoutRules.offhand(offhand)) {
            // Off-hand items from before the phone took the off hand go to recovery rather than the ground.
            inv.setItem(40,ItemStack.EMPTY);insert(player,offhand);
            recoverOrDrop(player,offhand,true);
        }
        state.migrated=true;state.pocketRules=LoadoutState.CURRENT_POCKET_RULES;state.dirty|=migration;
    }
    private static boolean treating(ServerPlayer player) {
        var item=player.getUseItem().getItem();
        return player.isUsingItem() && (item instanceof com.minecrafteft.medical.MedikitItem || item instanceof com.minecrafteft.medical.InjectorItem);
    }
    private static void lowerPhone(ServerPlayer player) {
        var inv=player.getInventory();var stack=inv.getItem(40).copy();
        PhoneItem.setRaised(stack,false);inv.setItem(40,stack);
    }
    /** Before death: the off-hand phone goes to the loadout phone slot, which death keeps (see CorpseDeath). */
    public static void stowPhone(ServerPlayer player) {
        var inv=player.getInventory();var state=LoadoutState.of(player);
        ItemStack held=inv.getItem(40);
        if(!LoadoutRules.phone(held) || !state.equipment.getStackInSlot(LoadoutState.PHONE).isEmpty()) return;
        inv.setItem(40,ItemStack.EMPTY);PhoneItem.setRaised(held,false);
        state.equipment.setStackInSlot(LoadoutState.PHONE,held);
    }
    /**
     * Puts on another dogtag/phone look: the worn stack becomes that item and keeps its data (owner, death record,
     * raised state). Nothing worn yet: the look is issued.
     */
    public static void wear(ServerPlayer player,com.minecrafteft.profile.SkinUnlocks.Kind kind,net.minecraft.world.item.Item look) {
        var state=LoadoutState.of(player);var inv=player.getInventory();
        if(kind==com.minecrafteft.profile.SkinUnlocks.Kind.DOGTAG) {
            ItemStack worn=state.equipment.getStackInSlot(LoadoutState.DOGTAG);
            state.equipment.setStackInSlot(LoadoutState.DOGTAG,worn.isEmpty()?DogtagItem.issue(player):reskin(worn,look));
        } else if(PhoneItem.is(inv.getItem(40))) inv.setItem(40,reskin(inv.getItem(40),look));
        else if(PhoneItem.is(state.equipment.getStackInSlot(LoadoutState.PHONE)))
            state.equipment.setStackInSlot(LoadoutState.PHONE,reskin(state.equipment.getStackInSlot(LoadoutState.PHONE),look));
        else if(inv.getItem(40).isEmpty()) inv.setItem(40,new ItemStack(look));
        state.dirty=true;
    }
    private static ItemStack reskin(ItemStack worn,net.minecraft.world.item.Item look) {
        ItemStack next=new ItemStack(look);
        if(worn.hasTag()) next.setTag(worn.getTag().copy());
        return next;
    }
    /** Logging out leaves the phone carried but lowered. */
    public static void lowerOnLogout(ServerPlayer player) { if(PhoneItem.raised(player.getInventory().getItem(40))) lowerPhone(player); }
    /** The swap-offhand key (F): show the off-hand phone in the left hand, or hide it again. Not while holding a weapon. */
    public static void togglePhone(ServerPlayer player) {
        var inv=player.getInventory();
        ItemStack held=inv.getItem(40);
        if(!LoadoutRules.phone(held)) return;
        if(PhoneItem.raised(held)) { lowerPhone(player);return; }
        if(LoadoutRules.weapon(player.getMainHandItem()) || treating(player)) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("phone.minecrafteft.weapon_held"),true);return;
        }
        var stack=held.copy();PhoneItem.setRaised(stack,true);inv.setItem(40,stack);
    }
    static void recoverOrDrop(ServerPlayer player,ItemStack stack,boolean recover) {
        var state=LoadoutState.of(player);
        if(recover) for(int slot=0;slot<state.recovery.getSlots() && !stack.isEmpty();slot++) {
            ItemStack rest=state.recovery.insertItem(slot,stack.copy(),false);stack.setCount(rest.getCount());
        }
        if(!stack.isEmpty()) player.drop(stack,false);
    }
}
