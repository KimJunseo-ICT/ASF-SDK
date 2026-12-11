package com.minecrafteft.social;

import com.minecrafteft.network.ModNetwork;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.network.PacketDistributor;
import java.util.*;

/**
 * Contacts and squads for the phone apps, kept per world. Contacts are mutual; a contact request waits until the
 * other player accepts. A squad has a leader and up to {@link #SQUAD_MAX} members (leader included); invites wait
 * per player and accepting one declines the rest. Every change re-sends {@link SocialSyncPacket} to all players.
 */
public final class SocialData extends SavedData {
    public static final int SQUAD_MAX=4;
    private static final String NAME="minecrafteft_social";
    private final Map<UUID,Set<UUID>> contacts=new HashMap<>();
    private final Map<UUID,LinkedHashSet<UUID>> contactRequests=new HashMap<>();
    private final Map<UUID,LinkedHashSet<UUID>> squadInvites=new HashMap<>();
    private final Map<UUID,Squad> squads=new HashMap<>();
    private final Map<UUID,String> names=new HashMap<>();

    static final class Squad {
        UUID leader;
        final List<UUID> members=new ArrayList<>();
    }

    public static SocialData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(SocialData::load,SocialData::new,NAME);
    }

    // ---- Queries ----
    String name(UUID id) { return names.getOrDefault(id,"?"); }
    Set<UUID> contactsOf(UUID id) { return contacts.getOrDefault(id,Set.of()); }
    Collection<UUID> requestsTo(UUID id) { return contactRequests.getOrDefault(id,new LinkedHashSet<>()); }
    Collection<UUID> invitesTo(UUID id) { return squadInvites.getOrDefault(id,new LinkedHashSet<>()); }
    Squad squadOf(UUID id) { return squads.get(id); }
    int squadSize(UUID id) { var squad=squads.get(id);return squad==null?1:squad.members.size(); }
    public boolean sameSquad(UUID a,UUID b) { var squad=squads.get(a);return squad!=null && squad.members.contains(b); }

    void remember(ServerPlayer player) {
        String name=player.getGameProfile().getName();
        if(!name.equals(names.put(player.getUUID(),name))) setDirty();
    }

    // ---- Actions; each returns the notice for the actor (null = none) ----
    Component requestContact(MinecraftServer server,ServerPlayer actor,String targetName) {
        var target=server.getPlayerList().getPlayerByName(targetName.trim());
        if(target==null) return notice("not_online",targetName.trim());
        UUID me=actor.getUUID(),them=target.getUUID();
        if(me.equals(them)) return notice("self");
        if(contactsOf(me).contains(them)) return notice("already_contact",name(them));
        remember(target);
        // Both asked each other: that is an agreement.
        if(requestsTo(me).contains(them)) return acceptContact(server,actor,them);
        if(!contactRequests.computeIfAbsent(them,k->new LinkedHashSet<>()).add(me)) return notice("request_pending",name(them));
        tell(target,"contact_request_received",name(me));
        changed(server);
        return notice("contact_request_sent",name(them));
    }
    Component acceptContact(MinecraftServer server,ServerPlayer actor,UUID from) {
        UUID me=actor.getUUID();
        var pending=contactRequests.get(me);
        if(pending==null || !pending.remove(from)) return null;
        var reverse=contactRequests.get(from);
        if(reverse!=null) reverse.remove(me);
        contacts.computeIfAbsent(me,k->new HashSet<>()).add(from);
        contacts.computeIfAbsent(from,k->new HashSet<>()).add(me);
        var other=server.getPlayerList().getPlayer(from);
        if(other!=null) tell(other,"contact_added",name(me));
        changed(server);
        return notice("contact_added",name(from));
    }
    Component declineContact(MinecraftServer server,ServerPlayer actor,UUID from) {
        var pending=contactRequests.get(actor.getUUID());
        if(pending==null || !pending.remove(from)) return null;
        changed(server);
        return notice("contact_declined",name(from));
    }
    Component deleteContact(MinecraftServer server,ServerPlayer actor,UUID other) {
        UUID me=actor.getUUID();
        if(!contactsOf(me).contains(other)) return null;
        contacts.get(me).remove(other);
        var theirs=contacts.get(other);
        if(theirs!=null) theirs.remove(me);
        changed(server);
        return notice("contact_deleted",name(other));
    }
    Component invite(MinecraftServer server,ServerPlayer actor,UUID other) {
        UUID me=actor.getUUID();
        if(!contactsOf(me).contains(other)) return null;
        var target=server.getPlayerList().getPlayer(other);
        if(target==null) return notice("not_online",name(other));
        if(sameSquad(me,other)) return notice("already_member",name(other));
        if(squadSize(me)>=SQUAD_MAX) return notice("squad_full");
        if(!squadInvites.computeIfAbsent(other,k->new LinkedHashSet<>()).add(me)) return notice("invite_pending",name(other));
        tell(target,"invite_received",name(me));
        changed(server);
        return notice("invite_sent",name(other));
    }
    Component acceptInvite(MinecraftServer server,ServerPlayer actor,UUID inviter) {
        UUID me=actor.getUUID();
        var pending=squadInvites.get(me);
        if(pending==null || !pending.contains(inviter)) return null;
        if(squadSize(inviter)>=SQUAD_MAX) { pending.remove(inviter);changed(server);return notice("squad_full"); }
        // Accepting one invite declines every other.
        for(UUID other:pending) if(!other.equals(inviter)) {
            var sender=server.getPlayerList().getPlayer(other);
            if(sender!=null) tell(sender,"invite_declined_by",name(me));
        }
        squadInvites.remove(me);
        leave(me);
        var squad=squads.get(inviter);
        if(squad==null) {
            squad=new Squad();squad.leader=inviter;squad.members.add(inviter);squads.put(inviter,squad);
        }
        squad.members.add(me);squads.put(me,squad);
        for(UUID member:squad.members) {
            var player=server.getPlayerList().getPlayer(member);
            if(player!=null && !member.equals(me)) tell(player,"squad_joined",name(me));
        }
        changed(server);
        return notice("squad_joined_self",name(squad.leader));
    }
    Component declineInvite(MinecraftServer server,ServerPlayer actor,UUID inviter) {
        var pending=squadInvites.get(actor.getUUID());
        if(pending==null || !pending.remove(inviter)) return null;
        var sender=server.getPlayerList().getPlayer(inviter);
        if(sender!=null) tell(sender,"invite_declined_by",name(actor.getUUID()));
        changed(server);
        return notice("invite_declined",name(inviter));
    }
    Component promote(MinecraftServer server,ServerPlayer actor,UUID other) {
        UUID me=actor.getUUID();
        var squad=squads.get(me);
        if(squad==null || !me.equals(squad.leader)) return notice("leader_only");
        if(me.equals(other) || !squad.members.contains(other)) return null;
        squad.leader=other;
        for(UUID member:squad.members) {
            var player=server.getPlayerList().getPlayer(member);
            if(player!=null && !member.equals(me)) tell(player,"leader_changed",name(other));
        }
        changed(server);
        return notice("leader_changed",name(other));
    }
    /** Kick another member (leader only), or leave the squad when {@code other} is the actor. */
    Component kick(MinecraftServer server,ServerPlayer actor,UUID other) {
        UUID me=actor.getUUID();
        var squad=squads.get(me);
        if(squad==null || !squad.members.contains(other)) return null;
        if(me.equals(other)) {
            List<UUID> rest=new ArrayList<>(squad.members);rest.remove(me);
            leave(me);
            for(UUID member:rest) { var player=server.getPlayerList().getPlayer(member);if(player!=null) tell(player,"member_left",name(me)); }
            changed(server);
            return notice("left_squad");
        }
        if(!me.equals(squad.leader)) return notice("leader_only");
        leave(other);
        var kicked=server.getPlayerList().getPlayer(other);
        if(kicked!=null) tell(kicked,"kicked",name(me));
        changed(server);
        return notice("member_kicked",name(other));
    }
    /** A player left the server: they leave their squad, and squad invites they sent lapse. Syncs after they are gone. */
    public void disconnected(MinecraftServer server,ServerPlayer player) {
        UUID me=player.getUUID();
        boolean changed=false;
        for(var pending:squadInvites.values()) changed|=pending.remove(me);
        squadInvites.values().removeIf(Set::isEmpty);
        var squad=squads.get(me);
        if(squad!=null) {
            List<UUID> rest=new ArrayList<>(squad.members);rest.remove(me);
            leave(me);changed=true;
            for(UUID member:rest) { var other=server.getPlayerList().getPlayer(member);if(other!=null) tell(other,"member_left",name(me)); }
        }
        if(changed) setDirty();
        server.execute(()->syncAll(server));
    }
    /** Removes a player from their squad; a squad of one is dissolved, a leaving leader passes the lead on. */
    private void leave(UUID id) {
        var squad=squads.remove(id);
        if(squad==null) return;
        squad.members.remove(id);
        if(squad.members.size()<=1) { for(UUID rest:squad.members) squads.remove(rest);return; }
        if(id.equals(squad.leader)) squad.leader=squad.members.get(0);
    }

    // ---- Sync ----
    private void changed(MinecraftServer server) { setDirty();syncAll(server); }
    public static void syncAll(MinecraftServer server) {
        var data=get(server);
        for(var player:server.getPlayerList().getPlayers()) data.sync(server,player);
    }
    void sync(MinecraftServer server,ServerPlayer player) {
        UUID me=player.getUUID();
        var list=server.getPlayerList();
        var contactEntries=new ArrayList<SocialSyncPacket.Entry>();
        for(UUID id:contactsOf(me)) contactEntries.add(new SocialSyncPacket.Entry(id,name(id),list.getPlayer(id)!=null,0));
        contactEntries.sort(Comparator.comparing(SocialSyncPacket.Entry::name,String.CASE_INSENSITIVE_ORDER));
        var requestEntries=new ArrayList<SocialSyncPacket.Entry>();
        for(UUID id:requestsTo(me)) requestEntries.add(new SocialSyncPacket.Entry(id,name(id),list.getPlayer(id)!=null,0));
        var squad=squads.get(me);
        var members=new ArrayList<SocialSyncPacket.Entry>();
        UUID leader=squad==null?me:squad.leader;
        if(squad==null) members.add(new SocialSyncPacket.Entry(me,name(me),true,0));
        else for(UUID id:squad.members) members.add(new SocialSyncPacket.Entry(id,name(id),list.getPlayer(id)!=null,0));
        var inviteEntries=new ArrayList<SocialSyncPacket.Entry>();
        for(UUID id:invitesTo(me)) inviteEntries.add(new SocialSyncPacket.Entry(id,name(id),list.getPlayer(id)!=null,squadSize(id)));
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(()->player),
                new SocialSyncPacket(squad!=null,leader,members,contactEntries,requestEntries,inviteEntries));
    }

    static Component notice(String key,Object... args) { return Component.translatable("social.minecrafteft."+key,args); }
    private static void tell(ServerPlayer player,String key,Object... args) { player.displayClientMessage(notice(key,args),true); }

    // ---- Save ----
    @Override public CompoundTag save(CompoundTag tag) {
        tag.put("Names",map(names));
        tag.put("Contacts",links(contacts));
        tag.put("ContactRequests",links(contactRequests));
        tag.put("SquadInvites",links(squadInvites));
        var list=new ListTag();
        for(var squad:new LinkedHashSet<>(squads.values())) {
            var entry=new CompoundTag();entry.putUUID("Leader",squad.leader);
            var members=new ListTag();for(UUID id:squad.members) members.add(NbtUtils.createUUID(id));
            entry.put("Members",members);list.add(entry);
        }
        tag.put("Squads",list);
        return tag;
    }
    private static SocialData load(CompoundTag tag) {
        var data=new SocialData();
        var names=tag.getCompound("Names");
        for(String key:names.getAllKeys()) data.names.put(UUID.fromString(key),names.getString(key));
        readLinks(tag.getCompound("Contacts"),data.contacts,HashSet::new);
        readLinks(tag.getCompound("ContactRequests"),data.contactRequests,LinkedHashSet::new);
        readLinks(tag.getCompound("SquadInvites"),data.squadInvites,LinkedHashSet::new);
        for(Tag raw:tag.getList("Squads",Tag.TAG_COMPOUND)) {
            var entry=(CompoundTag)raw;var squad=new Squad();squad.leader=entry.getUUID("Leader");
            for(Tag id:entry.getList("Members",Tag.TAG_INT_ARRAY)) squad.members.add(NbtUtils.loadUUID(id));
            if(squad.members.size()<2) continue;
            if(!squad.members.contains(squad.leader)) squad.leader=squad.members.get(0);
            for(UUID id:squad.members) data.squads.put(id,squad);
        }
        return data;
    }
    private static CompoundTag map(Map<UUID,String> values) {
        var tag=new CompoundTag();values.forEach((id,value)->tag.putString(id.toString(),value));return tag;
    }
    private static CompoundTag links(Map<UUID,? extends Set<UUID>> values) {
        var tag=new CompoundTag();
        values.forEach((id,set)->{ var list=new ListTag();for(UUID other:set) list.add(NbtUtils.createUUID(other));tag.put(id.toString(),list); });
        return tag;
    }
    private static <S extends Set<UUID>> void readLinks(CompoundTag tag,Map<UUID,S> into,java.util.function.Supplier<S> make) {
        for(String key:tag.getAllKeys()) {
            S set=make.get();
            for(Tag id:tag.getList(key,Tag.TAG_INT_ARRAY)) set.add(NbtUtils.loadUUID(id));
            if(!set.isEmpty()) into.put(UUID.fromString(key),set);
        }
    }
}
