package com.minecrafteft.network;

import com.minecrafteft.skills.*;
import com.minecrafteft.inventory.LoadoutMenu;
import com.minecrafteft.status.StatusProvider;
import com.minecrafteft.vitals.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

public record SkillActionPacket(Action action,int index,int value,int menu) {
    public enum Action {LEVEL,ELITE,SPRINT,CHARGE,RELEASE,CANCEL}
    public SkillActionPacket(FriendlyByteBuf b) {this(b.readEnum(Action.class),b.readVarInt(),b.readVarInt(),b.readVarInt());}
    public void encode(FriendlyByteBuf b) {b.writeEnum(action);b.writeVarInt(index);b.writeVarInt(value);b.writeVarInt(menu);}
    public void handle(Supplier<NetworkEvent.Context> ctx) {
        var p=ctx.get().getSender();ctx.get().setPacketHandled(true);
        if(p==null || !p.isAlive() || p.isSpectator()) return;
        var s=SkillState.of(p);
        if(action==Action.LEVEL || action==Action.ELITE) {
            if(p.containerMenu.getClass()!=LoadoutMenu.class || p.containerMenu.containerId!=menu || index<0 || index>=Skill.values().length) return;
            var skill=Skill.values()[index];
            if(action==Action.LEVEL && p.isCreative() && (value==-1 || value==1)) s.adjust(skill,value);
            else if(action==Action.ELITE) s.choose(skill,value);
        } else {
            long now=p.level().getGameTime();
            switch(action) {
                case SPRINT -> {
                    var status=StatusProvider.of(p);
                    var v=p.getCapability(VitalProvider.CAPABILITY).orElseThrow(IllegalStateException::new);
                    s.sprintTap(now,!p.isPassenger() && !p.isUsingItem() && !p.getAbilities().flying
                            && !v.sprintLocked() && !v.sprintRestartRequired() && (status==null || !status.sprintBlocked()));
                }
                case CHARGE -> {if(SkillEvents.canCharge(p,s)) s.beginCharge(now);}
                case RELEASE -> SkillEvents.releaseCharge(p,s);
                case CANCEL -> s.cancelCharge();
                default -> {}
            }
        }
        SkillEvents.update(p,s);
        p.getCapability(VitalProvider.CAPABILITY).ifPresent(v->{v.clampToLimits();VitalEvents.sync(p,v);});
    }
}
