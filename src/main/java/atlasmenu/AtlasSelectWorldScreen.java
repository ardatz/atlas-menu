package atlasmenu;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.FaviconTexture;
import net.minecraft.client.gui.screens.NoticeWithLinkScreen;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.EditWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.LevelStorageException;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.LevelSummary;
import net.minecraft.world.level.validation.ContentValidationException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

public class AtlasSelectWorldScreen extends AtlasCustomScreen {
    private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private static final DateTimeFormatter TIME_ONLY_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private static final String[] ICON_WORLD_FALLBACK = {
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

    private static final String[] ICON_LOCK_BADGE = {
            "..###..",
            ".#...#.",
            ".#...#.",
            "#######",
            "###.###",
            "#######"
    };

    private static final class WorldEntry {
        final LevelSummary summary;
        final String displayName;
        final String gameModeText;
        final int accentRgb;
        final String lastPlayedText;
        final String statusBadge;
        final int statusBadgeRgb;
        final String descriptionLine;
        final FaviconTexture icon;
        final boolean hasIcon;

        WorldEntry(
                LevelSummary summary,
                String displayName,
                String gameModeText,
                int accentRgb,
                String lastPlayedText,
                String statusBadge,
                int statusBadgeRgb,
                String descriptionLine,
                FaviconTexture icon,
                boolean hasIcon
        ) {
            this.summary = summary;
            this.displayName = displayName;
            this.gameModeText = gameModeText;
            this.accentRgb = accentRgb;
            this.lastPlayedText = lastPlayedText;
            this.statusBadge = statusBadge;
            this.statusBadgeRgb = statusBadgeRgb;
            this.descriptionLine = descriptionLine;
            this.icon = icon;
            this.hasIcon = hasIcon;
        }

        void closeIcon() {
            if (this.icon != null && !this.icon.isClosed()) {
                this.icon.close();
            }
        }
    }

    private static final class ActionBtn {
        final String label;
        final int accentRgb;
        final boolean primary;
        final Runnable action;
        int x;
        int y;
        int w;
        int h;
        float hover;
        boolean enabled = true;

        ActionBtn(String label, int accentRgb, boolean primary, Runnable action) {
            this.label = label;
            this.accentRgb = accentRgb;
            this.primary = primary;
            this.action = action;
        }
    }

    private final Screen lastScreen;
    private final List<WorldEntry> allEntries = new ArrayList<>();
    private final List<WorldEntry> visibleEntries = new ArrayList<>();
    private float[] cardLift = new float[0];

    private final List<ActionBtn> actionButtons = new ArrayList<>(6);
    private ActionBtn playBtn;
    private ActionBtn editBtn;
    private ActionBtn deleteBtn;

    private EditBox searchBox;
    private String searchFilter = "";

    private CompletableFuture<List<LevelSummary>> pendingLoad;
    private boolean loading = true;
    private String loadError = null;

    private int selectedIndex = -1;
    private int hoveredIndex = -1;
    private int lastClickedIndex = -1;
    private long lastClickMs = 0L;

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

    public AtlasSelectWorldScreen(Screen lastScreen) {
        super(Component.literal(atlasmenu.AtlasLang.t("Dünyalar")));
        this.lastScreen = lastScreen;
    }

    @Override
    protected void init() {
        resetIntro();
        clearWidgets();
        buildActionButtons();

        String prevFilter = this.searchFilter;
        this.searchBox = new EditBox(this.font, 0, 0, 140, 18, Component.literal(atlasmenu.AtlasLang.t("Dünya ara")));
        this.searchBox.setMaxLength(64);
        this.searchBox.setHint(Component.literal(atlasmenu.AtlasLang.t("Dünya ara...")));
        this.searchBox.setValue(prevFilter);
        this.searchBox.setResponder(this::onSearchChanged);
        addRenderableWidget(this.searchBox);

        recomputeLayout();
        reloadWorlds();
    }

    private void buildActionButtons() {
        this.actionButtons.clear();
        this.playBtn = new ActionBtn(atlasmenu.AtlasLang.t("Oyna"), 0xF5A65B, true, this::playSelectedWorld);
        ActionBtn createBtn = new ActionBtn(atlasmenu.AtlasLang.t("Yeni Dünya"), 0x4FD1C5, false, this::createNewWorld);
        this.editBtn = new ActionBtn(atlasmenu.AtlasLang.t("Düzenle"), 0xA78BFA, false, this::editSelectedWorld);
        this.deleteBtn = new ActionBtn(atlasmenu.AtlasLang.t("Sil"), 0xF06A78, false, this::confirmDeleteSelectedWorld);
        ActionBtn backBtn = new ActionBtn(atlasmenu.AtlasLang.t("Geri"), 0x6B5D91, false, this::onClose);

        this.actionButtons.add(this.playBtn);
        this.actionButtons.add(createBtn);
        this.actionButtons.add(this.editBtn);
        this.actionButtons.add(this.deleteBtn);
        this.actionButtons.add(backBtn);
    }

    private void reloadWorlds() {
        closeAllIcons();
        this.allEntries.clear();
        this.visibleEntries.clear();
        this.cardLift = new float[0];
        this.selectedIndex = -1;
        this.hoveredIndex = -1;
        this.loading = true;
        this.loadError = null;
        updateActionStates();

        if (this.minecraft == null) {
            this.loading = false;
            return;
        }
        try {
            LevelStorageSource source = this.minecraft.getLevelSource();
            LevelStorageSource.LevelCandidates candidates = source.findLevelCandidates();
            this.pendingLoad = source.loadLevelSummaries(candidates);
        } catch (LevelStorageException ex) {
            this.loading = false;
            this.loadError = atlasmenu.AtlasLang.t("Dünya klasörü okunamadı");
            this.pendingLoad = null;
        } catch (Throwable ex) {
            this.loading = false;
            this.loadError = atlasmenu.AtlasLang.t("Dünyalar yüklenirken hata oluştu");
            this.pendingLoad = null;
        }
    }

    private void pollPendingLoad() {
        if (this.pendingLoad == null || !this.pendingLoad.isDone()) {
            return;
        }
        CompletableFuture<List<LevelSummary>> done = this.pendingLoad;
        this.pendingLoad = null;
        this.loading = false;
        try {
            List<LevelSummary> summaries = done.getNow(null);
            if (summaries != null) {
                populateEntries(summaries);
            } else {
                this.loadError = atlasmenu.AtlasLang.t("Dünyalar yüklenemedi");
            }
        } catch (Throwable ex) {
            this.loadError = atlasmenu.AtlasLang.t("Dünyalar yüklenirken hata oluştu");
        }
    }

    private void populateEntries(List<LevelSummary> summaries) {
        closeAllIcons();
        this.allEntries.clear();
        for (LevelSummary summary : summaries) {
            this.allEntries.add(buildEntry(summary));
        }
        applyFilter();
    }

    private WorldEntry buildEntry(LevelSummary summary) {
        String rawName = summary.getLevelName();
        String displayName = (rawName != null && !rawName.isBlank()) ? rawName : summary.getLevelId();

        String gameModeText;
        int accentRgb;
        if (summary.isHardcore()) {
            gameModeText = atlasmenu.AtlasLang.t("Zorlayıcı");
            accentRgb = 0xF06A78;
        } else {
            GameType gm = summary.getGameMode();
            String gmName = gm != null ? gm.name() : "";
            switch (gmName) {
                case "CREATIVE" -> {
                    gameModeText = atlasmenu.AtlasLang.t("Yaratıcı");
                    accentRgb = 0x4FD1C5;
                }
                case "ADVENTURE" -> {
                    gameModeText = atlasmenu.AtlasLang.t("Macera");
                    accentRgb = 0xA78BFA;
                }
                case "SPECTATOR" -> {
                    gameModeText = atlasmenu.AtlasLang.t("İzleyici");
                    accentRgb = 0x60A5FA;
                }
                default -> {
                    gameModeText = atlasmenu.AtlasLang.t("Hayatta Kalma");
                    accentRgb = 0xF5A65B;
                }
            }
        }

        String lastPlayed = formatLastPlayed(summary.getLastPlayed());
        String statusBadge = "";
        int statusBadgeRgb = 0xB8AFC9;
        if (summary.isLocked()) {
            statusBadge = atlasmenu.AtlasLang.t("Kilitli");
            statusBadgeRgb = 0xF87171;
        } else if (summary.requiresManualConversion()) {
            statusBadge = atlasmenu.AtlasLang.t("Dönüştürme Gerekli");
            statusBadgeRgb = 0xF87171;
        } else if (!summary.isCompatible()) {
            statusBadge = atlasmenu.AtlasLang.t("Uyumsuz Sürüm");
            statusBadgeRgb = 0xF87171;
        } else if (summary.isDisabled()) {
            statusBadge = atlasmenu.AtlasLang.t("Devre Dışı");
            statusBadgeRgb = 0xF87171;
        } else if (summary.isExperimental()) {
            statusBadge = atlasmenu.AtlasLang.t("Deneysel");
            statusBadgeRgb = 0xFBBF24;
        } else if (summary.hasCommands()) {
            statusBadge = atlasmenu.AtlasLang.t("Hileler");
            statusBadgeRgb = 0x5EE08C;
        }

        String versionStr = summary.getWorldVersionName() != null ? summary.getWorldVersionName().getString() : "";
        StringBuilder desc = new StringBuilder();
        desc.append(displayName).append("  •  ").append(gameModeText);
        if (!versionStr.isBlank()) {
            desc.append("  •  ").append(versionStr);
        }
        if (!statusBadge.isEmpty()) {
            desc.append("  •  ").append(statusBadge);
        } else {
            desc.append(atlasmenu.AtlasLang.t("  •  Son oynama: ")).append(lastPlayed);
        }

        FaviconTexture icon = FaviconTexture.forWorld(this.minecraft.getTextureManager(), summary.getLevelId());
        boolean hasIcon = loadWorldIcon(summary, icon);
        return new WorldEntry(
                summary,
                displayName,
                gameModeText,
                accentRgb,
                lastPlayed,
                statusBadge,
                statusBadgeRgb,
                desc.toString(),
                icon,
                hasIcon
        );
    }

    private boolean loadWorldIcon(LevelSummary summary, FaviconTexture icon) {
        Path iconPath = summary.getIcon();
        if (iconPath == null) {
            icon.clear();
            return false;
        }
        try {
            BasicFileAttributes attrs = Files.readAttributes(iconPath, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
            if (attrs.isSymbolicLink()) {
                List<?> violations = this.minecraft.directoryValidator().validateSymlink(iconPath);
                if (!violations.isEmpty()) {
                    icon.clear();
                    return false;
                }
                attrs = Files.readAttributes(iconPath, BasicFileAttributes.class);
            }
            if (!attrs.isRegularFile()) {
                icon.clear();
                return false;
            }
            try (InputStream in = Files.newInputStream(iconPath)) {
                icon.upload(NativeImage.read(in));
                return true;
            }
        } catch (Throwable ignored) {
            icon.clear();
            return false;
        }
    }

    private static String formatLastPlayed(long epochMs) {
        if (epochMs <= 0L) {
            return atlasmenu.AtlasLang.t("Bilinmiyor");
        }
        ZonedDateTime dt = ZonedDateTime.ofInstant(Instant.ofEpochMilli(epochMs), ZoneId.systemDefault());
        LocalDate today = LocalDate.now();
        LocalDate d = dt.toLocalDate();
        if (d.equals(today)) {
            return atlasmenu.AtlasLang.t("Bugün ") + TIME_ONLY_FMT.format(dt);
        }
        if (d.equals(today.minusDays(1))) {
            return atlasmenu.AtlasLang.t("Dün ") + TIME_ONLY_FMT.format(dt);
        }
        return DATE_TIME_FMT.format(dt);
    }

    private void onSearchChanged(String text) {
        this.searchFilter = text != null ? text : "";
        applyFilter();
    }

    private void applyFilter() {
        String needle = this.searchFilter.trim().toLowerCase(Locale.ROOT);
        String prevSelectedId = getSelectedEntry() != null ? getSelectedEntry().summary.getLevelId() : null;

        this.visibleEntries.clear();
        for (WorldEntry entry : this.allEntries) {
            if (needle.isEmpty()
                    || entry.displayName.toLowerCase(Locale.ROOT).contains(needle)
                    || entry.summary.getLevelId().toLowerCase(Locale.ROOT).contains(needle)
                    || entry.gameModeText.toLowerCase(Locale.ROOT).contains(needle)) {
                this.visibleEntries.add(entry);
            }
        }

        this.cardLift = new float[this.visibleEntries.size()];
        this.selectedIndex = -1;
        if (prevSelectedId != null) {
            for (int i = 0; i < this.visibleEntries.size(); i++) {
                if (this.visibleEntries.get(i).summary.getLevelId().equals(prevSelectedId)) {
                    this.selectedIndex = i;
                    break;
                }
            }
        }
        if (this.selectedIndex < 0 && !this.visibleEntries.isEmpty()) {
            this.selectedIndex = 0;
        }
        this.hoveredIndex = -1;
        recomputeScrollMetrics();
        updateActionStates();
    }

    private WorldEntry getSelectedEntry() {
        if (this.selectedIndex >= 0 && this.selectedIndex < this.visibleEntries.size()) {
            return this.visibleEntries.get(this.selectedIndex);
        }
        return null;
    }

    private void updateActionStates() {
        WorldEntry sel = getSelectedEntry();
        if (sel == null) {
            this.playBtn.enabled = false;
            this.editBtn.enabled = false;
            this.deleteBtn.enabled = false;
            return;
        }
        LevelSummary s = sel.summary;
        this.playBtn.enabled = s.primaryActionActive() && !s.isLocked() && !s.isDisabled() && s.isCompatible();
        this.editBtn.enabled = s.canEdit();
        this.deleteBtn.enabled = s.canDelete();
    }

    private void recomputeLayout() {
        this.layoutWidth = this.width;
        this.layoutHeight = this.height;
        this.compact = this.width < 640 || this.height < 360;

        this.marginX = this.compact ? 12 : 28;
        this.headerY = this.compact ? 8 : 18;

        int searchW = this.compact ? Math.min(130, this.width / 3) : 186;
        int searchH = this.compact ? 16 : 20;
        if (this.searchBox != null) {
            this.searchBox.setPosition(this.width - this.marginX - searchW, this.headerY + (this.compact ? 2 : 5));
            this.searchBox.setSize(searchW, searchH);
        }

        int footerH = this.compact ? 22 : 28;
        int footerBottomPad = this.compact ? 8 : 16;
        int footerY = this.height - footerBottomPad - footerH;
        layoutActionBar(footerY, footerH);

        this.descY = footerY - (this.compact ? 18 : 24);
        this.gridTop = this.headerY + (this.compact ? 28 : 42);
        this.gridBottom = this.descY - (this.compact ? 5 : 8);
        this.gridLeft = this.marginX;
        this.gridRight = this.width - this.marginX - 9;

        int availW = Math.max(120, this.gridRight - this.gridLeft);
        this.cols = this.compact ? 2 : (availW >= 780 ? 3 : 2);
        this.cardGapX = this.compact ? 8 : 14;
        this.cardGapY = this.compact ? 8 : 12;
        this.cardW = Math.max(90, (availW - (this.cols - 1) * this.cardGapX) / this.cols);
        this.cardH = this.compact ? 64 : 92;
        this.maxCardLift = this.compact ? 4 : 6;

        recomputeScrollMetrics();
    }

    private void layoutActionBar(int footerY, int footerH) {
        int count = this.actionButtons.size();
        int gap = this.compact ? 4 : 8;
        int availW = this.width - this.marginX * 2;
        // Relative weights: Oyna, Yeni Dünya, Düzenle, Sil, Geri
        int[] weights = {16, 17, 13, 10, 11};
        int totalWeight = 0;
        for (int w : weights) {
            totalWeight += w;
        }
        int usableW = Math.max(100, availW - (count - 1) * gap);
        int curX = this.marginX;
        for (int i = 0; i < count; i++) {
            ActionBtn btn = this.actionButtons.get(i);
            int bw = (i == count - 1)
                    ? (this.marginX + availW - curX)
                    : Math.max(34, (usableW * weights[i]) / totalWeight);
            btn.x = curX;
            btn.y = footerY;
            btn.w = bw;
            btn.h = footerH;
            curX += bw + gap;
        }
    }

    private void recomputeScrollMetrics() {
        int count = this.visibleEntries.size();
        int rows = count == 0 ? 0 : (count + this.cols - 1) / this.cols;
        this.totalContentH = rows > 0 ? this.maxCardLift + rows * this.cardH + (rows - 1) * this.cardGapY + 4 : 0;
        int viewH = Math.max(20, this.gridBottom - this.gridTop);
        this.maxScroll = Math.max(0.0, this.totalContentH - viewH);
        this.scrollOffset = Math.clamp(this.scrollOffset, 0.0, this.maxScroll);
    }

    private void ensureSelectedVisible() {
        if (this.maxScroll <= 0.5 || this.selectedIndex < 0) {
            return;
        }
        int row = this.selectedIndex / this.cols;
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
    public void tick() {
        pollPendingLoad();
    }

    @Override
    public void removed() {
        closeAllIcons();
    }

    private void closeAllIcons() {
        for (WorldEntry entry : this.allEntries) {
            entry.closeIcon();
        }
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(this.lastScreen);
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float pt) {
        AtlasTheme.drawScreenBackdrop(g, this.width, this.height, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
        pollPendingLoad();
        if (this.width != this.layoutWidth || this.height != this.layoutHeight) {
            recomputeLayout();
        }
        AtlasTheme.updateCursor(mx, my);
        float dt = stepFrameDelta();
        updateHover(dt, mx, my);

        extractBackground(g, mx, my, pt);

        float headerIntro = introFactor(0.0f, 0.28f);
        String subtitle = this.loading
                ? atlasmenu.AtlasLang.t("Dünyalar taranıyor...")
                : (this.allEntries.size() + atlasmenu.AtlasLang.t(" kayıtlı dünya  •  Çift tıkla veya Enter ile oyna"));
        drawLargeHeader(g, atlasmenu.AtlasLang.t("DÜNYALAR"), this.compact ? "" : subtitle, this.marginX, this.headerY, 0xF5A65B, headerIntro);

        // Render searchBox widget
        if (this.searchBox != null) {
            this.searchBox.extractRenderState(g, mx, my, pt);
        }

        drawWorldGrid(g, mx, my);

        // One-line description bar for hovered or selected world
        WorldEntry descEntry = (this.hoveredIndex >= 0 && this.hoveredIndex < this.visibleEntries.size())
                ? this.visibleEntries.get(this.hoveredIndex)
                : getSelectedEntry();
        if (descEntry != null) {
            drawDescriptionBar(g, descEntry.descriptionLine, descEntry.accentRgb, this.descY, introFactor(0.08f, 0.24f));
        } else {
            String hint = this.loading ? atlasmenu.AtlasLang.t("Dünyalar yükleniyor...") : atlasmenu.AtlasLang.t("Yeni bir dünya oluşturmak için 'Yeni Dünya'ya tıkla");
            drawDescriptionBar(g, hint, 0x4FD1C5, this.descY, introFactor(0.08f, 0.24f));
        }

        // Action footer bar
        float footerIntro = introFactor(0.08f, 0.24f);
        for (ActionBtn btn : this.actionButtons) {
            drawActionPill(g, btn.x, btn.y, btn.w, btn.h, btn.label, btn.accentRgb, btn.hover, btn.enabled, btn.primary, footerIntro);
        }
    }

    private void drawWorldGrid(GuiGraphicsExtractor g, int mx, int my) {
        int viewH = Math.max(10, this.gridBottom - this.gridTop);

        if (this.loading) {
            String msg = atlasmenu.AtlasLang.t("Dünyalar yükleniyor...");
            drawFittedCenteredText(g, msg, this.width / 2, this.gridTop + viewH / 2 - 4, this.width - 40, 0xFFD6CCE6, true);
            return;
        }
        if (this.loadError != null) {
            drawFittedCenteredText(g, this.loadError, this.width / 2, this.gridTop + viewH / 2 - 4, this.width - 40, 0xFFF87171, true);
            return;
        }
        if (this.visibleEntries.isEmpty()) {
            String msg = this.searchFilter.isBlank()
                    ? atlasmenu.AtlasLang.t("Henüz kayıtlı dünya yok. 'Yeni Dünya' ile maceraya başla!")
                    : atlasmenu.AtlasLang.t("Aramayla eşleşen dünya bulunamadı.");
            drawFittedCenteredText(g, msg, this.width / 2, this.gridTop + viewH / 2 - 4, this.width - 40, 0xFFB8AFC9, true);
            return;
        }

        g.enableScissor(this.gridLeft - 2, this.gridTop, this.gridRight + 2, this.gridBottom);

        for (int i = 0; i < this.visibleEntries.size(); i++) {
            WorldEntry entry = this.visibleEntries.get(i);
            int col = i % this.cols;
            int row = i / this.cols;

            int baseX = this.gridLeft + col * (this.cardW + this.cardGapX);
            int baseY = this.gridTop + this.maxCardLift + row * (this.cardH + this.cardGapY) - (int) Math.round(this.scrollOffset);
            if (baseY + this.cardH < this.gridTop - 8 || baseY > this.gridBottom + 12) {
                continue;
            }

            float intro = introFactor(Math.min(0.18f, 0.03f + i * 0.025f), 0.25f);
            if (intro <= 0.03f) {
                continue;
            }
            float lift = i < this.cardLift.length ? this.cardLift[i] : 0.0f;
            boolean selected = (i == this.selectedIndex);
            int introY = Math.round((1.0f - intro) * 14.0f);
            int liftY = -Math.round(lift * this.maxCardLift);
            int cx = baseX;
            int cy = baseY + introY + liftY;
            int cw = this.cardW;
            int ch = this.cardH;

            boolean playable = entry.summary.primaryActionActive()
                    && !entry.summary.isLocked()
                    && !entry.summary.isDisabled()
                    && entry.summary.isCompatible();
            int accent = playable ? entry.accentRgb : 0xF87171;
            float highlight = Math.max(lift, selected ? 0.72f : 0.0f);

            // Rounded card with soft shadow & thin 1px stroke
            int cardR = this.compact ? 7 : 10;
            AtlasTheme.drawSoftShadow(g, cx, cy + Math.round(lift * 2.0f), cw, ch, cardR, this.compact ? 3 : 5, intro * (0.48f + lift * 0.30f));

            int topRgb = lerpRgb(0x14152A, accent, highlight * 0.16f);
            int botRgb = lerpRgb(0x1B1430, accent, highlight * 0.08f);
            AtlasTheme.fillRoundedRectGradient(g, cx, cy, cw, ch, cardR,
                    withAlpha(topRgb, intro * (0.87f + highlight * 0.10f)),
                    withAlpha(botRgb, intro * (0.92f + highlight * 0.06f)));

            if (highlight > 0.03f) {
                AtlasTheme.fillRoundedRect(g, cx + 2, cy + 2, cw - 4, ch - 4, Math.max(4, cardR - 2),
                        withAlpha(accent, highlight * intro * 0.11f));
            }

            int borderRgb = selected ? accent : lerpRgb(0x56487D, accent, 0.22f + lift * 0.78f);
            AtlasTheme.drawRoundedStroke(g, cx, cy, cw, ch, cardR, withAlpha(borderRgb, intro * (selected ? 0.96f : (0.55f + lift * 0.42f))));

            // Bottom rounded accent bar
            int barH = this.compact ? 2 : 3;
            int barInset = selected ? 8 : Math.round((1.0f - lift) * (cw * 0.26f));
            int bx1 = cx + 6 + barInset;
            int bx2 = cx + cw - 6 - barInset;
            if (bx2 > bx1) {
                AtlasTheme.fillRoundedRect(g, bx1, cy + ch - barH - 3, bx2 - bx1, barH, 1,
                        withAlpha(accent, intro * (selected ? 0.98f : (0.48f + lift * 0.52f))));
            }

            // Thumbnail box on left
            int pad = this.compact ? 6 : 10;
            int thumbSize = this.compact ? 42 : 58;
            int thumbX = cx + pad;
            int thumbY = cy + (ch - thumbSize - barH) / 2;

            AtlasTheme.fillRoundedRect(g, thumbX - 1, thumbY - 1, thumbSize + 2, thumbSize + 2, 5, withAlpha(0x0B0918, intro * 0.90f));
            if (entry.hasIcon && !entry.icon.isClosed()) {
                g.blit(RenderPipelines.GUI_TEXTURED, entry.icon.textureLocation(), thumbX, thumbY, 0.0f, 0.0f, thumbSize, thumbSize, thumbSize, thumbSize);
            } else {
                AtlasTheme.fillRoundedRectGradient(g, thumbX, thumbY, thumbSize, thumbSize, 4,
                        withAlpha(0x1E1A3A, intro), withAlpha(0x141128, intro));
                int pxScale = this.compact ? 3 : 4;
                int iw = 9 * pxScale;
                drawBitmapIcon(g, ICON_WORLD_FALLBACK,
                        thumbX + (thumbSize - iw) / 2,
                        thumbY + (thumbSize - iw) / 2,
                        pxScale,
                        withAlpha(accent, intro * 0.85f),
                        withAlpha(brightenRgb(accent, 50), intro));
            }
            AtlasTheme.drawRoundedStroke(g, thumbX - 1, thumbY - 1, thumbSize + 2, thumbSize + 2, 5, withAlpha(selected ? accent : 0x5B4D82, intro * 0.85f));

            // Lock / incompatible tint overlay on thumbnail
            if (!playable) {
                g.fill(thumbX, thumbY, thumbX + thumbSize, thumbY + thumbSize, withAlpha(0x160914, intro * 0.58f));
                int ls = this.compact ? 2 : 3;
                drawBitmapIcon(g, ICON_LOCK_BADGE,
                        thumbX + (thumbSize - 7 * ls) / 2,
                        thumbY + (thumbSize - 6 * ls) / 2,
                        ls,
                        withAlpha(0xF87171, intro),
                        withAlpha(0xFCA5A5, intro));
            }

            // Text info column
            int infoX = thumbX + thumbSize + (this.compact ? 7 : 10);
            int infoRight = cx + cw - pad;
            int infoW = Math.max(30, infoRight - infoX);

            // Top row: shortcut badge (1..9) + game mode pill on right
            int topRowY = thumbY;
            String keyStr = i < 9 ? String.valueOf(i + 1) : "";
            int keyBadgeW = keyStr.isEmpty() ? 0 : this.font.width(keyStr) + 6;
            if (!keyStr.isEmpty()) {
                g.text(this.font, keyStr, infoRight - this.font.width(keyStr), topRowY,
                        withAlpha(lerpRgb(0x887DA6, accent, highlight), intro * 0.90f), false);
            }

            String trimmedName = trimToWidth(entry.displayName, Math.max(24, infoW - keyBadgeW));
            g.text(this.font, trimmedName, infoX, topRowY,
                    withAlpha(lerpRgb(0xEAE2F7, 0xFFFBF5, highlight), intro), true);

            // Second row: Game mode tag + status badge
            int row2Y = topRowY + this.font.lineHeight + (this.compact ? 3 : 5);
            String modeTag = entry.gameModeText;
            int modeW = this.font.width(modeTag);
            int pillPad = 5;
            int pillH = this.font.lineHeight + 3;
            int modePillW = Math.min(infoW, modeW + pillPad * 2);
            AtlasTheme.fillRoundedRect(g, infoX, row2Y - 1, modePillW, pillH, pillH / 2, withAlpha(accent, intro * 0.22f));
            AtlasTheme.drawRoundedStroke(g, infoX, row2Y - 1, modePillW, pillH, pillH / 2, withAlpha(accent, intro * 0.55f));
            g.text(this.font, trimToWidth(modeTag, modePillW - pillPad), infoX + pillPad, row2Y + 1,
                    withAlpha(brightenRgb(accent, 36), intro), false);

            if (!entry.statusBadge.isEmpty() && infoW - modePillW > 38) {
                int sx = infoX + modePillW + 5;
                int remW = infoRight - sx;
                g.text(this.font, trimToWidth(entry.statusBadge, remW), sx, row2Y + 1,
                        withAlpha(entry.statusBadgeRgb, intro), false);
            }

            // Third row: Last played timestamp
            int row3Y = thumbY + thumbSize - this.font.lineHeight - (this.compact ? 0 : 2);
            if (row3Y > row2Y + this.font.lineHeight + 1) {
                g.text(this.font, trimToWidth(entry.lastPlayedText, infoW), infoX, row3Y,
                        withAlpha(0xA69CBD, intro * 0.92f), false);
            }
        }

        g.disableScissor();

        if (this.maxScroll > 0.5) {
            int trackX = this.gridRight + 3;
            boolean scrollHover = isInside(mx, my, trackX - 3, this.gridTop, 10, viewH);
            drawVerticalScrollbar(g, trackX, this.gridTop, viewH, this.scrollOffset, this.maxScroll,
                    this.totalContentH, viewH, scrollHover, introFactor(0.06f, 0.22f));
        }
    }

    private void updateHover(float dt, int mx, int my) {
        this.hoveredIndex = hitTestCard(mx, my);
        for (int i = 0; i < this.cardLift.length; i++) {
            float target = (i == this.hoveredIndex) ? 1.0f : (i == this.selectedIndex ? 0.35f : 0.0f);
            this.cardLift[i] = easeToward(this.cardLift[i], target, 14.0f, dt);
        }
        for (ActionBtn btn : this.actionButtons) {
            boolean h = btn.enabled && isInside(mx, my, btn.x, btn.y, btn.w, btn.h);
            btn.hover = easeToward(btn.hover, h ? 1.0f : 0.0f, 15.0f, dt);
        }
    }

    private int hitTestCard(double mx, double my) {
        if (mx < this.gridLeft || mx >= this.gridRight || my < this.gridTop || my >= this.gridBottom) {
            return -1;
        }
        for (int i = 0; i < this.visibleEntries.size(); i++) {
            int col = i % this.cols;
            int row = i / this.cols;
            int cx = this.gridLeft + col * (this.cardW + this.cardGapX);
            int baseY = this.gridTop + this.maxCardLift + row * (this.cardH + this.cardGapY) - (int) Math.round(this.scrollOffset);
            int liftPx = i < this.cardLift.length ? Math.round(this.cardLift[i] * this.maxCardLift) : 0;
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

            if (this.searchBox != null && this.searchBox.isFocused()) {
                this.searchBox.setFocused(false);
            }

            int cardIdx = hitTestCard(mx, my);
            if (cardIdx >= 0) {
                long now = System.currentTimeMillis();
                boolean isDouble = dbl || (cardIdx == this.lastClickedIndex && (now - this.lastClickMs) < 360L);
                this.selectedIndex = cardIdx;
                this.lastClickedIndex = cardIdx;
                this.lastClickMs = now;
                updateActionStates();
                playClickSound();
                if (isDouble) {
                    playSelectedWorld();
                }
                return true;
            }

            for (ActionBtn btn : this.actionButtons) {
                if (btn.enabled && isInside(mx, my, btn.x, btn.y, btn.w, btn.h)) {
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
            this.scrollOffset = Math.clamp(this.scrollOffset - scrollY * 26.0, 0.0, this.maxScroll);
            return true;
        }
        return super.mouseScrolled(mx, my, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        int key = e.key();
        if (this.searchBox != null && this.searchBox.isFocused()) {
            if (key == InputConstants.KEY_ESCAPE) {
                this.searchBox.setFocused(false);
                return true;
            }
            if (this.searchBox.keyPressed(e)) {
                return true;
            }
            if (key != InputConstants.KEY_RETURN && key != InputConstants.KEY_NUMPADENTER) {
                return false;
            }
        }

        if (key == InputConstants.KEY_ESCAPE) {
            onClose();
            return true;
        }

        int count = this.visibleEntries.size();
        if (count > 0) {
            if (key == InputConstants.KEY_LEFT) {
                this.selectedIndex = this.selectedIndex <= 0 ? count - 1 : this.selectedIndex - 1;
                ensureSelectedVisible();
                updateActionStates();
                return true;
            }
            if (key == InputConstants.KEY_RIGHT) {
                this.selectedIndex = (this.selectedIndex + 1) % count;
                ensureSelectedVisible();
                updateActionStates();
                return true;
            }
            if (key == InputConstants.KEY_UP) {
                this.selectedIndex = this.selectedIndex < 0 ? 0 : Math.max(0, this.selectedIndex - this.cols);
                ensureSelectedVisible();
                updateActionStates();
                return true;
            }
            if (key == InputConstants.KEY_DOWN) {
                this.selectedIndex = this.selectedIndex < 0 ? 0 : Math.min(count - 1, this.selectedIndex + this.cols);
                ensureSelectedVisible();
                updateActionStates();
                return true;
            }
            if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) {
                playClickSound();
                playSelectedWorld();
                return true;
            }
            int digit = digitKeyToIndex(key);
            if (digit >= 0 && digit < count) {
                if (this.selectedIndex == digit) {
                    playClickSound();
                    playSelectedWorld();
                } else {
                    this.selectedIndex = digit;
                    ensureSelectedVisible();
                    updateActionStates();
                    playClickSound();
                }
                return true;
            }
        }
        return super.keyPressed(e);
    }

    private void playSelectedWorld() {
        WorldEntry sel = getSelectedEntry();
        if (this.minecraft == null || sel == null) {
            return;
        }
        LevelSummary s = sel.summary;
        if (!s.primaryActionActive() || s.isLocked() || s.isDisabled() || !s.isCompatible()) {
            return;
        }
        AtlasTheme.setLastJoinedWorldName(sel.displayName);
        this.minecraft.createWorldOpenFlows().openWorld(
                s.getLevelId(),
                () -> this.minecraft.gui.setScreen(new AtlasSelectWorldScreen(this.lastScreen))
        );
    }

    private void createNewWorld() {
        if (this.minecraft == null) {
            return;
        }
        CreateWorldScreen.openFresh(
                this.minecraft,
                () -> this.minecraft.gui.setScreen(new AtlasSelectWorldScreen(this.lastScreen))
        );
    }

    private void editSelectedWorld() {
        WorldEntry sel = getSelectedEntry();
        if (this.minecraft == null || sel == null || !sel.summary.canEdit()) {
            return;
        }
        String levelId = sel.summary.getLevelId();
        LevelStorageSource.LevelStorageAccess access;
        try {
            access = this.minecraft.getLevelSource().validateAndCreateAccess(levelId);
        } catch (ContentValidationException ex) {
            this.minecraft.gui.setScreen(NoticeWithLinkScreen.createWorldSymlinkWarningScreen(
                    () -> this.minecraft.gui.setScreen(new AtlasSelectWorldScreen(this.lastScreen))
            ));
            return;
        } catch (IOException ex) {
            SystemToast.onWorldAccessFailure(this.minecraft, levelId);
            reloadWorlds();
            return;
        }

        final LevelStorageSource.LevelStorageAccess opened = access;
        try {
            EditWorldScreen editScreen = EditWorldScreen.create(this.minecraft, opened, saved -> {
                opened.safeClose();
                this.minecraft.gui.setScreen(new AtlasSelectWorldScreen(this.lastScreen));
            });
            this.minecraft.gui.setScreen(editScreen);
        } catch (IOException ex) {
            opened.safeClose();
            SystemToast.onWorldAccessFailure(this.minecraft, levelId);
            reloadWorlds();
        }
    }

    private void confirmDeleteSelectedWorld() {
        WorldEntry sel = getSelectedEntry();
        if (this.minecraft == null || sel == null || !sel.summary.canDelete()) {
            return;
        }
        final String levelId = sel.summary.getLevelId();
        final String levelName = sel.displayName;
        ConfirmScreen confirm = new ConfirmScreen(
                confirmed -> {
                    if (confirmed) {
                        this.minecraft.gui.setScreen(new ProgressScreen(true));
                        try (LevelStorageSource.LevelStorageAccess access = this.minecraft.getLevelSource().createAccess(levelId)) {
                            access.deleteLevel();
                        } catch (IOException ex) {
                            SystemToast.onWorldDeleteFailure(this.minecraft, levelId);
                        }
                    }
                    this.minecraft.gui.setScreen(new AtlasSelectWorldScreen(this.lastScreen));
                },
                Component.literal(atlasmenu.AtlasLang.t("Dünyayı Sil")),
                Component.literal("'" + levelName + atlasmenu.AtlasLang.t("' kalıcı olarak silinecek. Bu işlem geri alınamaz!")),
                Component.literal(atlasmenu.AtlasLang.t("Sil")),
                Component.literal(atlasmenu.AtlasLang.t("İptal"))
        );
        this.minecraft.gui.setScreen(confirm);
    }
}
