package com.minecrafteft.stash;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

/** Server tells the client which stash popup windows are open (see {@link StashMenu#windowState()}). */
public record CaseWindowSyncPacket(int menu, int[] state) {
    public CaseWindowSyncPacket(FriendlyByteBuf b) { this(b.readVarInt(), b.readVarIntArray(4096)); }
    public void encode(FriendlyByteBuf b) { b.writeVarInt(menu); b.writeVarIntArray(state); }
    public void handle(Supplier<NetworkEvent.Context> ctx) {
        var context = ctx.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.minecrafteft.client.CaseWindowClient.accept(menu, state)));
        context.setPacketHandled(true);
    }
}
