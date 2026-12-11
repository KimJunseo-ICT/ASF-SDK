package com.minecrafteft.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import com.minecrafteft.network.ModNetwork;
import com.minecrafteft.network.ScrollStashPacket;
import com.minecrafteft.stash.CaseWindow;
import com.minecrafteft.stash.CaseWindowActionPacket;
import com.minecrafteft.stash.StashMenu;
import com.minecrafteft.stash.StashSlot;
import com.tacz.guns.api.item.IGun;
import net.minecraft.world.inventory.ClickType;
import org.lwjgl.glfw.GLFW;
import net.minecraft.resources.ResourceLocation;

public final class StashScreen extends AbstractContainerScreen<StashMenu> {
    private static final int SCREEN_WIDTH = 608;
    private static final int MIN_SCREEN_HEIGHT = 284;
    private static final int GRID_WIDTH = 180;
    private final Component stashHeading = Component.translatable("container.minecrafteft.personal_stash");
    private double currentMouseX;
    private double currentMouseY;
    private final int stashX = StashMenu.STASH_X;
    private double uiScale = 1.0D;
    private double uiOffsetX;
    private double uiOffsetY;
    private boolean categoryButtonsOpen;
    private int firstCategory;
    private String highlightedCategory = "";
    private static final String[] CATEGORIES = {"pistol", "smg", "shotgun", "rifle", "dmr", "sniper", "rpg", "mg"};
    private boolean consumePlacementRelease;
    private boolean rotationKeyDown;
    private boolean caseCloseKeyDown, caseKeyDown;
    private boolean draggingStashScrollbar;
    private double scrollbarGrab;
    private long caseNoticeUntil;
    private int insertionCaseIndex = -1;
    private ItemStack insertionHost = ItemStack.EMPTY, insertionGun = ItemStack.EMPTY;
    private java.util.List<ItemStack> insertionContents = java.util.List.of();
    private boolean insertionCaseOpen, insertionFits;
    private static final int CASE_LAYER = 1000, LAYER_STEP = 250;
    /** Above every popup window: tooltips, hints and the held item. */
    private static final int WINDOW_TOP = CASE_LAYER + StashMenu.MAX_WINDOWS * LAYER_STEP;
    private final LoadoutPanel loadoutPanel;

    public StashScreen(StashMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        loadoutPanel=new LoadoutPanel(menu.loadout,true);
        this.imageWidth = SCREEN_WIDTH;
        this.imageHeight = Math.max(MIN_SCREEN_HEIGHT, StashMenu.GRID_Y + menu.visibleRows() * 18 + 8);
        this.inventoryLabelY = StashMenu.PLAYER_Y + 1;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;

        graphics.fill(x + stashX - 22, y + 10, x + stashX - 21, y + imageHeight - 8, 0xFF46515A);
        graphics.fill(x + 7, y + 37, x + 184, y + 38, 0xFF46515A);
        graphics.fill(x + stashX - 4, y + 37, x + imageWidth - 8, y + 38, 0xFF46515A);

        for (Slot slot : menu.slots) {
            if (!slot.isActive()) continue;
            int slotX = x + slot.x;
            int slotY = y + slot.y;
            graphics.fill(slotX - 1, slotY - 1, slotX + 17, slotY + 17, 0xFF637A7B);
            graphics.fill(slotX, slotY, slotX + 16, slotY + 16, 0xFF182931);
        }

        enableGridScissor(graphics);
        try {
            drawReservedCells(graphics);
        } finally {
            graphics.disableScissor();
        }
        drawScrollbar(graphics);
        drawCategoryButtons(graphics, mouseX, mouseY);
    }

    private void drawReservedCells(GuiGraphics graphics) {
        for (StashSlot slot : menu.stashDisplaySlots()) {
            ItemStack stack = menu.stashStackAtStorageIndex(menu.storageIndexForViewSlot(slot.viewSlot()));
            if (!intersectsGrid(slot, stack)) continue;
            if (stack.isEmpty() || !StashMenu.hasExpandedFootprint(stack)) continue;
            for (int row = 0; row < StashMenu.footprintHeight(stack); row++) {
                for (int column = 0; column < StashMenu.footprintWidth(stack); column++) {
                    if (row == 0 && column == 0) continue;
                    int cellX = leftPos + slot.x + column * 18;
                    int cellY = topPos + slot.y + row * 18;
                    graphics.fill(cellX, cellY, cellX + 16, cellY + 16, 0xFF243840);
                }
            }
        }
    }

    private void drawScrollbar(GuiGraphics graphics) {
        if (menu.rows() <= menu.visibleRows()) return;
        drawScrollbar(graphics, stashScrollbar(), 0xFF9AA8B4);
    }

    private StashScrollbar stashScrollbar() {
        return new StashScrollbar(leftPos + imageWidth - 12, topPos + StashMenu.GRID_Y,
                4, menu.visibleRows() * 18, menu.rows(), menu.visibleRows(), menu.scrollRow());
    }

    private void drawScrollbar(GuiGraphics graphics, StashScrollbar bar, int color) {
        graphics.fill(bar.x(), bar.y(), bar.x() + bar.width(), bar.y() + bar.height(), 0xFF20272D);
        graphics.fill(bar.x(), bar.thumbY(), bar.x() + bar.width(), bar.thumbY() + bar.thumbHeight(), color);
    }

    private void scrollStashTo(int row) {
        int next = Math.max(0, Math.min(menu.maxScrollRow(), row));
        if (next == menu.scrollRow()) return;
        menu.setScrollRow(next);
        ModNetwork.CHANNEL.sendToServer(new ScrollStashPacket(menu.containerId, next));
    }

    private void beginScrollbarDrag(StashScrollbar bar, double mouseY) {
        scrollbarGrab = bar.onThumb(mouseY) ? mouseY - bar.thumbY() : bar.thumbHeight() / 2.0;
        draggingStashScrollbar = true;
        scrollStashTo(bar.rowAt(mouseY, scrollbarGrab));
    }

    private void drawCategoryButtons(GuiGraphics graphics, int mouseX, int mouseY) {
        drawCategoryButton(graphics, 0, Component.translatable("screen.minecrafteft.categories"),
                categoryButtonsOpen, mouseX, mouseY);
        if (!categoryButtonsOpen) return;
        for (int row=0;row<categoryRows();row++) {
            int i=firstCategory+row;
            drawCategoryButton(graphics, i + 1, Component.translatable("screen.minecrafteft.category." + CATEGORIES[i]),
                    highlightedCategory.equals(CATEGORIES[i]), mouseX, mouseY);
        }
    }

    private void drawCategoryButton(GuiGraphics graphics, int index, Component label,
                                    boolean selected, int mouseX, int mouseY) {
        int x = leftPos + stashX - 18;
        int y = topPos + StashMenu.GRID_Y + (index==0?0:index-firstCategory) * 17;
        boolean hovered = mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 15;
        graphics.fill(x, y, x + 16, y + 15, selected ? 0xFF64FF35 : hovered ? 0xFFB7C9D4 : 0xFF637A7B);
        graphics.fill(x + 1, y + 1, x + 15, y + 14, selected ? 0xFF23442C : 0xFF182931);
        if (index > 0) {
            CategoryIconRenderer.draw(graphics,CATEGORIES[index-1],x+1,y+1,14,13);
            return;
        }
        float scale = Math.min(0.75F, 14.0F / Math.max(1, font.width(label)));
        graphics.pose().pushPose();
        graphics.pose().translate(x + (16 - font.width(label) * scale) / 2, y + (15 - 9 * scale) / 2, 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawString(font, label, 0, 0, selected ? 0xFF94FF75 : 0xFFE8EDF2, false);
        graphics.pose().popPose();
    }

    private int categoryButtonAt(double mouseX, double mouseY) {
        double x = mouseX - leftPos - stashX + 18;
        double y = mouseY - topPos - StashMenu.GRID_Y;
        if (x < 0 || x >= 16 || y < 0) return -1;
        int index = (int) y / 17;
        if (y - index * 17 >= 15 || index > (categoryButtonsOpen ? categoryRows() : 0)) return -1;
        return index==0?0:firstCategory+index;
    }
    private int categoryRows() { return Math.max(1,Math.min(CATEGORIES.length,(menu.visibleRows()*18-17)/17)); }

    private boolean clickCategoryButton(double mouseX, double mouseY) {
        int index = categoryButtonAt(mouseX, mouseY);
        if (index < 0) return false;
        if (index == 0) categoryButtonsOpen = !categoryButtonsOpen;
        else {
            String category = CATEGORIES[index - 1];
            highlightedCategory = highlightedCategory.equals(category) ? "" : category;
        }
        return true;
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, Component.translatable("container.minecrafteft.loadout"), StashMenu.PLAYER_X, 10, 0xFFE8EDF2, false);
        Component heading = menu.isCaseOnly() ? title : stashHeading;
        float headingScale = Math.min(1F, 88F / Math.max(1, font.width(heading)));
        graphics.pose().pushPose();
        graphics.pose().translate(stashX, 10, 0);
        graphics.pose().scale(headingScale, headingScale, 1);
        graphics.drawString(font, heading, 0, 0, 0xFFE8EDF2, false);
        graphics.pose().popPose();
        Component dimensions = Component.translatable("screen.minecrafteft.stash_rows", menu.rows(), menu.rows() * 10);
        graphics.drawString(font, dimensions, stashX, 25, 0xFF9EABB5, false);
        if (!menu.isCaseOnly()) {
            // 마인 kept in the stash grid (the player's own money is not counted), right-aligned to the grid edge.
            Component money = Component.translatable("screen.minecrafteft.stash_money",
                    String.format("%,d", menu.stashMoney()));
            int room = 180 - font.width(dimensions) - 8;
            float scale = Math.min(1F, room / (float) Math.max(1, font.width(money)));
            graphics.pose().pushPose();
            graphics.pose().translate(stashX + 180 - font.width(money) * scale, 25, 0);
            graphics.pose().scale(scale, scale, 1);
            graphics.drawString(font, money, 0, 0, 0xFFE8C66A, false);
            graphics.pose().popPose();
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        mouseX = toUiX(mouseX);
        mouseY = toUiY(mouseY);
        currentMouseX = mouseX;
        currentMouseY = mouseY;
        if(!insideCase(mouseX,mouseY) && categoryButtonsOpen && mouseX>=leftPos+stashX-18 && mouseX<leftPos+stashX-2
                && mouseY>=topPos+StashMenu.GRID_Y && mouseY<topPos+StashMenu.GRID_Y+(categoryRows()+1)*17) {
            firstCategory=Math.max(0,Math.min(CATEGORIES.length-categoryRows(),firstCategory-(int)Math.signum(delta)));
            return true;
        }
        var scrolled = windowAt(mouseX, mouseY);
        if (scrolled != null) {
            var view = view(scrolled);
            view.scroll = Math.max(0, Math.min(scrolled.rows() - windowRows(scrolled), view.scroll - (int) Math.signum(delta)));
            return true;
        }
        if(loadoutPanel.scroll(mouseX,mouseY,delta)) return true;
        int gridX = leftPos + stashX;
        int gridY = topPos + StashMenu.GRID_Y;
        int gridBottom = gridY + menu.visibleRows() * 18;
        if (((mouseX >= gridX && mouseX < gridX + GRID_WIDTH && mouseY >= gridY && mouseY < gridBottom)
                || stashScrollbar().contains(mouseX, mouseY))
                && menu.maxScrollRow() > 0 && delta != 0) {
            scrollStashTo(menu.scrollRow() - (int) Math.signum(delta));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        mouseX = toUiX(mouseX);
        mouseY = toUiY(mouseY);
        currentMouseX = mouseX;
        currentMouseY = mouseY;
        super.mouseMoved(mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        mouseX = toUiX(mouseX);
        mouseY = toUiY(mouseY);
        currentMouseX = mouseX;
        currentMouseY = mouseY;
        if (clickCase(mouseX, mouseY, button)) return true;
        if(button==0 && loadoutPanel.beginDrag(mouseX,mouseY)) return true;
        if(button==0 && loadoutPanel.toggleAt(mouseX,mouseY)) { caseButton(2);consumePlacementRelease=true;return true; }
        Slot loadoutSlot=loadoutPanel.slotAt(mouseX,mouseY,menu.getCarried());
        if(loadoutSlot!=null && (button==0 || button==1)) {
            slotClicked(loadoutSlot,loadoutSlot.index,button,hasShiftDown()?ClickType.QUICK_MOVE:ClickType.PICKUP);
            consumePlacementRelease=true;return true;
        }
        if (button == 0 && stashScrollbar().contains(mouseX, mouseY)) {
            beginScrollbarDrag(stashScrollbar(), mouseY);
            return true;
        }
        if (button == 0 && clickCategoryButton(mouseX, mouseY)) return true;
        Slot footprintSlot = footprintSlotAt(mouseX, mouseY);
        if ((button == 0 || button == 1) && !menu.getCarried().isEmpty() && insideGrid(mouseX, mouseY)) {
            var drop = stashDrop(mouseX, mouseY, menu.getCarried());
            // Into a case/backpack (blue) is a left click only; a right click there does nothing.
            boolean into = drop != null && drop.color() == DROP_BLUE && !com.minecrafteft.economy.MoneyItem.is(menu.getCarried());
            if (drop != null && drop.slot() != null && (button == 0 || !into))
                slotClicked(drop.slot(), menu.slots.indexOf(drop.slot()), button, ClickType.PICKUP);
            consumePlacementRelease = true;
            return true;
        }
        if (footprintSlot instanceof StashSlot stash
                && menu.isLockedStorageIndex(menu.storageIndexForViewSlot(stash.viewSlot()))) {
            caseNoticeUntil = net.minecraft.Util.getMillis() + 3500;
            consumePlacementRelease = true;
            return true;
        }
        if (footprintSlot != null && menu.getCarried().isEmpty() && (button == 0 || button == 1)) {
            slotClicked(footprintSlot, menu.slots.indexOf(footprintSlot), button,
                    hasShiftDown() ? ClickType.QUICK_MOVE : ClickType.PICKUP);
            consumePlacementRelease = true;
            return true;
        }
        if (footprintSlot != null) {
            mouseX = leftPos + footprintSlot.x + 8;
            mouseY = topPos + footprintSlot.y + 8;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if(loadoutPanel.drag(toUiX(mouseX),toUiY(mouseY))) return true;
        mouseX = toUiX(mouseX);
        mouseY = toUiY(mouseY);
        currentMouseX = mouseX;
        currentMouseY = mouseY;
        if (button == 0 && scrollbarWindow >= 0) {
            var window = menu.window(scrollbarWindow);
            view(window).scroll = windowScrollbar(window).rowAt(mouseY, scrollbarGrab);
            return true;
        }
        if (button == 0 && draggingStashScrollbar) {
            scrollStashTo(stashScrollbar().rowAt(mouseY, scrollbarGrab));
            return true;
        }
        if (draggingWindow >= 0 && button == 0) {
            var window = menu.window(draggingWindow);
            view(window).x = (int) (mouseX - windowDragX);
            view(window).y = (int) (mouseY - windowDragY);
            clampWindow(window);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX / uiScale, dragY / uiScale);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if(loadoutPanel.release()) return true;
        if (draggingStashScrollbar || scrollbarWindow >= 0) {
            draggingStashScrollbar = false;
            scrollbarWindow = -1;
            return true;
        }
        if (draggingWindow >= 0) { draggingWindow = -1; return true; }
        if (consumePlacementRelease) {
            consumePlacementRelease = false;
            return true;
        }
        mouseX = toUiX(mouseX);
        mouseY = toUiY(mouseY);
        Slot footprintSlot = footprintSlotAt(mouseX, mouseY);
        if (footprintSlot != null) {
            mouseX = leftPos + footprintSlot.x + 8;
            mouseY = topPos + footprintSlot.y + 8;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public Slot getSlotUnderMouse() {
        var window = windowAt(currentMouseX, currentMouseY);
        if (window != null) {
            int index = anchorAt(window, currentMouseX, currentMouseY);
            return index < 0 ? null : window.slot(index);
        }
        Slot equipped=loadoutPanel.slotAt(currentMouseX,currentMouseY,menu.getCarried());
        if(equipped!=null) return equipped;
        Slot footprintSlot = footprintSlotAt(currentMouseX, currentMouseY);
        if (footprintSlot != null) return footprintSlot;
        return super.getSlotUnderMouse();
    }

    private Slot footprintSlotAt(double mouseX, double mouseY) {
        int gridX = leftPos + stashX;
        int gridY = topPos + StashMenu.GRID_Y;
        if (mouseX < gridX || mouseX >= gridX + GRID_WIDTH
                || mouseY < gridY || mouseY >= gridY + menu.visibleRows() * 18) return null;
        for (StashSlot anchor : menu.stashDisplaySlots()) {
            ItemStack stack = anchor.getItem();
            if (stack.isEmpty() || !StashMenu.hasExpandedFootprint(stack)) continue;
            int itemX = leftPos + anchor.x;
            int itemY = topPos + anchor.y;
            int itemWidth = StashMenu.footprintWidth(stack) * 18;
            int itemHeight = StashMenu.footprintHeight(stack) * 18;
            if (mouseX >= itemX && mouseX < itemX + itemWidth
                    && mouseY >= itemY && mouseY < itemY + itemHeight) return anchor;
        }
        return null;
    }

    private static final int DROP_GREEN = 0xAA39FF65, DROP_RED = 0xAACD3737, DROP_BLUE = 0xAA378BFF;
    /**
     * Where a held item would land. Green: free cells (or a stack it joins). Red: it cannot go there.
     * Blue: it goes inside the item under the cursor (a gun into a weapon case, anything into a backpack,
     * 마인 into a bundle with room). {@code slot} is the slot to click, or null when nothing happens.
     */
    private record Drop(Slot slot, int x, int y, int w, int h, int color) { }

    /** Footprint (or one-cell) stash item under the mouse. */
    private Slot stashItemAt(double mouseX, double mouseY) {
        Slot slot = footprintSlotAt(mouseX, mouseY);
        if (slot != null) return slot;
        var cell = StashDragPlacement.target(mouseX, mouseY, leftPos + stashX, topPos + StashMenu.GRID_Y, 1, 1);
        if (!cell.inside(1, 1, menu.visibleRows())) return null;
        slot = menu.slots.get(cell.viewIndex());
        return slot.hasItem() ? slot : null;
    }

    /** A held non-grid item onto an occupied cell: joins a stack (마인: a bundle) with room, otherwise refused. */
    private static Drop joinOrRefuse(Slot slot, ItemStack there, ItemStack carried, int x, int y) {
        int w = StashMenu.footprintWidth(there) * 18, h = StashMenu.footprintHeight(there) * 18;
        if (com.minecrafteft.economy.MoneyItem.is(carried))
            return com.minecrafteft.economy.MoneyItem.canMerge(there) ? new Drop(slot, x, y, w, h, DROP_BLUE) : new Drop(null, x, y, w, h, DROP_RED);
        boolean join = ItemStack.isSameItemSameTags(there, carried) && there.getCount() < there.getMaxStackSize();
        return new Drop(join ? slot : null, x, y, w, h, join ? DROP_GREEN : DROP_RED);
    }

    private Drop stashDrop(double mouseX, double mouseY, ItemStack carried) {
        if (carried.isEmpty() || !insideGrid(mouseX, mouseY)) return null;
        Slot hovered = stashItemAt(mouseX, mouseY);
        if (hovered != null) {
            ItemStack there = hovered.getItem();
            int x = leftPos + hovered.x, y = topPos + hovered.y;
            int w = StashMenu.footprintWidth(there) * 18, h = StashMenu.footprintHeight(there) * 18;
            if (!menu.isCaseOnly() && StashMenu.isTaczGun(carried) && StashMenu.isWeaponCase(there)) {
                boolean fits = canInsertIntoCase(menu.storageIndexForViewSlot(((StashSlot) hovered).viewSlot()), there, carried);
                return new Drop(fits ? hovered : null, x, y, w, h, fits ? DROP_BLUE : DROP_RED);
            }
            if (menu.bagAccepts(hovered, carried)) {
                boolean fits = menu.bagFits(hovered, carried);
                return new Drop(fits ? hovered : null, x, y, w, h, fits ? DROP_BLUE : DROP_RED);
            }
            if (!StashMenu.isGridItem(carried)) return joinOrRefuse(hovered, there, carried, x, y);
        }
        int w = StashMenu.footprintWidth(carried), h = StashMenu.footprintHeight(carried);
        int gridX = leftPos + stashX, gridY = topPos + StashMenu.GRID_Y;
        var target = StashDragPlacement.target(mouseX, mouseY, gridX, gridY, w, h);
        boolean fits = canLand(target, carried);
        return new Drop(fits ? menu.slots.get(target.viewIndex()) : null, gridX + target.column() * 18,
                gridY + target.row() * 18, w * 18, h * 18, fits ? DROP_GREEN : DROP_RED);
    }

    private Drop windowDrop(CaseWindow window, double mouseX, double mouseY, ItemStack carried) {
        if (carried.isEmpty() || !insideWindowGrid(window, mouseX, mouseY)) return null;
        var view = view(window);
        int anchor = anchorAt(window, mouseX, mouseY);
        if (anchor >= 0) {
            ItemStack there = window.stack(anchor);
            Slot slot = window.slot(anchor);
            int x = view.x + 5 + anchor % window.columns() * 18, y = view.y + 24 + (anchor / window.columns() - view.scroll) * 18;
            if (menu.bagAccepts(slot, carried)) {
                boolean fits = menu.bagFits(slot, carried);
                return new Drop(fits ? slot : null, x, y, StashMenu.footprintWidth(there) * 18, StashMenu.footprintHeight(there) * 18,
                        fits ? DROP_BLUE : DROP_RED);
            }
            if (!StashMenu.isGridItem(carried)) return joinOrRefuse(slot, there, carried, x, y);
        }
        int w = StashMenu.footprintWidth(carried), h = StashMenu.footprintHeight(carried);
        var target = windowTarget(window, mouseX, mouseY, carried);
        boolean fits = canLandInWindow(window, target, carried);
        Slot slot = fits ? window.slot((target.row() + view.scroll) * window.columns() + target.column()) : null;
        return new Drop(slot, view.x + 5 + target.column() * 18, view.y + 24 + target.row() * 18, w * 18, h * 18,
                fits ? DROP_GREEN : DROP_RED);
    }

    private static void fillDrop(GuiGraphics graphics, Drop drop) {
        graphics.fill(drop.x() - 1, drop.y() - 1, drop.x() + drop.w() - 1, drop.y() + drop.h() - 1, drop.color());
    }

    private void renderStashPlacement(GuiGraphics graphics, int mouseX, int mouseY) {
        if (insideCase(mouseX, mouseY)) return;
        var drop = stashDrop(mouseX, mouseY, menu.getCarried());
        if (drop == null) return;
        enableGridScissor(graphics);
        graphics.pose().pushPose();
        try {
            // Same height as the weapon case/backpack placement tint has always used.
            graphics.pose().translate(0, 0, 200);
            fillDrop(graphics, drop);
        } finally {
            graphics.pose().popPose();
            graphics.disableScissor();
        }
    }

    private boolean canInsertIntoCase(int index, ItemStack host, ItemStack gun) {
        var openWindow = menu.windowFor(index, new int[0]);
        boolean opened = openWindow != null;
        boolean changed = index != insertionCaseIndex || opened != insertionCaseOpen
                || !ItemStack.matches(host, insertionHost) || !ItemStack.matches(gun, insertionGun);
        if (!changed && opened) {
            changed = insertionContents.size() != openWindow.cells();
            for (int i = 0; !changed && i < insertionContents.size(); i++)
                changed = !ItemStack.matches(openWindow.stack(i), insertionContents.get(i));
        }
        if (changed) {
            insertionFits = menu.canStoreInCase(index, gun);
            insertionCaseIndex = index;
            insertionCaseOpen = opened;
            insertionHost = host.copy();
            insertionGun = gun.copy();
            var snapshot = new java.util.ArrayList<ItemStack>();
            if (opened) for (int i = 0; i < openWindow.cells(); i++) snapshot.add(openWindow.stack(i).copy());
            insertionContents = snapshot;
        }
        return insertionFits;
    }

    private boolean insideGrid(double mouseX, double mouseY) {
        return mouseX >= leftPos + stashX && mouseX < leftPos + stashX + GRID_WIDTH
                && mouseY >= topPos + StashMenu.GRID_Y
                && mouseY < topPos + StashMenu.GRID_Y + menu.visibleRows() * 18;
    }

    private boolean canLand(StashDragPlacement.Target target, ItemStack carried) {
        if (!target.inside(StashMenu.footprintWidth(carried), StashMenu.footprintHeight(carried), menu.visibleRows())) return false;
        int index = target.viewIndex();
        return menu.slots.get(index).getItem().isEmpty()
                && menu.canPlaceAt(menu.storageIndexForViewSlot(index), carried);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if ((key == GLFW.GLFW_KEY_ESCAPE || minecraft.options.keyInventory.matches(key, scanCode))
                && (topWindow() != null || caseCloseKeyDown)) {
            // One press closes the top window only; the next one below becomes the focused (yellow) window.
            if (!caseCloseKeyDown) { caseCloseKeyDown = true; onClose(); }
            return true;
        }
        if(!insideCase(currentMouseX,currentMouseY)) {
            Slot equipped=loadoutPanel.slotAt(currentMouseX,currentMouseY,menu.getCarried());
            if(equipped!=null) hoveredSlot=equipped;
        }
        if (key == GLFW.GLFW_KEY_O) {
            if (!caseKeyDown) openOrCloseAtMouse();
            caseKeyDown = true;
            return true;
        }
        // Vanilla keyboard shortcuts use the hidden slot's offscreen coordinates.
        // Route them explicitly while a case window covers the underlying inventory.
        if (insideCase(currentMouseX, currentMouseY) && key != GLFW.GLFW_KEY_R
                && key != GLFW.GLFW_KEY_ESCAPE && !minecraft.options.keyInventory.matches(key, scanCode)) return true;
        if (key == GLFW.GLFW_KEY_R && StashMenu.isGridItem(menu.getCarried())) {
            if (!rotationKeyDown && minecraft != null && minecraft.player != null && minecraft.gameMode != null) {
                menu.clickMenuButton(minecraft.player, StashMenu.ROTATE_CARRIED_BUTTON);
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, StashMenu.ROTATE_CARRIED_BUTTON);
            }
            rotationKeyDown = true;
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    /** O: open the backpack/case under the mouse (nested ones too), or close the window when not over one. */
    private void openOrCloseAtMouse() {
        var window = windowAt(currentMouseX, currentMouseY);
        if (window != null) {
            int anchor = anchorAt(window, currentMouseX, currentMouseY);
            if (window.isBackpack() && anchor >= 0 && window.stack(anchor).getItem() instanceof com.minecrafteft.inventory.DayPackItem)
                openWindow(window.id(), anchor, window.root(), childPath(window, anchor));
            else closeWindow(window);
            return;
        }
        if (menu.isCaseOnly()) return;
        Slot slot = footprintSlotAt(currentMouseX, currentMouseY);
        if (slot instanceof StashSlot stash && StashMenu.isOpenable(slot.getItem())) {
            int index = menu.storageIndexForViewSlot(stash.viewSlot());
            openWindow(CaseWindowActionPacket.FROM_STASH, index, index, new int[0]);
            return;
        }
        Slot equipped = loadoutPanel.slotAt(currentMouseX, currentMouseY, ItemStack.EMPTY);
        int cell = equipped == null ? -1 : menu.loadout.backpack.indexOf(equipped);
        if (cell >= 0 && equipped.getItem().getItem() instanceof com.minecrafteft.inventory.DayPackItem)
            openWindow(CaseWindow.LOADOUT_ROOT, cell, CaseWindow.LOADOUT_ROOT, new int[]{cell});
    }

    @Override
    public boolean keyReleased(int key, int scanCode, int modifiers) {
        if (caseCloseKeyDown && (key == GLFW.GLFW_KEY_ESCAPE || minecraft.options.keyInventory.matches(key, scanCode))) {
            caseCloseKeyDown = false;
            return true;
        }
        if (key == GLFW.GLFW_KEY_O) { caseKeyDown = false; return true; }
        if (key == GLFW.GLFW_KEY_R && rotationKeyDown) {
            rotationKeyDown = false;
            return true;
        }
        return super.keyReleased(key, scanCode, modifiers);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        // Draw expanded stash items before the tooltip so their larger sprite stays visible.
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        InventoryFrame.draw(graphics,width,height);
        var placement=InventoryFrame.fit(width,height,imageWidth,imageHeight,leftPos,topPos);
        uiScale=placement.scale();uiOffsetX=placement.offsetX();uiOffsetY=placement.offsetY();
        int uiMouseX = (int) toUiX(mouseX);
        int uiMouseY = (int) toUiY(mouseY);
        currentMouseX = uiMouseX;
        currentMouseY = uiMouseY;
        graphics.pose().pushPose();
        graphics.pose().translate(uiOffsetX, uiOffsetY, 0);
        graphics.pose().scale((float) uiScale, (float) uiScale, 1.0F);
        ItemStack carried = menu.getCarried();
        for (StashSlot slot : menu.stashDisplaySlots()) slot.setSuppressItemRender(true);
        boolean hoveringCase = insideCase(uiMouseX, uiMouseY);
        boolean hoveringLoadout=loadoutPanel.inside(uiMouseX,uiMouseY) && !hoveringCase;
        // A single cursor renderer retains the 3D model across grids, equipment and pane borders.
        menu.setCarried(ItemStack.EMPTY);
        try {
            super.render(graphics, uiMouseX, uiMouseY, partialTick);
        } finally {
            menu.setCarried(carried);
            for (StashSlot slot : menu.stashDisplaySlots()) slot.setSuppressItemRender(false);
        }
        renderExpandedItems(graphics);
        loadoutPanel.draw(graphics,leftPos+4,topPos+2,uiMouseX,uiMouseY,uiScale,uiOffsetX,uiOffsetY,carried);
        renderStashPlacement(graphics, uiMouseX, uiMouseY);
        renderWindows(graphics, uiMouseX, uiMouseY);
        renderCaseNotice(graphics);
        renderRotationHint(graphics, carried);
        if (!carried.isEmpty()) {
            graphics.flush();
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, WINDOW_TOP + 500);
            InventoryItemPreview.carried(graphics, carried, uiMouseX, uiMouseY);
            graphics.flush();
            graphics.pose().popPose();
        }
        // Tooltips use actual screen coordinates, outside the scaled stash pose.
        graphics.pose().popPose();
        if(hoveringLoadout) hoveredSlot=loadoutPanel.slotAt(uiMouseX,uiMouseY,carried);
        if (hoveringCase) {
            var window = windowAt(uiMouseX, uiMouseY);
            int index = anchorAt(window, uiMouseX, uiMouseY);
            if (carried.isEmpty() && index >= 0) renderCaseTooltip(graphics, window, index, mouseX, mouseY);
            return;
        }
        int categoryButton = categoryButtonAt(uiMouseX, uiMouseY);
        if (categoryButton >= 0) {
            Component label = Component.translatable(categoryButton == 0 ? "screen.minecrafteft.categories"
                    : "screen.minecrafteft.category." + CATEGORIES[categoryButton - 1]);
            InventoryTooltipLayer.draw(graphics, () -> graphics.renderTooltip(font, label, mouseX, mouseY));
            return;
        }
        Slot footprint = footprintSlotAt(uiMouseX, uiMouseY);
        if (menu.getCarried().isEmpty() && footprint != null && footprint.hasItem()) {
            renderFootprintTooltip(graphics, footprint, mouseX, mouseY);
        } else if (menu.getCarried().isEmpty() && hoveredSlot != null && hoveredSlot.hasItem()) {
            InventoryTooltipLayer.draw(graphics, () -> graphics.renderTooltip(font, getTooltipFromContainerItem(hoveredSlot.getItem()),
                    hoveredSlot.getItem().getTooltipImage(), hoveredSlot.getItem(), mouseX, mouseY));
        }
    }

    @Override public void onClose() {
        syncWindows();
        var top = topWindow();
        if (top != null) {
            closeWindow(top);
            consumePlacementRelease = false;
            return;
        }
        super.onClose();
    }

    private void caseButton(int button) {
        if (minecraft == null || minecraft.player == null || minecraft.gameMode == null) return;
        menu.clickMenuButton(minecraft.player, button);
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
    }

    private void renderRotationHint(GuiGraphics graphics, ItemStack carried) {
        if (!StashMenu.isGridItem(carried)) return;
        Component hint = Component.translatable("screen.minecrafteft.rotate_hint");
        float scale = Math.min(.85F, 88F / Math.max(1, font.width(hint)));
        graphics.pose().pushPose();
        graphics.pose().translate(leftPos + stashX + 92, topPos + 11, WINDOW_TOP + 200);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawString(font, hint, 0, 0, 0xFF94FF75, false);
        graphics.flush();
        graphics.pose().popPose();
    }

    private void renderCaseNotice(GuiGraphics graphics) {
        if (net.minecraft.Util.getMillis() >= caseNoticeUntil) return;
        Component notice = Component.translatable("screen.minecrafteft.close_case_first");
        float scale = Math.min(.85F, 132F / Math.max(1, font.width(notice)));
        graphics.flush();
        graphics.pose().pushPose();
        graphics.pose().translate(leftPos + stashX - 28 - font.width(notice) * scale, topPos + 11, WINDOW_TOP + 200);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawString(font, notice, 0, 0, 0xFFFFCF6E, false);
        graphics.flush();
        graphics.pose().popPose();
    }

    // ---- Popup windows (weapon cases and backpacks, up to StashMenu.MAX_WINDOWS) ----

    private static final class WindowView { int x, y, scroll; }
    private final WindowView[] views = new WindowView[StashMenu.MAX_WINDOWS];
    /** Window ids from bottom to top. The last one is focused and drawn with a yellow frame. */
    private final java.util.List<Integer> zOrder = new java.util.ArrayList<>();
    private final int[] knownSeq = new int[StashMenu.MAX_WINDOWS];
    private int draggingWindow = -1, scrollbarWindow = -1;
    private double windowDragX, windowDragY;

    private WindowView view(CaseWindow window) {
        if (views[window.id()] == null) views[window.id()] = new WindowView();
        return views[window.id()];
    }
    private int windowWidth(CaseWindow window) { return Math.max(window.columns() * 18 + 12, window.isBackpack() ? 112 : 0); }
    private int windowRows(CaseWindow window) { return window.isBackpack() ? window.rows() : Math.min(8, window.rows() - 1); }
    private int windowHeight(CaseWindow window) { return 30 + windowRows(window) * 18; }
    private int windowLayer(int order) { return CASE_LAYER + order * LAYER_STEP; }

    /** Follow the server's window list: new windows open on top, closed ones drop out. */
    private void syncWindows() {
        for (int id = 0; id < StashMenu.MAX_WINDOWS; id++) {
            var window = menu.window(id);
            if (!window.isOpen()) {
                zOrder.remove((Integer) id);
                knownSeq[id] = 0;
                continue;
            }
            if (knownSeq[id] == window.seq()) continue;
            knownSeq[id] = window.seq();
            zOrder.remove((Integer) id);
            var view = view(window);
            int step = zOrder.size() % 8;
            view.x = leftPos + 30 + step * 14;
            view.y = topPos + 30 + step * 14;
            view.scroll = 0;
            zOrder.add(id);
            clampWindow(window);
        }
        if (draggingWindow >= 0 && !zOrder.contains(draggingWindow)) draggingWindow = -1;
        if (scrollbarWindow >= 0 && !zOrder.contains(scrollbarWindow)) scrollbarWindow = -1;
    }

    private CaseWindow topWindow() { return zOrder.isEmpty() ? null : menu.window(zOrder.get(zOrder.size() - 1)); }

    private CaseWindow windowAt(double x, double y) {
        syncWindows();
        for (int i = zOrder.size() - 1; i >= 0; i--) {
            var window = menu.window(zOrder.get(i));
            if (insideWindow(window, x, y)) return window;
        }
        return null;
    }
    private boolean insideCase(double x, double y) { return windowAt(x, y) != null; }

    private boolean insideWindow(CaseWindow window, double x, double y) {
        var view = view(window);
        return window.isOpen() && x >= view.x && x < view.x + windowWidth(window) && y >= view.y && y < view.y + windowHeight(window);
    }

    private boolean insideWindowGrid(CaseWindow window, double x, double y) {
        var view = view(window);
        return insideWindow(window, x, y) && x >= view.x + 5 && x < view.x + 5 + window.columns() * 18
                && y >= view.y + 24 && y < view.y + 24 + windowRows(window) * 18;
    }

    private void clampWindow(CaseWindow window) {
        var view = view(window);
        int minX = (int) Math.ceil(toUiX(4)), minY = (int) Math.ceil(toUiY(4));
        int maxX = (int) Math.floor(toUiX(width - 4)) - windowWidth(window);
        int maxY = (int) Math.floor(toUiY(height - 4)) - windowHeight(window);
        view.x = Math.max(minX, Math.min(Math.max(minX, maxX), view.x));
        view.y = Math.max(minY, Math.min(Math.max(minY, maxY), view.y));
    }

    private StashScrollbar windowScrollbar(CaseWindow window) {
        var view = view(window);
        return new StashScrollbar(view.x + windowWidth(window) - 5, view.y + 24, 3, windowRows(window) * 18,
                window.rows(), windowRows(window), view.scroll);
    }

    private void sendWindowAction(int action, int source, int index) {
        ModNetwork.CHANNEL.sendToServer(new CaseWindowActionPacket(menu.containerId, action, source, index));
    }

    /** Bring a window to the top (it also becomes the shift-click target). */
    private void raiseWindow(CaseWindow window) {
        boolean wasTop = topWindow() == window;
        zOrder.remove((Integer) window.id());
        zOrder.add(window.id());
        if (!wasTop || menu.focusedWindow() != window.id()) {
            menu.focusWindow(window.id());
            sendWindowAction(CaseWindowActionPacket.FOCUS, window.id(), 0);
        }
    }

    private void closeWindow(CaseWindow window) {
        // Hide it at once; the server's list confirms the close.
        zOrder.remove((Integer) window.id());
        if (draggingWindow == window.id()) draggingWindow = -1;
        if (scrollbarWindow == window.id()) scrollbarWindow = -1;
        sendWindowAction(CaseWindowActionPacket.CLOSE, window.id(), 0);
        var top = topWindow();
        if (top != null) {
            menu.focusWindow(top.id());
            sendWindowAction(CaseWindowActionPacket.FOCUS, top.id(), 0);
        }
    }

    /** Open (or raise, if already open) the item at {@code index} of {@code source}. */
    private void openWindow(int source, int index, int root, int[] path) {
        var existing = menu.windowFor(root, path);
        if (existing != null) {
            if (zOrder.contains(existing.id())) raiseWindow(existing);
            return;
        }
        sendWindowAction(CaseWindowActionPacket.OPEN, source, index);
    }

    private static int[] childPath(CaseWindow parent, int cell) {
        int[] path = new int[parent.depth() + 1];
        for (int i = 0; i < parent.depth(); i++) path[i] = parent.pathAt(i);
        path[parent.depth()] = cell;
        return path;
    }

    private int anchorAt(CaseWindow window, double mouseX, double mouseY) {
        if (!insideWindowGrid(window, mouseX, mouseY)) return -1;
        var view = view(window);
        int x = (int) (mouseX - view.x - 5) / 18;
        int y = (int) (mouseY - view.y - 24) / 18 + view.scroll;
        for (int i = 0; i < window.cells(); i++) {
            ItemStack stack = window.stack(i);
            if (!stack.isEmpty() && x >= i % window.columns() && x < i % window.columns() + StashMenu.footprintWidth(stack)
                    && y >= i / window.columns() && y < i / window.columns() + StashMenu.footprintHeight(stack)) return i;
        }
        return -1;
    }

    private StashDragPlacement.Target windowTarget(CaseWindow window, double x, double y, ItemStack stack) {
        var view = view(window);
        return StashDragPlacement.target(x, y, view.x + 5, view.y + 24,
                StashMenu.footprintWidth(stack), StashMenu.footprintHeight(stack));
    }

    private boolean canLandInWindow(CaseWindow window, StashDragPlacement.Target target, ItemStack stack) {
        int scroll = view(window).scroll;
        if (!window.accepts(stack) || target.column() < 0
                || target.column() + StashMenu.footprintWidth(stack) > window.columns()
                || target.row() + scroll < 0
                || target.row() + scroll + StashMenu.footprintHeight(stack) > window.rows()) return false;
        int index = (target.row() + scroll) * window.columns() + target.column();
        ItemStack existing = window.stack(index);
        boolean room = existing.isEmpty() || (ItemStack.isSameItemSameTags(existing, stack)
                && existing.getCount() < existing.getMaxStackSize());
        return room && window.canPlace(index, stack);
    }

    private boolean clickCase(double x, double y, int button) {
        var window = windowAt(x, y);
        if (window == null) return false;
        raiseWindow(window);
        var view = view(window);
        if (button == 0 && windowRows(window) < window.rows() && windowScrollbar(window).contains(x, y)) {
            var bar = windowScrollbar(window);
            scrollbarGrab = bar.onThumb(y) ? y - bar.thumbY() : bar.thumbHeight() / 2.0;
            scrollbarWindow = window.id();
            view.scroll = bar.rowAt(y, scrollbarGrab);
            return true;
        }
        if (button == 0 && y < view.y + 20) {
            if (x >= view.x + windowWidth(window) - 18) closeWindow(window);
            else { draggingWindow = window.id(); windowDragX = x - view.x; windowDragY = y - view.y; }
            return true;
        }
        if ((button == 0 || button == 1) && insideWindowGrid(window, x, y)) {
            ItemStack carried = menu.getCarried();
            if (carried.isEmpty()) {
                int index = anchorAt(window, x, y);
                if (index >= 0) {
                    Slot slot = window.slot(index);
                    slotClicked(slot, slot.index, button, hasShiftDown() ? ClickType.QUICK_MOVE : ClickType.PICKUP);
                }
            } else {
                var drop = windowDrop(window, x, y, carried);
                boolean into = drop != null && drop.color() == DROP_BLUE && !com.minecrafteft.economy.MoneyItem.is(carried);
                if (drop != null && drop.slot() != null && (button == 0 || !into))
                    slotClicked(drop.slot(), drop.slot().index, button, ClickType.PICKUP);
            }
        }
        consumePlacementRelease = true;
        return true;
    }

    private void windowScissor(GuiGraphics graphics, CaseWindow window) {
        var view = view(window);
        graphics.enableScissor((int) Math.ceil(uiOffsetX + (view.x + 4) * uiScale),
                (int) Math.ceil(uiOffsetY + (view.y + 23) * uiScale),
                (int) Math.floor(uiOffsetX + (view.x + 4 + window.columns() * 18) * uiScale),
                (int) Math.floor(uiOffsetY + (view.y + 23 + windowRows(window) * 18) * uiScale));
    }

    /** Short name of an open backpack or secure container. */
    private Component backpackName(CaseWindow window) {
        ItemStack host = window.hostStack();
        if (!host.isEmpty() && host.getItem() instanceof com.minecrafteft.inventory.StorageEquipment)
            return Component.translatable("bag_short.minecrafteft." + net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(host.getItem()).getPath());
        for (var item : net.minecraftforge.registries.ForgeRegistries.ITEMS.getValues())
            if (item instanceof com.minecrafteft.inventory.StorageEquipment pack) {
                ItemStack probe = new ItemStack(item);
                if (pack.columns(probe) == window.columns() && pack.rows(probe) == window.rows())
                    return Component.translatable("bag_short.minecrafteft." + net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(item).getPath());
            }
        return Component.translatable("container.minecrafteft.backpack");
    }

    private void renderWindows(GuiGraphics graphics, int mouseX, int mouseY) {
        syncWindows();
        if (zOrder.isEmpty()) { draggingWindow = scrollbarWindow = -1; return; }
        var hovered = windowAt(mouseX, mouseY);
        var top = topWindow();
        for (int order = 0; order < zOrder.size(); order++) {
            var window = menu.window(zOrder.get(order));
            renderWindow(graphics, window, windowLayer(order), window == top, window == hovered, mouseX, mouseY);
        }
    }

    private void renderWindow(GuiGraphics graphics, CaseWindow window, int layer, boolean focused, boolean hovered, int mouseX, int mouseY) {
        clampWindow(window);
        var view = view(window);
        int caseX = view.x, caseY = view.y, width = windowWidth(window), height = windowHeight(window);
        // Flush the item batches beneath before drawing an opaque foreground window, and forget their depth:
        // 3D item models of a lower window could otherwise poke through this one.
        graphics.flush();
        com.mojang.blaze3d.systems.RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, net.minecraft.client.Minecraft.ON_OSX);
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, layer);
        graphics.fill(caseX + 3, caseY + 3, caseX + width + 3, caseY + height + 3, 0x99000000);
        graphics.fill(caseX, caseY, caseX + width, caseY + height, focused ? 0xFFFFD84A : 0xFF929DA5);
        InventoryFrame.grid(graphics, caseX + 1, caseY + 1, width - 2, height - 2);
        graphics.fill(caseX + 1, caseY + 1, caseX + width - 1, caseY + 19, focused ? 0xFF4A4A33 : 0xFF35434E);
        Component name = window.isBackpack() ? backpackName(window) : Component.translatable("block.minecrafteft." + window.kind().id());
        float nameScale = Math.min(1F, (width - (window.isBackpack() ? 48F : 70F)) / Math.max(1, font.width(name)));
        graphics.pose().pushPose();
        graphics.pose().translate(caseX + 5, caseY + 6, 0);
        graphics.pose().scale(nameScale, nameScale, 1);
        graphics.drawString(font, name, 0, 0, 0xFFE8EDF2, false);
        graphics.pose().popPose();
        graphics.drawString(font, window.columns() + "×" + window.rows(), caseX + width - (window.isBackpack() ? 42 : 65), caseY + 6, 0xFFCEB46E, false);
        boolean closeHover = hovered && mouseX >= caseX + width - 18 && mouseY < caseY + 20;
        graphics.drawString(font, "×", caseX + width - 13, caseY + 5, closeHover ? 0xFFFF7878 : 0xFFE8EDF2, false);
        for (int row = 0; row < windowRows(window); row++) for (int column = 0; column < window.columns(); column++) {
            int x = caseX + 5 + column * 18, y = caseY + 24 + row * 18;
            graphics.fill(x - 1, y - 1, x + 17, y + 17, 0xFF637A7B);
            graphics.fill(x, y, x + 16, y + 16, 0xFF182931);
        }
        windowScissor(graphics, window);
        try {
            for (int i = 0; i < window.cells(); i++) {
                ItemStack stack = window.stack(i);
                if (stack.isEmpty()) continue;
                int w = StashMenu.footprintWidth(stack), h = StashMenu.footprintHeight(stack);
                int row = i / window.columns() - view.scroll;
                if (row >= windowRows(window) || row + h <= 0) continue;
                int x = caseX + 5 + i % window.columns() * 18, y = caseY + 24 + row * 18;
                int border = !highlightedCategory.isEmpty() && highlightedCategory.equals(StashMenu.gunCategory(stack))
                        ? 0xFF64FF35 : 0xFF929DA5;
                graphics.fill(x - 1, y - 1, x + w * 18 - 1, y + h * 18 - 1, border);
                graphics.fill(x, y, x + w * 18 - 2, y + h * 18 - 2, 0xFF182931);
                boolean opened = window.isBackpack() && menu.windowFor(window.root(), childPath(window, i)) != null;
                renderFootprintPreview(graphics, stack, x + 1, y + 1, w * 18 - 4, h * 18 - 4, opened);
                if (stack.getCount() > 1) graphics.renderItemDecorations(font, stack, x, y);
            }
            if (window.bagGrid() != null)
                SearchControls.grid(graphics, window.bagGrid(), null, 0, caseX + 5, caseY + 24 - view.scroll * 18);
            ItemStack carried = menu.getCarried();
            var drop = hovered ? windowDrop(window, mouseX, mouseY, carried) : null;
            if (drop != null) {
                graphics.pose().pushPose();
                graphics.pose().translate(0, 0, 200);
                fillDrop(graphics, drop);
                graphics.pose().popPose();
            }
        } finally { graphics.disableScissor(); }
        if (window.rows() > windowRows(window)) drawScrollbar(graphics, windowScrollbar(window), 0xFFCEB46E);
        graphics.flush();
        graphics.pose().popPose();
    }

    private void renderCaseTooltip(GuiGraphics graphics, CaseWindow window, int index, int mouseX, int mouseY) {
        ItemStack stack = window.stack(index);
        var view = view(window);
        int x = view.x + 5 + index % window.columns() * 18, y = view.y + 24 + (index / window.columns() - view.scroll) * 18;
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, WINDOW_TOP);
        StashItemTooltip.render(graphics, font, stack, getTooltipFromContainerItem(stack), width, height,
                (int) (uiOffsetX + x * uiScale), (int) (uiOffsetY + Math.max(y, view.y + 24) * uiScale),
                (int) (uiOffsetX + (x + StashMenu.footprintWidth(stack) * 18) * uiScale),
                (int) (uiOffsetY + Math.min(y + StashMenu.footprintHeight(stack) * 18, view.y + 24 + windowRows(window) * 18) * uiScale), mouseX, mouseY);
        graphics.pose().popPose();
    }

    private double toUiX(double x) {
        return (x - uiOffsetX) / uiScale;
    }
    @Override protected boolean hasClickedOutside(double x,double y,int left,int top,int button) {
        return !InventoryFrame.bounds(width,height).contains(uiOffsetX+x*uiScale,uiOffsetY+y*uiScale);
    }

    private double toUiY(double y) {
        return (y - uiOffsetY) / uiScale;
    }

    private void enableGridScissor(GuiGraphics graphics) {
        // GuiGraphics scissors ignore PoseStack transforms in 1.20.1.
        int x = leftPos + stashX;
        int y = topPos + StashMenu.GRID_Y;
        // Include the outer top/left border, otherwise the original cell dividers remain exposed.
        graphics.enableScissor((int) Math.floor(uiOffsetX + (x - 1) * uiScale),
                (int) Math.floor(uiOffsetY + (y - 1) * uiScale),
                (int) Math.floor(uiOffsetX + (x + GRID_WIDTH - 1) * uiScale),
                (int) Math.floor(uiOffsetY + (y + menu.visibleRows() * 18 - 1) * uiScale));
    }

    private void renderFootprintTooltip(GuiGraphics graphics, Slot slot, int mouseX, int mouseY) {
        ItemStack stack = slot.getItem();
        int x = leftPos + slot.x;
        int y = topPos + slot.y;
        int right = Math.min(x + StashMenu.footprintWidth(stack) * 18, leftPos + stashX + GRID_WIDTH);
        int bottom = Math.min(y + StashMenu.footprintHeight(stack) * 18,
                topPos + StashMenu.GRID_Y + menu.visibleRows() * 18);
        StashItemTooltip.render(graphics, font, stack, getTooltipFromContainerItem(stack), width, height,
                (int) (uiOffsetX + x * uiScale),
                (int) (uiOffsetY + Math.max(y, topPos + StashMenu.GRID_Y) * uiScale),
                (int) (uiOffsetX + right * uiScale), (int) (uiOffsetY + bottom * uiScale), mouseX, mouseY);
    }

    private void renderExpandedItems(GuiGraphics graphics) {
        graphics.flush();
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 100);
        enableGridScissor(graphics);
        try {
            for (StashSlot slot : menu.stashDisplaySlots()) {
                ItemStack stack = menu.stashStackAtStorageIndex(menu.storageIndexForViewSlot(slot.viewSlot()));
                if (!intersectsGrid(slot, stack)) continue;
                if (stack.isEmpty()) continue;
                int footprintWidth = StashMenu.footprintWidth(stack);
                int footprintHeight = StashMenu.footprintHeight(stack);
                int itemX = leftPos + slot.x;
                int itemY = topPos + slot.y;
                if (!StashMenu.hasExpandedFootprint(stack)) {
                    graphics.renderItem(stack, itemX, itemY);
                    graphics.renderItemDecorations(font, stack, itemX, itemY);
                    continue;
                }
                int itemWidth = footprintWidth * 18 - 1;
                int itemHeight = footprintHeight * 18 - 1;
                int border = !highlightedCategory.isEmpty() && highlightedCategory.equals(StashMenu.gunCategory(stack))
                        ? 0xFF64FF35 : 0xFF929DA5;
                graphics.fill(itemX - 1, itemY - 1, itemX + itemWidth, itemY + itemHeight, border);
                graphics.fill(itemX, itemY, itemX + itemWidth - 1, itemY + itemHeight - 1, 0xFF182931);
                renderFootprintPreview(graphics, stack, itemX + 1, itemY + 1,
                        itemWidth - 2, itemHeight - 2, menu.isOpenCaseStorageIndex(menu.storageIndexForViewSlot(slot.viewSlot())));
                graphics.renderItemDecorations(font, stack,
                        itemX + (footprintWidth - 1) * 18, itemY + (footprintHeight - 1) * 18);
            }
        } finally {
            graphics.flush();
            graphics.disableScissor();
            graphics.pose().popPose();
        }
    }

    private boolean intersectsGrid(Slot slot, ItemStack stack) {
        return !stack.isEmpty() && slot.y < StashMenu.GRID_Y + menu.visibleRows() * 18
                && slot.y + StashMenu.footprintHeight(stack) * 18 > StashMenu.GRID_Y;
    }

    private void renderFootprintPreview(GuiGraphics graphics, ItemStack stack, int x, int y, int pixelWidth, int pixelHeight) {
        renderFootprintPreview(graphics,stack,x,y,pixelWidth,pixelHeight,false);
    }

    private void renderFootprintPreview(GuiGraphics graphics, ItemStack stack, int x, int y, int pixelWidth, int pixelHeight, boolean caseOpen) {
        InventoryItemPreview.footprint(graphics, stack, x, y, pixelWidth, pixelHeight, caseOpen);
    }

}
