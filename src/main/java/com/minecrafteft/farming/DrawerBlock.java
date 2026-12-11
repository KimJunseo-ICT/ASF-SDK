package com.minecrafteft.farming;

import com.minecrafteft.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import net.minecraftforge.network.NetworkHooks;
import java.util.ArrayList;
import java.util.List;

/**
 * Base block of a drawer stack: 1 to {@link #MAX} drawer units of {@link #UNIT} blocks each, stacked from this block
 * up (four units reach 1.9 blocks). Blocks above the base that the stack reaches hold {@link DrawerPartBlock}s for
 * collision and clicks. Each unit is its own 2x2 {@link LootInventory} in {@link DrawerEntity}.
 */
public final class DrawerBlock extends Block implements EntityBlock {
    public static final int MAX=4;
    public static final double UNIT=.475,INSET=.03;
    public static final DirectionProperty FACING=BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty COUNT=IntegerProperty.create("drawers",1,MAX);
    /** Bit k set while drawer k is open (drives the slide animation). */
    public static final IntegerProperty OPEN=IntegerProperty.create("open_drawers",0,(1<<MAX)-1);
    public DrawerBlock() {
        super(Properties.of().strength(3).sound(SoundType.METAL).noOcclusion());
        registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH).setValue(COUNT,1).setValue(OPEN,0));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(FACING,COUNT,OPEN); }
    @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.ENTITYBLOCK_ANIMATED; }
    @Override public VoxelShape getShape(BlockState s,BlockGetter level,BlockPos pos,CollisionContext c) {
        return Shapes.box(INSET,0,INSET,1-INSET,Math.min(1,s.getValue(COUNT)*UNIT),1-INSET);
    }
    /** Collision height (in 1/20 block) the stack needs in the block {@code offset} above its base. */
    public static int partTop(int count,int offset) {
        double top=count*UNIT-offset;
        return top<=1e-6?0:(int)Math.round(Math.min(1,top)*20);
    }
    /** Highest block offset above the base the stack reaches. */
    public static int reach(int count) { return (int)Math.ceil(count*UNIT-1e-6)-1; }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) { return new DrawerEntity(pos,state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type) {
        return (world,pos,s,be)->{if(be instanceof DrawerEntity drawer) drawer.tick();};
    }
    @Override public void setPlacedBy(Level level,BlockPos pos,BlockState state,LivingEntity placer,ItemStack item) {
        if(!level.isClientSide && level.getBlockEntity(pos) instanceof DrawerEntity drawer) drawer.restore(0,item);
        super.setPlacedBy(level,pos,state,placer,item);
    }
    /** Adds a unit on top of this stack; false when full or the space above is taken. */
    public static boolean grow(Level level,BlockPos base,ItemStack item) {
        var state=level.getBlockState(base);
        if(!(state.getBlock() instanceof DrawerBlock)) return false;
        int count=state.getValue(COUNT);
        if(count>=MAX) return false;
        for(int k=1;k<=reach(count+1);k++) {
            var at=base.above(k);var s=level.getBlockState(at);
            if(level.isOutsideBuildHeight(at) || !(s.is(ModContent.DRAWER_PART.get()) && DrawerPartBlock.base(level,at)!=null && DrawerPartBlock.base(level,at).equals(base))
                    && !s.canBeReplaced()) return false;
        }
        if(level.isClientSide) return true;
        level.setBlock(base,state.setValue(COUNT,count+1),3);
        placeParts(level,base,count+1);
        if(level.getBlockEntity(base) instanceof DrawerEntity drawer) drawer.restore(count,item);
        return true;
    }
    private static void placeParts(Level level,BlockPos base,int count) {
        for(int k=1;k<=reach(count);k++)
            level.setBlock(base.above(k),ModContent.DRAWER_PART.get().defaultBlockState().setValue(DrawerPartBlock.TOP,partTop(count,k)),3);
    }
    /** Which drawer of the stack a click at {@code y} (world) lands on. */
    public static int drawerAt(BlockState base,BlockPos pos,double y) {
        int k=(int)Math.floor((y-pos.getY())/UNIT);
        return Math.max(0,Math.min(base.getValue(COUNT)-1,k));
    }
    /** Drawers open only from their front face; other faces pass (so a drawer item can grow the stack from the top). */
    public static boolean interactive(BlockState base,Direction face) { return face==base.getValue(FACING); }
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit) {
        if(!interactive(state,hit.getDirection())) return InteractionResult.PASS;
        if(player.isSpectator() || !(level.getBlockEntity(pos) instanceof DrawerEntity drawer) || !drawer.inReach(player))
            return InteractionResult.FAIL;
        if(player instanceof ServerPlayer server) {
            boolean editor=SupplyCrateBlock.editingTool(server);
            var inventory=drawer.inventory(drawerAt(state,pos,hit.getLocation().y));
            NetworkHooks.openScreen(server,new SimpleMenuProvider((id,inv,p)->new SupplyCrateMenu(id,inv,inventory,editor),
                    Component.translatable("block.minecrafteft.drawer")),buf->SupplyCrateMenu.writeOpen(buf,inventory,editor));
            if(server.containerMenu instanceof SupplyCrateMenu menu && menu.crate()==inventory) inventory.open(menu);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override public void playerWillDestroy(Level level,BlockPos pos,BlockState state,Player player) {
        if(!level.isClientSide && player.isCreative() && level.getBlockEntity(pos) instanceof DrawerEntity drawer)
            for(int k=0;k<state.getValue(COUNT);k++) if(!drawer.inventory(k).empty()) popResource(level,pos,drawer.asItem(k));
        super.playerWillDestroy(level,pos,state,player);
    }
    @Override public void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving) {
        if(!level.isClientSide && !state.is(next.getBlock()))
            for(int k=1;k<=reach(MAX);k++) if(level.getBlockState(pos.above(k)).is(ModContent.DRAWER_PART.get())
                    && pos.equals(DrawerPartBlock.base(level,pos.above(k)))) level.removeBlock(pos.above(k),false);
        super.onRemove(state,level,pos,next,moving);
    }
    @Override public List<ItemStack> getDrops(BlockState state,LootParams.Builder params) {
        var drops=new ArrayList<ItemStack>();
        var be=params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        for(int k=0;k<state.getValue(COUNT);k++) drops.add(be instanceof DrawerEntity drawer?drawer.asItem(k):new ItemStack(this));
        return drops;
    }
    @Override public net.minecraft.world.level.material.PushReaction getPistonPushReaction(BlockState state) {
        return net.minecraft.world.level.material.PushReaction.BLOCK;
    }
}
