package atlasmenu;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.WorldOptionsScreen;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public class AtlasPauseScreen extends AtlasCustomScreen {
    private static final String[] ICON_RESUME = {
            ".##......",
            ".####....",
            ".######..",
            ".#######+",
            ".#######+",
            ".######..",
            ".####....",
            ".##......",
            "........."
    };

    private static final String[] ICON_ADVANCEMENTS = {
            "....+....",
            "...+#+...",
            "..#####..",
            "++#####++",
            ".#######.",
            "..#####..",
            "..##.##..",
            ".##...##.",
            "........."
    };

    private static final String[] ICON_STATS = {
            ".......++",
            ".......##",
            "....++.##",
            "....##.##",
            ".++.##.##",
            ".##.##.##",
            ".##.##.##",
            "#########",
            "........."
    };

    private static final String[] ICON_SETTINGS = {
            "...###...",
            ".#.###.#.",
            ".#######.",
            "###...###",
            "###.+.###",
            "###...###",
            ".#######.",
            ".#.###.#.",
            "...###..."
    };

    private static final String[] ICON_MODS = {
            "......+++",
            ".###..+++",
            ".###..+++",
            ".###.....",
            ".........",
            ".###.###.",
            ".###.###.",
            ".###.###.",
            "........."
    };

    private static final String[] ICON_WORLD = {
            "..#####..",
            ".##++###.",
            "###++####",
            "##++++###",
            "####++###",
            "###++++##",
            ".###++##.",
            "..#####..",
            "........."
    };

    private static final String[] ICON_DISCONNECT = {
            "####.....",
            "#........",
            "#....+...",
            "#..+++++.",
            "#..++++++",
            "#..+++++.",
            "#....+...",
            "#........",
            "####....."
    };

    private static final class DrawerEntry {
        final String label;
        final String description;
        final String keyBadge;
        final int accentRgb;
        final String[] icon;
        final Runnable action;

        DrawerEntry(String label, String description, String keyBadge, int accentRgb, String[] icon, Runnable action) {
            this.label = label;
            this.description = description;
            this.keyBadge = keyBadge;
            this.accentRgb = accentRgb;
            this.icon = icon;
            this.action = action;
        }
    }

    private final List<DrawerEntry> entries = new ArrayList<>(8);
    private float[] entryHover = new float[0];

    private int focusedIndex = 0;
    private int lastMouseX = Integer.MIN_VALUE;
    private int lastMouseY = Integer.MIN_VALUE;
    private boolean disconnecting = false;

    private String sessionName = "";
    private boolean localServer = true;

    // Layout metrics
    private int drawerW;
    private int padX;
    private int infoY;
    private int listTop;
    private int listBottom;
    private int itemH;
    private int itemGap;

    // Scroll state
    private double scrollOffset = 0.0;
    private double maxScroll = 0.0;
    private int totalContentH = 0;

    public AtlasPauseScreen() {
        super(Component.literal(atlasmenu.AtlasLang.t("Oyun Duraklatıldı")));
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return true;
    }

    @Override
    public void onClose() {
        resumeGame();
    }

    @Override
    protected void init() {
        resetIntro();
        this.disconnecting = false;
        this.localServer = this.minecraft == null || this.minecraft.isLocalServer();
        this.sessionName = AtlasTheme.resolveSessionName(this.minecraft);
        updateClockCache();
        buildEntries();
        recomputeLayout();
    }

    private void buildEntries() {
        this.entries.clear();
        int idx = 1;

        this.entries.add(new DrawerEntry(
                atlasmenu.AtlasLang.t("Devam Et"),
                atlasmenu.AtlasLang.t("Oyuna kaldığın yerden dön"),
                String.valueOf(idx++),
                0x4FD1C5,
                ICON_RESUME,
                this::resumeGame
        ));

        if (this.minecraft != null && this.minecraft.player != null) {
            this.entries.add(new DrawerEntry(
                    atlasmenu.AtlasLang.t("Başarımlar"),
                    atlasmenu.AtlasLang.t("Kazanılan başarımları ve ilerlemeni incele"),
                    String.valueOf(idx++),
                    0xF5A65B,
                    ICON_ADVANCEMENTS,
                    this::openAdvancements
            ));
            this.entries.add(new DrawerEntry(
                    atlasmenu.AtlasLang.t("İstatistikler"),
                    atlasmenu.AtlasLang.t("Dünya ve karakter istatistiklerini görüntüle"),
                    String.valueOf(idx++),
                    0x60A5FA,
                    ICON_STATS,
                    this::openStats
            ));
        }

        this.entries.add(new DrawerEntry(
                atlasmenu.AtlasLang.t("Ayarlar"),
                atlasmenu.AtlasLang.t("Görüntü, ses ve kontrol ayarlarını düzenle"),
                String.valueOf(idx++),
                0xA78BFA,
                ICON_SETTINGS,
                this::openOptions
        ));

        if (hasModMenu()) {
            this.entries.add(new DrawerEntry(
                    atlasmenu.AtlasLang.t("Modlar"),
                    atlasmenu.AtlasLang.t("Yüklü modları görüntüle ve yapılandır"),
                    String.valueOf(idx++),
                    0x5EE08C,
                    ICON_MODS,
                    this::openModMenuScreen
            ));
        }

        if (this.minecraft != null && this.minecraft.level != null) {
            String worldLabel = this.localServer ? atlasmenu.AtlasLang.t("Dünya ve LAN") : atlasmenu.AtlasLang.t("Dünya Seçenekleri");
            String worldDesc = this.localServer
                    ? atlasmenu.AtlasLang.t("LAN paylaşımı, zorluk ve dünya kuralları")
                    : atlasmenu.AtlasLang.t("Zorluk ve aktif dünya seçenekleri");
            this.entries.add(new DrawerEntry(
                    worldLabel,
                    worldDesc,
                    String.valueOf(idx++),
                    0xFBBF24,
                    ICON_WORLD,
                    this::openWorldOptions
            ));
        }

        String leaveLabel = this.localServer ? atlasmenu.AtlasLang.t("Ana Menüye Dön") : atlasmenu.AtlasLang.t("Bağlantıyı Kes");
        String leaveDesc = this.localServer
                ? atlasmenu.AtlasLang.t("Dünyayı kaydet ve ana menüye çık")
                : atlasmenu.AtlasLang.t("Sunucudan ayrıl ve çok oyunculu menüsüne dön");
        this.entries.add(new DrawerEntry(
                leaveLabel,
                leaveDesc,
                String.valueOf(idx),
                0xF06A78,
                ICON_DISCONNECT,
                this::disconnectAndLeave
        ));

        this.entryHover = new float[this.entries.size()];
        if (this.focusedIndex >= this.entries.size()) {
            this.focusedIndex = 0;
        }
    }

    private void recomputeLayout() {
        this.layoutWidth = this.width;
        this.layoutHeight = this.height;
        this.compact = this.width < 640 || this.height < 360;

        this.drawerW = this.compact
                ? Math.clamp(Math.round(this.width * 0.56f), 200, Math.max(200, this.width - 24))
                : Math.clamp(Math.round(this.width * 0.34f), 272, 336);
        this.padX = this.compact ? 12 : 20;
        this.infoY = this.compact ? 10 : 18;

        int infoBlockH = this.compact ? 56 : 82;
        this.listTop = this.infoY + infoBlockH + (this.compact ? 6 : 10);


        this.listBottom = this.height - (this.compact ? 8 : 14);
        this.itemH = this.compact ? 28 : 40;
        this.itemGap = this.compact ? 4 : 6;

        int count = this.entries.size();
        this.totalContentH = count > 0 ? count * this.itemH + (count - 1) * this.itemGap : 0;
        int viewH = Math.max(20, this.listBottom - this.listTop);
        this.maxScroll = Math.max(0.0, this.totalContentH - viewH);
        this.scrollOffset = Math.clamp(this.scrollOffset, 0.0, this.maxScroll);
    }

    @Override
    public void tick() {
        updateClockCache();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float pt) {
        // Keep the live world clearly visible behind a subtle atmospheric gradient veil
        float bgIntro = introFactor(0.0f, 0.28f);
        g.fillGradient(0, 0, this.width, this.height,
                withAlpha(0x070814, bgIntro * 0.44f),
                withAlpha(0x110D22, bgIntro * 0.52f));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
        if (this.width != this.layoutWidth || this.height != this.layoutHeight) {
            recomputeLayout();
        }
        AtlasTheme.updateCursor(mx, my);
        float dt = stepFrameDelta();
        updateHover(dt, mx, my);

        extractBackground(g, mx, my, pt);

        float drawerIntro = introFactor(0.0f, 0.28f);
        int drawerX = Math.round((1.0f - drawerIntro) * -this.drawerW);

        // Left side drawer body
        g.fillGradient(drawerX, 0, drawerX + this.drawerW, this.height,
                withAlpha(0x0E0D1F, drawerIntro * 0.94f),
                withAlpha(0x16122C, drawerIntro * 0.96f));
        // Soft shadow cast onto the live game world
        int shadowW = 14;
        for (int i = 0; i < shadowW; i++) {
            float falloff = 1.0f - i / (float) shadowW;
            g.fill(drawerX + this.drawerW + i, 0, drawerX + this.drawerW + i + 1, this.height,
                    withAlpha(0x04030A, drawerIntro * 0.42f * falloff * falloff));
        }
        // Right accent border on drawer edge
        g.fill(drawerX + this.drawerW - 1, 0, drawerX + this.drawerW, this.height,
                withAlpha(0x5E4D88, drawerIntro * 0.78f));
        g.fill(drawerX + this.drawerW - 2, 0, drawerX + this.drawerW - 1, this.height,
                withAlpha(0x49D0C0, drawerIntro * 0.25f));

        drawInfoBlock(g, drawerX, drawerIntro);
        drawEntryList(g, drawerX, mx, my);
        drawFloatingHint(g, drawerX, drawerIntro);
    }

    private void drawInfoBlock(GuiGraphicsExtractor g, int drawerX, float intro) {
        int x = drawerX + this.padX;
        int y = this.infoY;
        int contentW = this.drawerW - this.padX * 2;

        // Top-left title & accent stripe
        int barW = this.compact ? 2 : 3;
        float titleScale = this.compact ? 1.25f : 1.65f;
        int titleH = Math.round(this.font.lineHeight * titleScale);
        g.fill(x, y, x + barW, y + titleH, withAlpha(0xE39A55, intro));

        AtlasTheme.drawHeadline(g, this.font, atlasmenu.AtlasLang.t("DURAKLATILDI"), x + barW + (this.compact ? 5 : 8), y, titleScale,
                withAlpha(0xFAF5EE, intro));

        // Live clock on top-right of drawer
        String timeStr = getCachedTimeText();
        int tw = this.font.width(timeStr);
        g.text(this.font, timeStr, x + contentW - tw, y + (this.compact ? 1 : 3), withAlpha(0xF6B970, intro), true);

        // Info card: world / server name + date + mode badge
        int cardY = y + titleH + (this.compact ? 5 : 8);
        int cardH = this.compact ? 32 : 44;
        int cardR = this.compact ? 6 : 8;
        AtlasTheme.fillRoundedRectGradient(g, x, cardY, contentW, cardH, cardR,
                withAlpha(0x181531, intro * 0.90f),
                withAlpha(0x121026, intro * 0.94f));
        AtlasTheme.drawRoundedStroke(g, x, cardY, contentW, cardH, cardR, withAlpha(0x4F3F73, intro * 0.72f));

        int modeRgb = this.localServer ? 0xF5A65B : 0x4FD1C5;
        AtlasTheme.fillRoundedRect(g, x + 3, cardY + 5, 2, Math.max(4, cardH - 10), 1, withAlpha(modeRgb, intro));

        int innerX = x + 9;
        int line1Y = cardY + (this.compact ? 5 : 7);
        String badge = this.localServer ? atlasmenu.AtlasLang.t("YEREL DÜNYA") : atlasmenu.AtlasLang.t("SUNUCU");
        int badgeW = this.font.width(badge);
        int nameMaxW = Math.max(40, contentW - 18 - badgeW - 6);
        String trimmedName = trimToWidth(this.sessionName, nameMaxW);
        g.text(this.font, trimmedName, innerX, line1Y, withAlpha(0xFAF5EE, intro), true);
        g.text(this.font, badge, x + contentW - 9 - badgeW, line1Y, withAlpha(modeRgb, intro * 0.92f), false);

        int line2Y = cardY + cardH - this.font.lineHeight - (this.compact ? 4 : 7);
        String dateTrim = trimToWidth(getCachedDateText(), contentW - 18);
        g.text(this.font, dateTrim, innerX, line2Y, withAlpha(0xB1A7C7, intro * 0.90f), false);

        // Divider halfway between the info card and the list
        int cardBottom = cardY + cardH;
        int divY = cardBottom + Math.max(2, (this.listTop - cardBottom) / 2);
        g.fill(x, divY, x + contentW, divY + 1, withAlpha(0x4A3A6A, intro * 0.65f));
        g.fill(x, divY, x + Math.min(contentW, 56), divY + 1, withAlpha(0x49D0C0, intro * 0.85f));
    }

    private void drawEntryList(GuiGraphicsExtractor g, int drawerX, int mx, int my) {
        int listX = drawerX + this.padX;
        int listW = this.drawerW - this.padX * 2 - (this.maxScroll > 0.5 ? 9 : 0);
        int viewH = Math.max(10, this.listBottom - this.listTop);

        g.enableScissor(Math.max(0, drawerX), this.listTop, Math.max(0, drawerX + this.drawerW), this.listBottom);

        int iconScale = this.compact ? 1 : 2;
        for (int i = 0; i < this.entries.size(); i++) {
            DrawerEntry entry = this.entries.get(i);
            float intro = introFactor(0.04f + i * 0.032f, 0.24f);
            if (intro <= 0.03f) {
                continue;
            }
            int itemY = this.listTop + i * (this.itemH + this.itemGap) - (int) Math.round(this.scrollOffset);
            if (itemY + this.itemH < this.listTop - 4 || itemY > this.listBottom + 4) {
                continue;
            }

            float hover = this.entryHover[i];
            int slideX = Math.round((1.0f - intro) * -22.0f) + Math.round(hover * (this.compact ? 3.0f : 5.0f));
            int ex = listX + slideX;
            int ew = listW - Math.round(hover * (this.compact ? 3.0f : 5.0f));

            // Rounded entry surface with thin 1px stroke
            int entryR = this.compact ? 6 : 8;
            int topRgb = lerpRgb(0x17142D, entry.accentRgb, hover * 0.20f);
            int botRgb = lerpRgb(0x131025, entry.accentRgb, hover * 0.10f);
            AtlasTheme.fillRoundedRectGradient(g, ex, itemY, ew, this.itemH, entryR,
                    withAlpha(topRgb, intro * (0.88f + hover * 0.10f)),
                    withAlpha(botRgb, intro * (0.92f + hover * 0.06f)));

            int padY = Math.max(4, this.itemH / 4);
            AtlasTheme.fillRoundedRect(g, ex + 3, itemY + padY, 2, Math.max(4, this.itemH - padY * 2), 1,
                    withAlpha(entry.accentRgb, intro * (0.58f + hover * 0.42f)));

            int borderRgb = lerpRgb(0x3F335D, entry.accentRgb, 0.20f + hover * 0.80f);
            AtlasTheme.drawRoundedStroke(g, ex, itemY, ew, this.itemH, entryR, withAlpha(borderRgb, intro * (0.65f + hover * 0.35f)));

            // Icon box
            int iconSize = 9 * iconScale;
            int iconBoxX = ex + (this.compact ? 8 : 11);
            int iconY = itemY + (this.itemH - iconSize) / 2;
            int primaryIconRgb = lerpRgb(0xD8CEE8, entry.accentRgb, 0.40f + hover * 0.60f);
            int highlightIconRgb = brightenRgb(entry.accentRgb, 48);
            drawBitmapIcon(g, entry.icon, iconBoxX, iconY, iconScale,
                    withAlpha(primaryIconRgb, intro),
                    withAlpha(highlightIconRgb, intro));

            // Text column
            int textX = iconBoxX + iconSize + (this.compact ? 7 : 11);
            int rightReserve = this.compact ? 22 : 28;
            int maxTextW = Math.max(30, (ex + ew) - textX - rightReserve);

            int labelRgb = lerpRgb(0xDFD7EE, 0xFFFBF5, hover);
            if (this.compact) {
                int labelY = itemY + (this.itemH - this.font.lineHeight) / 2 + 1;
                g.text(this.font, trimToWidth(entry.label, maxTextW), textX, labelY, withAlpha(labelRgb, intro), true);
            } else {
                int labelY = itemY + 8;
                g.text(this.font, trimToWidth(entry.label, maxTextW), textX, labelY, withAlpha(labelRgb, intro), true);
                int descY = itemY + 21;
                int descRgb = lerpRgb(0x9C92B5, 0xD6CCE6, hover);
                g.text(this.font, trimToWidth(entry.description, maxTextW), textX, descY, withAlpha(descRgb, intro * 0.92f), false);
            }

            // Right shortcut badge + arrow indicator
            int badgeRgb = lerpRgb(0x7B7099, entry.accentRgb, hover);
            int badgeX = ex + ew - (this.compact ? 18 : 22);
            int midY = itemY + this.itemH / 2;
            g.text(this.font, entry.keyBadge, badgeX, midY - this.font.lineHeight / 2 + 1, withAlpha(badgeRgb, intro * 0.85f), false);

            float arrowX = ex + ew - 9.0f + hover * 2.0f;
            int arrowCol = withAlpha(lerpRgb(0x7E739C, entry.accentRgb, hover), intro * (0.45f + hover * 0.55f));
            AtlasTheme.drawVectorChevronRight(g, arrowX, midY, 4.5f, 1.2f, arrowCol);
        }

        g.disableScissor();

        if (this.maxScroll > 0.5) {
            int trackX = drawerX + this.drawerW - this.padX - 4;
            boolean scrollHover = isInside(mx, my, trackX - 3, this.listTop, 10, viewH);
            drawVerticalScrollbar(g, trackX, this.listTop, viewH, this.scrollOffset, this.maxScroll,
                    this.totalContentH, viewH, scrollHover, introFactor(0.08f, 0.22f));
        }
    }

    private void drawFloatingHint(GuiGraphicsExtractor g, int drawerX, float intro) {
        if (this.compact || this.focusedIndex < 0 || this.focusedIndex >= this.entries.size()) {
            return;
        }
        int rightSpaceX = drawerX + this.drawerW + 18;
        int availW = this.width - rightSpaceX - 18;
        if (availW < 140) {
            return;
        }
        DrawerEntry active = this.entries.get(this.focusedIndex);
        String hint = atlasmenu.AtlasLang.t("ESC: Devam Et  •  1-") + this.entries.size() + atlasmenu.AtlasLang.t(": Hızlı Seçim");
        int pillW = Math.min(availW, this.font.width(hint) + 22);
        int pillH = 18;
        int pillX = this.width - 18 - pillW;
        int pillY = this.height - 28;
        AtlasTheme.fillRoundedRect(g, pillX, pillY, pillW, pillH, pillH / 2, withAlpha(0x0E0E20, intro * 0.78f));
        AtlasTheme.drawRoundedStroke(g, pillX, pillY, pillW, pillH, pillH / 2, withAlpha(active.accentRgb, intro * 0.45f));
        g.text(this.font, trimToWidth(hint, pillW - 22), pillX + 11, pillY + (pillH - this.font.lineHeight) / 2 + 1,
                withAlpha(0xD8CEE8, intro * 0.90f), false);
    }

    private void updateHover(float dt, int mx, int my) {
        if (mx != this.lastMouseX || my != this.lastMouseY) {
            this.lastMouseX = mx;
            this.lastMouseY = my;
            int hit = hitTestEntry(mx, my);
            if (hit >= 0) {
                this.focusedIndex = hit;
            }
        }
        for (int i = 0; i < this.entryHover.length; i++) {
            float target = (i == this.focusedIndex) ? 1.0f : 0.0f;
            this.entryHover[i] = easeToward(this.entryHover[i], target, 15.0f, dt);
        }
    }

    private int hitTestEntry(double mx, double my) {
        if (my < this.listTop || my >= this.listBottom) {
            return -1;
        }
        int listW = this.drawerW - this.padX * 2 - (this.maxScroll > 0.5 ? 9 : 0);
        if (mx < this.padX || mx >= this.padX + listW) {
            return -1;
        }
        double relY = my - this.listTop + this.scrollOffset;
        int stride = this.itemH + this.itemGap;
        int idx = (int) Math.floor(relY / stride);
        if (idx < 0 || idx >= this.entries.size()) {
            return -1;
        }
        double inItemY = relY - idx * stride;
        return (inItemY >= 0.0 && inItemY < this.itemH) ? idx : -1;
    }

    private void ensureFocusedVisible() {
        if (this.maxScroll <= 0.5 || this.focusedIndex < 0) {
            return;
        }
        int top = this.focusedIndex * (this.itemH + this.itemGap);
        int bottom = top + this.itemH;
        int viewH = Math.max(10, this.listBottom - this.listTop);
        if (top < this.scrollOffset) {
            this.scrollOffset = top;
        } else if (bottom > this.scrollOffset + viewH) {
            this.scrollOffset = bottom - viewH;
        }
        this.scrollOffset = Math.clamp(this.scrollOffset, 0.0, this.maxScroll);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        if (e.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            double mx = e.x();
            double my = e.y();
            int idx = hitTestEntry(mx, my);
            if (idx >= 0) {
                this.focusedIndex = idx;
                activateEntry(idx);
                return true;
            }
        }
        return super.mouseClicked(e, dbl);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        if (this.maxScroll > 0.5) {
            this.scrollOffset = Math.clamp(this.scrollOffset - scrollY * 22.0, 0.0, this.maxScroll);
            return true;
        }
        return super.mouseScrolled(mx, my, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        int key = e.key();
        if (key == InputConstants.KEY_ESCAPE) {
            resumeGame();
            return true;
        }
        int count = this.entries.size();
        if (count > 0) {
            if (key == InputConstants.KEY_UP || key == InputConstants.KEY_LEFT) {
                this.focusedIndex = (this.focusedIndex - 1 + count) % count;
                ensureFocusedVisible();
                return true;
            }
            if (key == InputConstants.KEY_DOWN || key == InputConstants.KEY_RIGHT) {
                this.focusedIndex = (this.focusedIndex + 1) % count;
                ensureFocusedVisible();
                return true;
            }
            if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) {
                activateEntry(this.focusedIndex);
                return true;
            }
            int digit = digitKeyToIndex(key);
            if (digit >= 0 && digit < count) {
                this.focusedIndex = digit;
                ensureFocusedVisible();
                activateEntry(digit);
                return true;
            }
        }
        return super.keyPressed(e);
    }

    private void activateEntry(int index) {
        if (index < 0 || index >= this.entries.size()) {
            return;
        }
        playClickSound();
        this.entries.get(index).action.run();
    }

    private void resumeGame() {
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(null);
            this.minecraft.mouseHandler.grabMouse();
        }
    }

    private void openAdvancements() {
        if (this.minecraft != null && this.minecraft.player != null) {
            this.minecraft.gui.setScreen(new AdvancementsScreen(
                    this.minecraft.player.connection.getAdvancements(),
                    this
            ));
        }
    }

    private void openStats() {
        if (this.minecraft != null && this.minecraft.player != null) {
            this.minecraft.gui.setScreen(new StatsScreen(this, this.minecraft.player.getStats()));
        }
    }

    private void openOptions() {
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(new OptionsScreen(this, this.minecraft.options));
        }
    }

    private void openWorldOptions() {
        if (this.minecraft != null && this.minecraft.level != null) {
            this.minecraft.gui.setScreen(new WorldOptionsScreen(this, this.minecraft.level));
        }
    }

    private void disconnectAndLeave() {
        if (this.minecraft == null || this.disconnecting) {
            return;
        }
        this.disconnecting = true;
        boolean isLocal = this.minecraft.isLocalServer();
        this.minecraft.getReportingContext().draftReportHandled(
                this.minecraft,
                this,
                () -> this.minecraft.disconnectFromWorld(
                        Component.literal(isLocal ? atlasmenu.AtlasLang.t("Dünya kaydediliyor...") : atlasmenu.AtlasLang.t("Bağlantı kesiliyor..."))
                ),
                true
        );
    }
}
