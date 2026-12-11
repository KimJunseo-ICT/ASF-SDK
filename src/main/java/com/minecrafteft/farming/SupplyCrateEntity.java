package com.minecrafteft.farming;

import com.minecrafteft.block.CaseStructureBlock;
import com.minecrafteft.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.sounds.*;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Large wooden supply crate: one 6x5 {@link LootInventory} under a hinged lid. */
public final class SupplyCrateEntity extends BlockEntity {
    public static final int WIDTH=6,HEIGHT=5,SIZE=WIDTH*HEIGHT,SEARCH_TICKS=LootInventory.SEARCH_TICKS;
    private final LootInventory inventory=new LootInventory(WIDTH,HEIGHT,this::setChanged,this::updateLid,this::stillHere);
    private float lid,previousLid;
    public SupplyCrateEntity(BlockPos pos,BlockState state) {
        super(ModContent.SUPPLY_CRATE_ENTITY.get(),pos,state);
    }
    public LootInventory inventory() { return inventory; }
    public boolean inReach(Player p) {
        BlockPos far=CaseStructureBlock.at(worldPosition,getBlockState(),2,0,1);
        BlockPos near=CaseStructureBlock.at(worldPosition,getBlockState(),0,0,0);
        var bounds=new AABB(near).minmax(new AABB(far));
        return p.level()==level && bounds.distanceToSqr(p.getEyePosition())<=2.5*2.5;
    }
    private boolean stillHere(Player p) {
        return !isRemoved() && inReach(p) && p.level().getBlockEntity(worldPosition)==this;
    }
    private void updateLid() {
        if(level==null || level.isClientSide || isRemoved() || level.getBlockEntity(worldPosition)!=this) return;
        boolean open=inventory.viewed();
        if(getBlockState().getValue(CaseStructureBlock.OPEN)==open) return;
        level.setBlock(worldPosition,getBlockState().setValue(CaseStructureBlock.OPEN,open),3);
        level.playSound(null,worldPosition,open?SoundEvents.CHEST_OPEN:SoundEvents.CHEST_CLOSE,SoundSource.BLOCKS,.6F,.85F);
    }
    public void tick() {
        if(level.isClientSide) {
            previousLid=lid;
            lid=Mth.clamp(lid+(getBlockState().getValue(CaseStructureBlock.OPEN)?.12F:-.12F),0,1);
            return;
        }
        inventory.tick();
        updateLid();
    }
    public float lid(float partial) { return Mth.lerp(partial,previousLid,lid); }
    public boolean empty() { return inventory.empty(); }
    public void readContents(CompoundTag tag) { inventory.read(tag); }
    public ItemStack asItem() {
        var stack=new ItemStack(getBlockState().getBlock());
        if(!empty()) stack.getOrCreateTag().put("SupplyCrate",inventory.write());
        return stack;
    }
    @Override public void load(CompoundTag tag) { super.load(tag);readContents(tag.getCompound("SupplyCrate")); }
    @Override protected void saveAdditional(CompoundTag tag) { super.saveAdditional(tag);tag.put("SupplyCrate",inventory.write()); }
    @Override public CompoundTag getUpdateTag() { return new CompoundTag(); }
    @Override public AABB getRenderBoundingBox() { return new AABB(worldPosition).inflate(3); }
}
