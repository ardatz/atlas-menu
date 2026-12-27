package atlasmenu;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.WorldOptionsScreen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.ChatOptionsScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OnlineOptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.SkinCustomizationScreen;
import net.minecraft.client.gui.screens.options.SoundOptionsScreen;
import net.minecraft.client.gui.screens.options.controls.ControlsScreen;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.repository.PackRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class AtlasOptionsScreen extends AtlasCustomScreen {
    private static final String[] ICON_VIDEO = {
            "#########",
            "#.......#",
            "#.++....#",
            "#.+.....#",
            "#.......#",
            "#########",
            "....#....",
            "..#####..",
            "........."
    };

    private static final String[] ICON_SOUND = {
            "....#..+.",
            "...##...+",
            ".####.+..",
            ".####..+.",
            ".####.+..",
            "...##...+",
            "....#..+.",
            ".........",
            "........."
    };

    private static final String[] ICON_CONTROLS = {
            ".........",
            ".#######.",
            "##+###+##",
            "#+++###+#",
            "##+###+##",
            "###...###",
            "##.....##",
            ".........",
            "........."
    };

    private static final String[] ICON_LANGUAGE = {
            "..#####..",
            ".##.#.##.",
            "##..#..##",
            "#########",
            "##..#..##",
            ".##.#.##.",
            "..#####..",
            ".........",
            "........."
    };

    private static final String[] ICON_CHAT = {
            ".#######.",
            "#########",
            "##+.+.+##",
            "#########",
            ".#######.",
            "..##.....",
            ".#.......",
            ".........",
            "........."
    };

    private static final String[] ICON_ACCESSIBILITY = {
            "...###...",
            "...#+#...",
            "#########",
            "...###...",
            "...###...",
            "..##.##..",
            ".##...##.",
            ".........",
            "........."
    };

    private static final String[] ICON_PACKS = {
            "...###...",
            ".#######.",
            "###+++###",
            "##.....##",
            "##.+++.##",
            "##.....##",
            ".#######.",
            ".........",
            "........."
    };

    private static final String[] ICON_SKIN = {
            "..#####..",
            "..#+#+#..",
            "..#####..",
            "....#....",
            ".#######.",
            ".#######.",
            "..##.##..",
            "..##.##..",
            "........."
    };

    private static final String[] ICON_ONLINE = {
            ".........",
            "..+++++..",
            ".+.....+.",
            "...###...",
            "..#...#..",
            "....+....",
            "...###...",
            "..#####..",
            "........."
    };

    private static final class CategoryCard {
        final String label;
        final String description;
        final String keyBadge;
        final int accentRgb;
        final String[] icon;
        final Supplier<Screen> screenFactory;

        CategoryCard(String label, String description, String keyBadge, int accentRgb, String[] icon, Supplier<Screen> screenFactory) {
            this.label = label;
            this.description = description;
            this.keyBadge = keyBadge;
            this.accentRgb = accentRgb;
            this.icon = icon;
            this.screenFactory = screenFactory;
        }
    }

    private static final class FooterBtn {
        final String label;
        final int accentRgb;
        final boolean primary;
        final Runnable action;
        int x;
        int y;
        int w;
        int h;
        float hover;

        FooterBtn(String label, int accentRgb, boolean primary, Runnable action) {
            this.label = label;
            this.accentRgb = accentRgb;
            this.primary = primary;
            this.action = action;
        }
    }

    private final Screen lastScreen;
    private final Options options;
    private final List<CategoryCard> cards = new ArrayList<>(9);
    private float[] cardLift = new float[0];
    private final List<FooterBtn> footerButtons = new ArrayList<>(4);

    private AbstractWidget fovWidget;

    private int focusedIndex = 0;
    private int lastMouseX = Integer.MIN_VALUE;
    private int lastMouseY = Integer.MIN_VALUE;

    // Layout metrics
    private int marginX;
    private int headerY;
    private int gridLeft;
    private int gridTop;
    private int gridBottom;
    private int gridRight;
    private int cols;
    private int cardW;
    private int cardH;
    private int cardGapX;
    private int cardGapY;
    private int maxCardLift;
    private int descY;

    // Scroll state
    private double scrollOffset = 0.0;
    private double maxScroll = 0.0;
    private int totalContentH = 0;

    public AtlasOptionsScreen(Screen lastScreen, Options options) {
        super(Component.literal(atlasmenu.AtlasLang.t("Ayarlar")));
        this.lastScreen = lastScreen;
        this.options = options;
        buildCategoryCards();
    }

    private void buildCategoryCards() {
        this.cards.clear();
        this.cards.add(new CategoryCard(
                atlasmenu.AtlasLang.t("Görüntü"),
                atlasmenu.AtlasLang.t("Çözünürlük, görüş mesafesi, gölgeler ve grafik kalitesi"),
                "1",
                0x60A5FA,
                ICON_VIDEO,
                () -> AtlasTheme.createVideoSettingsScreen(this, this.minecraft, this.options)
        ));
        this.cards.add(new CategoryCard(
                atlasmenu.AtlasLang.t("Ses"),
                atlasmenu.AtlasLang.t("Müzik, çevre sesleri ve ses aygıtı düzeyleri"),
                "2",
                0xF5A65B,
                ICON_SOUND,
                () -> new SoundOptionsScreen(this, this.options)
        ));
        this.cards.add(new CategoryCard(
                atlasmenu.AtlasLang.t("Kontroller"),
                atlasmenu.AtlasLang.t("Tuş atamaları, fare hassasiyeti ve oyun kumandası"),
                "3",
                0x4FD1C5,
                ICON_CONTROLS,
                () -> new ControlsScreen(this, this.options)
        ));
        this.cards.add(new CategoryCard(
                atlasmenu.AtlasLang.t("Dil"),
                atlasmenu.AtlasLang.t("Oyun arayüzü dilini ve yazı tipi ayarlarını değiştir"),
                "4",
                0xF472B6,
                ICON_LANGUAGE,
                () -> new LanguageSelectScreen(this, this.options, this.minecraft.getLanguageManager())
        ));
        this.cards.add(new CategoryCard(
                atlasmenu.AtlasLang.t("Sohbet"),
                atlasmenu.AtlasLang.t("Sohbet görünümü, opaklık, bağlantılar ve filtreler"),
                "5",
                0x34D399,
                ICON_CHAT,
                () -> new ChatOptionsScreen(this, this.options)
        ));
        this.cards.add(new CategoryCard(
                atlasmenu.AtlasLang.t("Erişilebilirlik"),
                atlasmenu.AtlasLang.t("Altyazılar, okuyucu, kontrast ve hareket efektleri"),
                "6",
                0xA78BFA,
                ICON_ACCESSIBILITY,
                () -> new AccessibilityOptionsScreen(this, this.options)
        ));
        this.cards.add(new CategoryCard(
                atlasmenu.AtlasLang.t("Kaynak Paketleri"),
                atlasmenu.AtlasLang.t("Doku, ses ve arayüz paketlerini etkinleştir veya sırala"),
                "7",
                0xFBBF24,
                ICON_PACKS,
                () -> new PackSelectionScreen(
                        this.minecraft.getResourcePackRepository(),
                        this::applyPacks,
                        this.minecraft.getResourcePackDirectory(),
                        Component.translatable("resourcePack.title")
                )
        ));
        this.cards.add(new CategoryCard(
                atlasmenu.AtlasLang.t("Görünüm"),
                atlasmenu.AtlasLang.t("Pelerin, karakter katmanları ve ana el tercihi"),
                "8",
                0xFB7185,
                ICON_SKIN,
                () -> new SkinCustomizationScreen(this, this.options)
        ));
        this.cards.add(new CategoryCard(
                atlasmenu.AtlasLang.t("Çevrim içi"),
                atlasmenu.AtlasLang.t("Sunucu listesi, Realms ve çevrim içi gizlilik ayarları"),
                "9",
                0x38BDF8,
                ICON_ONLINE,
                () -> new OnlineOptionsScreen(this, this.options)
        ));
        this.cardLift = new float[this.cards.size()];
    }

    private void applyPacks(PackRepository repo) {
        this.options.updateResourcePacks(repo);
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(this);
        }
    }

    @Override
    protected void init() {
        resetIntro();
        clearWidgets();
        buildFooterButtons();

        if (this.options != null) {
            this.fovWidget = this.options.fov().createButton(this.options);
            addRenderableWidget(this.fovWidget);
        } else {
            this.fovWidget = null;
        }
        recomputeLayout();
    }

    private void buildFooterButtons() {
        this.footerButtons.clear();
        if (this.minecraft != null && this.minecraft.level != null) {
            this.footerButtons.add(new FooterBtn(atlasmenu.AtlasLang.t("Dünya Seçenekleri"), 0xFBBF24, false, this::openWorldOptions));
        }
        this.footerButtons.add(new FooterBtn(atlasmenu.AtlasLang.t("HUD"), 0xE39A55, false,
                () -> this.minecraft.gui.setScreen(new AtlasHudScreen(this))));
        this.footerButtons.add(new FooterBtn(atlasmenu.AtlasLang.t("Tamam"), 0x4FD1C5, true, this::onClose));
    }

    private void recomputeLayout() {
        this.layoutWidth = this.width;
        this.layoutHeight = this.height;
        this.compact = this.width < 640 || this.height < 360;

        this.marginX = this.compact ? 14 : 32;
        this.headerY = this.compact ? 8 : 18;

        if (this.fovWidget != null) {
            int fovW = this.fovWidget.getWidth();
            int fovX = this.width - this.marginX - fovW;
            int fovY = this.headerY + (this.compact ? 1 : 4);
            this.fovWidget.setPosition(fovX, fovY);
        }

        int footerH = this.compact ? 21 : 26;
        int footerBottomPad = this.compact ? 8 : 16;
        int footerY = this.height - footerBottomPad - footerH;
        layoutFooter(footerY, footerH);

        this.descY = footerY - (this.compact ? 18 : 24);
        this.gridTop = this.headerY + (this.compact ? 26 : 44);
        this.gridBottom = this.descY - (this.compact ? 5 : 9);

        this.cols = 3;
        this.cardGapX = this.compact ? 8 : 16;
        this.cardGapY = this.compact ? 7 : 14;
        this.maxCardLift = this.compact ? 4 : 8;

        int maxGridW = this.compact ? (this.width - this.marginX * 2 - 8) : Math.min(this.width - this.marginX * 2 - 10, 680);
        this.cardW = Math.max(84, (maxGridW - (this.cols - 1) * this.cardGapX) / this.cols);

        int viewH = Math.max(40, this.gridBottom - this.gridTop);
        int rows = (this.cards.size() + this.cols - 1) / this.cols;
        int fitCardH = (viewH - this.maxCardLift - 4 - (rows - 1) * this.cardGapY) / Math.max(1, rows);
        int minCardH = this.compact ? 54 : 82;
        int maxCardH = this.compact ? 72 : 108;
        this.cardH = Math.clamp(fitCardH, minCardH, maxCardH);

        int totalGridW = this.cols * this.cardW + (this.cols - 1) * this.cardGapX;
        this.gridLeft = (this.width - totalGridW) / 2;
        this.gridRight = this.gridLeft + totalGridW;

        this.totalContentH = this.maxCardLift + rows * this.cardH + (rows - 1) * this.cardGapY + 4;
        this.maxScroll = Math.max(0.0, this.totalContentH - viewH);
        this.scrollOffset = Math.clamp(this.scrollOffset, 0.0, this.maxScroll);
    }

    private void layoutFooter(int footerY, int footerH) {
        int count = this.footerButtons.size();
        if (count == 0) {
            return;
        }
        int gap = this.compact ? 6 : 12;
        int maxBarW = this.compact ? (this.width - this.marginX * 2) : Math.min(this.width - this.marginX * 2, 540);
        int btnW = (maxBarW - (count - 1) * gap) / count;
        int startX = (this.width - (count * btnW + (count - 1) * gap)) / 2;
        for (int i = 0; i < count; i++) {
            FooterBtn btn = this.footerButtons.get(i);
            btn.x = startX + i * (btnW + gap);
            btn.y = footerY;
            btn.w = btnW;
            btn.h = footerH;
        }
    }

    private void ensureFocusedVisible() {
        if (this.maxScroll <= 0.5 || this.focusedIndex < 0) {
            return;
        }
        int row = this.focusedIndex / this.cols;
        int top = row * (this.cardH + this.cardGapY);
        int bottom = this.maxCardLift + top + this.cardH;
        int viewH = Math.max(20, this.gridBottom - this.gridTop);
        if (top < this.scrollOffset) {
            this.scrollOffset = top;
        } else if (bottom > this.scrollOffset + viewH) {
            this.scrollOffset = bottom - viewH;
        }
        this.scrollOffset = Math.clamp(this.scrollOffset, 0.0, this.maxScroll);
    }

    @Override
    public void removed() {
        if (this.options != null) {
            this.options.save();
        }
    }

    @Override
    public void onClose() {
        if (this.options != null) {
            this.options.save();
        }
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(this.lastScreen);
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float pt) {
        boolean inWorld = this.minecraft != null && this.minecraft.level != null;
        AtlasTheme.drawScreenBackdrop(g, this.width, this.height, inWorld);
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

        float headerIntro = introFactor(0.0f, 0.28f);
        drawLargeHeader(g, atlasmenu.AtlasLang.t("AYARLAR"), this.compact ? "" : atlasmenu.AtlasLang.t("Kategori seç  •  1-9 tuşlarıyla hızlı aç"), this.marginX, this.headerY, 0xA78BFA, headerIntro);

        // Live FOV slider in header
        if (this.fovWidget != null) {
            this.fovWidget.extractRenderState(g, mx, my, pt);
        }

        drawCategoryGrid(g, mx, my);

        if (this.focusedIndex >= 0 && this.focusedIndex < this.cards.size()) {
            CategoryCard active = this.cards.get(this.focusedIndex);
            drawDescriptionBar(g, active.description, active.accentRgb, this.descY, introFactor(0.08f, 0.24f));
        }

        float footerIntro = introFactor(0.08f, 0.24f);
        for (FooterBtn btn : this.footerButtons) {
            drawActionPill(g, btn.x, btn.y, btn.w, btn.h, btn.label, btn.accentRgb, btn.hover, true, btn.primary, footerIntro);
        }
    }

    private void drawCategoryGrid(GuiGraphicsExtractor g, int mx, int my) {
        int viewH = Math.max(10, this.gridBottom - this.gridTop);
        int extraYOffset = this.maxScroll <= 0.5 ? Math.max(0, (viewH - this.totalContentH) / 2) : 0;

        g.enableScissor(this.gridLeft - 4, this.gridTop, this.gridRight + 4, this.gridBottom);

        int pixelScale = this.compact ? 2 : 3;
        for (int i = 0; i < this.cards.size(); i++) {
            CategoryCard card = this.cards.get(i);
            int col = i % this.cols;
            int row = i / this.cols;

            int cx = this.gridLeft + col * (this.cardW + this.cardGapX);
            int baseY = this.gridTop + extraYOffset + this.maxCardLift
                    + row * (this.cardH + this.cardGapY)
                    - (int) Math.round(this.scrollOffset);
            if (baseY + this.cardH < this.gridTop - 8 || baseY > this.gridBottom + 12) {
                continue;
            }

            float intro = introFactor(0.02f + i * 0.024f, 0.24f);
            if (intro <= 0.03f) {
                continue;
            }
            float lift = this.cardLift[i];
            int introY = Math.round((1.0f - intro) * 16.0f);
            int liftY = -Math.round(lift * this.maxCardLift);
            int cy = baseY + introY + liftY;
            int cw = this.cardW;
            int ch = this.cardH;

            // Rounded card with soft shadow & thin 1px stroke
            int cardR = this.compact ? 7 : 10;
            AtlasTheme.drawSoftShadow(g, cx, cy + Math.round(lift * 2.0f), cw, ch, cardR, this.compact ? 3 : 5, intro * (0.50f + lift * 0.35f));

            int topRgb = lerpRgb(0x14152A, card.accentRgb, lift * 0.16f);
            int botRgb = lerpRgb(0x1A132C, card.accentRgb, lift * 0.08f);
            AtlasTheme.fillRoundedRectGradient(g, cx, cy, cw, ch, cardR,
                    withAlpha(topRgb, intro * (0.86f + lift * 0.10f)),
                    withAlpha(botRgb, intro * (0.91f + lift * 0.07f)));

            if (lift > 0.02f) {
                AtlasTheme.fillRoundedRect(g, cx + 2, cy + 2, cw - 4, ch - 4, Math.max(4, cardR - 2),
                        withAlpha(card.accentRgb, lift * intro * 0.12f));
            }

            int borderRgb = lerpRgb(0x5E5184, card.accentRgb, 0.26f + lift * 0.74f);
            AtlasTheme.drawRoundedStroke(g, cx, cy, cw, ch, cardR, withAlpha(borderRgb, intro * (0.52f + lift * 0.46f)));

            // Bottom rounded accent bar
            int barH = this.compact ? 2 : 3;
            int barInset = Math.round((1.0f - lift) * (cw * 0.26f));
            int bx1 = cx + 8 + barInset;
            int bx2 = cx + cw - 8 - barInset;
            if (bx2 > bx1) {
                AtlasTheme.fillRoundedRect(g, bx1, cy + ch - barH - 3, bx2 - bx1, barH, 1,
                        withAlpha(card.accentRgb, intro * (0.58f + lift * 0.42f)));
            }

            // Shortcut key badge (1..9) top-left
            int badgePad = this.compact ? 4 : 7;
            int badgeRgb = lerpRgb(0x887DA6, card.accentRgb, lift * 0.88f);
            g.text(this.font, card.keyBadge, cx + badgePad, cy + badgePad, withAlpha(badgeRgb, intro * (0.68f + lift * 0.32f)), false);

            // Pixel-art bitmap icon centered above label
            int labelY = cy + ch - (this.compact ? 14 : 22);
            int iconW = 9 * pixelScale;
            int iconH = card.icon.length * pixelScale;
            int iconX = cx + (cw - iconW) / 2;
            int iconAreaTop = cy + (this.compact ? 7 : 12);
            int iconAreaBottom = labelY - (this.compact ? 2 : 5);
            int iconY = iconAreaTop + (iconAreaBottom - iconAreaTop - iconH) / 2;

            int primaryIconRgb = lerpRgb(0xDDD4EC, card.accentRgb, 0.38f + lift * 0.62f);
            int highlightIconRgb = brightenRgb(card.accentRgb, 48);
            drawBitmapIcon(g, card.icon, iconX, iconY, pixelScale,
                    withAlpha(primaryIconRgb, intro),
                    withAlpha(highlightIconRgb, intro));

            // Card label
            int labelRgb = lerpRgb(0xD4CBE3, 0xFFFBF5, lift);
            drawFittedCenteredText(g, card.label, cx + cw / 2, labelY, cw - 10, withAlpha(labelRgb, intro), true);
        }

        g.disableScissor();

        if (this.maxScroll > 0.5) {
            int trackX = Math.min(this.width - 8, this.gridRight + 6);
            boolean scrollHover = isInside(mx, my, trackX - 3, this.gridTop, 10, viewH);
            drawVerticalScrollbar(g, trackX, this.gridTop, viewH, this.scrollOffset, this.maxScroll,
                    this.totalContentH, viewH, scrollHover, introFactor(0.06f, 0.22f));
        }
    }

    private void updateHover(float dt, int mx, int my) {
        if (mx != this.lastMouseX || my != this.lastMouseY) {
            this.lastMouseX = mx;
            this.lastMouseY = my;
            int hit = hitTestCard(mx, my);
            if (hit >= 0) {
                this.focusedIndex = hit;
            }
        }
        for (int i = 0; i < this.cardLift.length; i++) {
            float target = (i == this.focusedIndex) ? 1.0f : 0.0f;
            this.cardLift[i] = easeToward(this.cardLift[i], target, 14.0f, dt);
        }
        for (FooterBtn btn : this.footerButtons) {
            boolean h = isInside(mx, my, btn.x, btn.y, btn.w, btn.h);
            btn.hover = easeToward(btn.hover, h ? 1.0f : 0.0f, 15.0f, dt);
        }
    }

    private int hitTestCard(double mx, double my) {
        if (mx < this.gridLeft || mx >= this.gridRight || my < this.gridTop || my >= this.gridBottom) {
            return -1;
        }
        int viewH = Math.max(10, this.gridBottom - this.gridTop);
        int extraYOffset = this.maxScroll <= 0.5 ? Math.max(0, (viewH - this.totalContentH) / 2) : 0;
        for (int i = 0; i < this.cards.size(); i++) {
            int col = i % this.cols;
            int row = i / this.cols;
            int cx = this.gridLeft + col * (this.cardW + this.cardGapX);
            int baseY = this.gridTop + extraYOffset + this.maxCardLift
                    + row * (this.cardH + this.cardGapY)
                    - (int) Math.round(this.scrollOffset);
            int liftPx = Math.round(this.cardLift[i] * this.maxCardLift);
            if (mx >= cx && mx < cx + this.cardW && my >= baseY - liftPx && my < baseY + this.cardH) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        if (super.mouseClicked(e, dbl)) {
            return true;
        }
        if (e.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            double mx = e.x();
            double my = e.y();
            setFocused(null);

            int cardIdx = hitTestCard(mx, my);
            if (cardIdx >= 0) {
                this.focusedIndex = cardIdx;
                activateCard(cardIdx);
                return true;
            }

            for (FooterBtn btn : this.footerButtons) {
                if (isInside(mx, my, btn.x, btn.y, btn.w, btn.h)) {
                    playClickSound();
                    btn.action.run();
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        if (this.maxScroll > 0.5) {
            this.scrollOffset = Math.clamp(this.scrollOffset - scrollY * 24.0, 0.0, this.maxScroll);
            return true;
        }
        return super.mouseScrolled(mx, my, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        int key = e.key();
        if (key == InputConstants.KEY_ESCAPE) {
            onClose();
            return true;
        }

        if (this.fovWidget != null && this.fovWidget.isFocused()) {
            if (this.fovWidget.keyPressed(e)) {
                return true;
            }
        }

        int count = this.cards.size();
        if (count > 0) {
            if (key == InputConstants.KEY_LEFT) {
                this.focusedIndex = (this.focusedIndex - 1 + count) % count;
                ensureFocusedVisible();
                return true;
            }
            if (key == InputConstants.KEY_RIGHT) {
                this.focusedIndex = (this.focusedIndex + 1) % count;
                ensureFocusedVisible();
                return true;
            }
            if (key == InputConstants.KEY_UP) {
                this.focusedIndex = (this.focusedIndex - this.cols + count) % count;
                ensureFocusedVisible();
                return true;
            }
            if (key == InputConstants.KEY_DOWN) {
                this.focusedIndex = (this.focusedIndex + this.cols) % count;
                ensureFocusedVisible();
                return true;
            }
            if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) {
                activateCard(this.focusedIndex);
                return true;
            }
            int digit = digitKeyToIndex(key);
            if (digit >= 0 && digit < count) {
                this.focusedIndex = digit;
                ensureFocusedVisible();
                activateCard(digit);
                return true;
            }
        }
        return super.keyPressed(e);
    }

    private void activateCard(int index) {
        if (this.minecraft == null || index < 0 || index >= this.cards.size()) {
            return;
        }
        playClickSound();
        Screen next = this.cards.get(index).screenFactory.get();
        if (next != null) {
            this.minecraft.gui.setScreen(next);
        }
    }

    private void openWorldOptions() {
        if (this.minecraft != null && this.minecraft.level != null) {
            this.minecraft.gui.setScreen(new WorldOptionsScreen(this, this.minecraft.level));
        }
    }
}
