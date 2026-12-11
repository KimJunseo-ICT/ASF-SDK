package com.minecrafteft.block;

import com.minecrafteft.inventory.PortableBackpackMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;
import java.util.List;

/**
 * Placed secure container: a single block a little smaller than a chest and about half its height. Breaks in one
 * hit and drops itself with its contents; right-click opens its grid. One viewer at a time.
 */
public final class SecureContainerBlock extends Block implements EntityBlock {
    public static final DirectionProperty FACING=BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape SHAPE=Block.box(1.5,0,1.5,14.5,8.8,14.5);
    public SecureContainerBlock() {
        super(Properties.of().instabreak().sound(SoundType.STONE).noOcclusion().pushReaction(PushReaction.BLOCK));
        registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) { builder.add(FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());
    }
    @Override public VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context) { return SHAPE; }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.ENTITYBLOCK_ANIMATED; }
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) { return new SecureContainerBlockEntity(pos,state); }
    @Override public void setPlacedBy(Level level,BlockPos pos,BlockState state,LivingEntity placer,ItemStack item) {
        if(!level.isClientSide && level.getBlockEntity(pos) instanceof SecureContainerBlockEntity c) c.store(item);
        super.setPlacedBy(level,pos,state,placer,item);
    }
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit) {
        if(hand!=InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if(player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof SecureContainerBlockEntity c && !c.stored().isEmpty()) {
            for(var other:level.players())
                if(other!=player && other.containerMenu instanceof PortableBackpackMenu menu && pos.equals(menu.block)) return InteractionResult.CONSUME;
            var stack=c.stored();
            NetworkHooks.openScreen(server,new SimpleMenuProvider((id,inventory,who)->new PortableBackpackMenu(id,inventory,pos),stack.getHoverName()),
                    buf->buf.writeVarInt(PortableBackpackMenu.PLACED).writeBlockPos(pos).writeItem(stack));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override public List<ItemStack> getDrops(BlockState state,LootParams.Builder params) {
        var entity=params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        return List.of(entity instanceof SecureContainerBlockEntity c?c.asItem():new ItemStack(this));
    }
    /** Creative breaking drops nothing, so a filled container is still handed back. */
    @Override public void playerWillDestroy(Level level,BlockPos pos,BlockState state,Player player) {
        if(!level.isClientSide && player.isCreative() && level.getBlockEntity(pos) instanceof SecureContainerBlockEntity c && c.hasContents())
            popResource(level,pos,c.asItem());
        super.playerWillDestroy(level,pos,state,player);
    }
    @Override public ItemStack getCloneItemStack(BlockGetter level,BlockPos pos,BlockState state) { return new ItemStack(this); }
}
