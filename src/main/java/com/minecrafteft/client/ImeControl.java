package com.minecrafteft.client;

import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.ptr.IntByReference;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;

/**
 * Turns the Windows input method back to English (alphanumeric) mode. With Korean (Hangul) mode left on after
 * typing in the messenger, letter keys go to the IME and Minecraft's movement keys stop working.
 */
final class ImeControl {
    private interface Imm32 extends Library {
        Pointer ImmGetContext(Pointer window);
        boolean ImmGetConversionStatus(Pointer context,IntByReference conversion,IntByReference sentence);
        boolean ImmSetConversionStatus(Pointer context,int conversion,int sentence);
        boolean ImmReleaseContext(Pointer window,Pointer context);
    }
    /** IME_CMODE_NATIVE: Hangul for the Korean IME. */
    private static final int NATIVE=1;
    private static Imm32 imm;
    private static boolean unavailable;
    private ImeControl() { }

    static void english() {
        if(unavailable || Util.getPlatform()!=Util.OS.WINDOWS) return;
        try {
            if(imm==null) imm=Native.load("imm32",Imm32.class);
            var window=new Pointer(org.lwjgl.glfw.GLFWNativeWin32.glfwGetWin32Window(Minecraft.getInstance().getWindow().getWindow()));
            Pointer context=imm.ImmGetContext(window);
            if(context==null) return;
            try {
                var conversion=new IntByReference();var sentence=new IntByReference();
                if(imm.ImmGetConversionStatus(context,conversion,sentence) && (conversion.getValue()&NATIVE)!=0)
                    imm.ImmSetConversionStatus(context,conversion.getValue()&~NATIVE,sentence.getValue());
            } finally { imm.ImmReleaseContext(window,context); }
        } catch(Throwable error) {
            unavailable=true;
        }
    }
}
