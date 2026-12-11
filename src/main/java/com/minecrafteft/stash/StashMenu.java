package com.minecrafteft.stash;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.DefaultAssets;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.minecrafteft.registry.ModContent;
import com.minecrafteft.inventory.DayPackItem;
import com.minecrafteft.inventory.StorageEquipment;
import com.minecrafteft.inventory.EquipmentGrid;
import net.minecraftforge.items.IItemHandlerModifiable;

import java.util.Map;
import java.util.ArrayList;
import java.util.Arrays;
import net.minecraft.network.chat.Component;

public final class StashMenu extends AbstractContainerMenu {
    public static final int ROTATE_CARRIED_BUTTON = 0;
    private static final String ROTATED_TAG = "MinecraftEFTStashRotated";
    public static final int VIEW_ROWS = 13;
    // A rotated gun can be up to 8 cells tall; include all possible anchors above the view.
    public static final int CONTEXT_ROWS = 9;
    public static final int STASH_X = 408;
    public static final int GRID_Y = 46;
    public static final int PLAYER_X = 16;
    public static final int PLAYER_Y = 46;

    private static final Footprint ONE_CELL = new Footprint(1, 1);
    private static final Map<String, Footprint> TACZ_GUN_FOOTPRINTS = Map.ofEntries(
            Map.entry("tacz:taurus943", ONE_CELL),
            Map.entry("tacz:glock_17", new Footprint(2, 1)),
            Map.entry("tacz:cz75", new Footprint(2, 1)),
            Map.entry("tacz:p320", new Footprint(2, 1)),
            Map.entry("tacz:m1911", new Footprint(2, 1)),
            Map.entry("tacz:b93r", new Footprint(2, 1)),
            Map.entry("tacz:tec_9", new Footprint(2, 1)),
            Map.entry("tacz:m9a4", new Footprint(2, 1)),
            Map.entry("tacz:hk_mk23", new Footprint(2, 1)),
            Map.entry("tacz:rhino357", new Footprint(2, 1)),
            Map.entry("tacz:timeless50", new Footprint(2, 1)),
            Map.entry("tacz:deagle", new Footprint(2, 1)),
            Map.entry("tacz:deagle_golden", new Footprint(2, 1)),
            Map.entry("tacz:taurus500", new Footprint(3, 1)),
            Map.entry("tacz:lonetrail", new Footprint(3, 1)),
            Map.entry("tacz:uzi", new Footprint(2, 1)),
            Map.entry("tacz:hk_mp7a1", new Footprint(2, 1)),
            Map.entry("tacz:hk_mp5a5", new Footprint(2, 2)),
            Map.entry("tacz:ump45", new Footprint(3, 2)),
            Map.entry("tacz:vector45", new Footprint(2, 2)),
            Map.entry("tacz:p90", new Footprint(3, 2)),

            // Shotguns, rifles and heavy weapons (width x height in stash cells).
            Map.entry("tacz:db_short", new Footprint(2, 1)),
            Map.entry("tacz:m320", new Footprint(3, 2)),
            Map.entry("tacz:spas_12", new Footprint(4, 1)),
            Map.entry("tacz:m1866", new Footprint(4, 1)),

            Map.entry("tacz:db_long", new Footprint(5, 1)),
            Map.entry("tacz:m870", new Footprint(5, 1)),
            Map.entry("tacz:m1897", new Footprint(5, 1)),
            Map.entry("tacz:m1014", new Footprint(5, 1)),
            Map.entry("tacz:sks_tactical", new Footprint(5, 1)),
            Map.entry("tacz:scar_mk20", new Footprint(5, 1)),
            Map.entry("tacz:mk14", new Footprint(5, 1)),
            Map.entry("tacz:spr15hb", new Footprint(5, 1)),
            Map.entry("tacz:m700", new Footprint(5, 1)),

            Map.entry("tacz:aa12", new Footprint(4, 2)),
            Map.entry("tacz:ak47", new Footprint(4, 2)),
            Map.entry("tacz:m4a1", new Footprint(4, 2)),
            Map.entry("tacz:scar_h", new Footprint(4, 2)),
            Map.entry("tacz:scar_l", new Footprint(4, 2)),
            Map.entry("tacz:hk416d", new Footprint(4, 2)),
            Map.entry("tacz:aug", new Footprint(4, 2)),
            Map.entry("tacz:qbz_95", new Footprint(4, 2)),
            Map.entry("tacz:g36k", new Footprint(4, 2)),
            Map.entry("tacz:qbz_191", new Footprint(4, 2)),
            Map.entry("tacz:mcx_spear_lt", new Footprint(4, 2)),
            Map.entry("tacz:qr_24", new Footprint(4, 2)),
            Map.entry("tacz:mk18", new Footprint(4, 2)),
            Map.entry("tacz:urgi", new Footprint(4, 2)),

            Map.entry("tacz:hk_g3", new Footprint(5, 2)),
            Map.entry("tacz:m16a1", new Footprint(5, 2)),
            Map.entry("tacz:m16a4", new Footprint(5, 2)),
            Map.entry("tacz:type_81", new Footprint(5, 2)),
            Map.entry("tacz:fn_fal", new Footprint(5, 2)),
            Map.entry("tacz:hcar", new Footprint(5, 2)),
            Map.entry("tacz:ak74m", new Footprint(5, 2)),
            Map.entry("tacz:ak12", new Footprint(5, 2)),
            Map.entry("tacz:fn_evolys", new Footprint(5, 2)),

            Map.entry("tacz:ai_awp", new Footprint(6, 1)),
            Map.entry("tacz:springfield1873", new Footprint(6, 1)),
            Map.entry("tacz:kar98", new Footprint(6, 1)),
            Map.entry("tacz:svd", new Footprint(6, 1)),
            Map.entry("tacz:mrad", new Footprint(6, 1)),

            Map.entry("tacz:m249", new Footprint(6, 2)),
            Map.entry("tacz:rpk", new Footprint(6, 2)),
            Map.entry("tacz:pkm", new Footprint(6, 2)),

            Map.entry("tacz:m95", new Footprint(7, 2)),
            Map.entry("tacz:m107", new Footprint(7, 2)),
            Map.entry("tacz:hm50b", new Footprint(7, 2)),
            Map.entry("tacz:rpg7", new Footprint(7, 2)),
            Map.entry("tacz:minigun", new Footprint(7, 3))
    );

    private final IItemHandler stashItems;
    private final int stashSlots;
    private final int rows;
    private final int visibleRows;
    private final int visibleSlots;
    private final StashViewportHandler viewport;
    private final StashViewportHandler contextViewport;
    private final java.util.List<StashSlot> displaySlots = new ArrayList<>();
    private final StashSavedData.StashRecord record;
    private int scrollRow;
    private final boolean clientView;
    private boolean caseOnly;
    private com.minecrafteft.block.WeaponCaseBlockEntity caseEntity;
    /** At most this many popup windows; opening one more closes the oldest. */
    public static final int MAX_WINDOWS = 10;
    private final CaseWindow[] windows = new CaseWindow[MAX_WINDOWS];
    private int popupSlotStart;
    private int windowSeq;
    /** Window that shift-clicked items go into (the client's top window). */
    private int focusedWindow = -1;
    /** One shared grid per backpack path, so nested windows and their parents never hold stale copies. */
    private final java.util.Map<String, EquipmentGrid> grids = new java.util.HashMap<>();
    private final Player owner;
    private net.minecraft.core.BlockPos viewedAnchor;
    private net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> viewedDimension;
    public final com.minecrafteft.inventory.LoadoutSlots loadout;
    /** Client: total 마인 lying in the stash grid, synced as two 16-bit halves (data slots travel as shorts). */
    private int stashMoneyLow,stashMoneyHigh;

    /** Client constructor called by Forge after receiving the server's menu packet. */
    public StashMenu(int containerId, Inventory playerInventory, FriendlyByteBuf data) {
        this(containerId, playerInventory, new ItemStackHandler(StashTier.FOUR.slots()), data.readInt(), null);
        caseOnly = data.readBoolean();
    }

    public StashMenu(int id, Inventory inventory, com.minecrafteft.block.WeaponCaseBlockEntity entity) {
        this(id, inventory, entity.inventory(), entity.inventory().getSlots(), null);
        caseOnly = true;
        caseEntity = entity;
    }

    /** Server constructor uses the inventory stored in overworld SavedData. */
    public StashMenu(int containerId, Inventory playerInventory, StashSavedData.StashRecord record) {
        this(containerId, playerInventory, record.items(), record.tier().slots(), record);
    }

    private StashMenu(int containerId, Inventory playerInventory, IItemHandler items,
                      int stashSlots, StashSavedData.StashRecord record) {
        super(ModContent.STASH_MENU.get(), containerId);
        var equipmentState=com.minecrafteft.inventory.LoadoutState.of(playerInventory.player);
        if(equipmentState.meleeHost>=0) {
            equipmentState.restoreMelee(playerInventory.player);
            if(playerInventory.player instanceof ServerPlayer serverPlayer) com.minecrafteft.inventory.LoadoutEvents.sync(serverPlayer);
        }
        this.stashItems = items;
        this.stashSlots = Math.max(10, Math.min(StashTier.FOUR.slots(), stashSlots));
        this.rows = this.stashSlots / 10;
        this.visibleRows = Math.min(VIEW_ROWS, rows);
        this.visibleSlots = visibleRows * 10;
        this.record = record;
        this.clientView = playerInventory.player.level().isClientSide;
        this.owner = playerInventory.player;
        if (record != null && record.anchorPos() != null && record.anchorDimension() != null) {
            viewedAnchor = record.anchorPos().immutable();
            viewedDimension = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION,
                    ResourceLocation.parse(record.anchorDimension()));
        }
        if (record != null && !reflowChangedFootprints()) {
            playerInventory.player.sendSystemMessage(
                    Component.translatable("message.minecrafteft.stash_resize_full"));
        }
        this.viewport = new StashViewportHandler(stashItems, this, visibleRows);
        this.contextViewport = new StashViewportHandler(stashItems, this, CONTEXT_ROWS);
        this.contextViewport.setFirstRow(-CONTEXT_ROWS);

        for (int row = 0; row < visibleRows; row++) {
            for (int column = 0; column < 10; column++) {
                int index = row * 10 + column;
                StashSlot slot = new StashSlot(this, viewport, index, STASH_X + column * 18, GRID_Y + row * 18);
                addSlot(slot);
                displaySlots.add(slot);
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(playerInventory, column + row * 9 + 9,-10000,-10000) {
                    @Override public boolean isActive() { return false; }
                    @Override public boolean mayPlace(ItemStack stack) { return false; }
                    @Override public boolean mayPickup(Player player) { return false; }
                });
            }
        }
        var hotbar=new java.util.ArrayList<Slot>();
        for (int column = 0; column < 9; column++) hotbar.add(addSlot(com.minecrafteft.inventory.LoadoutSlots.hotbar(playerInventory,column)));
        // Keep player slot indexes stable. These extra menu slots synchronize off-screen
        // anchors, and can be picked up only when their footprint overlaps the visible view.
        for (int row = 0; row < CONTEXT_ROWS; row++) {
            for (int column = 0; column < 10; column++) {
                int index = row * 10 + column;
                int viewSlot = index - CONTEXT_ROWS * 10;
                StashSlot slot = new StashSlot(this, contextViewport, index, STASH_X + column * 18,
                        GRID_Y + (row - CONTEXT_ROWS) * 18, viewSlot);
                addSlot(slot);
                displaySlots.add(slot);
            }
        }
        popupSlotStart = slots.size();
        for (int id = 0; id < MAX_WINDOWS; id++) {
            var window = windows[id] = new CaseWindow(this, id);
            window.slotStart = slots.size();
            for (int index = 0; index < CaseWindow.SLOTS; index++) addSlot(new CasePopupSlot(this, window, index));
        }
        loadout=new com.minecrafteft.inventory.LoadoutSlots(playerInventory,this::addSlot,hotbar);
        addDataSlots(loadout.search);
        addDataSlot(new net.minecraft.world.inventory.DataSlot() {
            @Override public int get() { return clientView ? stashMoneyLow : countStashMoney() & 0xFFFF; }
            @Override public void set(int value) { stashMoneyLow = value & 0xFFFF; }
        });
        addDataSlot(new net.minecraft.world.inventory.DataSlot() {
            @Override public int get() { return clientView ? stashMoneyHigh : countStashMoney() >>> 16 & 0xFFFF; }
            @Override public void set(int value) { stashMoneyHigh = value & 0xFFFF; }
        });
    }

    /** Server: 마인 in the stash grid itself (not on the player). */
    private int countStashMoney() {
        if(caseOnly) return 0;
        long total=0;
        for(int i=0;i<stashSlots;i++) total+=com.minecrafteft.economy.MoneyItem.amount(stashItems.getStackInSlot(i));
        return (int)Math.min(Integer.MAX_VALUE,total);
    }
    public long stashMoney() { return (stashMoneyLow&0xFFFFL)|((stashMoneyHigh&0xFFFFL)<<16); }

    public int rows() { return rows; }
    public int visibleRows() { return visibleRows; }
    public int visibleSlots() { return visibleSlots; }
    public int scrollRow() { return scrollRow; }
    public int maxScrollRow() { return Math.max(0, rows - visibleRows); }
    public int storageIndexForViewSlot(int viewSlot) { return scrollRow * 10 + viewSlot; }
    public boolean isStashSlot(Slot slot) { return slot instanceof StashSlot; }
    public ItemStack stashStackAtStorageIndex(int index) {
        return index < 0 || index >= stashSlots ? ItemStack.EMPTY : stashItems.getStackInSlot(index);
    }
    public java.util.List<StashSlot> stashDisplaySlots() { return java.util.Collections.unmodifiableList(displaySlots); }
    public boolean isClientView() { return clientView; }
    public boolean isCaseOnly() { return caseOnly; }
    public boolean isCaseOpen() { return !openWindows().isEmpty(); }
    public java.util.List<CaseWindow> openWindows() {
        var open = new ArrayList<CaseWindow>();
        for (var window : windows) if (window.open) open.add(window);
        return open;
    }
    public CaseWindow window(int id) { return id >= 0 && id < MAX_WINDOWS ? windows[id] : null; }
    public CaseWindow windowFor(int root, int[] path) {
        for (var window : windows) if (window.targets(root, path)) return window;
        return null;
    }
    /** The stash item itself is open in a window (drawn with its opened look). */
    public boolean isOpenCaseStorageIndex(int index) { return windowFor(index, new int[0]) != null; }
    /** A stash item cannot move while it, or a backpack packed inside it, is open. */
    public boolean isLockedStorageIndex(int index) {
        for (var window : windows) if (window.open && window.root == index) return true;
        return false;
    }
    public boolean isInteractiveCaseSlot(Slot slot) {
        return slot instanceof CasePopupSlot popup && slots.get(slot.index) == slot && popup.interactive();
    }

    /** Backpack contents at {@code path[0..depth)} under a stash index or the worn backpack. */
    EquipmentGrid grid(int root, int[] path, int depth) {
        var key = new StringBuilder().append(root);
        for (int i = 0; i < depth; i++) key.append('/').append(path[i]);
        var grid = grids.get(key.toString());
        if (grid != null) return grid;
        if (depth == 0) {
            grid = root == CaseWindow.LOADOUT_ROOT ? com.minecrafteft.inventory.LoadoutState.of(owner).backpack
                    : new EquipmentGrid(() -> stashStackAtStorageIndex(root), () -> {
                        if (!clientView) ((IItemHandlerModifiable) stashItems).setStackInSlot(root, stashItems.getStackInSlot(root));
                    });
        } else {
            var parent = grid(root, path, depth - 1);
            int cell = path[depth - 1];
            grid = new EquipmentGrid(() -> parent.getStackInSlot(cell), parent::flush);
        }
        grids.put(key.toString(), grid);
        return grid;
    }

    /** Whatever now lies where the window's item was opened from. */
    private ItemStack resolveHost(int root, int[] path) {
        if (path.length == 0) return root == CaseWindow.LOADOUT_ROOT ? ItemStack.EMPTY : stashStackAtStorageIndex(root);
        return grid(root, path, path.length - 1).getStackInSlot(path[path.length - 1]);
    }

    private static boolean isBag(ItemStack stack) {
        return stack.getItem() instanceof DayPackItem || stack.getItem() instanceof com.minecrafteft.inventory.SecureContainerItem;
    }

    /** Server: handle a {@link CaseWindowActionPacket}. */
    void windowAction(int action, int source, int index) {
        if (clientView) return;
        switch (action) {
            case CaseWindowActionPacket.OPEN -> openWindow(source, index);
            case CaseWindowActionPacket.CLOSE -> { var window = window(source); if (window != null && window.open) closeWindow(window); }
            case CaseWindowActionPacket.FOCUS -> { var window = window(source); if (window != null && window.open) focusedWindow = source; }
            default -> { }
        }
        syncWindows();
        broadcastChanges();
    }

    private void openWindow(int source, int index) {
        if (caseOnly) return;
        int root;
        int[] path;
        ItemStack host;
        if (source == CaseWindowActionPacket.FROM_STASH) {
            if (index < 0 || index >= stashSlots) return;
            host = stashStackAtStorageIndex(index);
            int row = index / 10;
            if (!isOpenable(host) || row >= scrollRow + visibleRows || row + footprintHeight(host) <= scrollRow) return;
            root = index;
            path = new int[0];
        } else {
            // A backpack packed in the worn backpack or in an open backpack window.
            int[] base;
            if (source == CaseWindow.LOADOUT_ROOT) { root = CaseWindow.LOADOUT_ROOT; base = new int[0]; }
            else {
                var parent = window(source);
                if (parent == null || !parent.isBackpack()) return;
                root = parent.root;
                base = parent.path;
            }
            if (base.length >= 32) return;
            path = java.util.Arrays.copyOf(base, base.length + 1);
            path[base.length] = index;
            if (index < 0 || index >= grid(root, base, base.length).size().cells()) return;
            host = resolveHost(root, path);
            if (!(host.getItem() instanceof DayPackItem)) return;
        }
        var existing = windowFor(root, path);
        if (existing != null) { focusedWindow = existing.id; return; }
        CaseWindow window = null;
        for (var candidate : windows) if (!candidate.open) { window = candidate; break; }
        if (window == null) {
            window = windows[0];
            for (var candidate : windows) if (candidate.seq < window.seq) window = candidate;
            closeWindow(window);
        }
        window.open = true;
        window.seq = ++windowSeq;
        window.root = root;
        window.path = path;
        window.host = host;
        window.bag = isBag(host);
        if (window.bag) {
            var size = StorageEquipment.size(host);
            window.bagColumns = size.width();
            window.bagRows = size.height();
        } else {
            window.kind = com.minecrafteft.block.WeaponCaseKind.of(host);
            var opened = window;
            window.caseInventory = new WeaponCaseInventory(window.kind.rows(), () -> {
                if (opened.caseInventory == null || !windowValid(opened)) return;
                opened.host.getOrCreateTag().put(WeaponCaseInventory.CONTENTS, opened.caseInventory.write());
                ((IItemHandlerModifiable) stashItems).setStackInSlot(opened.root, opened.host);
            });
            window.caseInventory.readItem(host);
        }
        focusedWindow = window.id;
    }

    private boolean windowValid(CaseWindow window) {
        return window.open && resolveHost(window.root, window.path) == window.host && isOpenable(window.host);
    }

    private void closeWindow(CaseWindow window) {
        persist(window);
        window.clear();
        if (focusedWindow == window.id) {
            focusedWindow = -1;
            int newest = 0;
            for (var other : windows) if (other.open && other.seq > newest) { newest = other.seq; focusedWindow = other.id; }
        }
    }

    /** Flat window list for {@link CaseWindowSyncPacket}: focus, then per window open, seq, root, bag, w, h, kind, path. */
    int[] windowState() {
        var out = new java.util.ArrayList<Integer>();
        out.add(focusedWindow);
        for (var window : windows) {
            out.add(window.open ? 1 : 0);
            if (!window.open) continue;
            out.add(window.seq);
            out.add(window.root);
            out.add(window.bag ? 1 : 0);
            out.add(window.bagColumns);
            out.add(window.bagRows);
            out.add(window.kind.ordinal());
            out.add(window.path.length);
            for (int cell : window.path) out.add(cell);
        }
        return out.stream().mapToInt(Integer::intValue).toArray();
    }

    /** Client: take the server's window list. */
    public void applyWindowState(int[] state) {
        if (!clientView || state.length == 0) return;
        int at = 0;
        focusedWindow = state[at++];
        for (var window : windows) {
            if (at >= state.length) break;
            boolean open = state[at++] != 0;
            if (!open) { window.clear(); continue; }
            window.open = true;
            window.seq = state[at++];
            window.root = state[at++];
            window.bag = state[at++] != 0;
            window.bagColumns = state[at++];
            window.bagRows = state[at++];
            int kind = state[at++];
            var kinds = com.minecrafteft.block.WeaponCaseKind.values();
            window.kind = kind >= 0 && kind < kinds.length ? kinds[kind] : com.minecrafteft.block.WeaponCaseKind.LARGE;
            int[] path = new int[Math.max(0, Math.min(32, state[at++]))];
            for (int i = 0; i < path.length; i++) path[i] = state[at++];
            window.path = path;
        }
    }

    public int focusedWindow() { return focusedWindow; }
    /** Client: mirror a focus change at once, so shift-click prediction targets the same window as the server. */
    public void focusWindow(int id) { if (window(id) != null && window(id).open) focusedWindow = id; }

    private void syncWindows() {
        if (!clientView && owner instanceof ServerPlayer player)
            com.minecrafteft.network.ModNetwork.CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player),
                    new CaseWindowSyncPacket(containerId, windowState()));
    }

    @Override public void broadcastChanges() {
        boolean changed = false;
        for (var window : windows) {
            if (!window.open) continue;
            persist(window);
            if (!clientView && !windowValid(window)) { closeWindow(window); changed = true; }
        }
        if (changed) syncWindows();
        super.broadcastChanges();
    }

    private void persist(CaseWindow window) {
        if (clientView || !window.open || !windowValid(window)) return;
        if (window.bag) {
            window.bagGrid().flush();
            return;
        }
        if (window.caseInventory == null) return;
        var contents = window.caseInventory.write();
        if (!contents.equals(window.host.getOrCreateTag().getCompound(WeaponCaseInventory.CONTENTS))) {
            window.host.getOrCreateTag().put(WeaponCaseInventory.CONTENTS, contents);
            ((IItemHandlerModifiable) stashItems).setStackInSlot(window.root, window.host);
        }
    }

    /** Preserve valid anchors; relocate overlaps caused by updated size/attachment rules.
     * Commit only a complete plan, so a full stash can never lose an item. */
    private boolean reflowChangedFootprints() {
        ItemStack[] planned = new ItemStack[stashSlots];
        Arrays.fill(planned, ItemStack.EMPTY);
        boolean[] occupied = new boolean[stashSlots];
        var displaced = new ArrayList<ItemStack>();
        for (int index = 0; index < stashSlots; index++) {
            ItemStack stack = stashItems.getStackInSlot(index);
            if (stack.isEmpty()) continue;
            if (fitsLayout(occupied, index, stack)) {
                reserveLayout(occupied, index, stack);
                planned[index] = stack;
            } else {
                displaced.add(stack);
            }
        }
        if (displaced.isEmpty()) return true;
        for (ItemStack stack : displaced) {
            boolean placed = false;
            for (int index = 0; index < stashSlots; index++) {
                if (!fitsLayout(occupied, index, stack)) continue;
                reserveLayout(occupied, index, stack);
                planned[index] = stack;
                placed = true;
                break;
            }
            if (!placed) return false;
        }
        for (int index = 0; index < stashSlots; index++) record.items().setStackInSlot(index, ItemStack.EMPTY);
        for (int index = 0; index < stashSlots; index++) record.items().setStackInSlot(index, planned[index]);
        return true;
    }

    private boolean fitsLayout(boolean[] occupied, int anchor, ItemStack stack) {
        int width = footprintWidth(stack);
        int height = footprintHeight(stack);
        if (anchor % 10 + width > 10 || anchor / 10 + height > rows) return false;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (occupied[anchor + y * 10 + x]) return false;
            }
        }
        return true;
    }

    private void reserveLayout(boolean[] occupied, int anchor, ItemStack stack) {
        for (int y = 0; y < footprintHeight(stack); y++) {
            for (int x = 0; x < footprintWidth(stack); x++) occupied[anchor + y * 10 + x] = true;
        }
    }

    public void setScrollRow(int row) {
        int nextRow = Math.max(0, Math.min(maxScrollRow(), row));
        if (nextRow == scrollRow) return;
        if (clientView) {
            for (int slot = 0; slot < stashItems.getSlots(); slot++) {
                int count = stashItems.getStackInSlot(slot).getCount();
                if (count > 0) stashItems.extractItem(slot, count, false);
            }
        }
        scrollRow = nextRow;
        viewport.setFirstRow(scrollRow);
        contextViewport.setFirstRow(scrollRow - CONTEXT_ROWS);
    }

    public boolean canPlaceAt(int targetIndex, ItemStack stack) {
        if (stack.isEmpty() || targetIndex < 0 || targetIndex >= stashSlots) return false;
        if (isLockedStorageIndex(targetIndex) || (caseOnly && !WeaponCaseInventory.accepts(stack))) return false;
        int width = footprintWidth(stack);
        int height = footprintHeight(stack);
        int targetX = targetIndex % 10;
        int targetY = targetIndex / 10;
        if (targetX + width > 10 || targetY + height > rows) return false;

        for (int otherIndex = 0; otherIndex < stashSlots; otherIndex++) {
            if (otherIndex == targetIndex) continue;
            ItemStack other = stashItems.getStackInSlot(otherIndex);
            if (other.isEmpty()) continue;
            int otherX = otherIndex % 10;
            int otherY = otherIndex / 10;
            if (rectanglesOverlap(targetX, targetY, width, height,
                    otherX, otherY, footprintWidth(other), footprintHeight(other))) return false;
        }
        return true;
    }

    public boolean isReservedStorageIndex(int index) {
        if (index < 0 || index >= stashSlots) return true;
        int x = index % 10;
        int y = index / 10;
        for (int anchor = 0; anchor < stashSlots; anchor++) {
            if (anchor == index) continue;
            ItemStack stack = stashItems.getStackInSlot(anchor);
            if (stack.isEmpty()) continue;
            int anchorX = anchor % 10;
            int anchorY = anchor / 10;
            if (x >= anchorX && x < anchorX + footprintWidth(stack)
                    && y >= anchorY && y < anchorY + footprintHeight(stack)) return true;
        }
        return false;
    }

    public static int footprintWidth(ItemStack stack) {
        Footprint size = footprint(stack);
        return isRotated(stack) ? size.height() : size.width();
    }

    public static int footprintHeight(ItemStack stack) {
        Footprint size = footprint(stack);
        return isRotated(stack) ? size.width() : size.height();
    }

    public static boolean isRotated(ItemStack stack) {
        return isGridItem(stack) && stack.hasTag() && stack.getTag().getBoolean(ROTATED_TAG);
    }

    public static ItemStack rotatedCopy(ItemStack stack) {
        ItemStack rotated = stack.copy();
        if (isRotated(rotated)) rotated.removeTagKey(ROTATED_TAG);
        else rotated.getOrCreateTag().putBoolean(ROTATED_TAG, true);
        return rotated;
    }

    /** Contents of the backpack/secure container in a stash cell or an open window cell, or null. */
    private EquipmentGrid bagUnder(Slot slot) {
        if (caseOnly || slot == null || !isBag(slot.getItem())) return null;
        if (slot instanceof StashSlot stash) {
            int index = storageIndexForViewSlot(stash.viewSlot());
            int row = index / 10;
            if (index < 0 || index >= stashSlots || row >= scrollRow + visibleRows
                    || row + footprintHeight(slot.getItem()) <= scrollRow) return null;
            return grid(index, new int[0], 0);
        }
        if (slot instanceof CasePopupSlot popup && popup.interactive() && popup.window.isBackpack()) {
            var window = popup.window;
            int[] path = java.util.Arrays.copyOf(window.path, window.path.length + 1);
            path[window.path.length] = popup.getSlotIndex();
            return grid(window.root, path, path.length);
        }
        return null;
    }
    /** The held item may go into the bag in this slot (whether or not it has room). */
    public boolean bagAccepts(Slot slot, ItemStack carried) {
        var bag = bagUnder(slot);
        return bag != null && slot.getItem() != carried && EquipmentGrid.accepts(bag.equipment(), carried);
    }
    /** Room for the held item somewhere in the bag, as is or turned (R). */
    public boolean bagFits(Slot slot, ItemStack carried) {
        var bag = bagUnder(slot);
        if (bag == null || !EquipmentGrid.accepts(bag.equipment(), carried)) return false;
        int cells = bag.size().cells();
        for (int i = 0; i < cells; i++) if (bag.canPlace(i, carried)) return true;
        if (!isGridItem(carried)) return false;
        ItemStack turned = rotatedCopy(carried);
        for (int i = 0; i < cells; i++) if (bag.canPlace(i, turned)) return true;
        return false;
    }

    @Override public void clicked(int slotId, int button, ClickType type, Player player) {
        if(com.minecrafteft.inventory.LoadoutSlots.blockedClick(this,slotId,button,type,player)) return;
        // Like a gun onto a weapon case: a held item clicked onto a backpack goes inside it, never swaps with it.
        if (!caseOnly && type == ClickType.PICKUP && button == 0 && !getCarried().isEmpty()
                && slotId >= 0 && slotId < slots.size() && bagAccepts(slots.get(slotId), getCarried())) {
            if (!clientView) {
                ItemStack carried = getCarried();
                ItemStack rest = bagUnder(slots.get(slotId)).insert(carried.copy());
                if (rest.getCount() != carried.getCount()) setCarried(rest);
            }
            return;
        }
        if (!caseOnly && type == ClickType.PICKUP && button == 0 && isTaczGun(getCarried())
                && slotId >= 0 && slotId < slots.size() && slots.get(slotId) instanceof StashSlot slot) {
            int index = storageIndexForViewSlot(slot.viewSlot());
            ItemStack host = stashStackAtStorageIndex(index);
            int row = index / 10;
            if (isWeaponCase(host) && row < scrollRow + visibleRows
                    && row + footprintHeight(host) > scrollRow) {
                // The server owns both inventories. Even a full case consumes this
                // click, so failure never swaps the gun with the case itself.
                if (!clientView) storeCarriedInCase(index, host);
                return;
            }
        }
        super.clicked(slotId, button, type, player);
    }

    private void storeCarriedInCase(int index, ItemStack host) {
        var window = windowFor(index, new int[0]);
        boolean opened = window != null && !window.bag && windowValid(window);
        WeaponCaseInventory inventory;
        if (opened) inventory = window.caseInventory;
        else {
            inventory = new WeaponCaseInventory(com.minecrafteft.block.WeaponCaseKind.of(host).rows(), () -> { });
            inventory.readItem(host);
        }
        ItemStack carried = getCarried();
        ItemStack remainder = inventory.insertFirstFit(carried);
        if (remainder.getCount() == carried.getCount()) return;
        // Use the live open inventory when applicable; otherwise persisting the
        // stale popup later could overwrite the newly inserted gun.
        host.getOrCreateTag().put(WeaponCaseInventory.CONTENTS, inventory.write());
        ((net.minecraftforge.items.IItemHandlerModifiable) stashItems).setStackInSlot(index, host);
        setCarried(remainder);
    }

    /** Read-only preview using the same rotation and rectangle check as insertion. */
    public boolean canStoreInCase(int index, ItemStack gun) {
        ItemStack host = stashStackAtStorageIndex(index);
        if (caseOnly || !isTaczGun(gun) || !isWeaponCase(host)) return false;
        var window = windowFor(index, new int[0]);
        if (!clientView && window != null && !window.bag && windowValid(window))
            return window.caseInventory.canFit(gun);
        var inventory = new WeaponCaseInventory(com.minecrafteft.block.WeaponCaseKind.of(host).rows(), () -> { });
        if (clientView && window != null && !window.bag) inventory.read(window.handler.snapshot());
        else inventory.readItem(host);
        return inventory.canFit(gun);
    }

    public static String gunCategory(ItemStack stack) {
        IGun gun = IGun.getIGunOrNull(stack);
        if (gun == null) return "";
        ResourceLocation id = gun.getGunId(stack);
        return id == null ? "" : TimelessAPI.getCommonGunIndex(id).map(index -> index.getType()).orElse("");
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if(button>=81 && button<=83) return loadout.search.toggle(this,button-com.minecrafteft.inventory.ManualSearch.BUTTON);
        if(button==2) { var state=com.minecrafteft.inventory.LoadoutState.of(player);state.hideBackpack=!state.hideBackpack;state.dirty=true;return true; }
        if (button != ROTATE_CARRIED_BUTTON || !isGridItem(getCarried())) return false;
        // Use a copy so menu sync notices the change and the stored stack keeps its orientation.
        setCarried(rotatedCopy(getCarried()));
        if (!player.level().isClientSide) broadcastFullState();
        return true;
    }

    public static boolean hasExpandedFootprint(ItemStack stack) {
        return isTaczGun(stack) || footprintWidth(stack) > 1 || footprintHeight(stack) > 1;
    }

    public static boolean isTaczGun(ItemStack stack) {
        return !stack.isEmpty() && IGun.getIGunOrNull(stack) != null;
    }

    public static boolean isWeaponCase(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof com.minecrafteft.block.WeaponCaseItem;
    }

    public static boolean isOpenable(ItemStack stack) {
        return isWeaponCase(stack) || stack.getItem() instanceof DayPackItem || stack.getItem() instanceof com.minecrafteft.inventory.SecureContainerItem;
    }
    public static boolean isGridItem(ItemStack stack) { return isTaczGun(stack) || isOpenable(stack); }

    private static Footprint footprint(ItemStack stack) {
        if (stack.isEmpty()) return ONE_CELL;
        if (stack.getItem() instanceof DayPackItem bag) return new Footprint(bag.outside().width(),bag.outside().height());
        if (stack.getItem() instanceof com.minecrafteft.inventory.SecureContainerItem pouch) return new Footprint(pouch.outside().width(),pouch.outside().height());
        if (isWeaponCase(stack)) return new Footprint(5, com.minecrafteft.block.WeaponCaseKind.of(stack).footprintHeight());
        if (stack.is(Items.DIAMOND_SWORD)) return new Footprint(2, 2);

        IGun gun = IGun.getIGunOrNull(stack);
        if (gun == null) return ONE_CELL;
        ResourceLocation gunId = gun.getGunId(stack);
        if (gunId == null) return ONE_CELL;
        Footprint base = TACZ_GUN_FOOTPRINTS.get(gunId.toString());
        if (base == null) return ONE_CELL;
        String type = TimelessAPI.getCommonGunIndex(gunId).map(index -> index.getType()).orElse("");
        GunFootprintRules.Size size = GunFootprintRules.apply(base.width(), base.height(),
                gunId.toString(), type,
                effectiveAttachment(gun, stack, AttachmentType.MUZZLE),
                effectiveAttachment(gun, stack, AttachmentType.STOCK),
                !effectiveAttachment(gun, stack, AttachmentType.EXTENDED_MAG).isEmpty(),
                effectiveAttachment(gun, stack, AttachmentType.SCOPE));
        return new Footprint(size.width(), size.height());
    }

    private static String effectiveAttachment(IGun gun, ItemStack stack, AttachmentType type) {
        ResourceLocation id = gun.getAttachmentId(stack, type);
        if (id == null || DefaultAssets.EMPTY_ATTACHMENT_ID.equals(id)) {
            id = gun.getBuiltInAttachmentId(stack, type);
        }
        return id == null || DefaultAssets.EMPTY_ATTACHMENT_ID.equals(id) ? "" : id.toString();
    }

    private record Footprint(int width, int height) { }

    private static boolean rectanglesOverlap(int ax, int ay, int aw, int ah,
                                             int bx, int by, int bw, int bh) {
        return ax < bx + bw && ax + aw > bx && ay < by + bh && ay + ah > by;
    }

    @Override
    public boolean stillValid(Player player) {
        if (clientView) return true;
        if (caseEntity != null) return !caseEntity.isRemoved()
                && player.level() == caseEntity.getLevel()
                && player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(caseEntity.getBlockPos())) <= 64;
        if (record == null) return false;
        if (!player.getUUID().equals(record.owner())) return false;
        if (player.level().isClientSide) return true;
        if (!(player instanceof ServerPlayer serverPlayer)) return false;
        return StashService.withinRange(serverPlayer, record) && StashSavedData.get(serverPlayer.serverLevel()).hasActiveAnchor(
                serverPlayer.serverLevel().getServer(), record);
    }

    public boolean isViewingCaseBlock(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension,
                                      net.minecraft.core.BlockPos anchor) {
        return caseEntity != null && caseEntity.getLevel() != null
                && caseEntity.getLevel().dimension().equals(dimension) && caseEntity.getBlockPos().equals(anchor);
    }

    public boolean isViewingContainer(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension,
                                      net.minecraft.core.BlockPos anchor) {
        return dimension.equals(viewedDimension) && anchor.equals(viewedAnchor);
    }

    @Override public void removed(Player player) {
        super.removed(player);
        for (var window : windows) if (window.open) closeWindow(window);
        if (caseEntity != null) caseEntity.stopViewing(player.getUUID());
        if (player instanceof ServerPlayer serverPlayer && viewedDimension != null && viewedAnchor != null) {
            var level = serverPlayer.server.getLevel(viewedDimension);
            if (level != null && level.getBlockEntity(viewedAnchor) instanceof com.minecrafteft.block.PersonalStashBlockEntity stash)
                stash.stopViewing(player.getUUID());
        }
    }

    /** Never shift-click a backpack into its own window, or into a window nested inside it. */
    private boolean isWindowHost(Slot slot, CaseWindow window) {
        ItemStack moving = slot.getItem();
        if (moving == window.host) return true;
        if (window.root == CaseWindow.LOADOUT_ROOT) {
            if (moving == com.minecrafteft.inventory.LoadoutState.of(owner).equipment.getStackInSlot(com.minecrafteft.inventory.LoadoutState.BACKPACK)) return true;
        } else if (moving == stashStackAtStorageIndex(window.root)) return true;
        for (int depth = 1; depth < window.path.length; depth++)
            if (moving == resolveHost(window.root, java.util.Arrays.copyOf(window.path, depth))) return true;
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack empty = ItemStack.EMPTY;
        if (index < 0 || index >= slots.size()) return empty;
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return empty;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        var target = window(focusedWindow);
        if (slot instanceof CasePopupSlot) {
            if (!moveItemStackTo(stack, 0, visibleSlots, false)
                    && !com.minecrafteft.inventory.LoadoutInventory.insert(player,stack)) return empty;
        } else if (target != null && target.accepts(stack) && !isWindowHost(slot, target)
                && moveItemStackTo(stack, target.slotStart, target.slotStart + target.cells(), false)) {
            // The case handler persists each successful transfer into the host item.
        } else if (isStashSlot(slot)) {
            if (!com.minecrafteft.inventory.LoadoutInventory.insert(player,stack)) return empty;
        } else if (!moveItemStackTo(stack, 0, visibleSlots, false)) {
            return empty;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }
}
