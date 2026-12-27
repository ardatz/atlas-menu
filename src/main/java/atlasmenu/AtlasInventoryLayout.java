package atlasmenu;

import atlasmenu.mixin.AbstractContainerScreenAccessor;
import atlasmenu.mixin.SlotAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.inventory.Slot;
import org.joml.Matrix3x2fStack;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Wide dashboard layout engine and renderer for the rebuilt Survival InventoryScreen.
 */
public final class AtlasInventoryLayout {
    public static final class Metrics {
        public final boolean compact;
        /** The recipe book is open and there is no room for both: the character column is left out. */
        public final boolean slim;
        public final int imageWidth;
        public final int imageHeight;
        public final int outerPad;
        public final int headerH;
        public final int tileSize;
        public final int tilePad;
        public final int tileRadius;

        public final int leftCardX, leftCardY, leftCardW, leftCardH;
        public final int modelX0, modelY0, modelX1, modelY1, modelScale;
        public final int armorDividerY;

        public final int craftCardX, craftCardY, craftCardW, craftCardH;
        public final int craftArrowX, craftArrowY, craftArrowLen;
        public final int recipeBtnX, recipeBtnY;

        public final int invCardX, invCardY, invCardW, invCardH;
        public final int hotbarDividerY;

        Metrics(int screenW, int screenH) {
            // compact already from GUI scale 3 at 1080p (640x360): the wide layout filled three quarters of the screen
            this.compact = isCompact(screenW, screenH);
            int fullWidth = this.compact ? 8 + 108 + 7 + 190 + 8 : 12 + 142 + 10 + 220 + 12;
            // tab rail, book, gap, panel and a margin, as AbstractRecipeBookScreenMixin measures it
            this.slim = bookOpen() && 30 + 147 + (this.compact ? 8 : 10) + fullWidth + 12 > screenW;
            if (this.compact) {
                this.outerPad = 8;
                this.headerH = 20;
                int cardGap = 7;
                int columnGap = this.slim ? 0 : cardGap;
                this.tileSize = 18;
                this.tilePad = 1;
                this.tileRadius = 4;

                this.leftCardW = this.slim ? 0 : 108;
                this.craftCardW = 190;
                this.invCardW = 190;
                this.imageWidth = this.outerPad + this.leftCardW + columnGap + this.invCardW + this.outerPad;

                int contentTop = this.outerPad + this.headerH;
                this.craftCardX = this.outerPad + this.leftCardW + columnGap;
                this.craftCardY = contentTop;
                this.craftCardH = 58;
                this.craftArrowX = this.craftCardX + 55;
                this.craftArrowY = this.craftCardY + 34;
                this.craftArrowLen = 20;
                this.recipeBtnX = this.craftCardX + this.craftCardW - 28;
                this.recipeBtnY = this.craftCardY + 25;

                this.invCardX = this.craftCardX;
                this.invCardY = this.craftCardY + this.craftCardH + cardGap;
                this.invCardH = 105;
                this.hotbarDividerY = this.invCardY + 76;

                this.leftCardX = this.outerPad;
                this.leftCardY = contentTop;
                this.leftCardH = (this.invCardY + this.invCardH) - contentTop;
                this.armorDividerY = this.leftCardY + 115;

                this.modelX0 = this.leftCardX + 33;
                this.modelY0 = this.leftCardY + 20;
                this.modelX1 = this.leftCardX + this.leftCardW - 6;
                this.modelY1 = this.leftCardY + this.leftCardH - 10;
                this.modelScale = 30;

                this.imageHeight = this.invCardY + this.invCardH + this.outerPad;
            } else {
                this.outerPad = 12;
                this.headerH = 26;
                int cardGap = 10;
                int columnGap = this.slim ? 0 : cardGap;
                this.tileSize = 20;
                this.tilePad = 2;
                this.tileRadius = 5;

                this.leftCardW = this.slim ? 0 : 142;
                this.craftCardW = 220;
                this.invCardW = 220;
                this.imageWidth = this.outerPad + this.leftCardW + columnGap + this.invCardW + this.outerPad;

                int contentTop = this.outerPad + this.headerH;
                this.craftCardX = this.outerPad + this.leftCardW + columnGap;
                this.craftCardY = contentTop;
                this.craftCardH = 74;
                this.craftArrowX = this.craftCardX + 66;
                this.craftArrowY = this.craftCardY + 41;
                this.craftArrowLen = 26;
                this.recipeBtnX = this.craftCardX + this.craftCardW - 32;
                this.recipeBtnY = this.craftCardY + 32;

                this.invCardX = this.craftCardX;
                this.invCardY = this.craftCardY + this.craftCardH + cardGap;
                this.invCardH = 126;
                this.hotbarDividerY = this.invCardY + 91;

                this.leftCardX = this.outerPad;
                this.leftCardY = contentTop;
                this.leftCardH = (this.invCardY + this.invCardH) - contentTop;
                this.armorDividerY = this.leftCardY + 150;

                this.modelX0 = this.leftCardX + 44;
                this.modelY0 = this.leftCardY + 26;
                this.modelX1 = this.leftCardX + this.leftCardW - 10;
                this.modelY1 = this.leftCardY + this.leftCardH - 12;
                this.modelScale = 42;

                this.imageHeight = this.invCardY + this.invCardH + this.outerPad;
            }
        }
    }

    // Saved original (x, y) coordinates per InventoryMenu so we restore cleanly on screen close
    private static final Map<InventoryMenu, int[]> SAVED_ORIGINAL_POSITIONS = new IdentityHashMap<>();

    private AtlasInventoryLayout() {
    }

    private static boolean bookOpen() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.getRecipeBook().isOpen(RecipeBookType.CRAFTING);
    }

    /** The one place deciding the small layout: slots, tiles and the hover box all have to agree. */
    public static boolean isCompact(int screenW, int screenH) {
        return screenW < 700 || screenH < 420;
    }

    /**
     * Left edge that puts the item grid, not the whole panel, in the middle of the screen (the character column and the
     * tab rail would otherwise push the grid to the right of the hotbar below). Stays on screen.
     */
    public static int gridCenteredLeft(int screenW, int imageWidth, int gridCenter) {
        return Math.clamp(screenW / 2 - gridCenter, 4, Math.max(4, screenW - imageWidth - 4));
    }

    public static Metrics computeMetrics(int screenW, int screenH) {
        return new Metrics(screenW, screenH);
    }

    public static int getSlotTilePad(AbstractContainerScreen<?> screen) {
        if (screen instanceof InventoryScreen || screen instanceof CreativeModeInventoryScreen) {
            return isCompact(screen.width, screen.height) ? 1 : 2;
        }
        return 1;
    }

    public static Metrics applySurvivalLayout(InventoryScreen screen) {
        Metrics m = computeMetrics(screen.width, screen.height);
        AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) screen;
        acc.atlasmenu$setImageWidth(m.imageWidth);
        acc.atlasmenu$setImageHeight(m.imageHeight);

        InventoryMenu menu = screen.getMenu();
        if (menu == null || menu.slots == null) {
            return m;
        }

        // Save original slot positions once before moving
        if (!SAVED_ORIGINAL_POSITIONS.containsKey(menu)) {
            int count = menu.slots.size();
            int[] orig = new int[count * 2];
            for (int i = 0; i < count; i++) {
                Slot s = menu.slots.get(i);
                orig[i * 2] = s.x;
                orig[i * 2 + 1] = s.y;
            }
            SAVED_ORIGINAL_POSITIONS.put(menu, orig);
        }

        int pitch = m.compact ? 19 : 22;

        // 1. Crafting result (0) & 2x2 grid (1..4)
        int gridX = m.craftCardX + (m.compact ? 12 : 16);
        int gridY = m.craftCardY + (m.compact ? 17 : 22);
        setSlotPos(menu, InventoryMenu.RESULT_SLOT,
                m.craftArrowX + m.craftArrowLen + (m.compact ? 8 : 10),
                gridY + (m.compact ? 9 : 11));
        for (int i = 0; i < InventoryMenu.CRAFT_SLOT_COUNT; i++) {
            int col = i % 2;
            int row = i / 2;
            setSlotPos(menu, InventoryMenu.CRAFT_SLOT_START + i, gridX + col * pitch, gridY + row * pitch);
        }

        // 2. Armor column (5..8) + Offhand (45)
        int armorX = m.slim ? -2000 : m.leftCardX + (m.compact ? 9 : 13);
        int armorY0 = m.leftCardY + (m.compact ? 22 : 31);
        int armorPitch = m.compact ? 24 : 30;
        for (int i = 0; i < InventoryMenu.ARMOR_SLOT_COUNT; i++) {
            setSlotPos(menu, InventoryMenu.ARMOR_SLOT_START + i, armorX, armorY0 + i * armorPitch);
        }
        int offhandY = m.compact ? (m.leftCardY + 122) : (m.leftCardY + 162);
        setSlotPos(menu, InventoryMenu.SHIELD_SLOT, armorX, offhandY);

        // 3. Main 3x9 inventory (9..35)
        int gridTotalW = 8 * pitch + m.tileSize;
        int invStartX = m.invCardX + (m.invCardW - gridTotalW) / 2 + m.tilePad;
        int mainStartY = m.invCardY + (m.compact ? 17 : 23);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                int idx = InventoryMenu.INV_SLOT_START + row * 9 + col;
                setSlotPos(menu, idx, invStartX + col * pitch, mainStartY + row * pitch);
            }
        }

        // 4. Hotbar 1x9 (36..44)
        int hotbarY = m.hotbarDividerY + (m.compact ? 5 : 7);
        for (int col = 0; col < 9; col++) {
            int idx = InventoryMenu.USE_ROW_SLOT_START + col;
            setSlotPos(menu, idx, invStartX + col * pitch, hotbarY);
        }

        return m;
    }

    public static void restoreIfSaved(AbstractContainerScreen<?> screen) {
        if (!(screen instanceof InventoryScreen inv)) {
            return;
        }
        InventoryMenu menu = inv.getMenu();
        if (menu == null) {
            return;
        }
        int[] orig = SAVED_ORIGINAL_POSITIONS.remove(menu);
        if (orig == null || menu.slots == null) {
            return;
        }
        int count = Math.min(menu.slots.size(), orig.length / 2);
        for (int i = 0; i < count; i++) {
            SlotAccessor sa = (SlotAccessor) menu.slots.get(i);
            sa.atlasmenu$setX(orig[i * 2]);
            sa.atlasmenu$setY(orig[i * 2 + 1]);
        }
    }

    private static void setSlotPos(InventoryMenu menu, int index, int x, int y) {
        if (index >= 0 && index < menu.slots.size()) {
            SlotAccessor sa = (SlotAccessor) menu.slots.get(index);
            sa.atlasmenu$setX(x);
            sa.atlasmenu$setY(y);
        }
    }

    public static void renderSurvivalDashboard(
            GuiGraphicsExtractor g,
            InventoryScreen screen,
            Metrics m,
            int mouseX,
            int mouseY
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

        // 1. Outer glass dashboard container
        AtlasTheme.drawSoftShadow(g, lp, tp, iw, ih, outerR, m.compact ? 5 : 8, 0.92f);
        AtlasTheme.fillRoundedRectGradient(g, lp, tp, iw, ih, outerR,
                AtlasTheme.withAlpha(0x16132B, 0.94f),
                AtlasTheme.withAlpha(0x0F0D1F, 0.96f));
        AtlasTheme.drawRoundedStroke(g, lp, tp, iw, ih, outerR, AtlasTheme.withAlpha(0x5E4E8A, 0.85f));
        // Subtle top luminous accent bar
        int shimmerW = iw - 32;
        if (shimmerW > 8) {
            int sx = lp + (iw - shimmerW) / 2;
            AtlasTheme.fillRoundedRect(g, sx, tp + 1, shimmerW, 2, 1, AtlasTheme.withAlpha(0x49D0C0, 0.72f));
        }

        // 2. Smooth-font Header bar ("Envanter" + player name pill)
        if (font != null) {
            int hx = lp + m.outerPad + 2;
            int hy = tp + (m.compact ? 6 : 9);
            int barH = m.compact ? 10 : 13;
            AtlasTheme.fillRoundedRect(g, hx, hy, 3, barH, 1, 0xFFE39A55);

            float titleScale = m.compact ? 1.05f : 1.25f;
            AtlasTheme.drawHeadline(g, font, atlasmenu.AtlasLang.t("Envanter"), hx + 8, hy + (m.compact ? 0.5f : 1.0f), titleScale, 0xFFFAF5EE);

            if (mc != null && mc.player != null) {
                String playerName = mc.player.getName().getString();
                if (playerName != null && !playerName.isBlank()) {
                    String trimmed = AtlasCustomScreen.trimToWidth(font, playerName, m.compact ? 96 : 140);
                    int pillW = font.width(trimmed) + 14;
                    int pillH = m.compact ? 13 : 15;
                    int pillX = lp + iw - m.outerPad - pillW;
                    int pillY = tp + (m.compact ? 5 : 7);
                    AtlasTheme.fillRoundedRect(g, pillX, pillY, pillW, pillH, pillH / 2, AtlasTheme.withAlpha(0x211B3B, 0.90f));
                    AtlasTheme.drawRoundedStroke(g, pillX, pillY, pillW, pillH, pillH / 2, AtlasTheme.withAlpha(0x4E3F74, 0.75f));
                    g.text(font, trimmed, pillX + 7, pillY + (pillH - font.lineHeight) / 2 + 1,
                            AtlasTheme.withAlpha(0xD8CEE8, 0.94f), false);
                }
            }
        }

        // 3. Left Card: Player Model + Armor & Offhand Column
        int pedX = lp + m.modelX0;
        int pedY = tp + m.modelY0;
        int pedW = m.modelX1 - m.modelX0;
        int pedH = m.modelY1 - m.modelY0;
        if (!m.slim) {
        int lx = lp + m.leftCardX;
        int ly = tp + m.leftCardY;
        drawDashboardCard(g, font, lx, ly, m.leftCardW, m.leftCardH, cardR, atlasmenu.AtlasLang.t("KARAKTER"), 0x49D0C0, m.compact);

        // Recessed rounded pedestal behind the 3D player model
        AtlasTheme.fillRoundedRectGradient(g, pedX, pedY, pedW, pedH, 7,
                AtlasTheme.withAlpha(0x0B091A, 0.86f),
                AtlasTheme.withAlpha(0x16122E, 0.90f));
        AtlasTheme.drawRoundedStroke(g, pedX, pedY, pedW, pedH, 7, AtlasTheme.withAlpha(0x3F3360, 0.72f));
        // Subtle glow pool under player feet
        AtlasTheme.fillRoundedRect(g, pedX + 8, pedY + pedH - 8, Math.max(8, pedW - 16), 3, 1,
                AtlasTheme.withAlpha(0x49D0C0, 0.25f));

        // Subtle separator between armor and offhand
        int armorTileX = lx + (m.compact ? 8 : 11);
        g.fill(armorTileX, tp + m.armorDividerY, armorTileX + m.tileSize, tp + m.armorDividerY + 1, AtlasTheme.withAlpha(0x4E3F74, 0.65f));

        }

        // 4. Right-Top Card: Crafting
        int cx = lp + m.craftCardX;
        int cy = tp + m.craftCardY;
        drawDashboardCard(g, font, cx, cy, m.craftCardW, m.craftCardH, cardR, atlasmenu.AtlasLang.t("ÜRETİM"), 0xE39A55, m.compact);

        // Code-drawn smooth vector crafting arrow
        AtlasTheme.drawVectorArrowRight(
                g,
                lp + m.craftArrowX,
                tp + m.craftArrowY,
                m.craftArrowLen,
                m.compact ? 4.8f : 6.0f,
                m.compact ? 1.8f : 2.1f,
                AtlasTheme.withAlpha(0xE39A55, 0.82f)
        );

        // 5. Right-Bottom Card: Main Inventory + Hotbar
        int ix = lp + m.invCardX;
        int iy = tp + m.invCardY;
        drawDashboardCard(g, font, ix, iy, m.invCardW, m.invCardH, cardR, atlasmenu.AtlasLang.t("ÇANTA"), 0xA78BFA, m.compact);

        // Subtle separator between main inventory and hotbar
        int gridInset = m.compact ? 10 : 12;
        g.fill(ix + gridInset, tp + m.hotbarDividerY, ix + m.invCardW - gridInset, tp + m.hotbarDividerY + 1,
                AtlasTheme.withAlpha(0x4E3F74, 0.55f));

        // 6. Rounded Slot Tiles behind EVERY active slot in the InventoryMenu
        InventoryMenu menu = screen.getMenu();
        if (menu != null && menu.slots != null) {
            for (int i = 0; i < menu.slots.size(); i++) {
                Slot slot = menu.slots.get(i);
                if (slot == null || !slot.isActive() || slot.x < 0) {
                    continue;
                }
                int tx = lp + slot.x - m.tilePad;
                int ty = tp + slot.y - m.tilePad;
                boolean isResult = (i == InventoryMenu.RESULT_SLOT);
                boolean isOffhand = (i == InventoryMenu.SHIELD_SLOT);
                boolean isArmor = (i >= InventoryMenu.ARMOR_SLOT_START && i < InventoryMenu.ARMOR_SLOT_END);
                boolean isHotbar = (i >= InventoryMenu.USE_ROW_SLOT_START && i < InventoryMenu.USE_ROW_SLOT_END);

                int accent = 0;
                if (isResult) {
                    accent = 0xE39A55;
                } else if (isOffhand) {
                    accent = 0x49D0C0;
                } else if (isArmor) {
                    accent = 0x7A68A8;
                }
                AtlasTheme.drawSlotTile(g, tx, ty, m.tileSize, m.tileRadius, 1.0f, isResult, accent);

                if (isHotbar) {
                    // Subtle accent pip beneath hotbar slot
                    int pipW = 6;
                    g.fill(tx + (m.tileSize - pipW) / 2, ty + m.tileSize - 2,
                            tx + (m.tileSize + pipW) / 2, ty + m.tileSize - 1,
                            AtlasTheme.withAlpha(0x49D0C0, 0.42f));
                }
            }
        }

        // 7. Vanilla 3D Player Model rendered cleanly inside the Left Card pedestal
        if (!m.slim && mc != null && mc.player != null) {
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

    private static void drawDashboardCard(
            GuiGraphicsExtractor g,
            Font font,
            int x,
            int y,
            int w,
            int h,
            int r,
            String label,
            int accentRgb,
            boolean compact
    ) {
        AtlasTheme.fillRoundedRectGradient(g, x, y, w, h, r,
                AtlasTheme.withAlpha(0x1E1A39, 0.86f),
                AtlasTheme.withAlpha(0x15122A, 0.90f));
        AtlasTheme.drawRoundedStroke(g, x, y, w, h, r, AtlasTheme.withAlpha(0x4A3D6E, 0.72f));

        if (font != null && label != null && !label.isEmpty()) {
            int dotX = x + (compact ? 8 : 11);
            int labelY = y + (compact ? 5 : 7);
            AtlasTheme.fillCircle(g, dotX + 1, labelY + 4, 2, AtlasTheme.withAlpha(accentRgb, 0.95f));
            float lblScale = compact ? 0.82f : 0.88f;
            Matrix3x2fStack pose = g.pose();
            pose.pushMatrix();
            pose.translate(dotX + 7, labelY + 0.5f);
            pose.scale(lblScale, lblScale);
            g.text(font, label, 0, 0, AtlasTheme.withAlpha(0xB8AFC9, 0.92f), false);
            pose.popMatrix();
        }
    }
}
