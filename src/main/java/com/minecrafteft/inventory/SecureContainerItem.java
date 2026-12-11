package com.minecrafteft.inventory;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.network.NetworkHooks;
import java.util.List;

/**
 * Secure container: worn in the loadout's secure (pouch) slot, kept through death and never left on the body.
 * Its grid travels in the item like a backpack; it can also be placed as a block or opened from the hand.
 */
public final class SecureContainerItem extends BlockItem implements StorageEquipment {
    private final Size inside,outside;
    private final String tooltip;
    public SecureContainerItem(Block block,Size inside,Size outside,String tooltip) {
        super(block,new Properties().stacksTo(1));this.inside=inside;this.outside=outside;this.tooltip=tooltip;
    }
    public Size outside() { return outside; }
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand) {
        ItemStack held=player.getItemInHand(hand);
        if(player instanceof ServerPlayer server && player.containerMenu==player.inventoryMenu) {
            int source=hand==InteractionHand.MAIN_HAND?player.getInventory().selected:40;
            NetworkHooks.openScreen(server,new SimpleMenuProvider((id,inventory,who)->new PortableBackpackMenu(id,inventory,source),held.getHoverName()),
                    data->data.writeVarInt(source));
        }
        return InteractionResultHolder.sidedSuccess(held,level.isClientSide);
    }
    @Override public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(new net.minecraftforge.client.extensions.common.IClientItemExtensions() {
            @Override public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return com.minecrafteft.client.Ai2ItemRenderer.instance();
            }
        });
    }
    @Override public String kind(ItemStack stack) { return "secure"; }
    @Override public int columns(ItemStack stack) { return inside.width(); }
    @Override public int rows(ItemStack stack) { return inside.height(); }
    @Override public void appendHoverText(ItemStack stack,Level level,List<Component> lines,TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.minecrafteft."+tooltip).withStyle(ChatFormatting.GRAY));
    }
}
