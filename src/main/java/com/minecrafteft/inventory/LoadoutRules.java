package com.minecrafteft.inventory;

import com.minecrafteft.stash.StashMenu;
import net.minecraft.world.item.*;

public final class LoadoutRules {
    private LoadoutRules() { }
    public static boolean melee(ItemStack stack) { return stack.getItem() instanceof SwordItem || stack.getItem() instanceof DiggerItem; }
    /** The tactical phone only fits the off hand, shown as the loadout phone (F) slot (and the personal stash). */
    public static boolean phone(ItemStack stack) { return com.minecrafteft.phone.PhoneItem.is(stack); }
    /** The vanilla off hand only ever holds the phone; F shows or hides it in the left hand. */
    public static boolean offhand(ItemStack stack) { return stack.isEmpty() || phone(stack); }
    /** Items for hotbar slots 4-9: anything but guns, melee weapons and the phone. */
    public static boolean utility(ItemStack stack) { return stack.isEmpty() || (!StashMenu.isTaczGun(stack) && !melee(stack) && !phone(stack)); }
    /** Held weapons put the left-hand phone away: guns (sidearm, primaries) and melee weapons. */
    public static boolean weapon(ItemStack stack) { return StashMenu.isTaczGun(stack) || melee(stack); }
    public static boolean hotbar(int index,ItemStack stack) {
        if(index<0 || index>8) return false;
        if(stack.isEmpty()) return true;
        if(phone(stack)) return false;
        if(index>=3) return utility(stack);
        if(!StashMenu.isTaczGun(stack)) return false;
        return index==0?"pistol".equals(StashMenu.gunCategory(stack)):!"pistol".equals(StashMenu.gunCategory(stack));
    }
}
