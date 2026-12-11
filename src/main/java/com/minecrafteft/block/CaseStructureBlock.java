package com.minecrafteft.block;

import com.minecrafteft.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.shapes.*;
import java.util.*;

public abstract class CaseStructureBlock extends Block implements EntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    // Missing properties in old worlds resolve to false, preserving their corner-root layout.
    public static final BooleanProperty CENTERED = BooleanProperty.create("centered");
    // Small cases placed since the 2-cell change: clicked cell plus its right neighbour (old 3-cell worlds stay false).
    public static final BooleanProperty PAIRED = BooleanProperty.create("paired");
    private static final ThreadLocal<Set<BlockPos>> REMOVING = ThreadLocal.withInitial(HashSet::new);
    private final boolean small;
    protected CaseStructureBlock(Properties properties,boolean small) {
        super(properties);
        this.small=small;
        registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH).setValue(OPEN,false).setValue(CENTERED,small).setValue(PAIRED,false));
    }
    private int heightCells() { return small?1:2; }
    private int depthCells() { return small?1:2; }
    @Override public VoxelShape getShape(BlockState state,BlockGetter world,BlockPos pos,CollisionContext context) {
        return small ? WeaponCasePartBlock.shape(state.getValue(FACING), 0, state.getValue(PAIRED) ? .85 : 1, .4,
                WeaponCasePartBlock.SMALL_Z0, WeaponCasePartBlock.SMALL_Z0+.8) : Shapes.block();
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) { builder.add(FACING,OPEN,CENTERED,PAIRED); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.ENTITYBLOCK_ANIMATED; }
    public static BlockPos at(BlockPos root,Direction facing,int x,int y,int z) { return ContainerStructure.position(root,facing,x,y,z); }
    public static BlockPos at(BlockPos root,BlockState state,int x,int y,int z) {
        return at(root,state.getValue(FACING),x - (state.getValue(CENTERED) ? 1 : 0),y,z);
    }
    /** Cells along the case length: 2 for paired small cases, 3 otherwise. */
    public static int span(BlockState state) { return state.getValue(PAIRED) ? 2 : 3; }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        var facing=context.getHorizontalDirection().getOpposite();
        var placed=defaultBlockState().setValue(FACING,facing).setValue(CENTERED,true).setValue(PAIRED,small);
        for(int x=0;x<span(placed);x++) for(int y=0;y<heightCells();y++) for(int z=0;z<depthCells();z++) {
            var pos=at(context.getClickedPos(),placed,x,y,z);
            if(context.getLevel().isOutsideBuildHeight(pos) || !context.getLevel().getWorldBorder().isWithinBounds(pos)
                    || !context.getLevel().getBlockState(pos).canBeReplaced(context)) return null;
            if(!context.getLevel().isUnobstructed(part(placed,x,y,z),pos,CollisionContext.empty())) return null;
        }
        return placed;
    }
    private BlockState part(BlockState root,int x,int y,int z) {
        return ModContent.WEAPON_CASE_PART.get().defaultBlockState().setValue(WeaponCasePartBlock.FACING,root.getValue(FACING))
                .setValue(WeaponCasePartBlock.CENTERED,root.getValue(CENTERED))
                .setValue(WeaponCasePartBlock.PAIRED,root.getValue(PAIRED))
                .setValue(WeaponCasePartBlock.SMALL,small)
                .setValue(WeaponCasePartBlock.X,x).setValue(WeaponCasePartBlock.Y,y).setValue(WeaponCasePartBlock.Z,z);
    }
    @Override public void setPlacedBy(Level level,BlockPos pos,BlockState state,LivingEntity placer,ItemStack item) {
        if(!level.isClientSide) {
            restoreContents(level,pos,item);
            for(int x=0;x<span(state);x++) for(int y=0;y<heightCells();y++) for(int z=0;z<depthCells();z++) {
                if(x==(state.getValue(CENTERED)?1:0) && y==0 && z==0) continue;
                level.setBlock(at(pos,state,x,y,z),part(state,x,y,z),3);
            }
        }
        super.setPlacedBy(level,pos,state,placer,item);
    }
    protected abstract void restoreContents(Level level,BlockPos pos,ItemStack item);
    protected abstract void dropFilledItem(Level level,BlockPos pos);
    @Override public void playerWillDestroy(Level level,BlockPos pos,BlockState state,Player player) {
        if(!level.isClientSide && player.isCreative()) dropFilledItem(level,pos);
        super.playerWillDestroy(level,pos,state,player);
    }
    public static boolean removing(BlockPos pos) { return REMOVING.get().contains(pos); }
    @Override public void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving) {
        if(!level.isClientSide && !state.is(next.getBlock()) && REMOVING.get().add(pos)) {
            try {
                for(int x=0;x<span(state);x++) for(int y=0;y<heightCells();y++) for(int z=0;z<depthCells();z++) {
                    var p=at(pos,state,x,y,z);
                    var s=level.getBlockState(p);
                    if(s.is(ModContent.WEAPON_CASE_PART.get()) && WeaponCasePartBlock.anchor(p,s).equals(pos)) level.removeBlock(p,false);
                }
            } finally { REMOVING.get().remove(pos); }
        }
        super.onRemove(state,level,pos,next,moving);
    }
    @Override public net.minecraft.world.level.material.PushReaction getPistonPushReaction(BlockState state) {
        return net.minecraft.world.level.material.PushReaction.BLOCK;
    }
}
