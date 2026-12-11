package com.minecrafteft.farming;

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

/** A drawer stack: one 2x2 {@link LootInventory} per unit, searched like the supply crate. */
public final class DrawerEntity extends BlockEntity {
    public static final int WIDTH=2,HEIGHT=2;
    public static final String TAG="Drawer";
    private final LootInventory[] drawers=new LootInventory[DrawerBlock.MAX];
    private final float[] slide=new float[DrawerBlock.MAX],previous=new float[DrawerBlock.MAX];
    public DrawerEntity(BlockPos pos,BlockState state) {
        super(ModContent.DRAWER_ENTITY.get(),pos,state);
        for(int k=0;k<drawers.length;k++) {
            int index=k;
            drawers[k]=new LootInventory(WIDTH,HEIGHT,this::setChanged,this::updateOpen,p->stillHere(p,index));
        }
    }
    public LootInventory inventory(int k) { return drawers[k]; }
    public int count() { return getBlockState().getValue(DrawerBlock.COUNT); }
    public boolean inReach(Player p) {
        var bounds=new AABB(worldPosition.getX(),worldPosition.getY(),worldPosition.getZ(),
                worldPosition.getX()+1,worldPosition.getY()+count()*DrawerBlock.UNIT,worldPosition.getZ()+1);
        return p.level()==level && bounds.distanceToSqr(p.getEyePosition())<=2.5*2.5;
    }
    private boolean stillHere(Player p,int k) {
        return !isRemoved() && k<count() && inReach(p) && p.level().getBlockEntity(worldPosition)==this;
    }
    private void updateOpen() {
        if(level==null || level.isClientSide || isRemoved() || level.getBlockEntity(worldPosition)!=this) return;
        int mask=0;
        for(int k=0;k<count();k++) if(drawers[k].viewed()) mask|=1<<k;
        int was=getBlockState().getValue(DrawerBlock.OPEN);
        if(was==mask) return;
        level.setBlock(worldPosition,getBlockState().setValue(DrawerBlock.OPEN,mask),3);
        for(int k=0;k<count();k++) if(((was^mask)>>k&1)!=0) {
            boolean open=(mask>>k&1)!=0;
            level.playSound(null,worldPosition.getX()+.5,worldPosition.getY()+(k+.5)*DrawerBlock.UNIT,worldPosition.getZ()+.5,
                    open?SoundEvents.BARREL_OPEN:SoundEvents.BARREL_CLOSE,SoundSource.BLOCKS,.55F,1.35F);
        }
    }
    public void tick() {
        if(level.isClientSide) {
            int mask=getBlockState().getValue(DrawerBlock.OPEN);
            for(int k=0;k<slide.length;k++) {
                previous[k]=slide[k];
                slide[k]=Mth.clamp(slide[k]+((mask>>k&1)!=0?.14F:-.14F),0,1);
            }
            return;
        }
        for(int k=0;k<count();k++) drawers[k].tick();
        updateOpen();
    }
    /** Client: how far drawer {@code k} is pulled out, 0..1. */
    public float slide(int k,float partial) { return Mth.lerp(partial,previous[k],slide[k]); }
    public void restore(int k,ItemStack item) {
        if(item.hasTag() && item.getTag().contains(TAG)) drawers[k].read(item.getTag().getCompound(TAG));
    }
    public ItemStack asItem(int k) {
        var stack=new ItemStack(ModContent.DRAWER.get());
        if(!drawers[k].empty()) stack.getOrCreateTag().put(TAG,drawers[k].write());
        return stack;
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        var list=tag.getList("Drawers",Tag.TAG_COMPOUND);
        for(int k=0;k<drawers.length;k++) drawers[k].read(k<list.size()?list.getCompound(k):new CompoundTag());
    }
    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        var list=new ListTag();
        for(var drawer:drawers) list.add(drawer.write());
        tag.put("Drawers",list);
    }
    @Override public CompoundTag getUpdateTag() { return new CompoundTag(); }
    @Override public AABB getRenderBoundingBox() { return new AABB(worldPosition).expandTowards(0,2,0).inflate(1); }
}
