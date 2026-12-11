package com.minecrafteft.profile;

import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.*;

/** Each world save owns its own UUID-indexed records, independent of vanilla XP and player deaths. */
public final class ProfileData extends SavedData {
    private final Map<UUID,CompoundTag> players=new HashMap<>();
    public static ProfileData get(ServerPlayer player) {
        return player.server.overworld().getDataStorage().computeIfAbsent(ProfileData::load,ProfileData::new,"minecrafteft_profiles");
    }
    private static ProfileData load(CompoundTag root) {
        var data=new ProfileData();var list=root.getList("Players",Tag.TAG_COMPOUND);
        for(int i=0;i<list.size();i++) {
            var row=list.getCompound(i);
            if(row.hasUUID("Owner")) data.players.put(row.getUUID("Owner"),row.copy());
        }
        return data;
    }
    public CompoundTag player(ServerPlayer player) {
        var row=players.computeIfAbsent(player.getUUID(),id->{
            var created=new CompoundTag();created.putUUID("Owner",id);created.putLong("CreatedAt",System.currentTimeMillis());created.putInt("Level",1);setDirty();return created;
        });
        settle(row,row.getInt("Level"),row.getLong("Experience"));
        return row;
    }
    /** Stores a consistent level/experience pair ("Level" stays the key other features read). */
    private void settle(CompoundTag row,int level,long experience) {
        var both=PlayerLevel.settle(level,experience);
        if(row.getInt("Level")!=(int)both[0] || row.getLong("Experience")!=both[1]) {
            row.putInt("Level",(int)both[0]);row.putLong("Experience",both[1]);setDirty();
        }
    }
    /** Adds character experience; levels follow from the cumulative total. */
    public void experience(ServerPlayer player,long amount) {
        if(amount<=0) return;
        var row=player(player);long total=row.getLong("Experience");
        total=total>Long.MAX_VALUE-amount?Long.MAX_VALUE:total+amount;
        settle(row,PlayerLevel.of(total),total);
    }
    public void increment(ServerPlayer player,String key,long amount) {
        var row=player(player);long previous=Math.max(0,row.getLong(key));
        row.putLong(key,previous>Long.MAX_VALUE-amount?Long.MAX_VALUE:previous+Math.max(0,amount));setDirty();
    }
    public void healed(ServerPlayer player,double amount) {
        if(!Double.isFinite(amount) || amount<=0) return;
        var row=player(player);row.putDouble("Healed",Math.max(0,row.getDouble("Healed"))+amount);setDirty();
    }
    /** Creative level buttons: one level up or down, experience moved to the start of the new level. */
    public void level(ServerPlayer player,int direction) {
        var row=player(player);int level=(int)Math.max(1,Math.min(Integer.MAX_VALUE,(long)Math.max(1,row.getInt("Level"))+direction));
        row.putInt("Level",level);row.putLong("Experience",PlayerLevel.start(level));setDirty();
    }
    @Override public CompoundTag save(CompoundTag root) {
        var list=new ListTag();players.values().forEach(row->list.add(row.copy()));root.put("Players",list);return root;
    }
}
