package com.minecrafteft.client;

import net.minecraft.Util;

/** One timeline for the home phone retreat, the two-handed lift and the return to the hip. */
final class PhoneMotion {
    private static final float HOME_SECONDS=.22F, UP=.48F, DOWN=.245F;
    // The right hand opens the cover. Only once it has landed does the left hand slide down.
    private static final float FLAT=UP+.36F, GRIPPED=FLAT+.22F, REFOLD_SPEED=1.45F;
    static final float CENTRE_Y=.44F;
    // Seconds, centre x/y in screen fractions, relative size and roll from landscape.
    // The right end enters first. The left hand levels the phone as it approaches the viewer.
    private static final float[][] LIFT={
            {0,     .295F,1.52F, .59F,-44},
            {.065F, .315F,1.16F, .64F,-41},
            {.13F,  .355F, .89F, .69F,-35},
            {.205F, .402F, .706F,.765F,-25},
            {.29F,  .456F, .576F,.86F,-14},
            {.386F, .49F,  .475F,.966F,-4},
            {UP,    .5F,CENTRE_Y,1,0}
    };
    private static final float[][] LOWER={
            {0,     .5F,CENTRE_Y,1,0},
            {.045F, .509F,.49F, .99F,-2},
            {.094F, .54F, .665F,.958F,-7},
            {.15F,  .577F,.96F, .906F,-10},
            {.21F,  .606F,1.397F,.85F,-13},
            {DOWN,  .61F, 1.55F,.84F,-14}
    };

    record Pose(float x,float y,float size,float roll,float degrees,float leftSlide,float brightness) {}
    private static final Pose HELD=new Pose(.5F,CENTRE_Y,1,0,0,1,1);
    private static final Pose UNFOLDED=new Pose(.5F,CENTRE_Y,1,0,180,1,1);
    private final long liftAt;
    private long lowerAt;
    private float lifted;

    PhoneMotion(float homeShown) {
        liftAt=Util.getMillis()+Math.round(homeShown*HOME_SECONDS*1000);
    }

    private float liftTime() { return (Util.getMillis()-liftAt)*.001F; }
    float homeShown() { return Math.max(0,-liftTime()/HOME_SECONDS); }
    boolean closing() { return lowerAt!=0; }
    boolean held(boolean fold) { return !closing() && liftTime()>=(fold?GRIPPED:UP); }

    void lower(boolean fold) {
        lowerAt=Util.getMillis();
        lifted=Math.min(fold?GRIPPED:UP,(lowerAt-liftAt)*.001F);
    }

    // Rewind from the current pose, returning the left hand before the right folds the cover.
    private float position() {
        if(!closing()) return liftTime();
        float elapsed=(Util.getMillis()-lowerAt)*.001F;
        float refold=Math.max(0,lifted-UP)/REFOLD_SPEED;
        if(elapsed<refold) return lifted-elapsed*REFOLD_SPEED;
        return Math.min(lifted,UP)-(elapsed-refold)*UP/DOWN;
    }

    boolean stowed() { return closing() && position()<=0; }

    Pose pose(boolean fold) {
        float time=position();
        if(time>=(fold?GRIPPED:UP)) return fold?UNFOLDED:HELD;
        boolean lowering=closing() && lifted>=UP;
        float[][] keys=lowering?LOWER:LIFT;
        float t=lowering?(UP-time)*DOWN/UP:time;
        float angle=fold?180*MotionCurve.ease(time,UP,FLAT):0;
        float leftSlide=fold?MotionCurve.ease(time,FLAT,GRIPPED):1;
        float brightness=fold?MotionCurve.ease(time,GRIPPED-.07F,GRIPPED):1;
        return new Pose(MotionCurve.value(keys,1,t),MotionCurve.value(keys,2,t),
                MotionCurve.value(keys,3,t),MotionCurve.value(keys,4,t),angle,leftSlide,brightness);
    }
}
