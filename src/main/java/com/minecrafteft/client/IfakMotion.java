package com.minecrafteft.client;

import com.minecrafteft.medical.MedikitType;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Shared pouch choreography. All positions are in right-handed first-person camera space. */
final class IfakMotion {
    enum Variant { WRAP, INJECT }
    record Pose(Vector3f left, Vector3f right, Vector3f pouch, Quaternionf rotation, float open,
                Vector3f tool, Quaternionf toolRotation, boolean toolVisible, Vector3f contact,
                Quaternionf armRotation, float treatment, float wrapCoverage, float angle,
                float capOff, SalewaMotion.Transform looseCap) {}

    static final float SCALE = 1.38F;
    static final float ROLL_SCALE = 1.58F;
    static final float NEEDLE = -SalewaSyringeModel.NEEDLE_TIP * SalewaMotion.SYRINGE_SCALE;
    private static final float RAD = (float)Math.PI / 180;
    private static final float START = MedikitType.IFAK.prepareTicks / 20F;
    private static final float END = START + MedikitType.IFAK.healTicks / 20F;
    private static final float CAP_RELEASE = 2.03F;

    // Seconds, pouch centre XYZ, yaw, pitch, roll. Turn the patch back towards the
    // camera after the draw. The wrap take then sweeps the wrist farther right.
    private static final float[][] CARRIER = {
            {0,      .270F,-.194F,-.690F, -20,-12,  9},
            {.25F,   .210F,-.774F,-.640F, -14,  4, 15},
            {.38F,   .087F,-.616F,-.670F,  -6,  7,  7},
            {.58F,   .022F,-.174F,-.707F, -11,  2, 13},
            {.74F,   .010F,-.143F,-.716F,  -4,  6,  9},
            {.93F,  -.050F,-.233F,-.751F,   8, 11, -4},
            {1.08F, -.040F,-.213F,-.744F,  11,  7, -9},
            {1.21F, -.072F,-.166F,-.753F,  15, 10,-12},
            {1.38F, -.108F,-.143F,-.779F,   6,  9, -6},
            {1.56F, -.099F,-.179F,-.776F,   4, 15, -7},
            {1.73F, -.077F,-.228F,-.761F,   8, 12,-12},
            {1.94F, -.032F,-.391F,-.693F,   3,  7,  6},
            {2.16F,  .088F,-.204F,-.693F,  -9, -5, -6},
            {START,  .252F,-.054F,-.714F, -13,-10,-15},
            {2.67F,  .305F,-.033F,-.695F, -16, -8,-19},
            {3.11F,  .282F,-.043F,-.703F, -14, -9,-16},
            {4.42F,  .294F,-.049F,-.698F, -17, -7,-18},
            {END,    .273F,-.059F,-.710F, -15,-10,-15},
            {5.65F,  .070F,-.198F,-.743F, -11,  0, -7},
            {5.83F,  .042F,-.265F,-.711F,  -8,  5,  8},
            {6.11F,  .183F,-.952F,-.626F,   6, 14, 20},
            {6.20F,  .233F,-.970F,-.616F, -12, 12, 15},
            {MedikitType.IFAK.readySeconds(), .270F,-.194F,-.690F,-20,-12,9}
    };

    private IfakMotion() {}

    static Pose sample(float seconds, Variant variant, float radius, boolean ysm) {
        return sample(seconds,variant,radius,ysm ? radius : Ai2Motion.skinRadius(false,true),MedikitType.IFAK);
    }

    static Pose sample(float seconds, Variant variant, float radius, float handRadius, MedikitType type) {
        float t = Math.max(0, Math.min(type.readySeconds(),seconds));
        boolean wrap = variant == Variant.WRAP;
        boolean afak = type == MedikitType.AFAK;
        int i = 0;
        while (i < CARRIER.length-2 && CARRIER[i+1][0] < t) i++;
        Vector3f bag = new Vector3f(channel(i,1,t),channel(i,2,t),channel(i,3,t));
        Quaternionf rotation = new Quaternionf().rotationYXZ(channel(i,4,t)*RAD,channel(i,5,t)*RAD,channel(i,6,t)*RAD);

        float progress = Math.max(0,Math.min(1,(t-START)/(END-START)));
        float phase = (float)(Math.PI*8)*progress;
        float angle = 2.49F + phase - .16F*(float)Math.sin(phase) + .11F*(float)Math.sin(phase*.5F);
        float x = (float)Math.cos(angle), z = (float)Math.sin(angle);
        if (wrap) {
            float carry = ease(1.92F,2.36F,t)*(1-ease(5.40F,5.77F,t));
            bag.lerp(new Vector3f(.480F-.023F*z,-.263F-.031F*x,-.902F+.024F*z),carry);
            rotation.slerp(new Quaternionf().rotationYXZ(43*RAD,16*RAD,(-24+6*z)*RAD),carry);
        }
        float open = Math.max(0,Math.min(1,(t-.55F)/.80F)) * (1-ease(1.79F,2.13F,t));
        Vector3f left = local(bag,rotation,-.115F,-.045F,.005F);
        left.lerp(new Vector3f(-.48F,-.81F,-.43F),1-ease(.21F,.50F,t)+ease(5.84F,6.09F,t));
        Vector3f grip = local(bag,rotation,.132F,-.032F,.044F);
        Vector3f right = new Vector3f(grip);
        if (t>.35F && t<1.65F) {
            // One continuous pull. The lid falls open while the hand moves directly to the tray.
            var slider = afak ? AfakKitShape.sliderAt(open) : IfakPouchShape.sliderAt(open);
            Vector3f pull = slider.transformPosition(new Vector3f(-.006F,-.033F,.049F));
            pull.lerp(new Vector3f(.018F,.054F,.045F),ease(1.16F,1.51F,t));
            right.lerp(rotation.transform(pull.mul(SCALE)).add(bag),ease(.35F,.55F,t));
        }

        // Lift through the open tray before the front shell swings shut.
        float lift = ease(1.55F,1.85F,t);
        Vector3f tool = local(bag,rotation,.025F,.052F,.055F);
        Quaternionf toolRotation = new Quaternionf(rotation);
        Quaternionf arm = Ai2Motion.armRotation(left,true,false);
        Vector3f contact = Ai2Motion.shoulder(true).lerp(left,wrap ? .675F+.071F*progress : .734F);
        Vector3f fingers;
        float aim = ease(wrap ? 1.88F : CAP_RELEASE+.08F,START,t);
        float release = ease(END,5.66F,t);
        float press = ease(START+.12F,END-.10F,t);
        float capOff = 0;
        SalewaMotion.Transform looseCap = null;
        if (wrap) {
            tool.lerp(new Vector3f(.139F,-.044F,-.575F),lift);
            toolRotation.slerp(new Quaternionf().rotationZ(-.31F),lift);
            // Measure to the edge of the square sleeve, including the longer path over each corner.
            float distance = radius/Math.max(Math.abs(x),Math.abs(z)) + .020F*ROLL_SCALE;
            Vector3f radial = arm.transform(new Vector3f(x,0,z));
            tool.lerp(new Vector3f(contact).fma(distance,radial),aim);
            toolRotation.slerp(new Quaternionf(arm).rotateY(-angle).rotateZ(90*RAD),aim);
            fingers = new Vector3f(tool).add(.072F,-.015F,-.039F);
            Vector3f windingGrip = arm.transform(new Vector3f(0,.058F,0)).add(tool).fma(.89F*handRadius,radial);
            fingers.lerp(windingGrip,aim);
        } else {
            // Shift Salewa's draw, wrist flick and cap flight together, ahead of contact.
            float drawTime = t + (SalewaMotion.RELEASE-CAP_RELEASE);
            var draw = SalewaMotion.drawSyringe(drawTime);
            tool.lerp(draw.position(),lift);
            toolRotation.slerp(draw.rotation(),lift);
            capOff = SalewaMotion.capOff(drawTime);
            looseCap = SalewaMotion.flyingCap(drawTime);
            Vector3f normal = arm.transform(new Vector3f(1,0,0));
            tool.lerp(new Vector3f(contact).fma(radius+NEEDLE-.008F,normal),aim);
            toolRotation.slerp(arm,aim);
            fingers = local(tool,toolRotation,.026F-.015F*press,-.12F*handRadius,-.32F*handRadius);
            // Keep the red cap outside the fist, including when a thick sleeve is active.
            float reveal = handRadius*lift*(1-aim);
            fingers.add(.24F*reveal,-.12F*reveal,0);
        }

        tool.lerp(new Vector3f(.245F,-.114F,-.578F),release);
        toolRotation.slerp(new Quaternionf().rotationZ(-.72F),release);
        fingers.lerp(new Vector3f(tool).add(.042F,-.012F,-.026F),release);
        right.lerp(fingers,ease(1.46F,1.65F,t));
        // The supply drops behind the lower edge while the empty hand retakes the pouch.
        float drop = ease(5.61F,5.91F,t);
        tool.add(.092F*drop,-.83F*drop,.035F*drop);
        right.lerp(grip,ease(5.61F,5.86F,t));
        float coverage = wrap ? ease(START,END,t)*(1-ease(5.56F,5.87F,t)) : 0;
        return new Pose(left,right,bag,rotation,open,tool,toolRotation,t>=1.51F && t<5.91F,
                contact,arm,wrap ? progress : press,coverage,angle,capOff,looseCap);
    }

    private static float channel(int i,int c,float t) { return Ai2Motion.channel(CARRIER,i,c,t); }

    private static Vector3f local(Vector3f origin,Quaternionf rotation,float x,float y,float z) {
        return rotation.transform(new Vector3f(x,y,z)).add(origin);
    }

    private static float ease(float a,float b,float t) {
        float u=Math.max(0,Math.min(1,(t-a)/(b-a)));
        return u*u*(3-2*u);
    }
}
