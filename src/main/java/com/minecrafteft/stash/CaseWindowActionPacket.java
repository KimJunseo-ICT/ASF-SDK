package com.minecrafteft.stash;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

/**
 * Client asks the open stash menu to open, close or focus a popup window.
 * For {@link #OPEN}, {@code source} is {@link #FROM_STASH}, {@link CaseWindow#LOADOUT_ROOT} (the worn backpack)
 * or the id of the window the backpack lies in; {@code index} is the stash index or grid cell.
 */
public record CaseWindowActionPacket(int menu, int action, int source, int index) {
    public static final int OPEN = 0, CLOSE = 1, FOCUS = 2;
    public static final int FROM_STASH = -2;
    public CaseWindowActionPacket(FriendlyByteBuf b) { this(b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt()); }
    public void encode(FriendlyByteBuf b) { b.writeVarInt(menu); b.writeVarInt(action); b.writeVarInt(source); b.writeVarInt(index); }
    public void handle(Supplier<NetworkEvent.Context> ctx) {
        var player = ctx.get().getSender();
        ctx.get().setPacketHandled(true);
        if (player == null || player.isSpectator()) return;
        if (!(player.containerMenu instanceof StashMenu stash) || stash.containerId != menu) return;
        stash.windowAction(action, source, index);
    }
}
