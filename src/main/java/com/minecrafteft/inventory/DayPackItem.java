package com.minecrafteft.inventory;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import java.util.List;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraftforge.network.NetworkHooks;

public final class DayPackItem extends Item implements StorageEquipment {
    public static final int WIDTH = 4;
    public static final int HEIGHT = 5;

    /** Day pack placement on the back, the default for packs that give none. */
    public static final Wear DAY_PACK_WEAR=new Wear(.37F,.235F,.88F,0);

    /**
     * How the pack sits on the wearer's back, read by {@code BackpackLayer}. In its frame (origin at shoulder
     * height, after the 180 degree turn: +X the wearer's right, +Y up, +Z away from the back):
     * {@code down} moves the pack centre below the shoulders, {@code back} behind the torso centre (a worn
     * chestplate adds .045), {@code scale} sizes the item model and {@code roll} tilts it in degrees
     * (negative = top toward the right shoulder, for sling bags).
     */
    public record Wear(float down,float back,float scale,float roll) {}

    private final Size inside, outside;
    private final String tooltip;
    private final Wear wear;
    public DayPackItem() {this(new Size(WIDTH,HEIGHT),new Size(WIDTH,HEIGHT),"day_pack",DAY_PACK_WEAR);}
    public DayPackItem(Size inside,Size outside,String tooltip,Wear wear) {
        super(new Properties().stacksTo(1));this.inside=inside;this.outside=outside;this.tooltip=tooltip;this.wear=wear;
    }
    public Size outside() {return outside;}
    public Wear wear() {return wear;}
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand) {
        ItemStack held=player.getItemInHand(hand);
        if(player instanceof ServerPlayer server && player.containerMenu==player.inventoryMenu) {
            int source=hand==InteractionHand.MAIN_HAND?player.getInventory().selected:40;
            NetworkHooks.openScreen(server,new SimpleMenuProvider((id,inventory,who)->new PortableBackpackMenu(id,inventory,source),held.getHoverName()),
                    data->data.writeVarInt(source));
        }
        return InteractionResultHolder.sidedSuccess(held,level.isClientSide);
    }
    /** Only packs whose item model is {@code builtin/entity} (the Takedown) use this renderer. */
    @Override public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(new net.minecraftforge.client.extensions.common.IClientItemExtensions() {
            @Override public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return com.minecrafteft.client.Ai2ItemRenderer.instance();
            }
        });
    }
    @Override public String kind(ItemStack stack) { return "backpack"; }
    @Override public int columns(ItemStack stack) { return inside.width(); }
    @Override public int rows(ItemStack stack) { return inside.height(); }
    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.minecrafteft."+tooltip).withStyle(ChatFormatting.GRAY));
    }
}
