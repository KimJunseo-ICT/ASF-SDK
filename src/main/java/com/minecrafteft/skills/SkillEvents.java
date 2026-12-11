package com.minecrafteft.skills;

import com.minecrafteft.MinecraftEFTMod;
import com.minecrafteft.status.StatusProvider;
import com.minecrafteft.status.SimpleTreatmentItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import java.util.UUID;
import static com.minecrafteft.skills.Skill.*;

@Mod.EventBusSubscriber(modid=MinecraftEFTMod.MOD_ID)
public final class SkillEvents {
    private static final UUID SPEED=UUID.fromString("2c414afa-f5f3-4a29-a144-db17f7070981");
    private static final UUID SPRINT=UUID.fromString("2001814c-610f-44f3-b1d5-6af2ec863344");
    private static final UUID HEALTH_CAP=UUID.fromString("7acb37d1-91a3-4717-970b-81f202df0350");
    private SkillEvents() {}
    private static void modifier(AttributeInstance attr,UUID id,String name,double amount) {
        modifier(attr,id,name,amount,AttributeModifier.Operation.MULTIPLY_TOTAL);
    }
    private static void modifier(AttributeInstance attr,UUID id,String name,double amount,AttributeModifier.Operation operation) {
        if(attr==null) return;
        var old=attr.getModifier(id);
        if(old!=null && old.getAmount()==amount && old.getOperation()==operation) return;
        if(old!=null) attr.removeModifier(id);
        if(amount!=0) attr.addTransientModifier(new AttributeModifier(id,name,amount,operation));
    }
    public static void update(ServerPlayer p,SkillState skills) {
        modifier(p.getAttribute(Attributes.MOVEMENT_SPEED),SPEED,"Strength",skills.bonus(STRENGTH)*.005);
        modifier(p.getAttribute(Attributes.MOVEMENT_SPEED),SPRINT,"Explosive sprint",skills.sprinting() && p.isSprinting()?.5:0);
        modifier(p.getAttribute(Attributes.MAX_HEALTH),HEALTH_CAP,"Health skill",skills.maxHealth()-Attributes.MAX_HEALTH.getDefaultValue(),AttributeModifier.Operation.ADDITION);
        long cm=0;
        for(var stat:GROUND_STATS) cm+=p.getStats().getValue(Stats.CUSTOM.get(stat));
        skills.walked(cm,!p.isSpectator() && !p.getAbilities().flying);
        var status=StatusProvider.of(p);
        if(status!=null) status.protection(skills.active(SkillState.Effect.BLEED_CONTROL),skills.elite(HEALTH,0));
        if(!canCharge(p,skills)) skills.cancelCharge();
    }
    private static final net.minecraft.resources.ResourceLocation[] GROUND_STATS={Stats.WALK_ONE_CM,Stats.CROUCH_ONE_CM,Stats.SPRINT_ONE_CM};
    private static ServerPlayer attacker(DamageSource source,LivingEntity target) {
        if(!source.is(DamageTypes.PLAYER_ATTACK) || !(source.getEntity() instanceof ServerPlayer p)
                || source.getDirectEntity()!=p || target==p || p.isAlliedTo(target) || target instanceof ArmorStand) return null;
        return p;
    }
    @SubscribeEvent public static void attack(LivingHurtEvent e) {
        var p=attacker(e.getSource(),e.getEntity());
        if(p!=null) {
            var s=SkillState.of(p);
            e.setAmount((float)(e.getAmount()*(1+s.bonus(STRENGTH)*.005+(s.elite(STRENGTH,0)?.75:0))));
        }
    }
    @SubscribeEvent(priority=EventPriority.LOW)
    public static void hit(LivingDamageEvent e) {
        var p=attacker(e.getSource(),e.getEntity());
        if(p!=null && e.getAmount()>0) SkillState.of(p).earn(STRENGTH,.01);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void kill(LivingDeathEvent e) {
        var p=attacker(e.getSource(),e.getEntity());
        if(p!=null) SkillState.of(p).earn(STRENGTH,.05);
    }
    @SubscribeEvent public static void fall(LivingFallEvent e) {
        if(e.getEntity() instanceof Player p && SkillState.of(p).elite(STRENGTH,1)) e.setDamageMultiplier(e.getDamageMultiplier()*.5F);
    }
    public static boolean canCharge(Player p,SkillState s) {
        return s.elite(STRENGTH,1) && p.isAlive() && !p.isSpectator() && p.onGround()
                && p.isShiftKeyDown() && !p.isPassenger() && !p.getAbilities().flying && !p.isUsingItem();
    }
    // Vanilla vertical integration subtracts gravity then applies air drag after each movement step.
    private static double height(double velocity) {
        double y=0;
        while(velocity>0) {y+=velocity;velocity=(velocity-.08)*.98;}
        return y;
    }
    private static double impulse(double target) {
        double lo=.42,hi=1.5;
        for(int i=0;i<18;i++) {double mid=(lo+hi)*.5;if(height(mid)<target) lo=mid;else hi=mid;}
        return hi;
    }
    @SubscribeEvent public static void jump(LivingEvent.LivingJumpEvent e) {
        if(!(e.getEntity() instanceof Player p) || SimpleTreatmentItem.legSplintLocked(p) || p.isPassenger()) return;
        var s=SkillState.of(p);
        if(s.bonus(STRENGTH)==0) return;
        double target=s.elite(STRENGTH,1)?3.02:height(.42)*(1+.013*s.bonus(STRENGTH));
        var v=p.getDeltaMovement();p.setDeltaMovement(v.x,v.y+impulse(target)-.42,v.z);
    }
    public static void releaseCharge(ServerPlayer p,SkillState s) {
        int ticks=s.finishCharge(p.level().getGameTime());
        if(ticks<0 || !canCharge(p,s)) return;
        p.jumpFromGround();
        var v=p.getDeltaMovement();p.setDeltaMovement(v.x,impulse(3.02+ticks*.1),v.z);p.hurtMarked=true;
    }
}
