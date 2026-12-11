package com.minecrafteft.network;

import com.minecrafteft.inventory.LoadoutMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

public record CreativeCatalogPacket(int menu,ItemStack sample,boolean fullStack) {
    public CreativeCatalogPacket(FriendlyByteBuf b) {this(b.readVarInt(),b.readItem(),b.readBoolean());}
    public void encode(FriendlyByteBuf b) {b.writeVarInt(menu);b.writeItemStack(sample,false);b.writeBoolean(fullStack);}
    public static ItemStack picked(ItemStack held,ItemStack sample,boolean full) {
        if(sample.isEmpty() || !held.isEmpty() && !ItemStack.isSameItemSameTags(held,sample)) return ItemStack.EMPTY;
        int max=sample.getMaxStackSize();
        return sample.copyWithCount(full?max:Math.min(max,held.getCount()+1));
    }
    public void handle(Supplier<NetworkEvent.Context> ctx) {
        var p=ctx.get().getSender();
        if(p!=null && p.isCreative() && p.containerMenu.getClass()==LoadoutMenu.class
                && p.containerMenu.containerId==menu && p.containerMenu.stillValid(p)
                && sample.isItemEnabled(p.level().enabledFeatures())
                && (!(sample.getItem() instanceof net.minecraft.world.item.GameMasterBlockItem) || p.canUseGameMasterBlocks())) {
            var result=picked(p.containerMenu.getCarried(),sample,fullStack);
            if(!result.isEmpty()) {p.containerMenu.setCarried(result);p.containerMenu.broadcastChanges();}
        }
        ctx.get().setPacketHandled(true);
    }
}
