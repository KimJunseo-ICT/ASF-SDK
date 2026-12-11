package com.minecrafteft.medical;

import com.minecrafteft.status.StatusState;

public record TreatmentPlan(Target target,int cost) {
    public enum Target { NONE,HEAVY,LIGHT,HEALTH }
    public static TreatmentPlan choose(MedikitType type,int charges,StatusState status,boolean needsHealth) {
        if(status!=null) {
            int heavyCost=type.heavyBleedingCost();
            if(status.heavy()>0 && type.treatsHeavyBleeding() && charges>=heavyCost) return new TreatmentPlan(Target.HEAVY,heavyCost);
            int lightCost=type==MedikitType.AI2?2:1;
            if(status.light()>0 && charges>=lightCost) return new TreatmentPlan(Target.LIGHT,lightCost);
        }
        return new TreatmentPlan(needsHealth && charges>0?Target.HEALTH:Target.NONE,1);
    }
    public boolean bleeding() { return target==Target.HEAVY || target==Target.LIGHT; }
}
