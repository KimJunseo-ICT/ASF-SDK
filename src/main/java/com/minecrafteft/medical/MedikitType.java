package com.minecrafteft.medical;

public enum MedikitType {
    AI2(Ai2TreatmentProgress.PREPARE_TICKS, Ai2TreatmentProgress.HEAL_TICKS,
            Ai2TreatmentProgress.USE_TICKS, Ai2TreatmentProgress.TOTAL_HEAL, Ai2TreatmentProgress.MAX_USES),
    IFAK(48, 60, 124, 40, 8),
    SALEWA(48, 60, 124, 40, 10),
    AFAK(48, 60, 124, 50, 8),
    /** Car first aid kit (Med_Kit02): light bleeding only, like the AI-2, but treated for one charge. */
    CAR(48, 60, 124, 30, 7);

    public final int prepareTicks, healTicks, useTicks, charges;
    public final float totalHeal;

    MedikitType(int prepareTicks, int healTicks, int useTicks, float totalHeal, int charges) {
        this.prepareTicks = prepareTicks;
        this.healTicks = healTicks;
        this.useTicks = useTicks;
        this.totalHeal = totalHeal;
        this.charges = charges;
    }

    /** The AI-2 and the car kit cannot treat heavy bleeding. */
    public boolean treatsHeavyBleeding() { return this != AI2 && this != CAR; }
    /** Charges spent on one heavy bleeding stack (only when {@link #treatsHeavyBleeding}). */
    public int heavyBleedingCost() { return this == AFAK ? 2 : 3; }

    public float readySeconds() { return (useTicks + Ai2TreatmentProgress.REUSE_DELAY_TICKS) / 20F; }
}
