package com.minecrafteft.medical;

import com.minecrafteft.skills.*;
import com.minecrafteft.status.*;
import com.minecrafteft.vitals.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import java.util.List;
import static com.minecrafteft.skills.SkillState.Effect.*;

public final class InjectorItem extends Item {
    public enum Kind {MORPHINE,PROPITAL,ZAGUSTIN,SJ6,ETG_CHANGE,ADRENALINE;
        public String id() {return name().toLowerCase(java.util.Locale.ROOT)+"_injector";}
    }
    public final Kind kind;
    public InjectorItem(Kind kind) {super(new Properties().stacksTo(1));this.kind=kind;}
    @Override public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(new net.minecraftforge.client.extensions.common.IClientItemExtensions() {
            @Override public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return com.minecrafteft.client.Ai2ItemRenderer.instance();
            }
        });
    }
    @Override public int getUseDuration(ItemStack stack) {return 40;}
    @Override public UseAnim getUseAnimation(ItemStack stack) {return UseAnim.NONE;}
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player p,InteractionHand hand) {
        p.startUsingItem(hand);return InteractionResultHolder.consume(p.getItemInHand(hand));
    }
    @Override public ItemStack finishUsingItem(ItemStack stack,Level level,LivingEntity entity) {
        if(entity instanceof ServerPlayer p && p.isAlive()) {
            var s=SkillState.of(p);var status=StatusProvider.of(p);
            if(status==null) return stack;
            switch(kind) {
                case MORPHINE -> {
                    status.painkillers(6000);
                    p.getCapability(VitalProvider.CAPABILITY).ifPresent(v->{v.energy(-10);v.hydrate(-15);});
                }
                case PROPITAL -> {
                    int time=s.positiveDuration(3600);
                    status.painkillers(3600);
                    s.apply(PROPITAL_REGEN,0,3600);
                    s.apply(PROPITAL_META,0,time);
                    s.apply(PROPITAL_HEALTH,0,time);
                    s.apply(PROPITAL_TUNNEL_VISION,270*20,30*20);
                }
                case ZAGUSTIN -> {
                    status.stopBleeding();s.apply(BLEED_CONTROL,0,3600);
                    s.apply(WATER_DRAIN,3400,800);s.apply(ZAGUSTIN_META,0,3600);
                }
                case SJ6 -> {
                    s.apply(STAMINA_MAX,0,240*20);s.apply(STAMINA_REGEN,0,240*20);
                    s.apply(SJ6_ENDURANCE,3600,600);s.apply(SJ6_STRENGTH,3600,600);
                    s.apply(SJ6_TUNNEL_VISION,200*20,40*20);
                }
                case ETG_CHANGE -> {
                    s.apply(ETG_META,0,90*20);
                    s.apply(ETG_REGEN,0,60*20);
                    s.apply(ETG_ENERGY_REGEN,0,60*20);
                    s.apply(ETG_HEALTH,65*20,60*20);
                    s.apply(ETG_ENDURANCE,65*20,60*20);
                    s.apply(ETG_ENERGY_DRAIN,65*20,20*20);
                }
                case ADRENALINE -> {
                    status.painkillers(60*20);
                    s.apply(ADRENALINE_ENDURANCE,0,60*20);
                    s.apply(ADRENALINE_STRENGTH,0,60*20);
                    s.apply(ADRENALINE_REGEN,0,15*20);
                    s.apply(ADRENALINE_ENERGY_DRAIN,50*20,30*20);
                    s.apply(ADRENALINE_WATER_DRAIN,50*20,30*20);
                }
            }
            SkillEvents.update(p,s);
            p.getCapability(VitalProvider.CAPABILITY).ifPresent(v->{v.clampToLimits();VitalEvents.sync(p,v);});
            StatusEvents.sync(p);com.minecrafteft.profile.ProfileEvents.count(p,"Medicine");
            stack.shrink(1);
        }
        return stack;
    }
    @Override public void appendHoverText(ItemStack stack,Level level,List<Component> text,TooltipFlag flag) {
        text.add(Component.translatable("item.minecrafteft.injector_use").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
