package com.minecrafteft.client;

import org.joml.Vector3f;

import static com.minecrafteft.client.MotionCurve.ease;
import static com.minecrafteft.client.SalewaMotion.Transform;

/** The grip at the free end stays on the strip while the other follows the shrinking roll. */
final class SplintMotion {
    record Pose(Vector3f left, Vector3f right, Transform strip, float unroll, float trough) {}

    // Midpoint between the grips. Turn the terracotta face towards the camera during the pull.
    private static final float[][] MOTION = {
            {0,    .255F,-.202F,-.57F, -22,-28, 24},
            {.23F, .167F,-.44F, -.54F, -16,-17, 12},
            {.48F, .000F,-.24F, -.62F, -10,-33,-16},
            {.69F,-.023F,-.101F,-.59F,   3,-58,-12},
            {.86F,-.008F,-.12F, -.58F,   5,-66, -9},
            {1.13F,.026F,-.087F,-.68F,  -4,-73, -4},
            {1.46F,.006F,-.063F,-.73F,   6,-78,  3},
            {1.65F,-.01F,-.089F,-.71F,   4,-71, -3},
            {1.86F,.012F,-.102F,-.68F,  -6,-62,  2},
            {2.09F,-.02F,-.136F,-.62F, -17,-37, 13},
            {2.29F,-.04F,-.205F,-.59F, -21,-17, 19},
            {2.61F,-.08F,-.68F, -.51F, -27,  4, 28},
            {2.81F,-.09F,-.79F, -.55F, -29,  9, 30},
            {3,    -.09F,-.81F, -.56F, -29,  9, 30}
    };

    private SplintMotion() {}

    static Pose sample(float t, float cooldown) {
        float pull = .16F*ease(t,.68F,1.02F) + .84F*ease(t,.88F,1.63F);
        // Sample the exact shape cache step so the end grip never runs ahead of the mesh.
        float unroll = Math.round(pull*100)/100F;
        float trough = .34F*ease(t,1.57F,1.85F) + .66F*ease(t,1.86F,2.32F);
        Transform mid = SalewaMotion.track(MOTION,t);
        mid.position().y -= .68F*ease(cooldown,0,1);
        Vector3f end = AluSplintShape.rollCentre(unroll);
        end.y *= 1-ease(t,1.38F,1.63F);
        Vector3f origin = mid.point(-end.x*.5F,-end.y*.5F,0);
        Transform strip = new Transform(origin,mid.rotation());
        float apart = 1-ease(t,.83F,1.4F);
        Vector3f right = strip.point(end.x-.018F+.101F*apart,end.y,0);
        right.add(0,-.041F*apart,-.058F*apart);
        Vector3f left = new Vector3f(-.43F,-.75F,-.43F);
        Vector3f tab = strip.point(.021F-.099F*apart,0,0);
        tab.add(0,-.018F*apart,-.036F*apart);
        left.lerp(tab,ease(t,.19F,.63F));
        return new Pose(left,right,strip,unroll,trough);
    }
}
