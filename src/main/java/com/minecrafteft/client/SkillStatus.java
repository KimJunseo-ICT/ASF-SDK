package com.minecrafteft.client;

import com.minecrafteft.skills.SkillState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import java.util.*;
import static com.minecrafteft.skills.SkillState.Effect.*;

final class SkillStatus {
    static boolean isIcon(String id) {return id.equals("buff") || id.equals("debuff") || id.equals("explosive_sprint_cooldown");}
    static int longest(SkillState s,boolean positive) {
        int result=0;
        for(var e:SkillState.Effect.values()) if(e.unit!=SkillState.Effect.Unit.SCHEDULED && e.positive()==positive) result=Math.max(result,s.left(e));
        return result;
    }
    static void rows(List<StatusPresentation.Row> rows,SkillState s) {
        for(String id:List.of("buff","debuff","explosive_sprint_cooldown")) {
            int ticks=id.equals("explosive_sprint_cooldown")?s.cooldown():longest(s,id.equals("buff"));
            if(ticks>0) rows.add(new StatusPresentation.Row(id,Component.translatable("skill.minecrafteft."+id),ticks,id));
        }
    }
    static float alpha(String id,int ticks) {
        return isIcon(id) && ticks>0 && ticks<=200?.25F+.75F*(float)((Math.sin(System.nanoTime()/1e9*9)+1)/2):1;
    }
    static void tooltip(List<FormattedCharSequence> lines,SkillState s,String id) {
        if(id.equals("explosive_sprint_cooldown")) {
            lines.add(Component.translatable("skill.minecrafteft.remaining",(s.cooldown()+19)/20).getVisualOrderText());return;
        }
        for(var e:SkillState.Effect.values()) if(e.unit!=SkillState.Effect.Unit.SCHEDULED && e.positive()==id.equals("buff") && s.active(e)) {
            var name=Component.translatable("skill.minecrafteft.effect."+e.name().toLowerCase(Locale.ROOT));
            name.append(amount(e).withStyle(style->style.withColor(e.positive()?0x79D7FF:0xFF7979)));
            name.append(" · ").append(Component.translatable("skill.minecrafteft.remaining",(s.left(e)+19)/20));
            lines.add(name.getVisualOrderText());
        }
    }
    private static net.minecraft.network.chat.MutableComponent amount(SkillState.Effect effect) {
        String number=effect.amount==Math.rint(effect.amount)
                ?String.format(Locale.ROOT,"%+d",(int)effect.amount):String.format(Locale.ROOT,"%+.1f",effect.amount);
        return switch(effect.unit) {
            case LEVEL -> Component.literal(" ("+number+")");
            case PERCENT,DRAIN_PERCENT -> Component.literal(" ("+number+"%)");
            case RATE,DRAIN_RATE -> Component.literal(" (").append(Component.translatable("skill.minecrafteft.per_second",number)).append(")");
            case FLAG,SCHEDULED -> Component.empty();
        };
    }
}
