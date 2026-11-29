package com.minecrafteft.farming;

import com.minecrafteft.block.CaseStructureBlock;
import com.minecrafteft.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;
import java.util.List;

public final class SupplyCrateBlock extends CaseStructureBlock {
    public SupplyCrateBlock() { super(Properties.of().strength(3).sound(SoundType.WOOD).noOcclusion(),false); }
    public static boolean editingTool(Player player) {
        return player.isCreative() && player.isHolding(ModContent.FODS.get());
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) { return new SupplyCrateEntity(pos,state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type) {
        return (world,pos,s,be)->{if(be instanceof SupplyCrateEntity crate) crate.tick();};
    }
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit) {
        if(player.isSpectator() || !(level.getBlockEntity(pos) instanceof SupplyCrateEntity crate) || !crate.inReach(player))
            return InteractionResult.FAIL;
        if(player instanceof ServerPlayer server) {
            boolean editor=editingTool(server);
            NetworkHooks.openScreen(server,new SimpleMenuProvider((id,inv,p)->new SupplyCrateMenu(id,inv,crate,editor),
                    Component.translatable("block.minecrafteft.supply_crate")),buf->buf.writeBoolean(editor));
            if(server.containerMenu instanceof SupplyCrateMenu menu && menu.crate()==crate) crate.open(menu);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected void restoreContents(Level level,BlockPos pos,ItemStack item) {
        if(level.getBlockEntity(pos) instanceof SupplyCrateEntity crate && item.hasTag())
            crate.readContents(item.getTag().getCompound("SupplyCrate"));
    }
    @Override protected void dropFilledItem(Level level,BlockPos pos) {
        if(level.getBlockEntity(pos) instanceof SupplyCrateEntity crate && !crate.empty()) popResource(level,pos,crate.asItem());
    }
    @Override public List<ItemStack> getDrops(BlockState state,LootParams.Builder params) {
        return List.of(params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof SupplyCrateEntity crate
                ?crate.asItem():new ItemStack(this));
    }
}
