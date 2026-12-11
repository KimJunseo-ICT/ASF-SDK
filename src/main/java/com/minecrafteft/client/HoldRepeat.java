package com.minecrafteft.client;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * Creative +/- buttons: one step on the click, then after a short pause steps repeat (speeding up) for as long as
 * the left button stays down on the same button. Moving off the button pauses; letting go stops.
 */
final class HoldRepeat {
    private static final long PAUSE=400;
    private Runnable step;
    private Object key;
    private long next;
    private int count;

    /** The click: the first step now, repeats after the pause. {@code key} names the button for {@link #update}. */
    void press(Object key,Runnable step) {
        this.key=key;this.step=step;count=0;
        step.run();
        next=Util.getMillis()+PAUSE;
    }
    /** Every frame. {@code over} tells whether the cursor is on the button with the given key. */
    void update(Predicate<Object> over) {
        if(step==null) return;
        long window=Minecraft.getInstance().getWindow().getWindow();
        if(GLFW.glfwGetMouseButton(window,GLFW.GLFW_MOUSE_BUTTON_LEFT)!=GLFW.GLFW_PRESS) { release();return; }
        long now=Util.getMillis();
        if(!over.test(key)) { next=Math.max(next,now+120);return; }
        for(int i=0;i<4 && now>=next;i++) { step.run();count++;next+=count<8?110:count<30?55:25; }
        if(now>=next) next=now;
    }
    boolean held(Object key) { return step!=null && Objects.equals(this.key,key); }
    void release() { step=null;key=null; }
}
