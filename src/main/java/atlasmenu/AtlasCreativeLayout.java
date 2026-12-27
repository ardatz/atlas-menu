package atlasmenu;

import atlasmenu.mixin.AbstractContainerScreenAccessor;
import atlasmenu.mixin.SlotAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import org.joml.Matrix3x2fStack;

import java.util.List;

/**
 * Wide modern dashboard layout and renderer for the redesigned CreativeModeInventoryScreen.
 */
public final class AtlasCreativeLayout {
    public static final class Metrics {
        public final boolean compact;
        public final int imageWidth;
        public final int imageHeight;
        public final int outerPad;
        public final int headerH;
        public final int tileSize;
        public final int tilePad;
        public final int tileRadius;

        // Left vertical category rail
        public final int railX, railY, railW, railH;
        public final int railPad, railRowH;

        // Right top card (item grid OR survival inventory)
        public final int gridCardX, gridCardY, gridCardW, gridCardH;
        public final int searchX, searchY, searchW, searchH;
        public final int gridStartX, gridStartY, gridPitch;
        public final int scrollTrackX, scrollTrackY, scrollTrackW, scrollTrackH;
        public final int scrollHitX, scrollHitW;

        // Survival-inventory tab inside right top card
        public final int armorStartX, armorStartY, armorPitch;
        public final int modelX0, modelY0, modelX1, modelY1, modelScale;
        public final int offhandX, offhandY;
        public final int invStartX, invStartY, invPitch;

        // Right bottom card (hotbar + delete-item slot)
        public final int hotbarCardX, hotbarCardY, hotbarCardW, hotbarCardH;
        public final int hotbarStartX, hotbarStartY, hotbarPitch;
        public final int trashDividerX, trashX, trashY;

        Metrics(int screenW, int screenH) {
            // compact already from GUI scale 3 at 1080p (640x360): the wide layout filled three quarters of the screen
            this.compact = AtlasInventoryLayout.isCompact(screenW, screenH);
            if (this.compact) {
                this.outerPad = 6;
                this.headerH = 18;
                int cardGap = 5;
                this.tileSize = 18;
                this.tilePad = 1;
                this.tileRadius = 4;

                int contentTop = this.outerPad + this.headerH;
                this.railX = this.outerPad;
                this.railY = contentTop;
                this.railW = 122;
                this.railH = 189;
                this.railPad = 3;
                this.railRowH = 13;

                this.gridCardX = this.railX + this.railW + cardGap;
                this.gridCardY = contentTop;
                this.gridCardW = 210;
                this.gridCardH = 148;

                this.searchW = 84;
                this.searchH = 13;
                this.searchX = this.gridCardX + this.gridCardW - this.searchW - 6;
                this.searchY = this.gridCardY + 4;

                this.gridPitch = 19;
                this.gridStartX = this.gridCardX + 9 + this.tilePad;
                this.gridStartY = this.gridCardY + 36 + this.tilePad;

                this.scrollTrackW = 6;
                this.scrollTrackX = this.gridCardX + this.gridCardW - 16;
                this.scrollTrackY = this.gridCardY + 36;
                this.scrollTrackH = 4 * this.gridPitch + this.tileSize;
                this.scrollHitX = this.scrollTrackX - 5;
                this.scrollHitW = 16;

                this.armorPitch = 20;
                this.armorStartX = this.gridCardX + 9 + this.tilePad;
                this.armorStartY = this.gridCardY + 26 + this.tilePad;
                this.modelX0 = this.gridCardX + 66;
                this.modelY0 = this.gridCardY + 20;
                this.modelX1 = this.gridCardX + 116;
                this.modelY1 = this.gridCardY + 78;
                this.modelScale = 22;
                this.offhandX = this.gridCardX + 130 + this.tilePad;
                this.offhandY = this.gridCardY + 38 + this.tilePad;
                this.invPitch = 19;
                this.invStartX = this.gridCardX + 9 + this.tilePad;
                this.invStartY = this.gridCardY + 86 + this.tilePad;

                this.hotbarCardX = this.gridCardX;
                this.hotbarCardY = this.gridCardY + this.gridCardH + cardGap;
                this.hotbarCardW = this.gridCardW;
                this.hotbarCardH = 36;
                this.hotbarPitch = 19;
                this.hotbarStartX = this.hotbarCardX + 9 + this.tilePad;
                this.hotbarStartY = this.hotbarCardY + 14 + this.tilePad;
                this.trashDividerX = this.hotbarCardX + 183;
                this.trashX = this.hotbarCardX + 188 + this.tilePad;
                this.trashY = this.hotbarStartY;

                this.imageWidth = this.gridCardX + this.gridCardW + this.outerPad;
                this.imageHeight = this.railY + this.railH + this.outerPad;
            } else {
                this.outerPad = 10;
                this.headerH = 26;
                int cardGap = 8;
                this.tileSize = 20;
                this.tilePad = 2;
                this.tileRadius = 5;

                int contentTop = this.outerPad + this.headerH;
                this.railX = this.outerPad;
                this.railY = contentTop;
                this.railW = 152;
                this.railH = 240;
                this.railPad = 4;
                this.railRowH = 16;

                this.gridCardX = this.railX + this.railW + cardGap;
                this.gridCardY = contentTop;
                this.gridCardW = 266;
                this.gridCardH = 180;

                this.searchW = 104;
                this.searchH = 15;
                this.searchX = this.gridCardX + this.gridCardW - this.searchW - 10;
                this.searchY = this.gridCardY + 6;

                this.gridPitch = 23;
                this.gridStartX = this.gridCardX + 16 + this.tilePad;
                this.gridStartY = this.gridCardY + 42 + this.tilePad;

                this.scrollTrackW = 6;
                this.scrollTrackX = this.gridCardX + this.gridCardW - 20;
                this.scrollTrackY = this.gridCardY + 42;
                this.scrollTrackH = 4 * this.gridPitch + this.tileSize;
                this.scrollHitX = this.scrollTrackX - 6;
                this.scrollHitW = 18;

                this.armorPitch = 22;
                this.armorStartX = this.gridCardX + 16 + this.tilePad;
                this.armorStartY = this.gridCardY + 32 + this.tilePad;
                this.modelX0 = this.gridCardX + 74;
                this.modelY0 = this.gridCardY + 24;
                this.modelX1 = this.gridCardX + 132;
                this.modelY1 = this.gridCardY + 90;
                this.modelScale = 26;
                this.offhandX = this.gridCardX + 146 + this.tilePad;
                this.offhandY = this.gridCardY + 46 + this.tilePad;
                this.invPitch = 22;
                this.invStartX = this.gridCardX + 16 + this.tilePad;
                this.invStartY = this.gridCardY + 98 + this.tilePad;

                this.hotbarCardX = this.gridCardX;
                this.hotbarCardY = this.gridCardY + this.gridCardH + cardGap;
                this.hotbarCardW = this.gridCardW;
                this.hotbarCardH = 52;
                this.hotbarPitch = 22;
                this.hotbarStartX = this.hotbarCardX + 16 + this.tilePad;
                this.hotbarStartY = this.hotbarCardY + 22 + this.tilePad;
                this.trashDividerX = this.hotbarCardX + 221;
                this.trashX = this.hotbarCardX + 230 + this.tilePad;
                this.trashY = this.hotbarStartY;

                this.imageWidth = this.gridCardX + this.gridCardW + this.outerPad;
                this.imageHeight = this.railY + this.railH + this.outerPad;
            }
        }

        /** Side of the square survival inventory button under the category list. */
        public static final int INV_BUTTON = 20;

        public int railBoxH() {
            return this.railH - INV_BUTTON - 4;
        }

        public int invButtonY() {
            return this.railY + this.railH - INV_BUTTON;
        }

        public int railInnerTop() {
            return this.railY + this.railPad;
        }

        public int railInnerBottom() {
            return this.railY + this.railBoxH() - this.railPad;
        }

        public int railInnerHeight() {
            return this.railBoxH() - this.railPad * 2;
        }
    }

    private AtlasCreativeLayout() {
    }

    public static Metrics computeMetrics(int screenW, int screenH) {
        return new Metrics(screenW, screenH);
    }

    public static Metrics applyDimensions(CreativeModeInventoryScreen screen) {
        Metrics m = computeMetrics(screen.width, screen.height);
        AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) screen;
        acc.atlasmenu$setImageWidth(m.imageWidth);
        acc.atlasmenu$setImageHeight(m.imageHeight);
        return m;
    }

    /** Categories as listed: search first, the survival inventory left out (it has its own button). */
    private static List<CreativeModeTab> listedTabs() {
        List<CreativeModeTab> listed = new java.util.ArrayList<>();
        for (CreativeModeTab tab : CreativeModeTabs.tabs()) {
            if (tab.getType() == CreativeModeTab.Type.SEARCH) {
                listed.add(0, tab);
            } else if (tab.getType() != CreativeModeTab.Type.INVENTORY) {
                listed.add(tab);
            }
        }
        return listed;
    }

    public static int maxRailScroll(Metrics m, int tabCount) {
        int contentH = listedTabs().size() * m.railRowH;
        return Math.max(0, contentH - m.railInnerHeight());
    }

    public static void layoutSlots(
            CreativeModeInventoryScreen screen,
            Metrics m,
            boolean inventoryOpen,
            Slot destroyItemSlot
    ) {
        if (m == null) {
            return;
        }
        AbstractContainerMenu menu = screen.getMenu();
        if (menu == null || menu.slots == null) {
            return;
        }
        int count = menu.slots.size();
        if (inventoryOpen) {
            // Survival Inventory tab inside Creative:
            // 0..4: hidden crafting slots (-2000, -2000)
            // 5..8: armor slots (2x2 grid)
            // 9..35: main 3x9 player inventory
            // 36..44: 1x9 hotbar
            // 45: offhand / shield slot
            // 46 (destroyItemSlot): trash slot
            for (int i = 0; i < count; i++) {
                Slot slot = menu.slots.get(i);
                if (slot == null) {
                    continue;
                }
                SlotAccessor sa = (SlotAccessor) slot;
                if (slot == destroyItemSlot) {
                    sa.atlasmenu$setX(m.trashX);
                    sa.atlasmenu$setY(m.trashY);
                } else if (i < 5) {
                    sa.atlasmenu$setX(-2000);
                    sa.atlasmenu$setY(-2000);
                } else if (i < 9) {
                    int ai = i - 5;
                    int col = ai / 2;
                    int row = ai % 2;
                    sa.atlasmenu$setX(m.armorStartX + col * m.armorPitch);
                    sa.atlasmenu$setY(m.armorStartY + row * m.armorPitch);
                } else if (i < 36) {
                    int idx = i - 9;
                    int col = idx % 9;
                    int row = idx / 9;
                    sa.atlasmenu$setX(m.invStartX + col * m.invPitch);
                    sa.atlasmenu$setY(m.invStartY + row * m.invPitch);
                } else if (i < 45) {
                    int col = i - 36;
                    sa.atlasmenu$setX(m.hotbarStartX + col * m.hotbarPitch);
                    sa.atlasmenu$setY(m.hotbarStartY);
                } else if (i == 45) {
                    sa.atlasmenu$setX(m.offhandX);
                    sa.atlasmenu$setY(m.offhandY);
                }
            }
        } else {
            // Normal / Search / Saved Hotbars tab:
            // 0..44: 5x9 item grid
            // 45..53: 1x9 hotbar
            for (int i = 0; i < count; i++) {
                Slot slot = menu.slots.get(i);
                if (slot == null) {
                    continue;
                }
                SlotAccessor sa = (SlotAccessor) slot;
                if (i < 45) {
                    int col = i % 9;
                    int row = i / 9;
                    sa.atlasmenu$setX(m.gridStartX + col * m.gridPitch);
                    sa.atlasmenu$setY(m.gridStartY + row * m.gridPitch);
                } else if (i < 54) {
                    int col = i - 45;
                    sa.atlasmenu$setX(m.hotbarStartX + col * m.hotbarPitch);
                    sa.atlasmenu$setY(m.hotbarStartY);
                }
            }
        }
    }

    public static void positionSearchBox(CreativeModeInventoryScreen screen, Metrics m, EditBox searchBox) {
        if (m == null || searchBox == null) {
            return;
        }
        AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) screen;
        int lp = acc.atlasmenu$getLeftPos();
        int tp = acc.atlasmenu$getTopPos();
        searchBox.setX(lp + m.searchX + 6);
        searchBox.setY(tp + m.searchY + (m.compact ? 3 : 4));
        searchBox.setWidth(Math.max(40, m.searchW - 22));
    }

    public static boolean isInTabRow(Metrics m, List<CreativeModeTab> tabs, CreativeModeTab tab, double relX, double relY, int railScroll) {
        if (m == null || tab == null || tabs == null) {
            return false;
        }
        if (tab.getType() == CreativeModeTab.Type.INVENTORY) {
            return relX >= m.railX && relX < m.railX + Metrics.INV_BUTTON
                    && relY >= m.invButtonY() && relY < m.invButtonY() + Metrics.INV_BUTTON;
        }
        if (relX < m.railX + 2 || relX >= m.railX + m.railW - 2) {
            return false;
        }
        if (relY < m.railInnerTop() || relY >= m.railInnerBottom()) {
            return false;
        }
        int idx = listedTabs().indexOf(tab);
        if (idx < 0) {
            return false;
        }
        int ry = m.railInnerTop() + idx * m.railRowH - railScroll;
        return relY >= ry && relY < ry + m.railRowH;
    }

    public static boolean isInRail(Metrics m, double relX, double relY) {
        return m != null
                && relX >= m.railX && relX < m.railX + m.railW
                && relY >= m.railY && relY < m.railY + m.railH;
    }

    public static boolean isInSearchPill(Metrics m, double relX, double relY) {
        return m != null
                && relX >= m.searchX && relX < m.searchX + m.searchW
                && relY >= m.searchY && relY < m.searchY + m.searchH;
    }

    public static void renderCreativeDashboard(
            GuiGraphicsExtractor g,
            CreativeModeInventoryScreen screen,
            Metrics m,
            CreativeModeTab selectedTab,
            EditBox searchBox,
            Slot destroyItemSlot,
            boolean canScroll,
            boolean scrolling,
            boolean insideScrollbar,
            float scrollOffs,
            int railScroll,
            int mouseX,
            int mouseY,
            float partialTick
    ) {
        if (m == null) {
            return;
        }
        AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) screen;
        int lp = acc.atlasmenu$getLeftPos();
        int tp = acc.atlasmenu$getTopPos();
        int iw = acc.atlasmenu$getImageWidth();
        int ih = acc.atlasmenu$getImageHeight();
        Font font = screen.getFont();
        Minecraft mc = Minecraft.getInstance();

        int outerR = m.compact ? 10 : 12;
        int cardR = m.compact ? 7 : 9;

        // 1. Outer glass dashboard shell
        AtlasTheme.drawSoftShadow(g, lp, tp, iw, ih, outerR, m.compact ? 5 : 8, 0.92f);
        AtlasTheme.fillRoundedRectGradient(g, lp, tp, iw, ih, outerR,
                AtlasTheme.withAlpha(0x16132B, 0.94f),
                AtlasTheme.withAlpha(0x0F0D1F, 0.96f));
        AtlasTheme.drawRoundedStroke(g, lp, tp, iw, ih, outerR, AtlasTheme.withAlpha(0x5E4E8A, 0.85f));
        int shimmerW = iw - 32;
        if (shimmerW > 8) {
            AtlasTheme.fillRoundedRect(g, lp + (iw - shimmerW) / 2, tp + 1, shimmerW, 2, 1,
                    AtlasTheme.withAlpha(0x49D0C0, 0.72f));
        }

        // 2. Smooth-font Header bar
        if (font != null) {
            int hx = lp + m.outerPad + 2;
            int hy = tp + (m.compact ? 5 : 8);
            int barH = m.compact ? 10 : 13;
            AtlasTheme.fillRoundedRect(g, hx, hy, 3, barH, 1, 0xFFE39A55);

            float titleScale = m.compact ? 1.0f : 1.20f;
            AtlasTheme.drawHeadline(g, font, atlasmenu.AtlasLang.t("Yaratıcı"), hx + 8, hy + (m.compact ? 0.5f : 1.0f), titleScale, 0xFFFAF5EE);

            // Active category pill in header right
            String badge = atlasmenu.AtlasLang.t("YARATICI MOD");
            int pillW = font.width(badge) + 12;
            int pillH = m.compact ? 12 : 14;
            int pillX = lp + iw - m.outerPad - pillW;
            int pillY = tp + (m.compact ? 4 : 6);
            AtlasTheme.fillRoundedRect(g, pillX, pillY, pillW, pillH, pillH / 2, AtlasTheme.withAlpha(0x211B3B, 0.90f));
            AtlasTheme.drawRoundedStroke(g, pillX, pillY, pillW, pillH, pillH / 2, AtlasTheme.withAlpha(0x49D0C0, 0.65f));
            g.text(font, badge, pillX + 6, pillY + (pillH - font.lineHeight) / 2 + 1,
                    AtlasTheme.withAlpha(0x7AE8DC, 0.95f), false);
        }

        // 3. Left Vertical Category Rail
        int rx = lp + m.railX;
        int ry = tp + m.railY;
        AtlasTheme.fillRoundedRectGradient(g, rx, ry, m.railW, m.railBoxH(), cardR,
                AtlasTheme.withAlpha(0x1B1734, 0.90f),
                AtlasTheme.withAlpha(0x131026, 0.94f));
        AtlasTheme.drawRoundedStroke(g, rx, ry, m.railW, m.railBoxH(), cardR, AtlasTheme.withAlpha(0x4A3D6E, 0.78f));

        List<CreativeModeTab> tabs = listedTabs();
        int relMx = mouseX - lp;
        int relMy = mouseY - tp;
        int clipTop = tp + m.railInnerTop();
        int clipBot = tp + m.railInnerBottom();

        g.enableScissor(rx + 2, clipTop, rx + m.railW - 2, clipBot);
        for (int i = 0; i < tabs.size(); i++) {
            CreativeModeTab tab = tabs.get(i);
            if (tab == null) {
                continue;
            }
            int rowY = clipTop + i * m.railRowH - railScroll;
            if (rowY + m.railRowH < clipTop || rowY > clipBot) {
                continue;
            }
            boolean isSel = (tab == selectedTab);
            boolean isHov = relMx >= m.railX + 2 && relMx < m.railX + m.railW - 2
                    && relMy >= Math.max(m.railInnerTop(), rowY - tp)
                    && relMy < Math.min(m.railInnerBottom(), rowY - tp + m.railRowH);

            int chipX = rx + 4;
            int chipW = m.railW - 8;
            int chipH = m.railRowH - 1;
            int chipR = 4;

            if (isSel) {
                AtlasTheme.fillRoundedRectGradient(g, chipX, rowY, chipW, chipH, chipR,
                        AtlasTheme.withAlpha(0x2D254F, 0.96f),
                        AtlasTheme.withAlpha(0x211B3D, 0.96f));
                AtlasTheme.drawRoundedStroke(g, chipX, rowY, chipW, chipH, chipR,
                        AtlasTheme.withAlpha(0xE39A55, 0.92f));
                AtlasTheme.fillRoundedRect(g, chipX + 1, rowY + 3, 2, Math.max(4, chipH - 6), 1,
                        0xFFE39A55);
            } else if (isHov) {
                AtlasTheme.fillRoundedRect(g, chipX, rowY, chipW, chipH, chipR,
                        AtlasTheme.withAlpha(0x251F42, 0.85f));
                AtlasTheme.drawRoundedStroke(g, chipX, rowY, chipW, chipH, chipR,
                        AtlasTheme.withAlpha(0x49D0C0, 0.65f));
            }

            // Scaled item icon on left of chip
            float iconScale = m.compact ? 0.68f : 0.78f;
            float iconPx = 16.0f * iconScale;
            float iconX = chipX + 5.0f;
            float iconY = rowY + (chipH - iconPx) * 0.5f;
            Matrix3x2fStack pose = g.pose();
            pose.pushMatrix();
            pose.translate(iconX, iconY);
            pose.scale(iconScale, iconScale);
            g.item(tab.getIconItem(), 0, 0);
            pose.popMatrix();

            // Category name next to icon
            if (font != null) {
                String rawName = tab.getDisplayName() != null ? tab.getDisplayName().getString() : "";
                float txtScale = m.compact ? 0.78f : 0.86f;
                int textStartX = chipX + (m.compact ? 19 : 22);
                int maxTextW = Math.max(20, (int) ((chipX + chipW - 4 - textStartX) / txtScale));
                String trimmed = AtlasCustomScreen.trimToWidth(font, rawName, maxTextW);
                int textCol = isSel ? 0xFFFAF5EE : (isHov ? 0xFFEDE8F5 : 0xFFB8AFC9);
                pose.pushMatrix();
                pose.translate(textStartX, rowY + (chipH - font.lineHeight * txtScale) * 0.5f + 0.5f);
                pose.scale(txtScale, txtScale);
                g.text(font, trimmed, 0, 0, textCol, false);
                pose.popMatrix();
            }
        }
        g.disableScissor();

        // Subtle rail scroll thumb if more tabs than fit
        int maxRail = maxRailScroll(m, tabs.size());
        if (maxRail > 0) {
            float frac = (float) railScroll / (float) maxRail;
            int thumbH = Math.max(18, Math.round(m.railInnerHeight() * ((float) m.railInnerHeight() / (tabs.size() * m.railRowH))));
            int thumbY = clipTop + Math.round((m.railInnerHeight() - thumbH) * frac);
            AtlasTheme.fillRoundedRect(g, rx + m.railW - 4, thumbY, 2, thumbH, 1, AtlasTheme.withAlpha(0x49D0C0, 0.75f));
        }

        // Survival inventory: icon-only button in the bottom left corner
        for (CreativeModeTab tab : CreativeModeTabs.tabs()) {
            if (tab.getType() != CreativeModeTab.Type.INVENTORY) {
                continue;
            }
            int size = Metrics.INV_BUTTON;
            int by = tp + m.invButtonY();
            boolean selected = tab == selectedTab;
            boolean hovered = isInTabRow(m, tabs, tab, relMx, relMy, 0);
            AtlasTheme.fillRoundedRect(g, rx, by, size, size, 6,
                    AtlasTheme.withAlpha(selected ? 0x2D254F : (hovered ? 0x251F42 : 0x1B1734), 0.96f));
            AtlasTheme.drawRoundedStroke(g, rx, by, size, size, 6,
                    AtlasTheme.withAlpha(selected ? 0xE39A55 : (hovered ? 0x49D0C0 : 0x4A3D6E), 0.92f));
            g.item(tab.getIconItem(), rx + (size - 16) / 2, by + (size - 16) / 2);
        }

        // 4. Right Top Card: Item Grid OR Survival Inventory
        int gx = lp + m.gridCardX;
        int gy = tp + m.gridCardY;
        AtlasTheme.fillRoundedRectGradient(g, gx, gy, m.gridCardW, m.gridCardH, cardR,
                AtlasTheme.withAlpha(0x1E1A39, 0.88f),
                AtlasTheme.withAlpha(0x15122A, 0.92f));
        AtlasTheme.drawRoundedStroke(g, gx, gy, m.gridCardW, m.gridCardH, cardR, AtlasTheme.withAlpha(0x4A3D6E, 0.76f));

        boolean invOpen = screen.isInventoryOpen();

        // Card header title
        if (font != null && selectedTab != null) {
            int dotX = gx + (m.compact ? 8 : 11);
            int labelY = gy + (m.compact ? 6 : 9);
            AtlasTheme.fillCircle(g, dotX + 1, labelY + 4, 2, invOpen ? 0xFF49D0C0 : 0xFFE39A55);
            String tabTitle = selectedTab.getDisplayName() != null ? selectedTab.getDisplayName().getString() : "";
            int maxTitleW = invOpen ? (m.gridCardW - 28) : (m.searchX - m.gridCardX - 24);
            float lblScale = m.compact ? 0.85f : 0.95f;
            String trimmed = AtlasCustomScreen.trimToWidth(font, tabTitle, Math.max(24, (int) (maxTitleW / lblScale)));
            Matrix3x2fStack pose = g.pose();
            pose.pushMatrix();
            pose.translate(dotX + 7, labelY);
            pose.scale(lblScale, lblScale);
            g.text(font, trimmed, 0, 0, AtlasTheme.withAlpha(0xFAF5EE, 0.96f), false);
            pose.popMatrix();
        }

        // Search field pill (live EditBox on Search tab; clickable shortcut pill on other non-inventory tabs)
        if (!invOpen) {
            int sbx = lp + m.searchX;
            int sby = tp + m.searchY;
            boolean searchActive = (searchBox != null && searchBox.isVisible());
            boolean focused = searchActive && searchBox.isFocused();
            boolean searchHover = isInSearchPill(m, relMx, relMy);

            AtlasTheme.fillRoundedRectGradient(g, sbx, sby, m.searchW, m.searchH, 5,
                    AtlasTheme.withAlpha(focused ? 0x16122B : 0x0F0C1E, 0.95f),
                    AtlasTheme.withAlpha(focused ? 0x1D1737 : 0x151128, 0.95f));
            int sBorder = focused ? 0xE39A55 : (searchHover ? 0x49D0C0 : 0x4E3F73);
            AtlasTheme.drawRoundedStroke(g, sbx, sby, m.searchW, m.searchH, 5, AtlasTheme.withAlpha(sBorder, 0.90f));
            AtlasTheme.drawVectorSearch(g, sbx + m.searchW - 8.5f, sby + m.searchH * 0.5f - 0.5f, 2.5f,
                    AtlasTheme.withAlpha(focused ? 0xE39A55 : 0x9C92B8, 0.88f));

            if (searchActive) {
                searchBox.extractRenderState(g, mouseX, mouseY, partialTick);
            } else if (font != null) {
                float phScale = m.compact ? 0.78f : 0.84f;
                Matrix3x2fStack pose = g.pose();
                pose.pushMatrix();
                pose.translate(sbx + 6, sby + (m.searchH - font.lineHeight * phScale) * 0.5f + 0.5f);
                pose.scale(phScale, phScale);
                g.text(font, atlasmenu.AtlasLang.t("Ara..."), 0, 0, AtlasTheme.withAlpha(searchHover ? 0xD8CEE8 : 0x8F85A8, 0.85f), false);
                pose.popMatrix();
            }
        }

        // Custom scrollbar on right edge of grid card
        if (!invOpen && selectedTab != null && selectedTab.canScroll()) {
            int trackX = lp + m.scrollTrackX;
            int trackY = tp + m.scrollTrackY;
            AtlasTheme.fillRoundedRect(g, trackX, trackY, m.scrollTrackW, m.scrollTrackH, 3,
                    AtlasTheme.withAlpha(0x0B0918, 0.88f));
            AtlasTheme.drawRoundedStroke(g, trackX, trackY, m.scrollTrackW, m.scrollTrackH, 3,
                    AtlasTheme.withAlpha(0x3D315C, 0.68f));

            boolean over = canScroll && (scrolling || insideScrollbar);
            int thumbH = 16;
            int thumbY = trackY + Math.round((m.scrollTrackH - thumbH) * Math.clamp(scrollOffs, 0.0f, 1.0f));
            int thumbCol = !canScroll ? 0x352D4F : (over ? 0xE39A55 : 0x49D0C0);
            AtlasTheme.fillRoundedRect(g, trackX - 2, thumbY, m.scrollTrackW + 4, thumbH, 4,
                    AtlasTheme.withAlpha(thumbCol, canScroll ? (over ? 0.96f : 0.82f) : 0.55f));
            if (canScroll) {
                AtlasTheme.drawRoundedStroke(g, trackX - 2, thumbY, m.scrollTrackW + 4, thumbH, 4,
                        AtlasTheme.withAlpha(over ? 0xFFF2DB : 0x7AE8DC, 0.68f));
            }
        }

        // Survival Inventory pedestal & 3D player model
        if (invOpen) {
            int pedX = lp + m.modelX0;
            int pedY = tp + m.modelY0;
            int pedW = m.modelX1 - m.modelX0;
            int pedH = m.modelY1 - m.modelY0;
            AtlasTheme.fillRoundedRectGradient(g, pedX, pedY, pedW, pedH, 6,
                    AtlasTheme.withAlpha(0x0B091A, 0.90f),
                    AtlasTheme.withAlpha(0x16122E, 0.92f));
            AtlasTheme.drawRoundedStroke(g, pedX, pedY, pedW, pedH, 6, AtlasTheme.withAlpha(0x46396B, 0.80f));
            AtlasTheme.fillRoundedRect(g, pedX + 8, pedY + pedH - 6, Math.max(8, pedW - 16), 2, 1,
                    AtlasTheme.withAlpha(0x49D0C0, 0.28f));

            if (mc != null && mc.player != null) {
                InventoryScreen.extractEntityInInventoryFollowsMouse(
                        g,
                        pedX,
                        pedY,
                        pedX + pedW,
                        pedY + pedH,
                        m.modelScale,
                        0.0625f,
                        (float) mouseX,
                        (float) mouseY,
                        mc.player
                );
            }
        }

        // 5. Right Bottom Card: Hotbar (+ Delete-Item slot on Survival tab)
        int hx = lp + m.hotbarCardX;
        int hy = tp + m.hotbarCardY;
        AtlasTheme.fillRoundedRectGradient(g, hx, hy, m.hotbarCardW, m.hotbarCardH, cardR,
                AtlasTheme.withAlpha(0x1E1A39, 0.88f),
                AtlasTheme.withAlpha(0x15122A, 0.92f));
        AtlasTheme.drawRoundedStroke(g, hx, hy, m.hotbarCardW, m.hotbarCardH, cardR, AtlasTheme.withAlpha(0x4A3D6E, 0.76f));

        if (font != null) {
            int dotX = hx + (m.compact ? 8 : 11);
            int labelY = hy + (m.compact ? 4 : 6);
            AtlasTheme.fillCircle(g, dotX + 1, labelY + 4, 2, 0xFFA78BFA);
            float lblScale = m.compact ? 0.76f : 0.84f;
            Matrix3x2fStack pose = g.pose();
            pose.pushMatrix();
            pose.translate(dotX + 7, labelY);
            pose.scale(lblScale, lblScale);
            g.text(font, atlasmenu.AtlasLang.t("HIZLI ERİŞİM"), 0, 0, AtlasTheme.withAlpha(0xB8AFC9, 0.92f), false);
            pose.popMatrix();
        }

        if (invOpen && destroyItemSlot != null) {
            g.fill(lp + m.trashDividerX, hy + 10, lp + m.trashDividerX + 1, hy + m.hotbarCardH - 8,
                    AtlasTheme.withAlpha(0x524378, 0.72f));
        }

        // 6. Rounded slot tiles behind every active visible slot
        AbstractContainerMenu menu = screen.getMenu();
        if (menu != null && menu.slots != null) {
            for (int i = 0; i < menu.slots.size(); i++) {
                Slot slot = menu.slots.get(i);
                if (slot == null || !slot.isActive() || slot.x < 0 || slot.y < 0 || slot.x >= iw || slot.y >= ih) {
                    continue;
                }
                int sx = lp + slot.x - m.tilePad;
                int sy = tp + slot.y - m.tilePad;
                if (slot == destroyItemSlot) {
                    AtlasTheme.fillRoundedRectGradient(g, sx, sy, m.tileSize, m.tileSize, m.tileRadius,
                            AtlasTheme.withAlpha(0x3B1626, 0.94f),
                            AtlasTheme.withAlpha(0x28101C, 0.96f));
                    AtlasTheme.drawRoundedStroke(g, sx, sy, m.tileSize, m.tileSize, m.tileRadius,
                            AtlasTheme.withAlpha(0xF06A78, 0.86f));
                    AtlasTheme.drawVectorTrash(g, sx + m.tilePad, sy + m.tilePad, 16,
                            AtlasTheme.withAlpha(0xF06A78, 0.80f));
                } else {
                    boolean inHotbar = slot.y >= m.hotbarCardY;
                    boolean isArmor = invOpen && i >= 5 && i < 9;
                    boolean isOffhand = invOpen && i == 45;
                    int accent = isOffhand ? 0x49D0C0 : (isArmor ? 0x7A68A8 : 0);
                    AtlasTheme.drawSlotTile(g, sx, sy, m.tileSize, m.tileRadius, 1.0f, false, accent);
                    if (inHotbar) {
                        int pipW = 6;
                        g.fill(sx + (m.tileSize - pipW) / 2, sy + m.tileSize - 2,
                                sx + (m.tileSize + pipW) / 2, sy + m.tileSize - 1,
                                AtlasTheme.withAlpha(0x49D0C0, 0.42f));
                    }
                }
            }
        }
    }
}
