package atlasmenu;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DirectJoinServerScreen;
import net.minecraft.client.gui.screens.FaviconTexture;
import net.minecraft.client.gui.screens.ManageServerScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.multiplayer.ServerStatusPinger;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.EventLoopGroupHolder;
import net.minecraft.util.FormattedCharSequence;

import java.io.ByteArrayInputStream;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class AtlasMultiplayerScreen extends AtlasCustomScreen {
    private static final long PING_TIMEOUT_MS = 7500L;

    private static final String[] ICON_SERVER_FALLBACK = {
            ".#######.",
            ".#++###+.",
            ".#######.",
            ".........",
            ".#######.",
            ".#++###+.",
            ".#######.",
            "....#....",
            "..#####.."
    };

    private enum PingState {
        PINGING,
        ONLINE,
        OFFLINE
    }

    private static final class ServerEntry {
        final ServerData data;
        final FaviconTexture icon;
        byte[] lastIconBytes;
        boolean hasIcon;
        volatile PingState pingState = PingState.PINGING;
        long pingStartMs;

        ServerEntry(ServerData data, FaviconTexture icon) {
            this.data = data;
            this.icon = icon;
            this.pingStartMs = System.currentTimeMillis();
        }

        void syncIconOnMainThread() {
            byte[] bytes = this.data.getIconBytes();
            if (bytes == null) {
                if (this.hasIcon) {
                    this.icon.clear();
                    this.hasIcon = false;
                    this.lastIconBytes = null;
                }
                return;
            }
            if (Arrays.equals(bytes, this.lastIconBytes)) {
                return;
            }
            this.lastIconBytes = Arrays.copyOf(bytes, bytes.length);
            try {
                byte[] valid = ServerData.validateIcon(bytes);
                if (valid != null) {
                    this.icon.upload(NativeImage.read(new ByteArrayInputStream(valid)));
                    this.hasIcon = true;
                } else {
                    this.icon.clear();
                    this.hasIcon = false;
                }
            } catch (Throwable ignored) {
                this.icon.clear();
                this.hasIcon = false;
            }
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
    private final ServerStatusPinger pinger = new ServerStatusPinger();
    private final AtomicInteger pingGeneration = new AtomicInteger(0);

    private ServerList servers;
    private ServerData editingServer;
    private final List<ServerEntry> entries = new ArrayList<>();
    private float[] cardLift = new float[0];

    private final List<ActionBtn> topRowButtons = new ArrayList<>(4);
    private final List<ActionBtn> bottomRowButtons = new ArrayList<>(4);
    private ActionBtn joinBtn;
    private ActionBtn editBtn;
    private ActionBtn deleteBtn;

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

    public AtlasMultiplayerScreen(Screen lastScreen) {
        super(Component.literal(atlasmenu.AtlasLang.t("Çok Oyunculu")));
        this.lastScreen = lastScreen;
    }

    @Override
    protected void init() {
        resetIntro();
        buildActionButtons();

        if (this.servers == null && this.minecraft != null) {
            this.servers = new ServerList(this.minecraft);
            this.servers.load();
        }
        recomputeLayout();
        rebuildAndPingEntries();
    }

    private void buildActionButtons() {
        this.topRowButtons.clear();
        this.bottomRowButtons.clear();

        this.joinBtn = new ActionBtn(atlasmenu.AtlasLang.t("Katıl"), 0x4FD1C5, true, this::joinSelectedServer);
        ActionBtn directBtn = new ActionBtn(atlasmenu.AtlasLang.t("Doğrudan Bağlan"), 0xF5A65B, false, this::openDirectJoin);
        ActionBtn addBtn = new ActionBtn(atlasmenu.AtlasLang.t("Ekle"), 0x5EE08C, false, this::openAddServer);
        ActionBtn refreshBtn = new ActionBtn(atlasmenu.AtlasLang.t("Yenile"), 0x60A5FA, false, this::refreshServerList);

        this.editBtn = new ActionBtn(atlasmenu.AtlasLang.t("Düzenle"), 0xA78BFA, false, this::openEditServer);
        this.deleteBtn = new ActionBtn(atlasmenu.AtlasLang.t("Sil"), 0xF06A78, false, this::confirmDeleteServer);
        ActionBtn backBtn = new ActionBtn(atlasmenu.AtlasLang.t("Geri"), 0x6B5D91, false, this::onClose);

        this.topRowButtons.add(this.joinBtn);
        this.topRowButtons.add(directBtn);
        this.topRowButtons.add(addBtn);
        this.topRowButtons.add(refreshBtn);

        this.bottomRowButtons.add(this.editBtn);
        this.bottomRowButtons.add(this.deleteBtn);
        this.bottomRowButtons.add(backBtn);
    }

    private void rebuildAndPingEntries() {
        int gen = this.pingGeneration.incrementAndGet();
        this.pinger.removeAll();
        closeAllIcons();
        this.entries.clear();

        if (this.servers != null && this.minecraft != null) {
            int count = this.servers.size();
            for (int i = 0; i < count; i++) {
                ServerData data = this.servers.get(i);
                data.ping = -1L;
                data.players = null;
                FaviconTexture icon = FaviconTexture.forServer(this.minecraft.getTextureManager(), data.ip);
                ServerEntry entry = new ServerEntry(data, icon);
                entry.syncIconOnMainThread();
                this.entries.add(entry);
            }
        }

        this.cardLift = new float[this.entries.size()];
        if (this.entries.isEmpty()) {
            this.selectedIndex = -1;
        } else if (this.selectedIndex < 0 || this.selectedIndex >= this.entries.size()) {
            this.selectedIndex = 0;
        }
        this.hoveredIndex = -1;
        recomputeScrollMetrics();
        updateActionStates();
        startPinging(gen);
    }

    private void startPinging(int gen) {
        if (this.minecraft == null || this.entries.isEmpty()) {
            return;
        }
        final boolean useNativeTransport = this.minecraft.options.useNativeTransport();
        final List<ServerEntry> snapshot = new ArrayList<>(this.entries);

        Thread worker = new Thread(() -> {
            for (ServerEntry entry : snapshot) {
                if (this.pingGeneration.get() != gen) {
                    return;
                }
                try {
                    this.pinger.pingServer(
                            entry.data,
                            () -> ServerList.saveSingleServer(entry.data),
                            () -> entry.pingState = PingState.ONLINE,
                            EventLoopGroupHolder.remote(useNativeTransport)
                    );
                } catch (UnknownHostException e) {
                    entry.pingState = PingState.OFFLINE;
                } catch (Throwable e) {
                    entry.pingState = PingState.OFFLINE;
                }
            }
        }, "AtlasMenu-MultiplayerPinger-" + gen);
        worker.setDaemon(true);
        worker.start();
    }

    private ServerEntry getSelectedEntry() {
        if (this.selectedIndex >= 0 && this.selectedIndex < this.entries.size()) {
            return this.entries.get(this.selectedIndex);
        }
        return null;
    }

    private void updateActionStates() {
        boolean hasSelection = getSelectedEntry() != null;
        this.joinBtn.enabled = hasSelection;
        this.editBtn.enabled = hasSelection;
        this.deleteBtn.enabled = hasSelection;
    }

    private void recomputeLayout() {
        this.layoutWidth = this.width;
        this.layoutHeight = this.height;
        this.compact = this.width < 640 || this.height < 360;

        this.marginX = this.compact ? 12 : 28;
        this.headerY = this.compact ? 8 : 18;

        int btnH = this.compact ? 19 : 24;
        int rowGap = this.compact ? 4 : 6;
        int bottomPad = this.compact ? 7 : 14;
        int botRowY = this.height - bottomPad - btnH;
        int topRowY = botRowY - rowGap - btnH;

        layoutButtonRow(this.topRowButtons, topRowY, btnH);
        layoutButtonRow(this.bottomRowButtons, botRowY, btnH);

        this.descY = topRowY - (this.compact ? 17 : 22);
        this.gridTop = this.headerY + (this.compact ? 24 : 40);
        this.gridBottom = this.descY - (this.compact ? 4 : 8);
        this.gridLeft = this.marginX;
        this.gridRight = this.width - this.marginX - 9;

        int availW = Math.max(120, this.gridRight - this.gridLeft);
        this.cols = this.compact ? 1 : (availW >= 680 ? 2 : 1);
        this.cardGapX = this.compact ? 8 : 14;
        this.cardGapY = this.compact ? 7 : 11;
        this.cardW = Math.max(120, (availW - (this.cols - 1) * this.cardGapX) / this.cols);
        this.cardH = this.compact ? 54 : 78;
        this.maxCardLift = this.compact ? 3 : 5;

        recomputeScrollMetrics();
    }

    private void layoutButtonRow(List<ActionBtn> row, int y, int h) {
        int count = row.size();
        if (count == 0) {
            return;
        }
        int gap = this.compact ? 5 : 8;
        int availW = this.width - this.marginX * 2;
        int usableW = Math.max(80, availW - (count - 1) * gap);
        int curX = this.marginX;
        for (int i = 0; i < count; i++) {
            ActionBtn btn = row.get(i);
            int bw = (i == count - 1) ? (this.marginX + availW - curX) : (usableW / count);
            btn.x = curX;
            btn.y = y;
            btn.w = bw;
            btn.h = h;
            curX += bw + gap;
        }
    }

    private void recomputeScrollMetrics() {
        int count = this.entries.size();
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
        this.pinger.tick();
        long now = System.currentTimeMillis();
        for (ServerEntry entry : this.entries) {
            if (entry.pingState == PingState.PINGING) {
                if (entry.data.ping >= 0L) {
                    entry.pingState = PingState.ONLINE;
                } else if (now - entry.pingStartMs > PING_TIMEOUT_MS) {
                    entry.pingState = PingState.OFFLINE;
                }
            }
            entry.syncIconOnMainThread();
        }
    }

    @Override
    public void removed() {
        this.pingGeneration.incrementAndGet();
        this.pinger.removeAll();
        closeAllIcons();
    }

    private void closeAllIcons() {
        for (ServerEntry entry : this.entries) {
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
        if (this.width != this.layoutWidth || this.height != this.layoutHeight) {
            recomputeLayout();
        }
        AtlasTheme.updateCursor(mx, my);
        float dt = stepFrameDelta();
        updateHover(dt, mx, my);

        extractBackground(g, mx, my, pt);

        float headerIntro = introFactor(0.0f, 0.28f);
        String subtitle = this.entries.size() + atlasmenu.AtlasLang.t(" kayıtlı sunucu  •  Çift tıkla veya Enter ile bağlan  •  F5: Yenile");
        drawLargeHeader(g, atlasmenu.AtlasLang.t("SUNUCULAR"), this.compact ? "" : subtitle, this.marginX, this.headerY, 0x4FD1C5, headerIntro);

        drawServerGrid(g, mx, my);

        // One-line description bar for hovered or selected server
        ServerEntry descEntry = (this.hoveredIndex >= 0 && this.hoveredIndex < this.entries.size())
                ? this.entries.get(this.hoveredIndex)
                : getSelectedEntry();
        if (descEntry != null) {
            String statusStr = switch (descEntry.pingState) {
                case ONLINE -> descEntry.data.ping >= 0L ? (descEntry.data.ping + " ms") : atlasmenu.AtlasLang.t("Çevrimiçi");
                case PINGING -> atlasmenu.AtlasLang.t("Bağlanılıyor...");
                case OFFLINE -> atlasmenu.AtlasLang.t("Erişilemiyor");
            };
            int barAccent = switch (descEntry.pingState) {
                case ONLINE -> 0x4FD1C5;
                case PINGING -> 0xFBBF24;
                case OFFLINE -> 0xF06A78;
            };
            String name = (descEntry.data.name != null && !descEntry.data.name.isBlank()) ? descEntry.data.name : descEntry.data.ip;
            drawDescriptionBar(g, name + "  •  " + descEntry.data.ip + "  •  " + statusStr, barAccent, this.descY, introFactor(0.08f, 0.24f));
        } else {
            drawDescriptionBar(g, atlasmenu.AtlasLang.t("Henüz kayıtlı sunucu yok — 'Ekle' veya 'Doğrudan Bağlan' ile katıl"), 0x4FD1C5, this.descY, introFactor(0.08f, 0.24f));
        }

        // Action footer rows
        float footerIntro = introFactor(0.08f, 0.24f);
        for (ActionBtn btn : this.topRowButtons) {
            drawActionPill(g, btn.x, btn.y, btn.w, btn.h, btn.label, btn.accentRgb, btn.hover, btn.enabled, btn.primary, footerIntro);
        }
        for (ActionBtn btn : this.bottomRowButtons) {
            drawActionPill(g, btn.x, btn.y, btn.w, btn.h, btn.label, btn.accentRgb, btn.hover, btn.enabled, btn.primary, footerIntro);
        }
    }

    private void drawServerGrid(GuiGraphicsExtractor g, int mx, int my) {
        int viewH = Math.max(10, this.gridBottom - this.gridTop);
        if (this.entries.isEmpty()) {
            drawFittedCenteredText(g, atlasmenu.AtlasLang.t("Kayıtlı sunucu yok. Yeni bir sunucu ekle veya doğrudan bağlan!"),
                    this.width / 2, this.gridTop + viewH / 2 - 4, this.width - 40, 0xFFB8AFC9, true);
            return;
        }

        g.enableScissor(this.gridLeft - 2, this.gridTop, this.gridRight + 2, this.gridBottom);

        for (int i = 0; i < this.entries.size(); i++) {
            ServerEntry entry = this.entries.get(i);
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

            int accent = switch (entry.pingState) {
                case ONLINE -> 0x4FD1C5;
                case PINGING -> 0xFBBF24;
                case OFFLINE -> 0xF06A78;
            };
            float highlight = Math.max(lift, selected ? 0.72f : 0.0f);

            // Rounded card with soft shadow & thin 1px stroke
            int cardR = this.compact ? 7 : 10;
            AtlasTheme.drawSoftShadow(g, cx, cy + Math.round(lift * 2.0f), cw, ch, cardR, this.compact ? 3 : 5, intro * (0.48f + lift * 0.28f));

            int topRgb = lerpRgb(0x14152A, accent, highlight * 0.14f);
            int botRgb = lerpRgb(0x1B1430, accent, highlight * 0.07f);
            AtlasTheme.fillRoundedRectGradient(g, cx, cy, cw, ch, cardR,
                    withAlpha(topRgb, intro * (0.87f + highlight * 0.10f)),
                    withAlpha(botRgb, intro * (0.92f + highlight * 0.06f)));

            if (highlight > 0.03f) {
                AtlasTheme.fillRoundedRect(g, cx + 2, cy + 2, cw - 4, ch - 4, Math.max(4, cardR - 2),
                        withAlpha(accent, highlight * intro * 0.11f));
            }

            int borderRgb = selected ? accent : lerpRgb(0x56487D, accent, 0.22f + lift * 0.78f);
            AtlasTheme.drawRoundedStroke(g, cx, cy, cw, ch, cardR, withAlpha(borderRgb, intro * (selected ? 0.96f : (0.55f + lift * 0.42f))));
            int barH = this.compact ? 2 : 3;
            int barInset = selected ? 8 : Math.round((1.0f - lift) * (cw * 0.24f));
            int bx1 = cx + 6 + barInset;
            int bx2 = cx + cw - 6 - barInset;
            if (bx2 > bx1) {
                AtlasTheme.fillRoundedRect(g, bx1, cy + ch - barH - 3, bx2 - bx1, barH, 1,
                        withAlpha(accent, intro * (selected ? 0.96f : (0.45f + lift * 0.55f))));
            }

            // Server icon
            int pad = this.compact ? 6 : 10;
            int iconSize = this.compact ? 36 : 48;
            int iconX = cx + pad;
            int iconY = cy + (ch - iconSize - barH) / 2;

            AtlasTheme.fillRoundedRect(g, iconX - 1, iconY - 1, iconSize + 2, iconSize + 2, 5, withAlpha(0x0B0918, intro * 0.90f));
            if (entry.hasIcon && !entry.icon.isClosed()) {
                g.blit(RenderPipelines.GUI_TEXTURED, entry.icon.textureLocation(), iconX, iconY, 0.0f, 0.0f, iconSize, iconSize, iconSize, iconSize);
            } else {
                AtlasTheme.fillRoundedRectGradient(g, iconX, iconY, iconSize, iconSize, 4,
                        withAlpha(0x1E1A3A, intro), withAlpha(0x141128, intro));
                int pxScale = this.compact ? 2 : 3;
                int iw = 9 * pxScale;
                drawBitmapIcon(g, ICON_SERVER_FALLBACK,
                        iconX + (iconSize - iw) / 2,
                        iconY + (iconSize - iw) / 2,
                        pxScale,
                        withAlpha(accent, intro * 0.85f),
                        withAlpha(brightenRgb(accent, 48), intro));
            }
            AtlasTheme.drawRoundedStroke(g, iconX - 1, iconY - 1, iconSize + 2, iconSize + 2, 5, withAlpha(selected ? accent : 0x5B4D82, intro * 0.85f));

            // Right side: ping bars + player count on top row
            int infoX = iconX + iconSize + (this.compact ? 7 : 10);
            int infoRight = cx + cw - pad;
            int topY = iconY;

            // Ping bars (15px wide) on far right
            int barsW = 16;
            int barsX = infoRight - barsW;
            drawPingBars(g, barsX, topY + 1, entry.pingState, entry.data.ping, intro);

            // Player count or ping text left of ping bars
            String rightStat = formatRightStat(entry);
            int rightStatW = this.font.width(rightStat);
            int rightStatX = barsX - 6 - rightStatW;
            int statRgb = switch (entry.pingState) {
                case ONLINE -> 0xD8CEE8;
                case PINGING -> 0xFBBF24;
                case OFFLINE -> 0xF87171;
            };
            g.text(this.font, rightStat, rightStatX, topY, withAlpha(statRgb, intro * 0.94f), false);

            // Key badge (1..9) + Server Name
            int nameX = infoX;
            if (i < 9) {
                String keyBadge = String.valueOf(i + 1);
                g.text(this.font, keyBadge, nameX, topY,
                        withAlpha(lerpRgb(0x887DA6, accent, highlight), intro * 0.90f), false);
                nameX += this.font.width(keyBadge) + 5;
            }
            int nameMaxW = Math.max(24, rightStatX - nameX - 6);
            String rawName = (entry.data.name != null && !entry.data.name.isBlank()) ? entry.data.name : entry.data.ip;
            g.text(this.font, trimToWidth(rawName, nameMaxW), nameX, topY,
                    withAlpha(lerpRgb(0xEAE2F7, 0xFFFBF5, highlight), intro), true);

            // MOTD lines (up to 2 lines in normal mode, 1-2 lines in compact mode)
            int motdY = topY + this.font.lineHeight + (this.compact ? 3 : 5);
            int motdMaxW = Math.max(40, infoRight - infoX);
            Component motd = entry.data.motd;
            if (motd != null && !motd.getString().isBlank()) {
                List<FormattedCharSequence> lines = this.font.split(motd, motdMaxW);
                int maxLines = this.compact ? 2 : 2;
                for (int li = 0; li < Math.min(maxLines, lines.size()); li++) {
                    int ly = motdY + li * (this.font.lineHeight + 1);
                    if (ly + this.font.lineHeight <= cy + ch - barH - 2) {
                        g.text(this.font, lines.get(li), infoX, ly, withAlpha(0xC5BCD8, intro * 0.94f), false);
                    }
                }
            } else {
                String fallbackMotd = switch (entry.pingState) {
                    case PINGING -> atlasmenu.AtlasLang.t("Sunucu durumu sorgulanıyor...");
                    case OFFLINE -> atlasmenu.AtlasLang.t("Sunucuya erişilemedi (") + entry.data.ip + ")";
                    case ONLINE -> entry.data.ip;
                };
                g.text(this.font, trimToWidth(fallbackMotd, motdMaxW), infoX, motdY,
                        withAlpha(0x9C92B5, intro * 0.90f), false);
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

    private String formatRightStat(ServerEntry entry) {
        if (entry.pingState == PingState.PINGING) {
            return "...";
        }
        if (entry.pingState == PingState.OFFLINE) {
            return atlasmenu.AtlasLang.t("Kapalı");
        }
        StringBuilder sb = new StringBuilder();
        if (entry.data.players != null) {
            sb.append(entry.data.players.online()).append("/").append(entry.data.players.max());
        }
        if (entry.data.ping >= 0L) {
            if (!sb.isEmpty()) {
                sb.append(" • ");
            }
            sb.append(entry.data.ping).append("ms");
        }
        return sb.isEmpty() ? atlasmenu.AtlasLang.t("Açık") : sb.toString();
    }

    private void drawPingBars(GuiGraphicsExtractor g, int x, int y, PingState state, long pingMs, float intro) {
        int totalBars = 5;
        int barW = 2;
        int gap = 1;
        int maxH = 8;

        int litBars;
        int litRgb;
        if (state == PingState.OFFLINE) {
            litBars = 0;
            litRgb = 0xF87171;
        } else if (state == PingState.PINGING) {
            litBars = 1 + ((int) (this.pulseTime * 6.0f) % totalBars);
            litRgb = 0xFBBF24;
        } else {
            if (pingMs < 0L) {
                litBars = 4;
                litRgb = 0x4ADE80;
            } else if (pingMs < 75L) {
                litBars = 5;
                litRgb = 0x4ADE80;
            } else if (pingMs < 150L) {
                litBars = 4;
                litRgb = 0x4ADE80;
            } else if (pingMs < 250L) {
                litBars = 3;
                litRgb = 0xFBBF24;
            } else if (pingMs < 400L) {
                litBars = 2;
                litRgb = 0xF5A65B;
            } else {
                litBars = 1;
                litRgb = 0xF87171;
            }
        }

        for (int b = 0; b < totalBars; b++) {
            int bh = 2 + (b * (maxH - 2)) / (totalBars - 1);
            int bx = x + b * (barW + gap);
            int by = y + (maxH - bh);
            boolean active = state == PingState.PINGING ? (b == litBars - 1) : (b < litBars);
            int rgb = active ? litRgb : (state == PingState.OFFLINE ? 0x592A38 : 0x3A3154);
            g.fill(bx, by, bx + barW, y + maxH, withAlpha(rgb, intro * (active ? 0.98f : 0.72f)));
        }
    }

    private void updateHover(float dt, int mx, int my) {
        this.hoveredIndex = hitTestCard(mx, my);
        for (int i = 0; i < this.cardLift.length; i++) {
            float target = (i == this.hoveredIndex) ? 1.0f : (i == this.selectedIndex ? 0.35f : 0.0f);
            this.cardLift[i] = easeToward(this.cardLift[i], target, 14.0f, dt);
        }
        for (ActionBtn btn : this.topRowButtons) {
            boolean h = btn.enabled && isInside(mx, my, btn.x, btn.y, btn.w, btn.h);
            btn.hover = easeToward(btn.hover, h ? 1.0f : 0.0f, 15.0f, dt);
        }
        for (ActionBtn btn : this.bottomRowButtons) {
            boolean h = btn.enabled && isInside(mx, my, btn.x, btn.y, btn.w, btn.h);
            btn.hover = easeToward(btn.hover, h ? 1.0f : 0.0f, 15.0f, dt);
        }
    }

    private int hitTestCard(double mx, double my) {
        if (mx < this.gridLeft || mx >= this.gridRight || my < this.gridTop || my >= this.gridBottom) {
            return -1;
        }
        for (int i = 0; i < this.entries.size(); i++) {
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
        if (e.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            double mx = e.x();
            double my = e.y();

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
                    joinSelectedServer();
                }
                return true;
            }

            for (ActionBtn btn : this.topRowButtons) {
                if (btn.enabled && isInside(mx, my, btn.x, btn.y, btn.w, btn.h)) {
                    playClickSound();
                    btn.action.run();
                    return true;
                }
            }
            for (ActionBtn btn : this.bottomRowButtons) {
                if (btn.enabled && isInside(mx, my, btn.x, btn.y, btn.w, btn.h)) {
                    playClickSound();
                    btn.action.run();
                    return true;
                }
            }
        }
        return super.mouseClicked(e, dbl);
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
        if (key == InputConstants.KEY_ESCAPE) {
            onClose();
            return true;
        }
        if (key == InputConstants.KEY_F5) {
            playClickSound();
            refreshServerList();
            return true;
        }

        int count = this.entries.size();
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
                joinSelectedServer();
                return true;
            }
            int digit = digitKeyToIndex(key);
            if (digit >= 0 && digit < count) {
                if (this.selectedIndex == digit) {
                    playClickSound();
                    joinSelectedServer();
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

    private void joinSelectedServer() {
        ServerEntry sel = getSelectedEntry();
        if (sel != null) {
            joinServer(sel.data);
        }
    }

    private void joinServer(ServerData data) {
        if (this.minecraft == null || data == null) {
            return;
        }
        String label = (data.name != null && !data.name.isBlank()) ? data.name : data.ip;
        AtlasTheme.setLastJoinedServerName(label);
        ConnectScreen.startConnecting(
                this,
                this.minecraft,
                ServerAddress.parseString(data.ip),
                data,
                false,
                null
        );
    }

    private void openAddServer() {
        if (this.minecraft == null) {
            return;
        }
        this.editingServer = new ServerData(I18n.get("selectServer.defaultName"), "", ServerData.Type.OTHER);
        this.minecraft.gui.setScreen(new ManageServerScreen(
                this,
                Component.literal(atlasmenu.AtlasLang.t("Sunucu Ekle")),
                this::addServerCallback,
                this.editingServer
        ));
    }

    private void addServerCallback(boolean confirmed) {
        if (confirmed && this.servers != null && this.editingServer != null) {
            ServerData unhidden = this.servers.unhide(this.editingServer.ip);
            if (unhidden != null) {
                unhidden.copyNameIconFrom(this.editingServer);
                this.servers.save();
            } else {
                this.servers.add(this.editingServer, false);
                this.servers.save();
            }
        }
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(this);
        }
    }

    private void openEditServer() {
        ServerEntry sel = getSelectedEntry();
        if (this.minecraft == null || sel == null) {
            return;
        }
        this.editingServer = new ServerData(sel.data.name, sel.data.ip, ServerData.Type.OTHER);
        this.editingServer.copyFrom(sel.data);
        this.minecraft.gui.setScreen(new ManageServerScreen(
                this,
                Component.literal(atlasmenu.AtlasLang.t("Sunucuyu Düzenle")),
                this::editServerCallback,
                this.editingServer
        ));
    }

    private void editServerCallback(boolean confirmed) {
        ServerEntry sel = getSelectedEntry();
        if (confirmed && sel != null && this.servers != null && this.editingServer != null) {
            sel.data.name = this.editingServer.name;
            sel.data.ip = this.editingServer.ip;
            sel.data.setResourcePackStatus(this.editingServer.getResourcePackStatus());
            this.servers.save();
        }
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(this);
        }
    }

    private void openDirectJoin() {
        if (this.minecraft == null) {
            return;
        }
        this.editingServer = new ServerData(I18n.get("selectServer.defaultName"), "", ServerData.Type.OTHER);
        this.minecraft.gui.setScreen(new DirectJoinServerScreen(
                this,
                this::directJoinCallback,
                this.editingServer
        ));
    }

    private void directJoinCallback(boolean confirmed) {
        if (confirmed && this.servers != null && this.editingServer != null) {
            ServerData existing = this.servers.get(this.editingServer.ip);
            if (existing != null) {
                joinServer(existing);
            } else {
                this.servers.add(this.editingServer, true);
                this.servers.save();
                joinServer(this.editingServer);
            }
        } else if (this.minecraft != null) {
            this.minecraft.gui.setScreen(this);
        }
    }

    private void confirmDeleteServer() {
        ServerEntry sel = getSelectedEntry();
        if (this.minecraft == null || sel == null) {
            return;
        }
        final ServerData target = sel.data;
        String display = (target.name != null && !target.name.isBlank()) ? target.name : target.ip;
        this.minecraft.gui.setScreen(new ConfirmScreen(
                confirmed -> {
                    if (confirmed && this.servers != null) {
                        this.servers.remove(target);
                        this.servers.save();
                        if (this.selectedIndex >= this.servers.size()) {
                            this.selectedIndex = Math.max(0, this.servers.size() - 1);
                        }
                    }
                    if (this.minecraft != null) {
                        this.minecraft.gui.setScreen(this);
                    }
                },
                Component.literal(atlasmenu.AtlasLang.t("Sunucuyu Sil")),
                Component.literal("'" + display + atlasmenu.AtlasLang.t("' sunucusu listeden kaldırılsın mı?")),
                Component.literal(atlasmenu.AtlasLang.t("Sil")),
                Component.literal(atlasmenu.AtlasLang.t("İptal"))
        ));
    }

    private void refreshServerList() {
        if (this.minecraft != null) {
            this.servers = new ServerList(this.minecraft);
            this.servers.load();
        }
        rebuildAndPingEntries();
    }
}
