package com.minecrafteft.farming;

import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;

/** Supply crate item, drawn with the same crate mesh as the placed block. */
public final class SupplyCrateItem extends BlockItem {
    public SupplyCrateItem(Block block) { super(block,new Item.Properties().stacksTo(1)); }
    @Override public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(new net.minecraftforge.client.extensions.common.IClientItemExtensions() {
            @Override public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return com.minecrafteft.client.SupplyCrateRenderer.Item.instance();
            }
        });
    }
}
