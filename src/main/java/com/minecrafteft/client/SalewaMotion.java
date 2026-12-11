package com.minecrafteft.client;

import com.minecrafteft.medical.MedikitType;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Camera-space tracks in seconds. Both hands share the same grip points as the rendered props. */
final class SalewaMotion {
    record Transform(Vector3f position, Quaternionf rotation) {
        Vector3f point(float x, float y, float z) {
            return rotation.transform(new Vector3f(x, y, z)).add(position);
        }

        Transform local(Matrix4f part) {
            Vector3f offset = part.getTranslation(new Vector3f());
            return new Transform(rotation.transform(offset).add(position),
                    new Quaternionf(rotation).mul(part.getNormalizedRotation(new Quaternionf())));
        }

        Transform blend(Transform other, float fraction) {
            return new Transform(new Vector3f(position).lerp(other.position, fraction),
                    new Quaternionf(rotation).slerp(other.rotation, fraction));
        }
    }

    record Wrap(Vector3f center, Quaternionf arm, float angle, float coverage, boolean feeding, float rollScale) {}
    record Pose(Vector3f left, Vector3f right, Transform bag, float open, Transform tool,
                Wrap wrap, float capOff, float pressed, Transform looseCap) {}

    static final float BAG_SCALE = .87F;
    static final float SYRINGE_SCALE = 1.32F;
    private static final float RAD = (float)Math.PI / 180;
    private static final float FINISH = MedikitType.SALEWA.useTicks / 20F;
    private static final float READY = MedikitType.SALEWA.readySeconds();
    static final float RELEASE = 2.34F;
    private static final float ROLL_OUT = 2.01F;
    private static final float LIFT = 1.66F;

    // Time, centre XYZ, yaw, pitch, roll. Lower the held kit before catching it with the other hand.
    private static final float[][] BAG = {
            {0,    .295F,-.215F,-.76F, -22, -8,-10},
            {.29F, .21F, -.86F, -.66F, -14,  8, 10},
            {.43F, .025F,-.78F, -.70F, -12,  4, 13},
            {.64F,-.070F,-.495F,-.79F,  -8,  7,-15},
            {.86F,-.105F,-.446F,-.76F,  -6,  9,-13},
            {1.02F,-.094F,-.483F,-.72F,   4,  5, -6},
            {1.18F,-.105F,-.425F,-.77F,  12, 11,-10},
            {1.36F,-.155F,-.381F,-.76F,  17, 19,-25},
            {1.53F,-.157F,-.394F,-.73F,  10, 26,-32},
            {1.66F,-.139F,-.424F,-.74F,   4, 23,-23},
            {1.88F,-.135F,-.676F,-.72F, -10, 12,-14},
            {2.07F,-.158F,-.985F,-.64F, -25,  9, -5}
    };
    private static final float[][] CARRY = {
            {1.36F,-.155F,-.381F,-.76F, 17,19,-25},
            {1.60F,-.16F,-.344F,-.78F, 10,26,-34},
            {1.84F,-.14F,-.361F,-.72F, 17,31,-42},
            {2.03F,-.15F,-.396F,-.75F,  8,22,-24},
            {2.23F, .055F,-.405F,-.69F, 21,39,-47},
            {2.52F, .473F,-.33F,-.89F, 37,18,-29},
            {2.88F, .501F,-.301F,-.91F, 28,17,-35},
            {5.55F, .473F,-.318F,-.92F, 32,21,-31},
            {5.86F, .64F,-.51F, -.65F, 44,33,-39},
            {6.12F, .40F,-.98F, -.61F,  5,16,-15}
    };
    private static final float[][] REEQUIP = {
            {6.12F,.31F,-.98F,-.60F, -8,12,15},
            {FINISH,.31F,-.92F,-.63F,-13, 7, 8},
            {READY,.295F,-.215F,-.76F,-22,-8,-10}
    };
    private static final float[][] DRAW = {
            {1.66F,.07F,-.185F,-.672F,  6,  9,-58},
            {1.81F,.114F,-.113F,-.65F, 11, 13,-41},
            {2.03F,.196F,-.078F,-.592F, 9,  6,-12},
            {2.21F,.178F,-.091F,-.553F, 7,  3, -1},
            {2.29F,.217F,-.095F,-.562F, 5,  6,  7},
            {RELEASE,.142F,-.054F,-.554F,4, -3, -5},
            {2.43F,.153F,-.045F,-.53F,  8,-10, -9},
            {2.55F,.203F,-.048F,-.56F, 16,-18,-19}
    };

    private SalewaMotion() {}

    static Pose sample(float seconds, boolean wrap, float radius, float handRadius) {
        float t = Math.max(0, Math.min(READY, seconds));
        if (t >= 6.12F || t == 0) {
            Transform held = track(REEQUIP, t == 0 ? READY : t);
            return new Pose(parked(), grip(held, 1), held, 0, null, null, 0, 0, null);
        }

        // The bandage clip lingers on the fastener and keeps the bag in the support hand.
        float openingTime = wrap ? t - .16F * ease(.30F,.84F,t) : t;
        Transform bag = wrap && openingTime >= 1.36F ? track(CARRY, t-.16F*(1-ease(1.52F,2.03F,t)))
                : track(BAG, openingTime);
        float open = .23F*ease(.76F,1.00F,openingTime) + .48F*ease(.97F,1.20F,openingTime)
                + .29F*ease(1.19F,1.43F,openingTime);
        Vector3f left = parked().lerp(grip(bag, -1), ease(.27F,.56F,openingTime));
        Vector3f right = grip(bag, 1);
        float unclip = ease(.78F,1.12F,openingTime);
        float reach = ease(1.16F,1.52F,openingTime);
        Vector3f buckle = bag.point(.018F+.215F*unclip, .27F+.056F*unclip, .032F);
        right.lerp(buckle, ease(.43F,.75F,openingTime));
        right.lerp(bag.point(wrap ? .088F : .027F, .252F, .023F), reach);

        if (wrap) return bandage(t, bag, open, left, right, radius, handRadius);
        if (t < LIFT) return new Pose(left, right, bag, open, null, null, 0, 0, null);

        // Drop the bag below the camera before bringing up the bare support forearm.
        float settle = ease(2.35F,2.76F,t);
        float press = ease(2.63F,2.77F,t) * (1-ease(2.77F,2.97F,t));
        float breath = (float)Math.sin((t-2.78F)*2.65F);
        Vector3f wrist = new Vector3f(.155F-.015F*press, .066F+.009F*breath-.018F*press, -.785F-.018F*breath);
        left.lerp(parked(), ease(1.92F,2.22F,t)).lerp(wrist, settle);
        left.lerp(new Vector3f(.11F,.046F,-.68F), ease(5.27F,5.57F,t));
        left.lerp(parked(), ease(5.56F,5.99F,t));
        if (t >= 5.93F) return new Pose(left, grip(bag,1), bag, open, null, null, 0, 0, null);

        Transform syringe = drawSyringe(t);
        float lift = ease(LIFT,1.82F,t);
        syringe.position.lerp(bag.point(.028F,.222F,0),1-lift);
        Quaternionf arm = Ai2Motion.armRotation(left,true,false);
        Vector3f center = Ai2Motion.shoulder(true).lerp(left,.73F);
        Vector3f normal = arm.transform(new Vector3f(1,0,0));
        float approach = ease(2.48F,2.76F,t);
        float retreat = ease(5.31F,5.57F,t);
        float tip = -SalewaSyringeModel.NEEDLE_TIP * SYRINGE_SCALE;
        Vector3f target = center.fma(radius + tip - .006F - .004F*press,normal);
        syringe.position.lerp(target,approach).lerp(new Vector3f(.25F,-.13F,-.56F),retreat);
        syringe.rotation.slerp(arm,approach).slerp(new Quaternionf().rotationZ(-.53F),retreat);
        float lower = ease(5.51F,5.92F,t);
        syringe.position.add(.115F*lower,-.78F*lower,.10F*lower);
        float pressed = ease(2.84F,5.19F,t);
        // The palm follows the thumb while the tip stays fixed to the moving sleeve.
        Vector3f fingers = syringe.point(.028F-.014F*pressed, -.11F*handRadius, -.31F*handRadius);
        right.lerp(fingers,lift).lerp(grip(bag,1),ease(5.85F,6.10F,t));
        return new Pose(left,right,bag,open,syringe,null,capOff(t),pressed,flyingCap(t));
    }

    private static Pose bandage(float t, Transform bag, float open, Vector3f left, Vector3f right,
                                float radius, float handRadius) {
        float wind = ease(2.25F,2.61F,t) * (1-ease(5.63F,5.98F,t));
        // Four sweeps, with a slight tug as each turn crosses the near side.
        float progress = Math.max(0,Math.min(1,(t-2.39F)/3.28F));
        float phase = (float)(8*Math.PI)*progress;
        float angle = phase - .17F*(float)Math.sin(phase) + .12F*(float)Math.sin(phase*.25F) + 2.46F;
        float x = (float)Math.cos(angle), z = (float)Math.sin(angle);
        Vector3f tug = new Vector3f(-.018F*z,-.025F*x,-.018F*x).mul(wind);
        bag.position.add(tug);
        left.add(tug);
        if (t < ROLL_OUT || t >= 6.04F) {
            return new Pose(left,right,bag,open,null,null,0,0,null);
        }

        Quaternionf arm = Ai2Motion.armRotation(left,true,false);
        Vector3f center = Ai2Motion.shoulder(true).lerp(left,.665F+.075F*progress);
        Vector3f radial = arm.transform(new Vector3f(x,0,z));
        float rollScale = BAG_SCALE + .53F*ease(ROLL_OUT,2.20F,t);
        float distance = radius / Math.max(Math.abs(x),Math.abs(z)) + .020F*rollScale;
        Vector3f orbit = new Vector3f(center).fma(distance,radial);
        float lift = ease(ROLL_OUT,2.20F,t);
        float reach = ease(2.21F,2.49F,t);
        float finish = ease(5.63F,5.99F,t);
        Vector3f roll = bag.point(.099F*BAG_SCALE,.290F*BAG_SCALE,0);
        roll.lerp(new Vector3f(.04F,-.104F,-.59F),lift).lerp(orbit,reach);
        roll.lerp(new Vector3f(.32F,-.85F,-.47F),finish);
        Quaternionf rotation = new Quaternionf(bag.rotation).slerp(new Quaternionf().rotationZ(-.31F),lift);
        rotation.slerp(new Quaternionf(arm).rotateY(-angle).rotateZ((float)Math.PI/2),reach);
        Vector3f fingers = new Vector3f(roll).add(.069F,-.014F,-.041F);
        // Offset the palm towards the wrist so the leading edge of the roll stays exposed.
        Vector3f windingGrip = arm.transform(new Vector3f(0,.056F,0)).add(roll).fma(handRadius*.86F,radial);
        fingers.lerp(windingGrip,reach*(1-finish));
        right.lerp(fingers,ease(ROLL_OUT,2.12F,t)).lerp(grip(bag,1),ease(5.91F,6.04F,t));
        float coverage = ease(2.44F,5.44F,t)*(1-ease(5.74F,6.02F,t));
        Wrap wrap = new Wrap(center,arm,angle,coverage,t<5.66F,rollScale);
        return new Pose(left,right,bag,open,new Transform(roll,rotation),wrap,0,0,null);
    }

    static Transform drawSyringe(float t) { return track(DRAW,t); }

    static float capOff(float t) { return ease(2.29F,RELEASE,t); }

    // The AI-2 and CAR caps are modelled in barrel coordinates. Rotate about the detached
    // cap centre, then undo the mesh offset so the first free frame matches the slide.
    static Transform ejectedCap(float dt, float centerOffset, float slide) {
        if (dt < 0 || dt > .42F) return null;
        Transform start = drawSyringe(RELEASE);
        Vector3f center = start.point(-centerOffset-slide,0,0);
        center.add(-2.7F*dt,.68F*dt-6.4F*dt*dt,-.42F*dt);
        Quaternionf spin = start.rotation.rotateZ(14*dt).rotateY(4*dt);
        return new Transform(center.add(spin.transform(new Vector3f(centerOffset,0,0))),spin);
    }

    static Transform flyingCap(float t) {
        if (t < RELEASE || t > RELEASE+.42F) return null;
        Transform start = drawSyringe(RELEASE);
        float dt = t-RELEASE;
        // Switch from the syringe-local slide to the cap's own spinning centre without a jump.
        Vector3f p = start.point(-.097F*SYRINGE_SCALE,0,0);
        p.add(-2.7F*dt,.68F*dt-6.4F*dt*dt,-.42F*dt);
        return new Transform(p,start.rotation.rotateZ(14*dt).rotateY(4*dt));
    }

    private static Vector3f parked() { return new Vector3f(-.47F,-.80F,-.49F); }

    private static Vector3f grip(Transform bag, int side) {
        return bag.point(.137F*side,.113F,.024F);
    }

    static Transform track(float[][] keys, float t) {
        t = Math.max(keys[0][0],Math.min(keys[keys.length-1][0],t));
        int i = 0;
        while (i < keys.length-2 && keys[i+1][0]<t) i++;
        Vector3f position = new Vector3f(Ai2Motion.channel(keys,i,1,t), Ai2Motion.channel(keys,i,2,t),
                Ai2Motion.channel(keys,i,3,t));
        Quaternionf rotation = new Quaternionf().rotationYXZ(Ai2Motion.channel(keys,i,4,t)*RAD,
                Ai2Motion.channel(keys,i,5,t)*RAD, Ai2Motion.channel(keys,i,6,t)*RAD);
        return new Transform(position,rotation);
    }

    private static float ease(float start, float end, float t) {
        float u = Math.max(0,Math.min(1,(t-start)/(end-start)));
        return u*u*(3-2*u);
    }
}
