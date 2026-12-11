package com.minecrafteft.farming;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * Drawer item. Used on the top of a drawer stack (or on the space right above one) it adds a unit to that stack
 * until it has four; a full stack (1.9 blocks) is built on from the block above its top part as a new stack.
 */
public final class DrawerItem extends BlockItem {
    public DrawerItem(Block block) { super(block,new Item.Properties().stacksTo(1)); }
    @Override public InteractionResult useOn(UseOnContext context) {
        Level level=context.getLevel();
        BlockPos clicked=context.getClickedPos();
        BlockPos base=null;
        if(context.getClickedFace()==Direction.UP) base=stackOf(level,clicked);
        if(base==null) {
            BlockPos target=level.getBlockState(clicked).canBeReplaced()?clicked:clicked.relative(context.getClickedFace());
            base=stackOf(level,target.below());
        }
        if(base!=null && level.getBlockState(base).getValue(DrawerBlock.COUNT)<DrawerBlock.MAX) {
            if(!DrawerBlock.grow(level,base,context.getItemInHand())) return InteractionResult.FAIL;
            var sound=getBlock().defaultBlockState().getSoundType();
            level.playSound(context.getPlayer(),base,sound.getPlaceSound(),SoundSource.BLOCKS,(sound.getVolume()+1)/2,sound.getPitch()*.8F);
            if(context.getPlayer()==null || !context.getPlayer().getAbilities().instabuild) context.getItemInHand().shrink(1);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useOn(context);
    }
    private static BlockPos stackOf(Level level,BlockPos pos) {
        var state=level.getBlockState(pos);
        if(state.getBlock() instanceof DrawerBlock) return pos;
        if(state.getBlock() instanceof DrawerPartBlock) return DrawerPartBlock.base(level,pos);
        return null;
    }
    @Override public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(new net.minecraftforge.client.extensions.common.IClientItemExtensions() {
            @Override public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return com.minecrafteft.client.DrawerRenderer.Item.instance();
            }
        });
    }
}
