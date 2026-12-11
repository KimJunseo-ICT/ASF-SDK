package com.minecrafteft.social;

import com.minecrafteft.MinecraftEFTMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Keeps names and online marks in the phone lists current as players join and leave. */
@Mod.EventBusSubscriber(modid=MinecraftEFTMod.MOD_ID)
public final class SocialEvents {
    private SocialEvents() { }
    @SubscribeEvent public static void socialLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if(!(event.getEntity() instanceof ServerPlayer player)) return;
        SocialData.get(player.server).remember(player);
        SocialData.syncAll(player.server);
    }
    @SubscribeEvent public static void socialLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        // Leaving the server leaves the squad. The player is still listed during the event, so the resync waits.
        if(event.getEntity() instanceof ServerPlayer player) SocialData.get(player.server).disconnected(player.server,player);
    }
}
