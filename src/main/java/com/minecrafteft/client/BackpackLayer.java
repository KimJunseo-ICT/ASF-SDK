package com.minecrafteft.client;

import com.minecrafteft.MinecraftEFTMod;
import com.minecrafteft.inventory.DayPackItem;
import com.minecrafteft.inventory.LoadoutState;
import com.minecrafteft.registry.ModContent;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=MinecraftEFTMod.MOD_ID, value=Dist.CLIENT)
public final class BackpackLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final boolean YSM_265 = ModList.get().getModContainerById("yes_steve_model")
            .map(mod -> "2.6.5-forge+mc1.20.1".equals(mod.getModInfo().getVersion().toString())).orElse(false);
    private static final java.util.Map<net.minecraft.world.item.Item,ItemStack> STACKS=new java.util.HashMap<>();

    private BackpackLayer(PlayerRenderer renderer) { super(renderer); }

    @Mod.EventBusSubscriber(modid=MinecraftEFTMod.MOD_ID, value=Dist.CLIENT, bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        @SubscribeEvent public static void layers(EntityRenderersEvent.AddLayers event) {
            for (String skin : event.getSkins()) {
                PlayerRenderer renderer = event.getSkin(skin);
                if (renderer != null) renderer.addLayer(new BackpackLayer(renderer));
            }
        }
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void beforePlayer(RenderPlayerEvent.Pre event) {
        if (YSM_265 && visible(event.getEntity())) Ysm265BackpackLayer.install();
    }

    public static void update(int id, int visible) {
        var level = Minecraft.getInstance().level;
        if (level != null && level.getEntity(id) instanceof Player player)
            player.getCapability(com.minecrafteft.inventory.LoadoutProvider.CAPABILITY).ifPresent(state -> state.trackedBackpack = visible);
    }
    static boolean visible(Player player) {
        if (player instanceof CorpseRenderer.Avatar || !player.isAlive() || player.isInvisible() || player.isSpectator()) return false;
        return exteriorKind(player)!=0;
    }
    private static int exteriorKind(Player player) {
        return player.getCapability(com.minecrafteft.inventory.LoadoutProvider.CAPABILITY)
                .map(state -> player == Minecraft.getInstance().player ? state.exterior() : state.trackedBackpack).orElse(0);
    }
    @Override public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                                 float swing, float amount, float partial, float age, float yaw, float pitch) {
        if (!visible(player)) return;
        pose.pushPose();
        try {
            getParentModel().body.translateAndRotate(pose);
            draw(pose,buffers,light,player,true);
        } finally { pose.popPose(); }
    }
    /** Input frame has its origin at shoulder height and positive Z pointing behind the torso. YSM bodies get no chest strap. */
    static void draw(PoseStack pose, MultiBufferSource buffers, int light, Player player) {draw(pose,buffers,light,player,false);}
    /**
     * Places the worn pack from its {@link DayPackItem.Wear}. The exterior id is the item's registry id + 1
     * (see {@code LoadoutState.exterior}); other items fall back to the day pack.
     */
    static void draw(PoseStack pose, MultiBufferSource buffers, int light, Player player, boolean vanillaBody) {
        var item=net.minecraft.core.registries.BuiltInRegistries.ITEM.byId(exteriorKind(player)-1);
        if(!(item instanceof DayPackItem)) item=ModContent.DAY_PACK.get();
        var wear=((DayPackItem)item).wear();
        boolean armor=!player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).isEmpty();
        pose.translate(0,wear.down(),wear.back()+(armor?.045:0));
        pose.mulPose(Axis.ZP.rotationDegrees(180));
        pose.scale(wear.scale(),wear.scale(),wear.scale());
        if(item==ModContent.TAKEDOWN_SLING.get()) {
            // Drawn directly: the tilt and the strap across the chest come from the model itself.
            TakedownBagModel.worn(pose,buffers,light,armor,vanillaBody);
            return;
        }
        if(item==ModContent.TACTICAL_SLING.get()) {
            // Same as the Takedown: tilt, shift and the sling across the chest come from the model.
            TacticalSlingModel.worn(pose,buffers,light,armor,vanillaBody);
            return;
        }
        pose.mulPose(Axis.ZP.rotationDegrees(wear.roll()));
        Minecraft.getInstance().getItemRenderer().renderStatic(STACKS.computeIfAbsent(item,ItemStack::new),ItemDisplayContext.NONE,light,
                OverlayTexture.NO_OVERLAY,pose,buffers,player.level(),player.getId());
    }
}
