package com.minecrafteft.client;

import com.minecrafteft.MinecraftEFTMod;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.ArrayList;
import java.util.List;

/**
 * Chat log of the phone's messenger. Player chat no longer reaches the vanilla chat box: it is kept here and only
 * read on the phone. System lines (joins, command feedback) are left out and still go to vanilla, so command output
 * stays visible in the "/" command line.
 */
@Mod.EventBusSubscriber(modid=MinecraftEFTMod.MOD_ID,value=Dist.CLIENT)
public final class PhoneMessages {
    public record Line(Component sender,Component text,boolean system) { }
    private static final int LIMIT=300;
    private static final List<Line> lines=new ArrayList<>();
    private static int unread;
    private PhoneMessages() { }

    public static List<Line> lines() { return lines; }
    public static int unread() { return unread; }
    public static void markRead() { unread=0; }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void received(ClientChatReceivedEvent event) {
        if(event.isCanceled()) return;
        // System lines (command feedback and errors, joins) stay out of the messenger; they remain in vanilla chat.
        if(event instanceof ClientChatReceivedEvent.System) return;
        var bound=event.getBoundChatType();
        Component sender=bound==null?Component.empty():bound.name();
        Component text=event instanceof ClientChatReceivedEvent.Player player?player.getPlayerChatMessage().decoratedContent():content(event.getMessage());
        add(new Line(sender,text,bound==null));
        event.setCanceled(true);
    }
    /** Vanilla "chat.type.text" is "<%s> %s"; keep only the message argument when it can be found. */
    private static Component content(Component message) {
        if(message.getContents() instanceof TranslatableContents translated && translated.getArgs().length>=2) {
            Object last=translated.getArgs()[translated.getArgs().length-1];
            return last instanceof Component component?component:Component.literal(String.valueOf(last));
        }
        return message;
    }
    private static void add(Line line) {
        lines.add(line);
        if(lines.size()>LIMIT) lines.remove(0);
        if(!(net.minecraft.client.Minecraft.getInstance().screen instanceof MessengerScreen)) unread=Math.min(99,unread+1);
        MessengerScreen.messageAdded();
    }
    @SubscribeEvent public static void loggedOut(ClientPlayerNetworkEvent.LoggingOut event) { lines.clear();unread=0; }
}
