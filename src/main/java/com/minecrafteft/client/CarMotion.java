package com.minecrafteft.client;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import static com.minecrafteft.client.MotionCurve.ease;
import static com.minecrafteft.client.SalewaMotion.Transform;
import static com.minecrafteft.client.SalewaMotion.Wrap;

/** One zip and a continuous lift out of the mouth, followed by one of three treatments. */
final class CarMotion {
    enum Variant { WRAP, INJECT, PILLS }
    record Pose(Vector3f left, Vector3f right, Transform bag, float open, Transform tool,
                Wrap wrap, float press, float capSlide, Transform looseCap, float blister, Transform pill) {}

    private static final float LIFT = 1.32F, CLEAR = 1.64F, RELEASE = 2.00F;
    private static final float[][] BAG = {
            {0,     .254F,-.218F,-.815F,-23, -8,-10},
            {.21F,  .149F,-.57F, -.74F, -9,  1,-15},
            {.39F, -.025F,-.318F,-.80F, 12, 11,-28},
            {.54F, -.014F,-.205F,-.86F, 14,  8,-22},
            {.8F,  -.025F,-.217F,-.85F,  3, 11, -8},
            {1.06F,-.064F,-.19F, -.84F, -8, 10,  4},
            {1.23F,-.057F,-.224F,-.80F, -6, 29, -6},
            {1.4F, -.045F,-.233F,-.78F,  4, 38,-10},
            {CLEAR,-.048F,-.319F,-.77F, 12, 36,-12},
            {1.89F,-.154F,-.841F,-.68F, 18, 25,-24},
            {2.11F,-.24F,-1.04F,-.66F, 12, 18,-16},
            {5.83F, .21F,-1.04F,-.66F,  6, 12, -6},
            {6.2F,  .27F,-.92F, -.71F,-10,  4,-12},
            {6.5F,  .254F,-.218F,-.815F,-23,-8,-10}
    };
    private static final float[][] CARTON = {
            {1.64F,.04F,-.105F,-.58F,  3,-18, 72},
            {1.87F,.17F, .012F,-.56F, 13,-17,112},
            {2.05F,.13F,-.017F,-.53F, 21,-22,159},
            {2.33F,.095F,-.068F,-.49F,17,-34,184},
            {2.73F,.064F,-.096F,-.47F, 6,-53,199},
            {3.08F,.188F,-.045F,-.55F,22,-17,153},
            {3.56F,.193F,-.102F,-.57F,26, -3,129},
            {3.94F,.132F,-.067F,-.54F,10,-33,172},
            {4.32F,.077F,-.113F,-.47F, 9,-57,201},
            {4.66F,.189F,-.045F,-.55F,22,-17,153},
            {5.22F,.201F,-.118F,-.56F,26, -3,125},
            {5.56F,.278F,-.162F,-.55F,15, 12, 86},
            {5.94F,.374F,-.845F,-.49F, 9, 19, 45}
    };

    private CarMotion() {}

    static Pose sample(float t, Variant variant, float radius, float handRadius) {
        Transform bag = SalewaMotion.track(BAG,t);
        Vector3f left = new Vector3f(-.45F,-.77F,-.45F);
        Vector3f right = bag.point(.25F,-.087F,.008F);
        if (t >= 6 || t <= 0) return new Pose(left,right,bag,0,null,null,0,0,null,0,null);
        left.lerp(bag.point(-.261F,-.052F,.008F),ease(t,.12F,.43F));
        float open = .5F*clamp((t-.54F)/.52F)+.5F*clamp((t-1.06F)/.26F);
        open *= 1-ease(t,2.05F,2.32F);
        if (t < LIFT) {
            Vector3f tab = bag.local(CarKitShape.sliderAt(open)).point(-.03F,.016F,.02F);
            right.lerp(tab,ease(t,.26F,.54F));
        }
        Transform tool = bag.local(switch (variant) {
            case WRAP -> CarKitShape.bandageStowed();
            case INJECT -> CarKitShape.syringeStowed();
            case PILLS -> CarKitShape.pillBoxStowed();
        });
        // Come through the flexible seam before rotating any tool into the hand.
        float x = variant == Variant.WRAP ? -.16F : .056F;
        Vector3f mouth = bag.point(x,CarKitShape.H,.024F);
        right.lerp(mouth,ease(t,1.06F,LIFT));
        if (t < LIFT) return new Pose(left,right,bag,open,null,null,0,0,null,0,null);
        float lift = ease(t,LIFT,CLEAR);
        tool.position().lerp(bag.point(x,.262F,.026F),lift);
        float draw = ease(t,1.55F,1.87F);
        left.lerp(new Vector3f(-.39F,-.69F,-.48F),ease(t,1.7F,1.95F));
        right.lerp(tool.position(),ease(t,1.47F,CLEAR));
        return switch (variant) {
            case INJECT -> injection(t,bag,open,tool,draw,left,right,radius,handRadius);
            case WRAP -> wrap(t,bag,open,tool,draw,left,right,radius,handRadius);
            case PILLS -> pills(t,bag,open,tool,draw,left,right,radius);
        };
    }

    private static Pose injection(float t, Transform bag, float open, Transform tool, float draw,
                                  Vector3f left, Vector3f right, float radius, float handRadius) {
        float wristTime = SalewaMotion.RELEASE+(t-RELEASE);
        Transform syringe = tool.blend(SalewaMotion.drawSyringe(wristTime),draw);
        float pressure = ease(t,2.3F,2.41F)-ease(t,2.41F,2.63F);
        Vector3f wrist = new Vector3f(.098F,.173F-.025F*pressure,-.744F).add(MotionCurve.drift(t,.012F,2));
        left.lerp(wrist,ease(t,1.92F,2.36F));
        left.lerp(new Vector3f(-.42F,-.77F,-.46F),ease(t,5.6F,5.98F));
        Quaternionf arm = Ai2Motion.armRotation(left,true,false);
        Vector3f normal = arm.transform(new Vector3f(1,0,0));
        float approach = ease(t,2.08F,2.4F);
        float retreat = ease(t,5.36F,5.63F);
        float press = ease(t,2.44F,5.32F);
        Vector3f target = Ai2Motion.shoulder(true).lerp(left,.707F).fma(radius+.084F,normal);
        syringe.position().lerp(target,approach).lerp(new Vector3f(.283F,.012F,-.555F),retreat);
        syringe.rotation().slerp(arm,approach).slerp(MotionCurve.euler(-4,3,27),retreat);
        Vector3f grip = syringe.point(.042F-.022F*press,0,0);
        Vector3f face = Ai2Motion.armRotation(grip,false,false).transform(new Vector3f(0,0,1));
        right.lerp(grip.fma(-handRadius*.94F,face),draw);
        float flight = Math.max(0,t-5.63F);
        syringe.position().add(2.7F*flight,.49F*flight-6*flight*flight,-.32F*flight);
        syringe.rotation().rotateZ(14*flight);
        right.lerp(bag.point(.25F,-.087F,.008F),ease(t,5.67F,6));
        return new Pose(left,right,bag,open,syringe,null,press,.059F*SalewaMotion.capOff(wristTime),
                SalewaMotion.ejectedCap(t-RELEASE,.079F,.059F),0,null);
    }

    private static Pose wrap(float t, Transform bag, float open, Transform tool, float draw,
                             Vector3f left, Vector3f right, float radius, float handRadius) {
        float progress = clamp((t-2.32F)/3.1F);
        float phase = (float)(Math.PI*8)*progress;
        float angle = 2.48F+phase-.21F*(float)Math.sin(phase);
        float x = (float)Math.cos(angle), z = (float)Math.sin(angle);
        Vector3f wrist = new Vector3f(.34F-.02F*z,-.068F-.021F*x,-.82F+.035F*z);
        left.lerp(wrist,ease(t,1.88F,2.26F));
        float lower = ease(t,5.52F,5.98F);
        left.lerp(new Vector3f(-.45F,-.77F,-.45F),lower);
        Quaternionf arm = Ai2Motion.armRotation(left,true,false);
        Vector3f center = Ai2Motion.shoulder(true).lerp(left,.676F+.086F*progress);
        Vector3f radial = arm.transform(new Vector3f(x,0,z));
        float offset = radius/Math.max(Math.abs(x),Math.abs(z))+.032F;
        Vector3f contact = new Vector3f(center).fma(offset,radial);
        float reach = ease(t,1.96F,2.34F);
        Vector3f roll = tool.position().lerp(new Vector3f(.092F,-.086F,-.55F),draw).lerp(contact,reach);
        roll.lerp(new Vector3f(.32F,-.88F,-.54F),lower);
        tool.rotation().slerp(MotionCurve.euler(15,-2,12),draw)
                .slerp(new Quaternionf(arm).rotateY(-angle).rotateZ((float)Math.PI/2),reach);
        Vector3f grip = new Vector3f(roll).add(.064F,-.041F,-.069F);
        Vector3f winding = arm.transform(new Vector3f(0,.065F,0)).add(roll).fma(handRadius*.86F,radial);
        grip.lerp(winding,reach*(1-lower));
        right.lerp(grip,draw).lerp(bag.point(.25F,-.087F,.008F),lower);
        float coverage = ease(t,2.27F,5.21F)*(1-lower);
        Wrap wrap = new Wrap(center,arm,angle,coverage,t<5.44F,1);
        return new Pose(left,right,bag,open,tool,wrap,0,0,null,0,null);
    }

    private static Pose pills(float t, Transform bag, float open, Transform tool, float draw,
                              Vector3f left, Vector3f right, float radius) {
        Transform carton = tool.blend(SalewaMotion.track(CARTON,t),draw);
        right.lerp(carton.point(-.047F,-.016F,-.038F),draw);
        right.lerp(bag.point(.25F,-.087F,.008F),ease(t,5.72F,6));
        float out = ease(t,1.92F,2.34F)*(1-ease(t,5.08F,5.55F));
        // Both tablets are part of the same use. The second follows the first by 1.59 seconds.
        float cycle = t < 3.78F ? t : t-1.59F;
        float swallow = ease(cycle,2.98F,3.47F)*(1-ease(cycle,3.5F,3.78F));
        var palm = new Vector3f(-.063F,-.218F,-.59F).lerp(new Vector3f(-.014F,-.107F,-.112F),swallow);
        left.lerp(palm,ease(t,1.89F,2.38F));
        left.lerp(new Vector3f(-.45F,-.77F,-.45F),ease(t,5.37F,5.94F));
        Transform pill = null;
        if (cycle >= 2.66F && cycle < 3.48F) {
            var pocket = carton.local(CarKitShape.blister(out));
            var release = new Transform(pocket.point(.036F,t<3.78F ? .0085F : -.0085F,-.009F),carton.rotation());
            pill = release.blend(AnalginMotion.tabletOnPalm(left,true,radius),ease(cycle,2.66F,2.87F));
        }
        return new Pose(left,right,bag,open,carton,null,0,0,null,out,pill);
    }

    private static float clamp(float t) { return Math.max(0,Math.min(1,t)); }
}
