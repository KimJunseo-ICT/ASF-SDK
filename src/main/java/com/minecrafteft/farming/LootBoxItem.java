package com.minecrafteft.farming;

import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;

/** Loot box item, drawn with the same mesh as the placed block. */
public final class LootBoxItem extends BlockItem {
    public LootBoxItem(Block block) { super(block,new Item.Properties().stacksTo(1)); }
    @Override public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(new net.minecraftforge.client.extensions.common.IClientItemExtensions() {
            @Override public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return com.minecrafteft.client.LootBoxRenderer.Item.instance();
            }
        });
    }
}
