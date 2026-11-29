package com.minecrafteft.farming;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

public record CrateActionPacket(int menu,int cell,Action action,ItemStack catalog) {
    public enum Action { PICKUP, HALF, TRANSFER, CONCEAL, CONCEAL_ALL, CATALOG }
    public CrateActionPacket(FriendlyByteBuf buf) { this(buf.readVarInt(),buf.readUnsignedByte(),buf.readEnum(Action.class),buf.readItem()); }
    public void encode(FriendlyByteBuf buf) { buf.writeVarInt(menu);buf.writeByte(cell);buf.writeEnum(action);buf.writeItemStack(catalog,false); }
    public void handle(Supplier<NetworkEvent.Context> supplier) {
        var ctx=supplier.get();
        var player=ctx.getSender();
        if(player!=null && player.containerMenu instanceof SupplyCrateMenu open && open.containerId==menu) open.act(this);
        ctx.setPacketHandled(true);
    }
}
