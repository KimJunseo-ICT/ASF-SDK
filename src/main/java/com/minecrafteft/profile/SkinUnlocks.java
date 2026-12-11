package com.minecrafteft.profile;

import com.minecrafteft.MinecraftEFTMod;
import com.minecrafteft.inventory.DogtagItem;
import com.minecrafteft.phone.PhoneItem;
import com.minecrafteft.registry.ModContent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.*;

/**
 * Dogtag and phone looks a player may wear (unlocks): an invisible per-player holding kept in the profile row
 * ({@link ProfileData}, synced to the owner), so missions and traders can grant looks later. Creative players can
 * wear any look and tick which ones survival may use; the basic dogtag and the tactical phone are always unlocked.
 * The chosen look is what the player is issued again (dogtag on respawn, phone when the slot is empty).
 * <p>
 * Row layout: {@code Skins: {Dogtag: [ids], Phone: [ids]}}, {@code SkinSelected: {Dogtag: id, Phone: id}}.
 */
public final class SkinUnlocks {
    public enum Kind {
        DOGTAG("Dogtag"),PHONE("Phone");
        public final String key;
        Kind(String key) { this.key=key; }
        public boolean accepts(Item item) { return this==DOGTAG?item instanceof DogtagItem:item instanceof PhoneItem; }
        /** Always unlocked, issued when nothing else is chosen. */
        public Item base() { return this==DOGTAG?ModContent.DOGTAG.get():ModContent.TACTICAL_PHONE.get(); }
    }
    private SkinUnlocks() { }

    private static final Map<Kind,List<Item>> ALL=new java.util.concurrent.ConcurrentHashMap<>();
    /** Every look of the kind in this mod, in registration order (the registry is frozen once loaded). */
    public static List<Item> all(Kind kind) { return ALL.computeIfAbsent(kind,SkinUnlocks::scan); }
    private static List<Item> scan(Kind kind) {
        var out=new ArrayList<Item>();
        for(var entry:ForgeRegistries.ITEMS.getEntries())
            if(entry.getKey().location().getNamespace().equals(MinecraftEFTMod.MOD_ID) && kind.accepts(entry.getValue())) out.add(entry.getValue());
        out.sort(Comparator.comparingInt(BuiltInRegistries.ITEM::getId));
        return List.copyOf(out);
    }
    public static boolean unlocked(CompoundTag row,Kind kind,Item item) {
        if(item==kind.base()) return true;
        String id=id(item);
        var list=row.getCompound("Skins").getList(kind.key,Tag.TAG_STRING);
        for(int i=0;i<list.size();i++) if(list.getString(i).equals(id)) return true;
        return false;
    }
    /** Grants or revokes a look (the base look stays). */
    public static void set(CompoundTag row,Kind kind,Item item,boolean unlocked) {
        if(item==kind.base()) return;
        var skins=row.getCompound("Skins");var list=skins.getList(kind.key,Tag.TAG_STRING);String id=id(item);
        for(int i=list.size()-1;i>=0;i--) if(list.getString(i).equals(id)) list.remove(i);
        if(unlocked) list.add(StringTag.valueOf(id));
        skins.put(kind.key,list);row.put("Skins",skins);
    }
    /** The chosen look, the base look when none (or an unknown one) is stored. */
    public static Item selected(CompoundTag row,Kind kind) {
        var id=ResourceLocation.tryParse(row.getCompound("SkinSelected").getString(kind.key));
        Item item=id==null?null:ForgeRegistries.ITEMS.getValue(id);
        return item!=null && kind.accepts(item)?item:kind.base();
    }
    public static void select(CompoundTag row,Kind kind,Item item) {
        var selected=row.getCompound("SkinSelected");selected.putString(kind.key,id(item));row.put("SkinSelected",selected);
    }
    /** The look to issue: the chosen one, or the base look when a survival player no longer holds it. */
    public static Item issue(ServerPlayer player,Kind kind) {
        var row=ProfileData.get(player).player(player);Item item=selected(row,kind);
        return player.isCreative() || unlocked(row,kind,item)?item:kind.base();
    }
    private static String id(Item item) { var key=ForgeRegistries.ITEMS.getKey(item);return key==null?"":key.toString(); }
}
