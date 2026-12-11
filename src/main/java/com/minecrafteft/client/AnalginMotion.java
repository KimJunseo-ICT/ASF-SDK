package com.minecrafteft.client;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import static com.minecrafteft.client.MotionCurve.ease;
import static com.minecrafteft.client.SalewaMotion.Transform;

final class AnalginMotion {
    static final int CAVITY = 0;
    private static final float POP = 1.17F;
    record Pose(Vector3f left, Vector3f right, Transform card, float squash, boolean torn, Transform pill) {}

    private static final float[][] CARD = {
            {0,     .26F,-.201F,-.625F, -23, -9,-16},
            {.22F,  .17F,-.455F,-.54F, -14,  8, -6},
            {.39F, -.03F,-.423F,-.55F,  13, 18,-23},
            {.62F, -.16F,-.11F, -.65F,  24, 12,-36},
            {.81F, -.123F,-.085F,-.62F, 41,-15,-49},
            {1.04F,-.105F,-.067F,-.61F, 24,-39,-57},
            {1.17F,-.116F,-.086F,-.62F, 17,-56,-63},
            {1.29F,-.141F,-.048F,-.64F, 12,-46,-58},
            {1.58F,-.219F,-.047F,-.63F, 35,-20,-40},
            {1.94F,-.24F,-.117F,-.64F,  53, -9,-21},
            {2.28F,-.213F,-.15F,-.63F,  39,-14,-16},
            {2.54F,-.154F,-.252F,-.58F, 60, 14, -5},
            {2.77F, .015F,-.69F,-.55F,  47,  7, 16},
            {2.83F, .203F,-.69F,-.55F, -10,  4, 12},
            {3,     .26F,-.201F,-.625F,-23, -9,-16}
    };
    private static final float[][] PALM = {
            {.36F, .34F,-.59F,-.52F},
            {.68F, .231F,-.217F,-.61F},
            {.93F, .088F,-.201F,-.625F},
            {1.18F,.044F,-.207F,-.634F},
            {1.37F,.064F,-.221F,-.615F},
            {1.58F,.099F,-.183F,-.498F},
            {1.77F,.068F,-.132F,-.369F},
            {1.98F,.018F,-.103F,-.126F},
            {2.08F,.013F,-.113F,-.108F},
            {2.29F,.154F,-.206F,-.414F},
            {2.55F,.226F,-.342F,-.547F}
    };

    private AnalginMotion() {}

    static Pose sample(float t, float handRadius) {
        Transform card = SalewaMotion.track(CARD,t);
        Vector3f left = new Vector3f(-.43F,-.71F,-.45F);
        left.lerp(card.point(-.052F,-.055F,-.024F),ease(t,.12F,.47F)*(1-ease(t,2.68F,2.85F)));
        Vector3f right = card.point(.042F,-.07F,-.031F);
        right.lerp(MotionCurve.vector(PALM,1,t),ease(t,.30F,.60F)*(1-ease(t,2.49F,2.77F)));
        float squash = ease(t,.91F,POP);
        Transform pill = null;
        if (t >= POP && t < 2.01F) {
            float[] pocket = AnalginModel.CAVITIES[CAVITY];
            Vector3f position = card.point(pocket[0],pocket[1],-.009F);
            Transform palm = tabletOnPalm(right,false,handRadius);
            float fall = ease(t,POP,1.365F);
            position.lerp(palm.position(),fall);
            position.y += .013F*(float)Math.sin(fall*Math.PI);
            pill = new Transform(position,new Quaternionf(card.rotation()).slerp(palm.rotation(),fall));
        }
        // The original full-card item becomes visible again after the handoff below the view.
        return new Pose(left,right,card,squash,t >= POP && t < 2.78F,pill);
    }

    static Transform tabletOnPalm(Vector3f grip, boolean support, float radius) {
        var arm = Ai2Motion.armRotation(grip,support,false);
        Vector3f center = Ai2Motion.shoulder(support).lerp(grip,.935F);
        center.add(arm.transform(new Vector3f(0,0,radius+.005F)));
        return new Transform(center,arm.rotateZ(.48F));
    }
}
