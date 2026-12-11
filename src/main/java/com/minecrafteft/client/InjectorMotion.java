package com.minecrafteft.client;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import static com.minecrafteft.client.MotionCurve.ease;
import static com.minecrafteft.client.SalewaMotion.Transform;

/** Shared by all pen colours. Model +Y runs from the dial to the needle. */
final class InjectorMotion {
    static final float SCALE = .37F;
    private static final float TIP = (InjectorShape.TIP_PX-8)*SCALE/16;
    private static final float CAP_CENTER = ((InjectorShape.CAP_BOTTOM_PX+16)*.5F-8)*SCALE/16;
    private static final float RELEASE = .72F;
    private static final float TOSS = 1.66F;
    record Pose(Vector3f left, Vector3f right, Transform pen, Transform cap) {}

    private static final float[][] RAISE = {
            {0,    .264F,-.19F,-.59F, -12,  7, 161},
            {.19F, .194F,-.35F,-.57F,  -5,  2, 162},
            {.39F, .091F,-.02F,-.61F,   5, -7, 151},
            {.48F, .075F,-.04F,-.62F,  12,-10, 148},
            {.57F, .103F,-.01F,-.60F,   4,  0, 138},
            {RELEASE,.19F,.071F,-.60F,  10,  8, 128},
            {.87F, .223F,.086F,-.57F,  17, 11, 123}
    };

    private InjectorMotion() {}

    static Pose sample(float t, float radius, float handRadius) {
        Transform pen = SalewaMotion.track(RAISE,t);
        float pull = ease(t,.48F,RELEASE);
        Vector3f left = new Vector3f(-.45F,-.68F,-.49F);
        Vector3f catchPoint = pen.point(0,CAP_CENTER+.187F*pull,-.056F);
        left.lerp(catchPoint,ease(t,.12F,.45F));
        Transform cap = capAt(pen,t,pull);

        float press = ease(t,.96F,1.08F);
        float withdraw = ease(t,1.44F,1.57F);
        float weight = press-withdraw;
        Vector3f wrist = new Vector3f(.138F,-.026F,-.81F);
        wrist.add(-.013F*weight,-.033F*weight,0).add(MotionCurve.drift(t,.006F,1));
        left.lerp(wrist,ease(t,RELEASE,.99F));

        // Project the approach onto the sleeve's cross-section and intersect its square edge.
        var arm = Ai2Motion.armRotation(left,true,false);
        Vector3f shaft = new Vector3f(.54F,.84F,.06F).normalize();
        Vector3f normal = arm.transformInverse(new Vector3f(shaft));
        normal.y = 0;
        normal.normalize();
        float edge = radius / Math.max(Math.abs(normal.x),Math.abs(normal.z));
        arm.transform(normal);
        Vector3f contact = Ai2Motion.shoulder(true).lerp(left,.806F);
        contact.fma(edge,normal);
        contact.fma(TIP+.084F*(1-press)-.007F*weight+.125F*withdraw,shaft);
        float approach = ease(t,.78F,.995F);
        pen.position().lerp(contact,approach);
        pen.rotation().slerp(new Quaternionf().rotationTo(0,1,0,-shaft.x,-shaft.y,-shaft.z),approach);

        // The pen leaves the fingers at the end of the outward wrist swing.
        float swing = ease(t,1.52F,TOSS);
        pen.position().lerp(new Vector3f(.258F,-.044F,-.52F),swing);
        pen.rotation().slerp(MotionCurve.euler(17,8,94),swing);
        float flight = Math.max(0,t-TOSS);
        Vector3f right = pen.point(0,-.046F,0);
        right.add(.028F,0,-handRadius*.84F);
        pen.position().add(2.22F*flight,.52F*flight-9*flight*flight,-.54F*flight);
        pen.rotation().rotateZ(-13*flight).rotateX(5*flight);
        right.lerp(new Vector3f(.51F,-.69F,-.41F),ease(t,TOSS,1.97F));
        left.lerp(new Vector3f(-.45F,-.76F,-.48F),ease(t,1.55F,1.95F));
        return new Pose(left,right,pen,cap);
    }

    private static Transform capAt(Transform pen, float t, float pull) {
        if (t <= RELEASE) return new Transform(pen.point(0,.187F*pull,0),new Quaternionf(pen.rotation()));
        float dt = t-RELEASE;
        if (dt > .4F) return null;
        Transform start = SalewaMotion.track(RAISE,RELEASE);
        Vector3f center = start.point(0,CAP_CENTER+.187F,0);
        center.add(-1.34F*dt,-.52F*dt-6.7F*dt*dt,.14F*dt);
        Quaternionf rotation = start.rotation().rotateZ(10*dt).rotateX(-4*dt);
        return new Transform(center.add(rotation.transform(new Vector3f(0,-CAP_CENTER,0))),rotation);
    }
}
