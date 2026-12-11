package com.minecrafteft.economy;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import java.util.List;

/**
 * Banknote bundle of the in-game currency "마인". One item takes one cell and holds up to {@link #MAX} in its
 * {@link #TAG} tag; the vanilla count stays 1, so no stack number is drawn. Clicking a bundle while holding another
 * pours the held amount into it until it reaches {@link #MAX}; the rest stays in hand. Held money never swaps places
 * with another item (see {@link #overrideStackedOnOther}).
 */
public final class MoneyItem extends Item {
    public static final int MAX=1_000_000,DEFAULT=1_000;
    public static final String TAG="Mine";
    public MoneyItem() { super(new Properties().stacksTo(1)); }

    public static boolean is(ItemStack stack) { return stack.getItem() instanceof MoneyItem; }
    public static int amount(ItemStack stack) {
        if(!is(stack)) return 0;
        return stack.hasTag() && stack.getTag().contains(TAG) ? Math.max(0,Math.min(MAX,stack.getTag().getInt(TAG))) : DEFAULT;
    }
    public static ItemStack of(Item item,int amount) {
        var stack=new ItemStack(item);
        stack.getOrCreateTag().putInt(TAG,Math.max(1,Math.min(MAX,amount)));
        return stack;
    }
    /** Copy of {@code stack} (keeping its other tags) holding {@code amount}. */
    public static ItemStack withAmount(ItemStack stack,int amount) {
        var copy=stack.copy();
        copy.getOrCreateTag().putInt(TAG,amount);
        return copy;
    }
    /** "1,000마인" style label. */
    public static net.minecraft.network.chat.MutableComponent label(long amount) {
        return Component.translatable("money.minecrafteft.amount",String.format("%,d",amount));
    }

    /** A bundle that can still take more. */
    public static boolean canMerge(ItemStack target) { return is(target) && amount(target)<MAX; }
    /** Held money never swaps with what is under the cursor: it merges into a bundle with room or stays in hand. */
    @Override public boolean overrideStackedOnOther(ItemStack carried,Slot slot,ClickAction action,Player player) {
        var there=slot.getItem();
        return !there.isEmpty() && !(action==ClickAction.PRIMARY && canMerge(there));
    }
    @Override public boolean overrideOtherStackedOnMe(ItemStack stack,ItemStack other,Slot slot,ClickAction action,Player player,SlotAccess carried) {
        // mayPickup, not allowModification: grid slots refuse to "place" a 1-count bundle onto itself.
        if(action!=ClickAction.PRIMARY || !is(other) || !slot.mayPickup(player)) return false;
        int here=amount(stack),held=amount(other),move=Math.min(MAX-here,held);
        // A full bundle swaps like any other item.
        if(move<=0) return false;
        slot.set(withAmount(stack,here+move));
        carried.set(held-move<=0?ItemStack.EMPTY:withAmount(other,held-move));
        return true;
    }
    @Override public void appendHoverText(ItemStack stack,Level level,List<Component> lines,TooltipFlag flag) {
        lines.add(label(amount(stack)).withStyle(ChatFormatting.GOLD));
        if(amount(stack)>=2) lines.add(Component.translatable("money.minecrafteft.split_hint").withStyle(ChatFormatting.DARK_GRAY));
    }
    @Override public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(new net.minecraftforge.client.extensions.common.IClientItemExtensions() {
            @Override public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return com.minecrafteft.client.MoneyRenderer.instance();
            }
        });
    }
}
