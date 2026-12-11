package com.minecrafteft.client;

import com.minecrafteft.MinecraftEFTMod;
import com.minecrafteft.medical.InjectorItem;
import com.minecrafteft.medical.MedikitItem;
import com.minecrafteft.status.SimpleTreatmentItem;
import com.minecrafteft.status.StatusUseTiming;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.ArrayList;
import java.util.List;

/**
 * Sound cues for the first-person medical motions. Each cue starts one clip (sounds/medical) at a
 * motion time in seconds, on the same status-scaled timeline as the motion. Cue times are the motion
 * event minus the clip's lead-in (e.g. the syringe cap clip pops .07s in, so it starts .07s before
 * the cap leaves). Kit variants are picked on the client, so cues play locally for the user only.
 * Cancelling a use stops its clips; a finished use lets the last clip ring out.
 */
@Mod.EventBusSubscriber(modid = MinecraftEFTMod.MOD_ID, value = Dist.CLIENT)
public final class MedicalUseSounds {
    private record Cue(float at, String clip) {}

    // Shared openings. Zipper: CAR, IFAK and AFAK. Salewa opens later on the wrap take.
    private static final Cue ZIPPER = new Cue(.50F, "zipper");
    private static final Cue IFAK_ZIPPER = new Cue(.51F, "zipper");
    private static final Cue AI2_CAP = new Cue(2.20F, "syringe_cap"), AI2_INJECT = new Cue(2.91F, "syringe_inject");
    // Latch and lid (.68-1.20; the clip's last click lands .55s in) and the syringe lifted out (LIFT 1.64-1.88).
    private static final List<Cue> AI2 = List.of(new Cue(.55F, "ai2_open"), new Cue(1.60F, "ai2_draw"), AI2_CAP, AI2_INJECT);
    private static final List<Cue> SALEWA_INJECT = List.of(new Cue(.45F, "salewa_open"),
            new Cue(2.22F, "syringe_cap"), new Cue(2.70F, "syringe_inject"));
    private static final List<Cue> SALEWA_WRAP = List.of(new Cue(.55F, "salewa_open"), new Cue(2.40F, "bandage"));
    private static final List<Cue> IFAK_INJECT = List.of(IFAK_ZIPPER,
            new Cue(1.91F, "syringe_cap"), new Cue(2.34F, "syringe_inject"));
    private static final List<Cue> IFAK_WRAP = List.of(IFAK_ZIPPER, new Cue(2.36F, "bandage"));
    private static final List<Cue> CAR_INJECT = List.of(ZIPPER,
            new Cue(1.88F, "syringe_cap"), new Cue(2.34F, "syringe_inject"));
    private static final List<Cue> CAR_WRAP = List.of(ZIPPER, new Cue(2.23F, "bandage"));
    // One pill clip per tablet; the second tablet follows the first by 1.59s (CarMotion.pills).
    private static final List<Cue> CAR_PILLS = List.of(ZIPPER, new Cue(2.37F, "pills"), new Cue(3.96F, "pills"));
    private static final List<Cue> ANALGIN = List.of(new Cue(.88F, "pills"));
    private static final List<Cue> SPLINT = List.of(new Cue(0, "splint"));
    private static final List<Cue> INJECTOR = List.of(new Cue(.36F, "injector_cap"), new Cue(.96F, "injector_inject"));

    private static final List<SoundInstance> playing = new ArrayList<>();
    private static List<Cue> cues = List.of();
    private static Item usedItem;
    private static float lastSeconds, durationSeconds;
    private static boolean tracked;

    private MedicalUseSounds() {}

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        boolean using = player != null && player.isUsingItem();
        ItemStack use = using ? player.getUseItem() : ItemStack.EMPTY;
        if (tracked && (!using || use.getItem() != usedItem)) {
            // Stopped early: the hands drop the item, so nothing may keep sounding.
            if (lastSeconds < durationSeconds - .1F) playing.forEach(mc.getSoundManager()::stop);
            playing.clear();
            tracked = false;
            usedItem = null;
        }
        if (!using) return;
        float seconds = StatusUseTiming.elapsed(player, player.getUseItemRemainingTicks(), 0) / 20F;
        if (!tracked) {
            tracked = true;
            usedItem = use.getItem();
            durationSeconds = use.getUseDuration() / 20F;
            // Only from the start of a use, never when joining one halfway.
            cues = seconds < .15F ? cues(use) : List.of();
            lastSeconds = -1;
        }
        for (Cue cue : cues) {
            if (cue.at() > lastSeconds && cue.at() <= seconds) {
                var sound = new SimpleSoundInstance(new ResourceLocation(MinecraftEFTMod.MOD_ID, "medical." + cue.clip()),
                        SoundSource.PLAYERS, 1F, 1F, SoundInstance.createUnseededRandom(), false, 0,
                        SoundInstance.Attenuation.NONE, 0, 0, 0, true);
                mc.getSoundManager().play(sound);
                playing.add(sound);
            }
        }
        lastSeconds = seconds;
    }

    private static List<Cue> cues(ItemStack stack) {
        Item item = stack.getItem();
        if (item instanceof InjectorItem) return INJECTOR;
        if (item instanceof SimpleTreatmentItem tool) return tool.splint ? SPLINT : ANALGIN;
        if (!(item instanceof MedikitItem kit)) return List.of();
        boolean wrap = Ai2FirstPersonRenderer.kitVariant == IfakMotion.Variant.WRAP;
        return switch (kit.type) {
            case AI2 -> AI2;
            case SALEWA -> wrap ? SALEWA_WRAP : SALEWA_INJECT;
            case IFAK, AFAK -> wrap ? IFAK_WRAP : IFAK_INJECT;
            case CAR -> switch (Ai2FirstPersonRenderer.carVariant) {
                case WRAP -> CAR_WRAP;
                case INJECT -> CAR_INJECT;
                case PILLS -> CAR_PILLS;
            };
        };
    }
}
