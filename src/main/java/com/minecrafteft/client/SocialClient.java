package com.minecrafteft.client;

import com.minecrafteft.MinecraftEFTMod;
import com.minecrafteft.social.SocialSyncPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderNameTagEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.List;
import java.util.UUID;

/**
 * Client end of the squad and contacts: the last {@link SocialSyncPacket}, plus the in-world rule that player names
 * stay hidden except for a squadmate under the crosshair with a clear line of sight, who also gets an outline.
 */
@Mod.EventBusSubscriber(modid=MinecraftEFTMod.MOD_ID,value=Dist.CLIENT)
public final class SocialClient {
    private static final double SIGHT=128;
    private static SocialSyncPacket state=empty();
    private static UUID aimed;
    private static Player glowing;
    private SocialClient() { }

    private static SocialSyncPacket empty() { return new SocialSyncPacket(false,new UUID(0,0),List.of(),List.of(),List.of(),List.of()); }
    public static void accept(SocialSyncPacket packet) { state=packet; }
    static SocialSyncPacket state() { return state; }
    static boolean squadmate(UUID id) {
        return state.inSquad() && state.members().stream().anyMatch(entry->entry.id().equals(id));
    }
    static boolean leader() {
        var player=Minecraft.getInstance().player;
        return player!=null && state.inSquad() && state.leader().equals(player.getUUID());
    }

    @SubscribeEvent public static void squadSight(TickEvent.ClientTickEvent event) {
        if(event.phase!=TickEvent.Phase.END) return;
        var mc=Minecraft.getInstance();
        Player found=null;
        if(mc.player!=null && mc.level!=null && state.inSquad()) {
            var eye=mc.player.getEyePosition();var end=eye.add(mc.player.getViewVector(1).scale(SIGHT));
            double best=Double.MAX_VALUE;
            for(Player other:mc.level.players()) {
                if(other==mc.player || other.isSpectator() || !squadmate(other.getUUID())) continue;
                var hit=other.getBoundingBox().inflate(.3).clip(eye,end);
                if(hit.isEmpty()) continue;
                double distance=eye.distanceToSqr(hit.get());
                if(distance>=best) continue;
                // Blocks between the eye and the squadmate hide them.
                var block=mc.level.clip(new ClipContext(eye,hit.get(),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,mc.player));
                if(block.getType()!=HitResult.Type.MISS) continue;
                best=distance;found=other;
            }
        }
        aimed=found==null?null:found.getUUID();
        // Client-side outline: the shared glowing flag, reapplied each tick in case the server resends entity flags.
        if(glowing!=null && glowing!=found) { glowing.setGlowingTag(false);glowing=null; }
        if(found!=null) { if(!found.isCurrentlyGlowing()) found.setGlowingTag(true);glowing=found; }
    }
    /** Player names are hidden; only the aimed squadmate's name shows. */
    @SubscribeEvent public static void squadNames(RenderNameTagEvent event) {
        if(!(event.getEntity() instanceof Player player)) return;
        event.setResult(player.getUUID().equals(aimed)?Event.Result.ALLOW:Event.Result.DENY);
    }
    @SubscribeEvent public static void socialLoggedOut(ClientPlayerNetworkEvent.LoggingOut event) { state=empty();aimed=null;glowing=null; }

    /**
     * Test setups launch offline ("legacy") accounts, which cannot pass Mojang's session check on a LAN world.
     * When such an account hosts, the LAN world accepts offline joins so a second local profile can connect.
     * Real (Microsoft) accounts keep the normal check.
     */
    @SubscribeEvent public static void offlineLan(ServerStartedEvent event) {
        if(event.getServer() instanceof IntegratedServer server && Minecraft.getInstance().getUser().getType()==User.Type.LEGACY)
            server.setUsesAuthentication(false);
    }
}
