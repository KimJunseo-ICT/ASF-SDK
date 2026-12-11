package com.minecrafteft.social;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/** Server → client: the player's squad, contacts, contact requests and squad invites (see {@link SocialData#sync}). */
public record SocialSyncPacket(boolean inSquad,UUID leader,List<Entry> members,List<Entry> contacts,List<Entry> requests,List<Entry> invites) {
    /** A listed player; {@code size} is the inviter's squad size for invites, otherwise 0. */
    public record Entry(UUID id,String name,boolean online,int size) { }
    public SocialSyncPacket(FriendlyByteBuf b) { this(b.readBoolean(),b.readUUID(),read(b),read(b),read(b),read(b)); }
    public void encode(FriendlyByteBuf b) {
        b.writeBoolean(inSquad);b.writeUUID(leader);
        for(var list:List.of(members,contacts,requests,invites)) {
            b.writeVarInt(list.size());
            for(var entry:list) { b.writeUUID(entry.id());b.writeUtf(entry.name(),64);b.writeBoolean(entry.online());b.writeVarInt(entry.size()); }
        }
    }
    private static List<Entry> read(FriendlyByteBuf b) {
        int count=Math.min(b.readVarInt(),1024);var out=new ArrayList<Entry>(count);
        for(int i=0;i<count;i++) out.add(new Entry(b.readUUID(),b.readUtf(64),b.readBoolean(),b.readVarInt()));
        return out;
    }
    public void handle(Supplier<NetworkEvent.Context> ctx) {
        var context=ctx.get();
        context.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->com.minecrafteft.client.SocialClient.accept(this)));
        context.setPacketHandled(true);
    }
}
