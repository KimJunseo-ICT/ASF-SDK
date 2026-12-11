package com.minecrafteft.status;

import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.Collections;
import net.minecraft.world.phys.Vec3;

/** Shared use timing, fracture treatment and remaining uses for splints and painkillers. */
public final class SimpleTreatmentItem extends Item {
    private static final Map<LivingEntity,Vec3> LEG_SPLINTS=Collections.synchronizedMap(new WeakHashMap<>());
    public final boolean splint;
    public SimpleTreatmentItem(boolean splint) { super(new Properties().durability(splint?3:4).setNoRepair());this.splint=splint; }
    @Override public int getUseDuration(ItemStack stack) { return 60; }
    // No vanilla eating: it would add chewing sounds and crumbs for three seconds.
    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.NONE; }
    @Override public boolean shouldCauseReequipAnimation(ItemStack oldStack,ItemStack newStack,boolean slotChanged) {
        // A finished dose already ends in the idle grip; only a different item should replay the raise.
        return splint?super.shouldCauseReequipAnimation(oldStack,newStack,slotChanged):slotChanged || !oldStack.is(newStack.getItem());
    }
    @Override public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(new net.minecraftforge.client.extensions.common.IClientItemExtensions() {
            @Override public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return com.minecrafteft.client.Ai2ItemRenderer.instance();
            }
        });
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand) {
        var stack=player.getItemInHand(hand);var state=StatusProvider.of(player);
        if(stack.getDamageValue()>=stack.getMaxDamage() || player.getCooldowns().isOnCooldown(this)
                || state==null || splint && !state.arm() && !state.leg()) return InteractionResultHolder.fail(stack);
        player.startUsingItem(hand);player.setSprinting(false);
        if(splint && state.leg()) LEG_SPLINTS.put(player,player.position());
        return InteractionResultHolder.consume(stack);
    }
    public static boolean legSplintLocked(LivingEntity entity) {
        return entity.isAlive() && entity.isUsingItem() && entity.getUseItem().getItem() instanceof SimpleTreatmentItem tool
                && tool.splint && LEG_SPLINTS.containsKey(entity);
    }
    public static void enforceLegSplint(LivingEntity entity) {
        if(!legSplintLocked(entity)) { LEG_SPLINTS.remove(entity);return; }
        entity.setSprinting(false);var motion=entity.getDeltaMovement();entity.setDeltaMovement(0,Math.min(0,motion.y),0);
        var anchor=LEG_SPLINTS.get(entity);
        if(entity instanceof net.minecraft.server.level.ServerPlayer player
                && entity.position().subtract(anchor).horizontalDistanceSqr()>.000001)
            player.connection.teleport(anchor.x,player.getY(),anchor.z,player.getYRot(),player.getXRot());
    }
    @Override public void releaseUsing(ItemStack stack,Level level,LivingEntity entity,int remaining) { LEG_SPLINTS.remove(entity); }
    @Override public ItemStack finishUsingItem(ItemStack stack,Level level,LivingEntity entity) {
        LEG_SPLINTS.remove(entity);
        if(!level.isClientSide) {
            var state=StatusProvider.of(entity);
            if(state!=null && (!splint || state.splint())) {
                if(entity instanceof net.minecraft.server.level.ServerPlayer server) com.minecrafteft.profile.ProfileEvents.count(server,"Medicine");
                if(!splint) state.painkillers();
                stack.setDamageValue(stack.getDamageValue()+1);
                if(stack.getDamageValue()>=stack.getMaxDamage()) { stack.shrink(1);entity.broadcastBreakEvent(entity.getUsedItemHand()); }
                if(entity instanceof Player player) { player.getCooldowns().addCooldown(this,6);StatusEvents.sync(player); }
            }
        }
        return stack;
    }
    @Override public void appendHoverText(ItemStack stack,Level level,List<Component> lines,TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.minecrafteft.ai2_uses",Math.max(0,stack.getMaxDamage()-stack.getDamageValue()),stack.getMaxDamage()));
        lines.add(Component.translatable("tooltip.minecrafteft."+(splint?"splint":"analgin")));
    }
}
