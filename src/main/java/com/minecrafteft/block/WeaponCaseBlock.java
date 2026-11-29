package com.minecrafteft.block;

import com.minecrafteft.stash.StashMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;
import java.util.*;

public final class WeaponCaseBlock extends CaseStructureBlock {
    private final WeaponCaseKind kind;
    public WeaponCaseBlock() { this(WeaponCaseKind.LARGE); }
    public WeaponCaseBlock(WeaponCaseKind kind) {
        super(Properties.of().strength(3.5F).sound(SoundType.METAL).noOcclusion(),kind.small());
        this.kind=kind;
    }
    public WeaponCaseKind kind() { return kind; }
    @Override protected void restoreContents(Level level,BlockPos pos,ItemStack item) {
        if(level.getBlockEntity(pos) instanceof WeaponCaseBlockEntity c) c.loadItem(item);
    }
    @Override protected void dropFilledItem(Level level,BlockPos pos) {
        if(level.getBlockEntity(pos) instanceof WeaponCaseBlockEntity c && !c.inventory().write().getList("Items",10).isEmpty())
            popResource(level,pos,c.asItem());
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new WeaponCaseBlockEntity(pos,state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type) {
        return (world,pos,bs,entity)-> { if(entity instanceof WeaponCaseBlockEntity c) c.tick(); };
    }
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit) {
        if(hand!=InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if(player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof WeaponCaseBlockEntity c) {
            NetworkHooks.openScreen(server,new SimpleMenuProvider((id,inventory,ignored)->new StashMenu(id,inventory,c),
                    Component.translatable("block.minecrafteft."+kind.id())),
                    buf->buf.writeInt(kind.slots()).writeBoolean(true));
            c.startViewing(player.getUUID());
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override public List<ItemStack> getDrops(BlockState state,LootParams.Builder params) {
        var entity=params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        return List.of(entity instanceof WeaponCaseBlockEntity c ? c.asItem() : new ItemStack(this));
    }
}
