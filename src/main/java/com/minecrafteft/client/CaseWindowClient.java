package com.minecrafteft.client;

import com.minecrafteft.stash.StashMenu;
import net.minecraft.client.Minecraft;

/** Client end of {@link com.minecrafteft.stash.CaseWindowSyncPacket}. */
public final class CaseWindowClient {
    private CaseWindowClient() { }
    public static void accept(int menu, int[] state) {
        var player = Minecraft.getInstance().player;
        if (player != null && player.containerMenu instanceof StashMenu stash && stash.containerId == menu) stash.applyWindowState(state);
    }
}
