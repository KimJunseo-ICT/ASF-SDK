package com.minecrafteft.inventory;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import java.util.List;

/**
 * Marked dogtag (Soppo): a dogtag like the basic one (dogtag slot, death record, details) with its own model, two
 * tags in Soppo silencers on a ball chain that swings while held ({@code client/SoppoDogtagModel}).
 */
public final class SoppoDogtagItem extends DogtagItem {
    @Override public Component getName(ItemStack stack) {
        return super.getName(stack).copy().withStyle(style->style.withColor(0xFFB3C8));
    }
    @Override public void appendHoverText(ItemStack stack,Level level,List<Component> lines,TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.minecrafteft.soppo_dogtag").withStyle(ChatFormatting.RED));
        super.appendHoverText(stack,level,lines,flag);
    }
    @Override public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(new net.minecraftforge.client.extensions.common.IClientItemExtensions() {
            @Override public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return com.minecrafteft.client.Ai2ItemRenderer.instance();
            }
        });
    }
}
