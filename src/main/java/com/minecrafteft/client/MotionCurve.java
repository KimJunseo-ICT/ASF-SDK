package com.minecrafteft.client;

import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Keyframe helpers for hand-made first-person motions. Tracks are rows of {seconds, values...}.
 * Non-uniform Catmull-Rom keeps velocity continuous through every key, so hands never snap
 * between poses; the tangent is limited at holds so a resting key does not overshoot.
 */
final class MotionCurve {
    private MotionCurve() {}

    static float value(float[][] keys,int channel,float t) {
        if(t<=keys[0][0]) return keys[0][channel];
        int last=keys.length-1;
        if(t>=keys[last][0]) return keys[last][channel];
        int i=0;
        while(i<last-1 && t>keys[i+1][0]) i++;
        float t0=keys[i][0],t1=keys[i+1][0],dt=t1-t0;
        float u=(t-t0)/dt;
        float p1=keys[i][channel],p2=keys[i+1][channel];
        float m1=tangent(keys,i,channel)*dt,m2=tangent(keys,i+1,channel)*dt;
        float u2=u*u,u3=u2*u;
        return (2*u3-3*u2+1)*p1+(u3-2*u2+u)*m1+(-2*u3+3*u2)*p2+(u3-u2)*m2;
    }
    /** Slope at a key; zero at the ends and wherever the motion reverses or holds. */
    private static float tangent(float[][] k,int i,int c) {
        if(i==0 || i==k.length-1) return 0;
        float before=(k[i][c]-k[i-1][c])/Math.max(1e-4F,k[i][0]-k[i-1][0]);
        float after=(k[i+1][c]-k[i][c])/Math.max(1e-4F,k[i+1][0]-k[i][0]);
        if(before*after<=0) return 0;
        // Harmonic mean: monotone segments stay monotone (Fritsch-Carlson style).
        return 2*before*after/(before+after);
    }
    static Vector3f vector(float[][] keys,int first,float t) {
        return new Vector3f(value(keys,first,t),value(keys,first+1,t),value(keys,first+2,t));
    }
    /** Yaw, pitch, roll in degrees at {@code first}. */
    static Quaternionf rotation(float[][] keys,int first,float t) {
        return euler(value(keys,first,t),value(keys,first+1,t),value(keys,first+2,t));
    }
    static Quaternionf euler(float yaw,float pitch,float roll) {
        return new Quaternionf().rotationYXZ((float)Math.toRadians(yaw),(float)Math.toRadians(pitch),(float)Math.toRadians(roll));
    }
    /** Second derivative of a channel; drives secondary sway of loose objects. */
    static float acceleration(float[][] keys,int channel,float t) {
        float h=1/40F;
        return (value(keys,channel,t+h)-2*value(keys,channel,t)+value(keys,channel,t-h))/(h*h);
    }
    /** Quintic smootherstep: zero velocity and acceleration at both ends. */
    static float ease(float t,float start,float end) {
        float u=Math.max(0,Math.min(1,(t-start)/(end-start)));
        return u*u*u*(u*(u*6-15)+10);
    }
    /** Low-amplitude organic drift so held poses never freeze completely. */
    static Vector3f drift(float t,float amplitude,float seed) {
        return new Vector3f(
                (float)(Math.sin(t*2.3F+seed)*.6+Math.sin(t*5.1F+seed*1.7F)*.4),
                (float)(Math.sin(t*1.9F+seed*2.3F)*.6+Math.sin(t*4.3F+seed*.7F)*.4),
                (float)(Math.sin(t*2.7F+seed*1.3F)*.5)).mul(amplitude);
    }
}
