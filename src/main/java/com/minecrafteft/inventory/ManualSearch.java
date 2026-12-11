package com.minecrafteft.inventory;

import com.minecrafteft.MinecraftEFTMod;
import com.minecrafteft.corpse.CorpseMenu;
import com.minecrafteft.farming.SupplyCrateMenu;
import com.minecrafteft.stash.StashMenu;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** A search belongs to one viewer of one open menu. Contents and discoveries belong to the container. */
@Mod.EventBusSubscriber(modid=MinecraftEFTMod.MOD_ID)
public final class ManualSearch implements ContainerData {
    public static final int OWN=1, POCKETS=2, BAG=3, BUTTON=80, DURATION=40;
    private final Player player;
    private int region,cell=-1,ticks;
    private AbstractContainerMenu menu;
    private ItemStack host=ItemStack.EMPTY;

    ManualSearch(Player player) {this.player=player;}
    public int region() {return region;}
    public int cell() {return cell;}
    public int ticks() {return ticks;}
    @Override public int getCount() {return 3;}
    @Override public int get(int i) {return i==0?region:i==1?cell:ticks;}
    @Override public void set(int i,int value) {if(i==0) region=value;else if(i==1) cell=value;else ticks=value;}

    public boolean mayStart(int area) {
        if(region!=0) return false;
        var view=player.containerMenu;
        if(view instanceof SupplyCrateMenu crate && crate.automaticSearchActive()) return false;
        return !(view instanceof CorpseMenu corpse) || area==OWN || !corpse.searchOccupied(area);
    }
    private EquipmentGrid grid(AbstractContainerMenu view,int area) {
        if(area==OWN) return LoadoutState.of(player).backpack;
        return area==BAG && view instanceof CorpseMenu c?c.loot.bag:null;
    }
    private int next(AbstractContainerMenu view,int area) {
        if(area==POCKETS && view instanceof CorpseMenu c) return c.loot.nextPocket();
        var grid=grid(view,area);
        return grid==null?-1:grid.nextHidden();
    }
    public boolean isCurrent() {return region!=0 && valid();}
    private boolean valid() {
        if(menu==null || player.containerMenu!=menu || !menu.stillValid(player)) return false;
        var grid=grid(menu,region);
        return grid==null || grid.equipment()==host;
    }
    private void stop() {
        if(menu instanceof CorpseMenu c && region!=OWN && c.body!=null && c.body.searchers[region]==this)
            c.body.searchers[region]=null;
        menu=null;host=ItemStack.EMPTY;region=0;cell=-1;ticks=0;
    }
    public boolean toggle(AbstractContainerMenu view,int area) {
        if(player.level().isClientSide || player.containerMenu!=view || !view.stillValid(player)) return false;
        if(region!=0) {
            if(valid()) { if(region!=area) return false;stop();return true; }
            stop();
        }
        if(!mayStart(area)) return false;
        int target=next(view,area);
        if(target<0) return false;
        if(area!=OWN && view instanceof CorpseMenu c) {
            var previous=c.body.searchers[area];
            if(previous!=null && previous.valid()) return false;
            if(previous!=null) previous.stop();
            c.body.searchers[area]=this;
        }
        region=area;menu=view;cell=target;ticks=0;
        var grid=grid(view,area);host=grid==null?ItemStack.EMPTY:grid.equipment();
        return true;
    }
    private void advance() {
        if(region==0) return;
        if(!valid()) {stop();return;}
        int target=next(menu,region);
        if(target<0) {stop();return;}
        if(target!=cell) {cell=target;ticks=0;}
        if(++ticks<DURATION) return;
        if(region==POCKETS) ((CorpseMenu)menu).loot.revealPocket(cell);
        else grid(menu,region).reveal(cell);
        ticks=0;cell=next(menu,region);
        if(cell<0) stop();
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e) {
        if(e.phase!=TickEvent.Phase.END || e.player.level().isClientSide) return;
        var view=e.player.containerMenu;
        if(view instanceof LoadoutMenu m) m.loadout.search.advance();
        else if(view instanceof PortableBackpackMenu m) m.loadout.search.advance();
        else if(view instanceof StashMenu m) m.loadout.search.advance();
        else if(view instanceof SupplyCrateMenu m) m.loadout.search.advance();
    }
    public void closed() {if(region!=0) stop();}
}
