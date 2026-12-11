package com.minecrafteft.farming;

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
import java.util.List;

/** Single-block loot container ({@link LootBoxKind}): safe, toolbox, ammo box. Searched like the supply crate. */
public final class LootBoxBlock extends Block implements EntityBlock {
    public static final DirectionProperty FACING=BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty OPEN=BlockStateProperties.OPEN;
    private final LootBoxKind kind;
    private final VoxelShape northSouth,eastWest;
    public LootBoxBlock(LootBoxKind kind) {
        super(Properties.of().strength(kind==LootBoxKind.SAFE?5:2.5F)
                .sound(kind==LootBoxKind.SAFE?SoundType.METAL:kind==LootBoxKind.AMMO_BOX?SoundType.WOOD:SoundType.STONE).noOcclusion());
        this.kind=kind;
        northSouth=Shapes.box(.5-kind.halfWidth,0,.5-kind.halfDepth,.5+kind.halfWidth,kind.top,.5+kind.halfDepth);
        eastWest=Shapes.box(.5-kind.halfDepth,0,.5-kind.halfWidth,.5+kind.halfDepth,kind.top,.5+kind.halfWidth);
        registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH).setValue(OPEN,false));
    }
    public LootBoxKind kind() { return kind; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(FACING,OPEN); }
    @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.ENTITYBLOCK_ANIMATED; }
    @Override public VoxelShape getShape(BlockState s,BlockGetter level,BlockPos pos,CollisionContext c) {
        return s.getValue(FACING).getAxis()==Direction.Axis.Z?northSouth:eastWest;
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) { return new LootBoxEntity(pos,state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type) {
        return (world,pos,s,be)->{if(be instanceof LootBoxEntity box) box.tick();};
    }
    @Override public void setPlacedBy(Level level,BlockPos pos,BlockState state,LivingEntity placer,ItemStack item) {
        if(!level.isClientSide && level.getBlockEntity(pos) instanceof LootBoxEntity box) box.restore(item);
        super.setPlacedBy(level,pos,state,placer,item);
    }
    /** Front face always; the top too for kinds with {@link LootBoxKind#fromTop}. */
    public static boolean interactive(BlockState state,Direction face) {
        return face==state.getValue(FACING)
                || face==Direction.UP && state.getBlock() instanceof LootBoxBlock box && box.kind.fromTop;
    }
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit) {
        if(!interactive(state,hit.getDirection())) return InteractionResult.PASS;
        if(player.isSpectator() || !(level.getBlockEntity(pos) instanceof LootBoxEntity box) || !box.inReach(player))
            return InteractionResult.FAIL;
        if(player instanceof ServerPlayer server) {
            boolean editor=SupplyCrateBlock.editingTool(server);
            var inventory=box.inventory();
            NetworkHooks.openScreen(server,new SimpleMenuProvider((id,inv,p)->new SupplyCrateMenu(id,inv,inventory,editor),
                    Component.translatable(getDescriptionId())),buf->SupplyCrateMenu.writeOpen(buf,inventory,editor));
            if(server.containerMenu instanceof SupplyCrateMenu menu && menu.crate()==inventory) inventory.open(menu);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override public void playerWillDestroy(Level level,BlockPos pos,BlockState state,Player player) {
        if(!level.isClientSide && player.isCreative() && level.getBlockEntity(pos) instanceof LootBoxEntity box && !box.inventory().empty())
            popResource(level,pos,box.asItem());
        super.playerWillDestroy(level,pos,state,player);
    }
    @Override public List<ItemStack> getDrops(BlockState state,LootParams.Builder params) {
        return List.of(params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof LootBoxEntity box?box.asItem():new ItemStack(this));
    }
    @Override public net.minecraft.world.level.material.PushReaction getPistonPushReaction(BlockState state) {
        return net.minecraft.world.level.material.PushReaction.BLOCK;
    }
}
