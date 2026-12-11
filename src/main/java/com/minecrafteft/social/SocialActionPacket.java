package com.minecrafteft.social;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraftforge.network.NetworkEvent;
import java.util.UUID;
import java.util.function.Supplier;

/** Client → server: one phone contacts/squad action. {@code name} is only used by {@link #CONTACT_REQUEST}. */
public record SocialActionPacket(int action,UUID target,String name) {
    public static final int CONTACT_REQUEST=0,CONTACT_ACCEPT=1,CONTACT_DECLINE=2,CONTACT_DELETE=3,
            SQUAD_INVITE=4,SQUAD_ACCEPT=5,SQUAD_DECLINE=6,SQUAD_LEADER=7,SQUAD_KICK=8;
    private static final UUID NONE=new UUID(0,0);
    public static SocialActionPacket of(int action,UUID target) { return new SocialActionPacket(action,target,""); }
    public static SocialActionPacket request(String name) { return new SocialActionPacket(CONTACT_REQUEST,NONE,name); }
    public SocialActionPacket(FriendlyByteBuf b) { this(b.readVarInt(),b.readUUID(),b.readUtf(32)); }
    public void encode(FriendlyByteBuf b) { b.writeVarInt(action);b.writeUUID(target);b.writeUtf(name,32); }
    public void handle(Supplier<NetworkEvent.Context> ctx) {
        var context=ctx.get();
        context.enqueueWork(()->{
            var player=context.getSender();
            if(player==null) return;
            var server=player.server;var data=SocialData.get(server);
            data.remember(player);
            Component notice=switch(action) {
                case CONTACT_REQUEST -> data.requestContact(server,player,name);
                case CONTACT_ACCEPT -> data.acceptContact(server,player,target);
                case CONTACT_DECLINE -> data.declineContact(server,player,target);
                case CONTACT_DELETE -> data.deleteContact(server,player,target);
                case SQUAD_INVITE -> data.invite(server,player,target);
                case SQUAD_ACCEPT -> data.acceptInvite(server,player,target);
                case SQUAD_DECLINE -> data.declineInvite(server,player,target);
                case SQUAD_LEADER -> data.promote(server,player,target);
                case SQUAD_KICK -> data.kick(server,player,target);
                default -> null;
            };
            if(notice!=null) player.displayClientMessage(notice,true);
        });
        context.setPacketHandled(true);
    }
}
