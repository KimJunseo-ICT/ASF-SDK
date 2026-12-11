package com.minecrafteft.block;

import com.minecrafteft.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Holds the placed container as its own item stack, so its grid contents travel unchanged into and out of the world. */
public final class SecureContainerBlockEntity extends BlockEntity {
    private ItemStack stored=ItemStack.EMPTY;
    public SecureContainerBlockEntity(BlockPos pos,BlockState state) { super(ModContent.SECURE_CONTAINER_ENTITY.get(),pos,state); }
    /** The live stack; the open menu edits its contents in place. */
    public ItemStack stored() { return stored; }
    public void store(ItemStack stack) { stored=stack.copyWithCount(1);setChanged(); }
    public ItemStack asItem() { return stored.isEmpty()?new ItemStack(getBlockState().getBlock()):stored.copy(); }
    public boolean hasContents() {
        var tag=stored.getTagElement(com.minecrafteft.inventory.StorageEquipment.DATA);
        return tag!=null && !tag.getCompound("Items").isEmpty();
    }
    @Override public void load(CompoundTag tag) { super.load(tag);stored=tag.contains("Item")?ItemStack.of(tag.getCompound("Item")):ItemStack.EMPTY; }
    @Override protected void saveAdditional(CompoundTag tag) { super.saveAdditional(tag);if(!stored.isEmpty()) tag.put("Item",stored.save(new CompoundTag())); }
}
