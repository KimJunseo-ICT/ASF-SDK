package com.minecrafteft.farming;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/**
 * Single-block loot containers. Each has a {@link LootInventory} grid, a footprint (centred in the block, given for a
 * north-facing box), the faces that open it and its open/close sound. Models: {@code client/LootBoxRenderer}.
 */
public enum LootBoxKind {
    /** Floor safe: door ajar 30 degrees while looted, front face only. */
    SAFE(3,3,52/128D,50/128D,60/64D,false,SoundEvents.IRON_DOOR_OPEN,SoundEvents.IRON_DOOR_CLOSE,1.15F),
    /** Plastic toolbox with an organiser lid that opens 45 degrees. */
    TOOLBOX(2,2,.45,.265,.47,true,SoundEvents.CHEST_OPEN,SoundEvents.CHEST_CLOSE,1.5F),
    /** Wooden ammunition box, a little over half a block tall. */
    AMMO_BOX(3,3,.42,.27,.56,true,SoundEvents.CHEST_OPEN,SoundEvents.CHEST_CLOSE,1.05F);

    public final int width,height;
    public final double halfWidth,halfDepth,top;
    /** True when the top face opens it as well as the front. */
    public final boolean fromTop;
    public final SoundEvent open,close;
    public final float pitch;
    LootBoxKind(int width,int height,double halfWidth,double halfDepth,double top,boolean fromTop,SoundEvent open,SoundEvent close,float pitch) {
        this.width=width;this.height=height;this.halfWidth=halfWidth;this.halfDepth=halfDepth;this.top=top;
        this.fromTop=fromTop;this.open=open;this.close=close;this.pitch=pitch;
    }
}
