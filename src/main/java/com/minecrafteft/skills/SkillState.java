package com.minecrafteft.skills;

import com.minecrafteft.vitals.VitalProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import java.util.Arrays;
import static com.minecrafteft.skills.Skill.*;

public final class SkillState {
    public enum Effect {
        PROPITAL_REGEN(null,1,Unit.RATE), PROPITAL_META(METABOLISM,20), PROPITAL_HEALTH(HEALTH,20),
        BLEED_CONTROL(null,1,Unit.FLAG), WATER_DRAIN(null,20,Unit.DRAIN_PERCENT), ZAGUSTIN_META(METABOLISM,-5),
        STAMINA_MAX(null,50,Unit.PERCENT), STAMINA_REGEN(null,50,Unit.PERCENT),
        SJ6_ENDURANCE(ENDURANCE,-5), SJ6_STRENGTH(STRENGTH,-5),
        PROPITAL_TUNNEL_VISION(null,0,Unit.SCHEDULED), SJ6_TUNNEL_VISION(null,0,Unit.SCHEDULED),
        ETG_META(METABOLISM,20), ETG_REGEN(null,6.5,Unit.RATE), ETG_ENERGY_REGEN(null,.5,Unit.RATE),
        ETG_HEALTH(HEALTH,-5), ETG_ENDURANCE(ENDURANCE,-5), ETG_ENERGY_DRAIN(null,3,Unit.DRAIN_RATE),
        ADRENALINE_ENDURANCE(ENDURANCE,10), ADRENALINE_STRENGTH(STRENGTH,10),
        ADRENALINE_REGEN(null,4,Unit.RATE), ADRENALINE_ENERGY_DRAIN(null,.7,Unit.DRAIN_RATE),
        ADRENALINE_WATER_DRAIN(null,1,Unit.DRAIN_RATE);

        public enum Unit { LEVEL, RATE, DRAIN_RATE, PERCENT, DRAIN_PERCENT, FLAG, SCHEDULED }
        public final Skill skill;
        public final double amount;
        public final Unit unit;
        Effect(Skill skill,int amount) {this(skill,amount,Unit.LEVEL);}
        Effect(Skill skill,double amount,Unit unit) {this.skill=skill;this.amount=amount;this.unit=unit;}
        public boolean positive() {return amount>0 && unit!=Unit.DRAIN_RATE && unit!=Unit.DRAIN_PERCENT;}
    }
    private final int[] levels=new int[Skill.values().length], choices=new int[levels.length];
    private final double[] xp=new double[levels.length];
    private static final Effect[] EFFECTS=Effect.values();
    private final int[] delay=new int[EFFECTS.length], remaining=new int[delay.length];
    private int sprint,cooldown;
    private long lastSprintTap=-100,chargeStart=-1,lastDistance=-1;
    public SkillState() {Arrays.fill(choices,-1);}
    public static SkillState of(Player player) {
        return player.getCapability(VitalProvider.CAPABILITY).orElseThrow(IllegalStateException::new).skills;
    }
    public int level(Skill s) {return levels[s.ordinal()];}
    public double xp(Skill s) {return xp[s.ordinal()];}
    public int effective(Skill s) {
        int value=level(s);
        for(var e:Effect.values()) if(e.skill==s && active(e)) value+=(int)e.amount;
        return Math.max(0,Math.min(51,value));
    }
    public int bonus(Skill s) {return Math.min(50,effective(s));}
    public int selected(Skill s) {return effective(s)==51?choices[s.ordinal()]:-1;}
    public boolean elite(Skill s,int index) {return selected(s)==index;}
    public void choose(Skill s,int index) {
        if(effective(s)==51 && index>=0 && index<s.elites.length)
            choices[s.ordinal()]=choices[s.ordinal()]==index?-1:index;
        checkSprint();
    }
    public void adjust(Skill s,int delta) {
        int i=s.ordinal();
        levels[i]=Math.max(0,Math.min(51,levels[i]+delta));
        if(levels[i]==51) xp[i]=0;
        checkSprint();
    }
    public void earn(Skill s,double amount) {
        if(!(amount>0) || !Double.isFinite(amount)) return;
        if(s==ENDURANCE || s==STRENGTH) earn(HEALTH,amount*.25);
        int i=s.ordinal();
        if(levels[i]>=51) return;
        xp[i]+=amount;
        while(xp[i]+1e-10>=100 && levels[i]<51) {
            levels[i]++;xp[i]=Math.max(0,xp[i]-100);
        }
        if(levels[i]==51) xp[i]=0;
    }
    public void walked(long total,boolean eligible) {
        if(eligible && lastDistance>=0 && total>lastDistance) earn(ENDURANCE,(total-lastDistance)*.00002);
        lastDistance=total;
    }
    public boolean active(Effect e) {return delay[e.ordinal()]==0 && remaining[e.ordinal()]>0;}
    public int left(Effect e) {return active(e)?remaining[e.ordinal()]:0;}
    public double activeAmount(Effect effect) {return active(effect)?effect.amount:0;}
    public double regenerationPulse(Effect effect) {return left(effect)%20==1?effect.amount:0;}
    public void apply(Effect e,int delayTicks,int duration) {
        delay[e.ordinal()]=delayTicks;remaining[e.ordinal()]=duration;
    }
    /** Consume an activation once, on the tick when its delay ends. */
    public int takeDueDuration(Effect effect) {
        int index=effect.ordinal();
        if(effect.unit!=Effect.Unit.SCHEDULED || delay[index]!=0) return 0;
        int duration=remaining[index];
        remaining[index]=0;
        return duration;
    }
    public int positiveDuration(int ticks) {return (int)Math.round(ticks*(1+bonus(METABOLISM)*.005));}
    public double maxHealth() {return 100+2*bonus(HEALTH)+(elite(HEALTH,2)?50:0);}
    public double maxStamina() {return 150*(1+bonus(ENDURANCE)*.01+(active(Effect.STAMINA_MAX)?.5:0));}
    public double recovery() {return 1+bonus(ENDURANCE)*.004+(elite(ENDURANCE,1)?.30:0)+(active(Effect.STAMINA_REGEN)?.5:0);}
    public boolean sprinting() {return sprint>0 && elite(ENDURANCE,0);}
    public int cooldown() {return cooldown;}
    public void sprintTap(long now,boolean permitted) {
        boolean doubleTap=now>lastSprintTap && now-lastSprintTap<=7;
        lastSprintTap=now;
        if(doubleTap && permitted && elite(ENDURANCE,0) && cooldown==0 && sprint==0) {sprint=200;lastSprintTap=-100;}
    }
    public void beginCharge(long now) {if(chargeStart<0) chargeStart=now;}
    public void cancelCharge() {chargeStart=-1;}
    public int finishCharge(long now) {
        if(chargeStart<0) return -1;
        int ticks=(int)Math.min(20,Math.max(0,now-chargeStart));chargeStart=-1;return ticks;
    }
    private void checkSprint() {
        if(sprint>0 && !elite(ENDURANCE,0)) {sprint=0;cooldown=1800;}
    }
    public void tick() {
        for(int i=0;i<remaining.length;i++) {
            if(delay[i]>0) delay[i]--;
            else if(remaining[i]>0 && EFFECTS[i].unit!=Effect.Unit.SCHEDULED) remaining[i]--;
        }
        if(cooldown>0) cooldown--;
        if(sprint>0 && --sprint==0) cooldown=1800;
        checkSprint();
    }
    public CompoundTag save(boolean timers) {
        var tag=new CompoundTag();
        for(var s:Skill.values()) {
            var entry=new CompoundTag();entry.putInt("Level",level(s));entry.putDouble("XP",xp(s));
            entry.putInt("Elite",choices[s.ordinal()]);tag.put(s.name(),entry);
        }
        if(timers) {
            for(var e:Effect.values()) if(remaining[e.ordinal()]>0) tag.putIntArray(e.name(),new int[]{delay[e.ordinal()],remaining[e.ordinal()]});
            tag.putInt("Sprint",sprint);tag.putInt("Cooldown",cooldown);
        }
        return tag;
    }
    public void load(CompoundTag tag) {
        for(var s:Skill.values()) {
            var entry=tag.getCompound(s.name());int i=s.ordinal();
            levels[i]=Math.max(0,Math.min(51,entry.getInt("Level")));
            double value=entry.getDouble("XP");xp[i]=Double.isFinite(value)&&value>=0&&value<100?value:0;
            int choice=entry.contains("Elite")?entry.getInt("Elite"):-1;
            choices[i]=choice>=0&&choice<s.elites.length?choice:-1;
        }
        for(var e:Effect.values()) {
            int[] times=tag.getIntArray(e.name());int i=e.ordinal();
            delay[i]=times.length==2?Math.max(0,times[0]):0;remaining[i]=times.length==2?Math.max(0,times[1]):0;
        }
        sprint=Math.max(0,Math.min(200,tag.getInt("Sprint")));cooldown=Math.max(0,Math.min(1800,tag.getInt("Cooldown")));
    }
}
