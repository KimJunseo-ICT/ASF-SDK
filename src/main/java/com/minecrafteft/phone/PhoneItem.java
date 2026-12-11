package com.minecrafteft.phone;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import java.util.List;

/**
 * Tactical phone: lives in the off hand (the loadout's "phone"/F slot) or the personal stash and stays with the player
 * through death like the secure container. It is not shown in the hand until F raises it ({@link #raised}, kept on the
 * stack so every client sees it); the phone key shows the apps on screen ({@code client.PhoneClient}).
 */
public final class PhoneItem extends Item {
    /** Look of the handset; every model works the same. */
    public enum Model {
        TACTICAL(false,false),SOPPO(true,false),FOLD(false,true),SOPPO_FOLD(true,true);
        /** Soppo edition look (atlas, keyring, page theme) and the foldable body. */
        public final boolean soppo,fold;
        Model(boolean soppo,boolean fold) { this.soppo=soppo;this.fold=fold; }
    }
    public final Model model;
    public PhoneItem() { this(Model.TACTICAL); }
    public PhoneItem(Model model) { super(new Properties().stacksTo(1));this.model=model; }
    /** Model of a phone stack, TACTICAL for anything else. */
    public static Model model(ItemStack stack) { return is(stack)?((PhoneItem)stack.getItem()).model:Model.TACTICAL; }
    public static boolean is(ItemStack stack) { return !stack.isEmpty() && stack.getItem() instanceof PhoneItem; }
    private static final String RAISED="Raised";
    /** Held up in the left hand (shown), as opposed to just carried in the off-hand slot (hidden). */
    public static boolean raised(ItemStack stack) { return is(stack) && stack.hasTag() && stack.getTag().getBoolean(RAISED); }
    public static void setRaised(ItemStack stack,boolean raised) {
        if(!is(stack)) return;
        if(raised) stack.getOrCreateTag().putBoolean(RAISED,true);
        // removeTagKey already drops an emptied tag (getTag() is null afterwards).
        else stack.removeTagKey(RAISED);
    }
    @Override public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(new net.minecraftforge.client.extensions.common.IClientItemExtensions() {
            @Override public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return com.minecrafteft.client.Ai2ItemRenderer.instance();
            }
        });
    }
    /** Light pink name for the Soppo edition. */
    @Override public Component getName(ItemStack stack) {
        Component name=super.getName(stack);
        return model.soppo?name.copy().withStyle(style->style.withColor(0xFFB3C8)):name;
    }
    @Override public void appendHoverText(ItemStack stack,Level level,List<Component> lines,TooltipFlag flag) {
        if(model.soppo) lines.add(Component.translatable("tooltip.minecrafteft.soppo_phone").withStyle(ChatFormatting.RED));
        if(model.fold) lines.add(Component.translatable("tooltip.minecrafteft.fold_phone").withStyle(ChatFormatting.DARK_AQUA));
        lines.add(Component.translatable("tooltip.minecrafteft.tactical_phone").withStyle(ChatFormatting.GRAY));
    }
}
