package com.minecrafteft.network;

import com.minecrafteft.inventory.*;
import com.minecrafteft.profile.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.function.Supplier;

/**
 * Equipment tab look picker: wear a dogtag/phone look ({@code grant} false; survival only among unlocked looks), or in
 * creative tick whether survival may use it ({@code grant} true, {@code value} the new state).
 */
public record SkinPacket(int kind,boolean grant,ResourceLocation item,boolean value) {
    public SkinPacket(FriendlyByteBuf buffer) { this(buffer.readVarInt(),buffer.readBoolean(),buffer.readResourceLocation(),buffer.readBoolean()); }
    public void encode(FriendlyByteBuf buffer) { buffer.writeVarInt(kind);buffer.writeBoolean(grant);buffer.writeResourceLocation(item);buffer.writeBoolean(value); }
    public void handle(Supplier<NetworkEvent.Context> supplier) {
        var context=supplier.get();context.enqueueWork(()->{
            var player=context.getSender();
            if(player==null || !player.isAlive() || player.isSpectator() || !(player.containerMenu instanceof LoadoutMenu)
                    || kind<0 || kind>=SkinUnlocks.Kind.values().length) return;
            var type=SkinUnlocks.Kind.values()[kind];
            var look=ForgeRegistries.ITEMS.getValue(item);
            if(look==null || !SkinUnlocks.all(type).contains(look)) return;
            var data=ProfileData.get(player);var row=data.player(player);
            if(grant) {
                if(!player.isCreative()) return;
                SkinUnlocks.set(row,type,look,value);
            } else {
                if(!player.isCreative() && !SkinUnlocks.unlocked(row,type,look)) return;
                SkinUnlocks.select(row,type,look);
                LoadoutInventory.wear(player,type,look);
                LoadoutEvents.sync(player);player.containerMenu.broadcastChanges();
            }
            data.setDirty();ProfileEvents.sync(player);
        });context.setPacketHandled(true);
    }
}
