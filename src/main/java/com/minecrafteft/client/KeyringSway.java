package com.minecrafteft.client;

import com.minecrafteft.MinecraftEFTMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.HashMap;
import java.util.Map;

/**
 * Loose swing of the Soppo phone keyring, like the dog tag but as a small damped pendulum per player: moving,
 * stopping, strafing, turning and jumping kick it, it settles by itself, and walking adds a step bob.
 * <p>
 * Angles are in degrees in the phone's model space: {@code side} turns about Z (positive swings the charm toward +X,
 * the viewer's right on the screen side), {@code depth} about X (positive swings it behind the phone).
 */
@Mod.EventBusSubscriber(modid=MinecraftEFTMod.MOD_ID,value=Dist.CLIENT)
public final class KeyringSway {
    /** Spring (period about 0.75 s), damping and how hard movement pushes it. */
    private static final float SPRING=.16F,DAMPING=.2F,PUSH=380,TURN=.25F,LIFT=160,
            SIDE_LIMIT=42,DEPTH_MIN=-28,DEPTH_MAX=14,STEP=7;

    private static final class State {
        float side,sideV,depth,depthV,oSide,oDepth;
        double vx,vy,vz;float yaw,turn;boolean primed;
    }
    private static final Map<Integer,State> STATES=new HashMap<>();
    /** Player whose model is being drawn right now (third person), so hand items can find their keyring. */
    private static Player drawing;
    private KeyringSway() { }

    @SubscribeEvent public static void keyringTick(TickEvent.ClientTickEvent event) {
        if(event.phase!=TickEvent.Phase.END) return;
        var mc=Minecraft.getInstance();
        if(mc.level==null || mc.isPaused()) { if(mc.level==null) STATES.clear();return; }
        var seen=new java.util.HashSet<Integer>();
        for(AbstractClientPlayer player:mc.level.players()) {
            seen.add(player.getId());
            step(STATES.computeIfAbsent(player.getId(),id->new State()),player);
        }
        STATES.keySet().retainAll(seen);
    }
    private static void step(State s,Player player) {
        var v=player.getDeltaMovement();
        // Interpolated positions give smoother velocity for remote players than their delta movement.
        double vx=player.getX()-player.xo,vy=player.getY()-player.yo,vz=player.getZ()-player.zo;
        if(player==Minecraft.getInstance().player) { vx=v.x;vy=v.y;vz=v.z; }
        float yaw=player.getYRot();
        s.oSide=s.side;s.oDepth=s.depth;
        if(!s.primed) { s.vx=vx;s.vy=vy;s.vz=vz;s.yaw=yaw;s.primed=true;return; }
        double ax=vx-s.vx,ay=vy-s.vy,az=vz-s.vz;
        // Turning drives it by the change in turn speed (a steady turn just leans it out), so mouse jitter stays small.
        float turnRate=Mth.wrapDegrees(yaw-s.yaw),turn=turnRate-s.turn;s.turn=turnRate;
        s.vx=vx;s.vy=vy;s.vz=vz;s.yaw=yaw;
        // Player's right and forward on the ground.
        float rad=yaw*Mth.DEG_TO_RAD;
        double fx=-Mth.sin(rad),fz=Mth.cos(rad),rx=-fz,rz=fx;
        double right=ax*rx+az*rz,forward=ax*fx+az*fz;
        // The charm lags behind: speeding up to the right swings it left, forward swings it back toward the player.
        float sideDrive=(float)(-right*PUSH)-Mth.clamp(turn,-20,20)*TURN;
        float depthDrive=(float)(-forward*PUSH);
        // A jump or a landing kicks it sideways a little too, so it never just bobs in place.
        sideDrive+=(float)ay*LIFT*.25F;
        s.sideV+=-SPRING*s.side-DAMPING*s.sideV+sideDrive;
        s.depthV+=-SPRING*s.depth-DAMPING*s.depthV+depthDrive;
        s.side=Mth.clamp(s.side+s.sideV,-SIDE_LIMIT,SIDE_LIMIT);
        s.depth=Mth.clamp(s.depth+s.depthV,DEPTH_MIN,DEPTH_MAX);
        if(Math.abs(s.side)>=SIDE_LIMIT) s.sideV*=-.3F;
        if(s.depth<=DEPTH_MIN || s.depth>=DEPTH_MAX) s.depthV*=-.3F;
    }

    @SubscribeEvent public static void keyringDrawStart(RenderPlayerEvent.Pre event) { drawing=event.getEntity(); }
    @SubscribeEvent public static void keyringDrawEnd(RenderPlayerEvent.Post event) { drawing=null; }
    @SubscribeEvent public static void keyringLoggedOut(ClientPlayerNetworkEvent.LoggingOut event) { STATES.clear();drawing=null; }

    /** Player for an item draw: the one being rendered in third person, else the local player (first person, HUD). */
    static Player holder(boolean firstPerson) {
        return firstPerson?Minecraft.getInstance().player:drawing;
    }
    /** {side, depth} in degrees for a player at this frame, walk bob included; zeros for nobody. */
    static float[] angles(Player player,float partial) {
        if(player==null) return new float[2];
        State s=STATES.get(player.getId());
        if(s==null) return new float[2];
        float step=player.walkAnimation.position(partial),speed=Math.min(1,player.walkAnimation.speed(partial));
        float side=Mth.lerp(partial,s.oSide,s.side)+Mth.sin(step*.6662F)*speed*STEP;
        float depth=Mth.lerp(partial,s.oDepth,s.depth)+Math.abs(Mth.cos(step*.6662F))*speed*STEP*.5F;
        return new float[]{side,depth};
    }
    static float partial() { return Minecraft.getInstance().getFrameTime(); }
}
