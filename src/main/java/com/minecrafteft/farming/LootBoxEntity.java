package com.minecrafteft.farming;

import com.minecrafteft.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** One {@link LootInventory} sized by the block's {@link LootBoxKind}; the lid or door stands open while looted. */
public final class LootBoxEntity extends BlockEntity {
    public static final String TAG="LootBox";
    private final LootInventory inventory;
    private float open,previousOpen;
    public LootBoxEntity(BlockPos pos,BlockState state) {
        super(ModContent.LOOT_BOX_ENTITY.get(),pos,state);
        var kind=kind(state);
        inventory=new LootInventory(kind.width,kind.height,this::setChanged,this::updateOpen,this::stillHere);
    }
    public static LootBoxKind kind(BlockState state) {
        return state.getBlock() instanceof LootBoxBlock box?box.kind():LootBoxKind.SAFE;
    }
    public LootBoxKind kind() { return kind(getBlockState()); }
    public LootInventory inventory() { return inventory; }
    public boolean inReach(Player p) {
        return p.level()==level && new AABB(worldPosition).distanceToSqr(p.getEyePosition())<=2.5*2.5;
    }
    private boolean stillHere(Player p) {
        return !isRemoved() && inReach(p) && p.level().getBlockEntity(worldPosition)==this;
    }
    private void updateOpen() {
        if(level==null || level.isClientSide || isRemoved() || level.getBlockEntity(worldPosition)!=this) return;
        boolean viewed=inventory.viewed();
        if(getBlockState().getValue(LootBoxBlock.OPEN)==viewed) return;
        level.setBlock(worldPosition,getBlockState().setValue(LootBoxBlock.OPEN,viewed),3);
        var kind=kind();
        level.playSound(null,worldPosition,viewed?kind.open:kind.close,SoundSource.BLOCKS,.6F,kind.pitch);
    }
    public void tick() {
        if(level.isClientSide) {
            previousOpen=open;
            open=Mth.clamp(open+(getBlockState().getValue(LootBoxBlock.OPEN)?.12F:-.12F),0,1);
            return;
        }
        inventory.tick();
        updateOpen();
    }
    /** Client: how far the lid or door is open, 0..1 (1 = the kind's looting angle). */
    public float open(float partial) { return Mth.lerp(partial,previousOpen,open); }
    public void restore(ItemStack item) {
        if(item.hasTag() && item.getTag().contains(TAG)) inventory.read(item.getTag().getCompound(TAG));
    }
    public ItemStack asItem() {
        var stack=new ItemStack(getBlockState().getBlock());
        if(!inventory.empty()) stack.getOrCreateTag().put(TAG,inventory.write());
        return stack;
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        // "Safe" is the tag of the first safe build.
        inventory.read(tag.contains(TAG)?tag.getCompound(TAG):tag.getCompound("Safe"));
    }
    @Override protected void saveAdditional(CompoundTag tag) { super.saveAdditional(tag);tag.put(TAG,inventory.write()); }
    @Override public CompoundTag getUpdateTag() { return new CompoundTag(); }
    @Override public AABB getRenderBoundingBox() { return new AABB(worldPosition).inflate(.5); }
}
