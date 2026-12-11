package com.minecrafteft.farming;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

/** Invisible collision/click filler above a {@link DrawerBlock} base; {@link #TOP} is its height in 1/20 block. */
public final class DrawerPartBlock extends Block {
    public static final IntegerProperty TOP=IntegerProperty.create("drawer_top",1,20);
    public DrawerPartBlock() {
        super(Properties.of().strength(3).sound(SoundType.METAL).noOcclusion().noLootTable());
        registerDefaultState(stateDefinition.any().setValue(TOP,20));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(TOP); }
    @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.INVISIBLE; }
    @Override public VoxelShape getShape(BlockState s,BlockGetter level,BlockPos pos,CollisionContext c) {
        return Shapes.box(DrawerBlock.INSET,0,DrawerBlock.INSET,1-DrawerBlock.INSET,s.getValue(TOP)/20.0,1-DrawerBlock.INSET);
    }
    /** The drawer base below this part, or null. */
    public static BlockPos base(BlockGetter level,BlockPos part) {
        for(int k=1;k<=DrawerBlock.reach(DrawerBlock.MAX);k++) {
            var s=level.getBlockState(part.below(k));
            if(s.getBlock() instanceof DrawerBlock) return DrawerBlock.reach(s.getValue(DrawerBlock.COUNT))>=k?part.below(k):null;
            if(!(s.getBlock() instanceof DrawerPartBlock)) return null;
        }
        return null;
    }
    @Override public InteractionResult use(BlockState s,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit) {
        var base=base(level,pos);
        if(base==null) return InteractionResult.PASS;
        var state=level.getBlockState(base);
        return ((DrawerBlock)state.getBlock()).use(state,level,base,player,hand,hit);
    }
    @Override public void playerWillDestroy(Level level,BlockPos pos,BlockState s,Player player) {
        var base=base(level,pos);
        if(!level.isClientSide && base!=null) {
            var state=level.getBlockState(base);
            state.getBlock().playerWillDestroy(level,base,state,player);
            level.destroyBlock(base,!player.isCreative());
        }
        super.playerWillDestroy(level,pos,s,player);
    }
    @Override public void onRemove(BlockState s,Level level,BlockPos pos,BlockState next,boolean moving) {
        // A part that loses its base (explosion, commands) removes the whole stack.
        if(!level.isClientSide && !s.is(next.getBlock())) {
            var base=base(level,pos);
            if(base!=null) level.destroyBlock(base,true);
        }
        super.onRemove(s,level,pos,next,moving);
    }
    @Override public net.minecraft.world.level.material.PushReaction getPistonPushReaction(BlockState state) {
        return net.minecraft.world.level.material.PushReaction.BLOCK;
    }
}
