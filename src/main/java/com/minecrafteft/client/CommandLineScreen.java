package com.minecrafteft.client;

import net.minecraft.client.gui.screens.ChatScreen;

/**
 * The "/" command line: vanilla chat input with command suggestions, but the leading "/" cannot be removed, so
 * it never sends chat. Chat goes through the phone messenger.
 */
final class CommandLineScreen extends ChatScreen {
    CommandLineScreen() { super("/"); }
    @Override protected void init() {
        super.init();
        input.setFilter(text -> text.startsWith("/"));
        if(!input.getValue().startsWith("/")) input.setValue("/");
    }
    @Override public boolean handleChatInput(String text,boolean addToRecent) {
        if(!text.startsWith("/")) return true;
        return super.handleChatInput(text,addToRecent);
    }
    @Override public void removed() { super.removed();ImeControl.english(); }
}
