package com.minecrafteft.economy;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

/** Client asks to lift {@code amount} 마인 off the bundle in menu slot {@code slot} onto an empty cursor. */
public record MoneySplitPacket(int menu,int slot,int amount) {
    public MoneySplitPacket(FriendlyByteBuf b) { this(b.readVarInt(),b.readVarInt(),b.readVarInt()); }
    public void encode(FriendlyByteBuf b) { b.writeVarInt(menu);b.writeVarInt(slot);b.writeVarInt(amount); }
    public void handle(Supplier<NetworkEvent.Context> ctx) {
        var player=ctx.get().getSender();ctx.get().setPacketHandled(true);
        if(player==null || player.isSpectator()) return;
        var open=player.containerMenu;
        if(open.containerId!=menu || slot<0 || slot>=open.slots.size() || !open.getCarried().isEmpty()) return;
        var target=open.getSlot(slot);
        var stack=target.getItem();
        int total=MoneyItem.amount(stack);
        if(!MoneyItem.is(stack) || amount<1 || amount>=total || !target.mayPickup(player)) return;
        target.set(MoneyItem.withAmount(stack,total-amount));
        open.setCarried(MoneyItem.withAmount(stack,amount));
        open.broadcastChanges();
    }
}
