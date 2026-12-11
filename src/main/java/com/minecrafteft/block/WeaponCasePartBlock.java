package com.minecrafteft.block;

import net.minecraft.core.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

public final class WeaponCasePartBlock extends Block {
    public static final DirectionProperty FACING=BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty X=IntegerProperty.create("case_x",0,2);
    public static final IntegerProperty Y=IntegerProperty.create("case_y",0,1);
    public static final IntegerProperty Z=IntegerProperty.create("case_z",0,1);
    public static final BooleanProperty CENTERED=WeaponCaseBlock.CENTERED;
    public static final BooleanProperty SMALL=BooleanProperty.create("small");
    public static final BooleanProperty PAIRED=CaseStructureBlock.PAIRED;
    public WeaponCasePartBlock() {
        super(Properties.of().strength(3.5F).sound(SoundType.METAL).noOcclusion());
        registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH).setValue(X,0).setValue(Y,0).setValue(Z,0).setValue(CENTERED,false).setValue(SMALL,false).setValue(PAIRED,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACING,X,Y,Z,CENTERED,SMALL,PAIRED);}
    @Override public RenderShape getRenderShape(BlockState s){return RenderShape.INVISIBLE;}
    public static BlockPos anchor(BlockPos p,BlockState s){
        return p.subtract(WeaponCaseBlock.at(BlockPos.ZERO,s.getValue(FACING),
                s.getValue(X)-(s.getValue(CENTERED)?1:0),s.getValue(Y),s.getValue(Z)));
    }
    @Override public VoxelShape getShape(BlockState s,BlockGetter level,BlockPos pos,CollisionContext c){
        boolean centered=s.getValue(CENTERED);
        boolean small=s.getValue(SMALL);
        boolean paired=s.getValue(PAIRED);
        double x1=centered && s.getValue(X)==0?(paired?.15:small?.65:.15):0;
        double x2=s.getValue(X)==2?(small?.35:centered?.85:.7):1;
        if(small) return shape(s.getValue(FACING),x1,x2,.4,SMALL_Z0,SMALL_Z0+.8);
        double h=s.getValue(Y)==1?.2:1, d=s.getValue(Z)==1?.6:1;
        return shape(s.getValue(FACING),x1,x2,h,d);
    }
    /** Small cases (.8 deep) sit centred front to back in their one-block row. */
    public static final double SMALL_Z0=.1;
    public static VoxelShape shape(Direction facing,double x1,double x2,double h,double d) {
        return shape(facing,x1,x2,h,0,d);
    }
    /** Local box x1..x2, z0..z1 (z=0 is the front face), rotated with the case facing. */
    public static VoxelShape shape(Direction facing,double x1,double x2,double h,double z0,double z1) {
        return switch(facing) {
            case EAST->Shapes.box(1-z1,0,x1,1-z0,h,x2);
            case SOUTH->Shapes.box(1-x2,0,1-z1,1-x1,h,1-z0);
            case WEST->Shapes.box(z0,0,1-x2,z1,h,1-x1);
            default->Shapes.box(x1,0,z0,x2,h,z1);
        };
    }
    @Override public InteractionResult use(BlockState s,Level l,BlockPos p,Player player,InteractionHand hand,BlockHitResult hit){
        var root=anchor(p,s); var state=l.getBlockState(root);
        return state.getBlock() instanceof CaseStructureBlock block ? block.use(state,l,root,player,hand,hit) : InteractionResult.PASS;
    }
    @Override public void onRemove(BlockState s,Level l,BlockPos p,BlockState next,boolean moving){
        if(!l.isClientSide && !s.is(next.getBlock())) {
            var root=anchor(p,s);
            if(!CaseStructureBlock.removing(root) && l.getBlockState(root).getBlock() instanceof CaseStructureBlock) l.destroyBlock(root,true);
        }
        super.onRemove(s,l,p,next,moving);
    }
    @Override public void playerWillDestroy(Level l,BlockPos p,BlockState s,Player player){
        if(!l.isClientSide && player.isCreative()) {
            var root=anchor(p,s);
            if(l.getBlockState(root).getBlock() instanceof CaseStructureBlock block) {
                block.dropFilledItem(l,root);
                l.destroyBlock(root,false);
            }
        }
        super.playerWillDestroy(l,p,s,player);
    }
    @Override public net.minecraft.world.level.material.PushReaction getPistonPushReaction(BlockState state){
        return net.minecraft.world.level.material.PushReaction.BLOCK;
    }
}
