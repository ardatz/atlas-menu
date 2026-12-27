package atlasmenu;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.multiplayer.ServerStatusPinger;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.EventLoopGroupHolder;
import org.joml.Matrix3x2fStack;

import java.lang.reflect.Method;
import java.net.UnknownHostException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class AtlasScreen extends Screen {
    private static final float INTRO_DURATION_SEC = 0.82f;
    private static final long PING_TIMEOUT_MS = 6500L;

    private static final String[] TURKISH_MONTHS = {
            "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
            "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık"
    };

    private static final String[] TURKISH_DAYS = {
            "Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi", "Pazar"
    };

    private static final String[] ICON_SINGLEPLAYER = {
            "...###...",
            "..#####..",
            "..#####..",
            "...###...",
            ".........",
            "..#####..",
            ".#######.",
            ".#######.",
            ".#######."
    };

    private static final String[] ICON_MULTIPLAYER = {
            ".###.###.",
            ".###.###.",
            "..#...#..",
            ".........",
            ".###.###.",
            "####.####",
            "####.####",
            "####.####",
            "........."
    };

    private static final String[] ICON_SETTINGS = {
            "...###...",
            ".#.###.#.",
            ".#######.",
            "###...###",
            "###...###",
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

    private static final String[] ICON_QUIT = {
            "....+....",
            "..#.+.#..",
            ".##.+.##.",
            "##..+..##",
            "##..+..##",
            "##.....##",
            ".##...##.",
            "..#####..",
            "........."
    };

    private static final Method MOD_MENU_CREATE_SCREEN = resolveModMenuMethod();
    private static boolean introAlreadyPlayed = false;
    private static volatile boolean pendingRevealIntro = false;

    public static void triggerRevealIntro() {
        pendingRevealIntro = true;
    }

    private final AtlasBackdrop backdrop = new AtlasBackdrop();
    private final ServerStatusPinger pinger = new ServerStatusPinger();
    private final List<DockCard> cards = new ArrayList<>(5);
    private float[] cardLift = new float[0];

    private boolean playIntro;
    private float introElapsed;
    private long lastFrameNanos;
    private float pulseTime;

    private int focusedIndex = 0;
    private int lastMouseX = Integer.MIN_VALUE;
    private int lastMouseY = Integer.MIN_VALUE;

    // Cached clock / user info (updated only when minute/day changes)
    private String playerName = "";
    private String cachedTimeText = "00:00";
    private String cachedDateText = "";
    private int lastMinute = -1;
    private int lastDayOfYear = -1;

    // Server panel state
    private boolean serverInitialized = false;
    private ServerData firstServer;
    private volatile PingState pingState = PingState.NONE;
    private long pingStartMs;

    private PingState cachedRenderPingState = PingState.NONE;
    private long cachedPingMs = Long.MIN_VALUE;
    private int cachedPlayersOnline = -1;
    private int cachedPlayersMax = -1;
    private String cachedPingBadge = "";
    private int cachedPingBadgeColor = 0xFFB8AFC9;
    private String cachedPlayersText = "";
    private String cachedTrimmedPlayersText = "";
    private String cachedTrimmedServerName = "";
    private int cachedServerNameMaxW = -1;
    private int cachedPlayersMaxW = -1;

    // Layout metrics (recomputed only when screen dimensions change)
    private int layoutWidth = -1;
    private int layoutHeight = -1;
    private boolean compact;

    private int clockX;
    private int clockY;
    private float clockScale;
    private int dateY;
    private int greetingY;

    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;
    private int actionBtnX;
    private int actionBtnY;
    private int actionBtnW;
    private int actionBtnH;

    private int dockStartX;
    private int dockY;
    private int cardW;
    private int cardH;
    private int cardGap;
    private int maxCardLift;
    private int descY;

    private enum PingState {
        NONE,
        PINGING,
        ONLINE,
        OFFLINE
    }

    private static final class DockCard {
        final String label;
        final String description;
        final String keyBadge;
        final int accentRgb;
        final String[] icon;
        final Runnable action;

        DockCard(String label, String description, String keyBadge, int accentRgb, String[] icon, Runnable action) {
            this.label = label;
            this.description = description;
            this.keyBadge = keyBadge;
            this.accentRgb = accentRgb;
            this.icon = icon;
            this.action = action;
        }
    }

    public AtlasScreen() {
        super(Component.literal(atlasmenu.AtlasLang.t("Atlas Ana Menü")));
        if (!introAlreadyPlayed) {
            introAlreadyPlayed = true;
            this.playIntro = true;
            this.introElapsed = 0.0f;
        } else {
            this.playIntro = false;
            this.introElapsed = INTRO_DURATION_SEC;
        }
        buildDockCards();
    }

    private static Method resolveModMenuMethod() {
        try {
            Class<?> api = Class.forName("com.terraformersmc.modmenu.api.ModMenuApi");
            return api.getMethod("createModsScreen", Screen.class);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private void buildDockCards() {
        this.cards.clear();
        int idx = 1;
        this.cards.add(new DockCard(
                atlasmenu.AtlasLang.t("TEK OYUNCULU"),
                atlasmenu.AtlasLang.t("Kendi dünyalarında yeni maceralara atıl"),
                String.valueOf(idx++),
                0xF5A65B,
                ICON_SINGLEPLAYER,
                this::openSingleplayer
        ));
        this.cards.add(new DockCard(
                atlasmenu.AtlasLang.t("ÇOK OYUNCULU"),
                atlasmenu.AtlasLang.t("Arkadaşlarınla ve sunucularda birlikte oyna"),
                String.valueOf(idx++),
                0x4FD1C5,
                ICON_MULTIPLAYER,
                this::openMultiplayer
        ));
        this.cards.add(new DockCard(
                atlasmenu.AtlasLang.t("AYARLAR"),
                atlasmenu.AtlasLang.t("Grafik, ses ve kontrol ayarlarını düzenle"),
                String.valueOf(idx++),
                0xA78BFA,
                ICON_SETTINGS,
                this::openOptions
        ));
        if (MOD_MENU_CREATE_SCREEN != null) {
            this.cards.add(new DockCard(
                    atlasmenu.AtlasLang.t("MODLAR"),
                    atlasmenu.AtlasLang.t("Yüklü modları görüntüle ve yapılandır"),
                    String.valueOf(idx++),
                    0x5EE08C,
                    ICON_MODS,
                    this::openModMenu
            ));
        }
        this.cards.add(new DockCard(
                atlasmenu.AtlasLang.t("ÇIKIŞ"),
                atlasmenu.AtlasLang.t("Oyunu güvenli bir şekilde kapat"),
                String.valueOf(idx),
                0xF06A78,
                ICON_QUIT,
                this::quitGame
        ));
        this.cardLift = new float[this.cards.size()];
        if (this.focusedIndex >= this.cards.size()) {
            this.focusedIndex = 0;
        }
    }

    @Override
    protected void init() {
        this.lastFrameNanos = System.nanoTime();
        if (this.minecraft != null) {
            this.playerName = this.minecraft.getUser().getName();
        }
        updateClockCache();
        recomputeLayout();

        if (!this.serverInitialized && this.minecraft != null) {
            this.serverInitialized = true;
            loadFirstServerAndPing();
        }
        refreshServerTextCache();
    }

    private void loadFirstServerAndPing() {
        this.cachedServerNameMaxW = -1;
        this.cachedPlayersMaxW = -1;
        this.cachedRenderPingState = PingState.NONE;
        this.cachedPingMs = Long.MIN_VALUE;
        this.cachedPlayersOnline = -1;
        this.cachedPlayersMax = -1;

        ServerList list = new ServerList(this.minecraft);
        list.load();
        if (list.size() <= 0) {
            this.firstServer = null;
            this.pingState = PingState.NONE;
            return;
        }

        ServerData target = list.get(0);
        this.firstServer = target;
        target.ping = -1L;
        target.players = null;
        this.pingState = PingState.PINGING;
        this.pingStartMs = System.currentTimeMillis();

        final boolean useNativeTransport = this.minecraft.options.useNativeTransport();
        Thread pingThread = new Thread(() -> {
            try {
                this.pinger.pingServer(
                        target,
                        () -> {},
                        () -> this.pingState = PingState.ONLINE,
                        EventLoopGroupHolder.remote(useNativeTransport)
                );
            } catch (UnknownHostException e) {
                this.pingState = PingState.OFFLINE;
            } catch (Throwable e) {
                this.pingState = PingState.OFFLINE;
            }
        }, "AtlasMenu-ServerPinger");
        pingThread.setDaemon(true);
        pingThread.start();
    }

    @Override
    public void tick() {
        this.pinger.tick();
        updateClockCache();

        if (this.firstServer != null && this.pingState == PingState.PINGING) {
            if (this.firstServer.ping >= 0L) {
                this.pingState = PingState.ONLINE;
            } else if (System.currentTimeMillis() - this.pingStartMs > PING_TIMEOUT_MS) {
                this.pingState = PingState.OFFLINE;
            }
        }
        refreshServerTextCache();
    }

    @Override
    public void removed() {
        this.pinger.removeAll();
        this.serverInitialized = false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float pt) {
        this.backdrop.render(g, this.width, this.height);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
        if (this.width != this.layoutWidth || this.height != this.layoutHeight) {
            recomputeLayout();
            this.cachedServerNameMaxW = -1;
            this.cachedPlayersMaxW = -1;
            refreshServerTextCache();
        }

        if (pendingRevealIntro) {
            pendingRevealIntro = false;
            this.playIntro = true;
            this.introElapsed = 0.0f;
            this.lastFrameNanos = System.nanoTime();
        }

        long now = System.nanoTime();
        float dt = this.lastFrameNanos == 0L ? 0.016f : (now - this.lastFrameNanos) / 1_000_000_000.0f;
        this.lastFrameNanos = now;
        dt = Math.clamp(dt, 0.0f, 0.05f);

        this.pulseTime += dt;
        if (this.playIntro && this.introElapsed < INTRO_DURATION_SEC) {
            this.introElapsed = Math.min(INTRO_DURATION_SEC, this.introElapsed + dt);
        }

        this.backdrop.update(dt, mx, my, this.width, this.height);
        updateHoverAndLift(dt, mx, my);

        this.extractBackground(g, mx, my, pt);

        drawClockBlock(g);
        drawPaletteIcon(g, mx, my);
        drawServerPanel(g, mx, my);
        drawDock(g);
    }

    private void recomputeLayout() {
        this.layoutWidth = this.width;
        this.layoutHeight = this.height;
        this.compact = this.width < 640 || this.height < 360;

        int marginX = this.compact ? 12 : 28;
        int marginY = this.compact ? 10 : 24;

        // Top-left clock block
        this.clockX = marginX;
        // leaves room for the palette button above
        this.clockY = this.compact ? 23 : 28;
        this.clockScale = this.compact ? 2.4f : 4.2f;
        int clockPixelH = Math.round(this.font.lineHeight * this.clockScale);
        this.dateY = this.clockY + clockPixelH + (this.compact ? 4 : 6);
        this.greetingY = this.dateY + this.font.lineHeight + (this.compact ? 3 : 4);

        // Top-right "SUNUCUN" panel
        this.panelW = this.compact ? Math.min(168, this.width / 2 - 14) : 218;
        this.panelH = this.compact ? 60 : 76;
        this.panelX = this.width - marginX - this.panelW;
        this.panelY = this.compact ? marginY : this.clockY;

        this.actionBtnW = this.compact ? 46 : 56;
        this.actionBtnH = this.compact ? 16 : 20;
        this.actionBtnX = this.panelX + this.panelW - (this.compact ? 7 : 10) - this.actionBtnW;
        this.actionBtnY = this.panelY + this.panelH - (this.compact ? 7 : 10) - this.actionBtnH;

        // Bottom-center dock
        int count = Math.max(1, this.cards.size());
        this.cardGap = this.compact ? 7 : 14;
        int maxCardW = this.compact ? 86 : 108;
        int availW = Math.max(120, this.width - marginX * 2 - (count - 1) * this.cardGap);
        this.cardW = Math.min(maxCardW, availW / count);
        this.cardH = this.compact ? 62 : 94;
        this.maxCardLift = this.compact ? 6 : 10;

        int totalDockW = count * this.cardW + (count - 1) * this.cardGap;
        this.dockStartX = (this.width - totalDockW) / 2;
        int bottomMargin = this.compact ? 12 : 28;
        this.dockY = this.height - bottomMargin - this.cardH;
        this.descY = this.dockY - this.maxCardLift - (this.compact ? 16 : 22);
    }

    private void updateClockCache() {
        LocalDateTime now = LocalDateTime.now();
        int minute = now.getMinute();
        int day = now.getDayOfYear();
        if (minute != this.lastMinute) {
            this.lastMinute = minute;
            int h = now.getHour();
            this.cachedTimeText = (h < 10 ? "0" : "") + h + ":" + (minute < 10 ? "0" : "") + minute;
        }
        if (day != this.lastDayOfYear) {
            this.lastDayOfYear = day;
            String monthName = AtlasLang.t(TURKISH_MONTHS[now.getMonthValue() - 1]);
            String dayName = AtlasLang.t(TURKISH_DAYS[now.getDayOfWeek().getValue() - 1]);
            this.cachedDateText = now.getDayOfMonth() + " " + monthName + " " + dayName;
        }
    }

    private void refreshServerTextCache() {
        if (this.firstServer == null) {
            return;
        }
        PingState state = this.pingState;
        long ping = this.firstServer.ping;
        var players = this.firstServer.players;
        int online = players != null ? players.online() : -1;
        int max = players != null ? players.max() : -1;

        int pad = this.compact ? 7 : 10;
        int nameMaxW = Math.max(40, this.panelW - pad * 2 - 14);
        int playersMaxW = Math.max(30, this.actionBtnX - (this.panelX + pad) - 6);
        if (nameMaxW != this.cachedServerNameMaxW) {
            this.cachedServerNameMaxW = nameMaxW;
            String rawName = this.firstServer.name != null && !this.firstServer.name.isBlank()
                    ? this.firstServer.name
                    : this.firstServer.ip;
            this.cachedTrimmedServerName = trimToWidth(rawName != null ? rawName : atlasmenu.AtlasLang.t("Sunucu"), nameMaxW);
        }

        boolean stateChanged = state != this.cachedRenderPingState
                || ping != this.cachedPingMs
                || online != this.cachedPlayersOnline
                || max != this.cachedPlayersMax;
        if (!stateChanged && playersMaxW == this.cachedPlayersMaxW) {
            return;
        }

        if (stateChanged) {
            this.cachedRenderPingState = state;
            this.cachedPingMs = ping;
            this.cachedPlayersOnline = online;
            this.cachedPlayersMax = max;

            switch (state) {
                case PINGING -> {
                    this.cachedPingBadge = "...";
                    this.cachedPingBadgeColor = 0xFFFBBF24;
                    this.cachedPlayersText = atlasmenu.AtlasLang.t("Bağlanılıyor...");
                }
                case ONLINE -> {
                    if (ping >= 0L) {
                        this.cachedPingBadge = ping + " ms";
                        this.cachedPingBadgeColor = ping < 80L ? 0xFF4ADE80 : (ping < 180L ? 0xFFFBBF24 : 0xFFF87171);
                    } else {
                        this.cachedPingBadge = atlasmenu.AtlasLang.t("Çevrimiçi");
                        this.cachedPingBadgeColor = 0xFF4ADE80;
                    }
                    if (online >= 0 && max >= 0) {
                        this.cachedPlayersText = online + " / " + max + " oyuncu";
                    } else {
                        this.cachedPlayersText = atlasmenu.AtlasLang.t("Çevrimiçi");
                    }
                }
                case OFFLINE -> {
                    this.cachedPingBadge = atlasmenu.AtlasLang.t("Çevrimdışı");
                    this.cachedPingBadgeColor = 0xFFF87171;
                    this.cachedPlayersText = atlasmenu.AtlasLang.t("Erişilemiyor");
                }
                case NONE -> {
                    this.cachedPingBadge = "";
                    this.cachedPlayersText = "";
                }
            }
        }
        this.cachedPlayersMaxW = playersMaxW;
        this.cachedTrimmedPlayersText = trimToWidth(this.cachedPlayersText, playersMaxW);
    }

    private void updateHoverAndLift(float dt, int mx, int my) {
        if (mx != this.lastMouseX || my != this.lastMouseY) {
            this.lastMouseX = mx;
            this.lastMouseY = my;
            int hovered = hitTestDockCard(mx, my);
            if (hovered >= 0) {
                this.focusedIndex = hovered;
            }
        }

        float blend = 1.0f - (float) Math.exp(-14.0f * dt);
        for (int i = 0; i < this.cardLift.length; i++) {
            float target = (i == this.focusedIndex) ? 1.0f : 0.0f;
            this.cardLift[i] += (target - this.cardLift[i]) * blend;
            if (Math.abs(target - this.cardLift[i]) < 0.002f) {
                this.cardLift[i] = target;
            }
        }
    }

    private float introFactor(float delaySec, float spanSec) {
        if (!this.playIntro || this.introElapsed >= INTRO_DURATION_SEC) {
            return 1.0f;
        }
        float t = Math.clamp((this.introElapsed - delaySec) / spanSec, 0.0f, 1.0f);
        float inv = 1.0f - t;
        return 1.0f - inv * inv * inv;
    }

    private boolean overPaletteIcon(double mx, double my) {
        return mx >= this.clockX && mx < this.clockX + 18 && my >= paletteIconY() && my < paletteIconY() + 18;
    }

    private int paletteIconY() {
        return Math.max(2, this.clockY - 22);
    }

    /** A painter's palette above the clock: opens the theme and colour menu. */
    private void drawPaletteIcon(GuiGraphicsExtractor g, int mx, int my) {
        int x = this.clockX;
        int y = paletteIconY();
        boolean hover = overPaletteIcon(mx, my);
        AtlasTheme.fillRoundedRect(g, x, y, 18, 18, 6, hover ? 0xF0292247 : 0xC016132B);
        AtlasTheme.drawRoundedStroke(g, x, y, 18, 18, 6, hover ? 0xFFE39A55 : 0xC06B5994);
        AtlasPalette.beginRaw();
        AtlasTheme.fillCircle(g, x + 9, y + 9, 6, 0xFFEDE3CF);
        g.fill(x + 6, y + 5, x + 8, y + 7, 0xFFE8566B);
        g.fill(x + 10, y + 5, x + 12, y + 7, 0xFFF0C04A);
        g.fill(x + 5, y + 9, x + 7, y + 11, 0xFF4F9DE8);
        g.fill(x + 10, y + 10, x + 13, y + 13, 0xFF2A2442);
        g.fill(x + 7, y + 12, x + 9, y + 14, 0xFF6FCF5A);
        AtlasPalette.endRaw();
        if (hover) {
            g.text(this.font, atlasmenu.AtlasLang.t("Tema ve renkler"), x + 23, y + 5, 0xFFEDE8F5, true);
        }
    }

    private void drawClockBlock(GuiGraphicsExtractor g) {
        float intro = introFactor(0.0f, 0.44f);
        if (intro <= 0.04f) {
            return;
        }
        int slideY = Math.round((1.0f - intro) * -12.0f);
        int x = this.clockX;
        int y = this.clockY + slideY;

        // Warm rounded vertical accent bar next to the clock
        int barW = this.compact ? 2 : 3;
        int blockH = (this.greetingY + this.font.lineHeight) - this.clockY;
        AtlasTheme.fillRoundedRect(g, x, y + 2, barW, Math.max(4, blockH - 3), 1, withAlpha(0xE89552, intro * 0.92f));

        int textX = x + barW + (this.compact ? 6 : 10);

        // Very large scaled HH:mm clock
        // the digits' side bearing grows with the scale: pull them back onto the left edge of the lines below
        float clockTextX = textX - (this.clockScale - 1.0f) * 0.7f;
        AtlasTheme.drawHeadline(g, this.font, this.cachedTimeText, clockTextX, y, this.clockScale, withAlpha(0xFAF5EE, intro));

        // Turkish date underneath
        g.text(this.font, this.cachedDateText, textX, this.dateY + slideY, withAlpha(0xD8CCE5, intro * 0.95f), true);

        // "Hoş geldin, <name>"
        String prefix = atlasmenu.AtlasLang.t("Hoş geldin, ");
        int greetY = this.greetingY + slideY;
        g.text(this.font, prefix, textX, greetY, withAlpha(0xB9AECB, intro * 0.92f), true);
        int nameX = textX + this.font.width(prefix);
        g.text(this.font, this.playerName, nameX, greetY, withAlpha(0xF6B970, intro), true);
    }

    private void drawServerPanel(GuiGraphicsExtractor g, int mx, int my) {
        float intro = introFactor(0.07f, 0.44f);
        if (intro <= 0.04f) {
            return;
        }
        int slideX = Math.round((1.0f - intro) * 14.0f);
        int px = this.panelX + slideX;
        int py = this.panelY;
        int pw = this.panelW;
        int ph = this.panelH;
        int pad = this.compact ? 7 : 10;

        // Glassmorphic rounded night-atlas panel backdrop
        int pr = this.compact ? 7 : 10;
        AtlasTheme.drawSoftShadow(g, px, py, pw, ph, pr, this.compact ? 3 : 5, intro * 0.80f);
        AtlasTheme.fillRoundedRectGradient(g, px, py, pw, ph, pr,
                withAlpha(0x13152A, intro * 0.86f),
                withAlpha(0x1B1430, intro * 0.90f));
        AtlasTheme.drawRoundedStroke(g, px, py, pw, ph, pr, withAlpha(0x7B68A6, intro * 0.52f));

        int topAccentRgb = (this.firstServer != null && this.pingState == PingState.ONLINE) ? 0x4FD1C5 : 0xE68A47;
        AtlasTheme.fillRoundedRect(g, px + 10, py + 1, Math.max(8, pw - 20), 2, 1, withAlpha(topAccentRgb, intro * 0.90f));

        // Header label: "SUNUCUN"
        int headerY = py + (this.compact ? 6 : 8);
        g.text(this.font, atlasmenu.AtlasLang.t("SUNUCUN"), px + pad, headerY, withAlpha(0xD3B18A, intro * 0.92f), false);

        if (this.firstServer != null) {
            // Ping badge on top right
            if (!this.cachedPingBadge.isEmpty()) {
                int bw = this.font.width(this.cachedPingBadge);
                g.text(this.font, this.cachedPingBadge, px + pw - pad - bw, headerY,
                        withAlpha(this.cachedPingBadgeColor & 0x00FFFFFF, intro), false);
            }

            // Status dot + server name
            int nameY = headerY + this.font.lineHeight + (this.compact ? 4 : 7);
            int dotSize = this.compact ? 5 : 6;
            int dotX = px + pad;
            int dotY = nameY + (this.font.lineHeight - dotSize) / 2;
            int dotRgb = switch (this.pingState) {
                case ONLINE -> 0x4ADE80;
                case PINGING -> 0xFBBF24;
                case OFFLINE, NONE -> 0xF87171;
            };
            float dotAlpha = this.pingState == PingState.PINGING
                    ? (0.45f + 0.55f * (float) Math.abs(Math.sin(this.pulseTime * 3.5f))) * intro
                    : intro;
            int dotCenter = dotX + dotSize / 2;
            int dotCenterY = dotY + dotSize / 2;
            AtlasTheme.fillCircle(g, dotCenter, dotCenterY, dotSize / 2 + 2, withAlpha(dotRgb, dotAlpha * 0.25f));
            AtlasTheme.fillCircle(g, dotCenter, dotCenterY, Math.max(2, dotSize / 2), withAlpha(dotRgb, dotAlpha));

            g.text(this.font, this.cachedTrimmedServerName, dotX + dotSize + 5, nameY, withAlpha(0xF8F4EE, intro), true);

            // Players online on bottom left
            int btnX = this.actionBtnX + slideX;
            int btnY = this.actionBtnY;
            int playersY = btnY + (this.actionBtnH - this.font.lineHeight) / 2 + 1;
            g.text(this.font, this.cachedTrimmedPlayersText, px + pad, playersY, withAlpha(0xB8AFC9, intro * 0.92f), false);

            // "KATIL" button
            boolean btnHover = isInside(mx, my, this.actionBtnX, this.actionBtnY, this.actionBtnW, this.actionBtnH);
            drawPanelButton(g, btnX, btnY, this.actionBtnW, this.actionBtnH, atlasmenu.AtlasLang.t("KATIL"), 0xE68A47, btnHover, intro);
        } else {
            // Empty state: invite player to add a server
            int line1Y = headerY + this.font.lineHeight + (this.compact ? 4 : 7);
            g.text(this.font, atlasmenu.AtlasLang.t("Kayıtlı sunucu yok"), px + pad, line1Y, withAlpha(0xF3EDE6, intro * 0.95f), true);

            int btnX = this.actionBtnX + slideX;
            int btnY = this.actionBtnY;
            int hintY = btnY + (this.actionBtnH - this.font.lineHeight) / 2 + 1;
            String hint = this.compact ? atlasmenu.AtlasLang.t("Sunucu ekle") : atlasmenu.AtlasLang.t("Bir sunucu ekle");
            g.text(this.font, hint, px + pad, hintY, withAlpha(0xA99EC0, intro * 0.90f), false);

            boolean panelHover = isInside(mx, my, this.panelX, this.panelY, this.panelW, this.panelH);
            drawPanelButton(g, btnX, btnY, this.actionBtnW, this.actionBtnH, atlasmenu.AtlasLang.t("EKLE"), 0x4FD1C5, panelHover, intro);
        }
    }

    private void drawPanelButton(GuiGraphicsExtractor g, int x, int y, int w, int h, String label, int accentRgb, boolean hovered, float intro) {
        int r = Math.min(6, h / 2);
        float fillAlpha = (hovered ? 0.96f : 0.82f) * intro;
        int topColor = withAlpha(hovered ? brightenRgb(accentRgb, 26) : accentRgb, fillAlpha);
        int botColor = withAlpha(darkenRgb(accentRgb, 28), fillAlpha);
        AtlasTheme.fillRoundedRectGradient(g, x, y, w, h, r, topColor, botColor);
        AtlasTheme.drawRoundedStroke(g, x, y, w, h, r, withAlpha(hovered ? 0xFFF7EB : brightenRgb(accentRgb, 40), intro * (hovered ? 0.95f : 0.65f)));

        int tx = x + (w - this.font.width(label)) / 2;
        int ty = y + (h - this.font.lineHeight) / 2 + 1;
        g.text(this.font, label, tx, ty, withAlpha(0x0E0D1B, intro), false);
    }

    private void drawDock(GuiGraphicsExtractor g) {
        int count = this.cards.size();
        if (count == 0) {
            return;
        }

        // One-line description pill above the dock for the currently focused/hovered card
        if (this.focusedIndex >= 0 && this.focusedIndex < count) {
            DockCard active = this.cards.get(this.focusedIndex);
            float descIntro = introFactor(0.14f, 0.42f);
            float activeLift = this.cardLift[this.focusedIndex];
            float alpha = descIntro * (0.65f + 0.35f * activeLift);
            if (alpha > 0.04f) {
                String desc = active.description;
                int descW = this.font.width(desc);
                int pillPadX = this.compact ? 8 : 12;
                int pillH = this.compact ? 14 : 18;
                int pillW = descW + pillPadX * 2 + 10;
                int pillX = (this.width - pillW) / 2;
                int pillY = this.descY + Math.round((1.0f - descIntro) * 8.0f);

                int pillR = pillH / 2;
                AtlasTheme.fillRoundedRect(g, pillX, pillY, pillW, pillH, pillR, withAlpha(0x101123, alpha * 0.82f));
                AtlasTheme.drawRoundedStroke(g, pillX, pillY, pillW, pillH, pillR, withAlpha(active.accentRgb, alpha * 0.45f));

                AtlasTheme.fillCircle(g, pillX + pillPadX + 1, pillY + pillH / 2, 2, withAlpha(active.accentRgb, alpha));
                int textY = pillY + (pillH - this.font.lineHeight) / 2 + 1;
                g.text(this.font, desc, pillX + pillPadX + 8, textY, withAlpha(0xEFE8F6, alpha), false);
            }
        }

        // Render staggered rounded dock cards
        int pixelScale = this.compact ? 2 : 3;
        int cardR = this.compact ? 8 : 11;
        for (int i = 0; i < count; i++) {
            DockCard card = this.cards.get(i);
            float intro = introFactor(0.08f + i * 0.065f, 0.44f);
            if (intro <= 0.04f) {
                continue;
            }

            float lift = this.cardLift[i];
            int introOffsetY = Math.round((1.0f - intro) * 24.0f);
            int liftOffsetY = -Math.round(lift * this.maxCardLift);

            int cx = this.dockStartX + i * (this.cardW + this.cardGap);
            int cy = this.dockY + introOffsetY + liftOffsetY;
            int cw = this.cardW;
            int ch = this.cardH;

            // Soft elevation shadow under card
            AtlasTheme.drawSoftShadow(g, cx, cy + Math.round(lift * 2.0f), cw, ch, cardR, this.compact ? 3 : 5, intro * (0.55f + lift * 0.35f));

            // Rounded card glass surface
            int topBg = withAlpha(lerpRgb(0x14152A, card.accentRgb, lift * 0.16f), intro * (0.85f + lift * 0.10f));
            int botBg = withAlpha(lerpRgb(0x1A132C, card.accentRgb, lift * 0.08f), intro * (0.90f + lift * 0.08f));
            AtlasTheme.fillRoundedRectGradient(g, cx, cy, cw, ch, cardR, topBg, botBg);

            // Soft interior glow wash when focused/hovered
            if (lift > 0.02f) {
                AtlasTheme.fillRoundedRect(g, cx + 2, cy + 2, cw - 4, ch - 4, Math.max(4, cardR - 2),
                        withAlpha(card.accentRgb, lift * intro * 0.12f));
            }

            // Thin 1px rounded stroke
            int borderRgb = lerpRgb(0x5E5184, card.accentRgb, 0.25f + lift * 0.75f);
            AtlasTheme.drawRoundedStroke(g, cx, cy, cw, ch, cardR, withAlpha(borderRgb, intro * (0.50f + lift * 0.48f)));

            // Rounded accent pill bar along bottom edge
            int barH = this.compact ? 2 : 3;
            int barInset = Math.round((1.0f - lift) * (cw * 0.26f));
            int barX1 = cx + 8 + barInset;
            int barX2 = cx + cw - 8 - barInset;
            if (barX2 > barX1) {
                AtlasTheme.fillRoundedRect(g, barX1, cy + ch - barH - 3, barX2 - barX1, barH, 1,
                        withAlpha(card.accentRgb, intro * (0.60f + lift * 0.40f)));
            }

            // Subtle shortcut key badge (1..5) in top-left corner
            int badgePad = this.compact ? 4 : 6;
            int badgeRgb = lerpRgb(0x887DA6, card.accentRgb, lift * 0.85f);
            g.text(this.font, card.keyBadge, cx + badgePad, cy + badgePad, withAlpha(badgeRgb, intro * (0.65f + lift * 0.35f)), false);

            // Card label centered near bottom (scales down slightly if needed to fit narrow screens)
            int labelY = cy + ch - (this.compact ? 15 : 22);

            // Pixel-art icon from string bitmap, centered vertically above label
            int iconW = 9 * pixelScale;
            int iconH = card.icon.length * pixelScale;
            int iconX = cx + (cw - iconW) / 2;
            int iconAreaTop = cy + (this.compact ? 9 : 14);
            int iconAreaBottom = labelY - (this.compact ? 3 : 6);
            int iconY = iconAreaTop + (iconAreaBottom - iconAreaTop - iconH) / 2;
            int primaryIconRgb = lerpRgb(0xDDD4EC, card.accentRgb, 0.35f + lift * 0.65f);
            int highlightIconRgb = brightenRgb(card.accentRgb, 48);
            drawBitmapIcon(g, card.icon, iconX, iconY, pixelScale,
                    withAlpha(primaryIconRgb, intro),
                    withAlpha(highlightIconRgb, intro));

            int labelRgb = lerpRgb(0xCFC6DE, 0xFFFBF5, lift);
            drawFittedCenteredText(g, card.label, cx + cw / 2, labelY, cw - 8, withAlpha(labelRgb, intro), true);
        }
    }

    private void drawBitmapIcon(GuiGraphicsExtractor g, String[] bitmap, int x, int y, int scale, int primaryArgb, int highlightArgb) {
        for (int row = 0; row < bitmap.length; row++) {
            String line = bitmap[row];
            int py = y + row * scale;
            for (int col = 0; col < line.length(); col++) {
                char ch = line.charAt(col);
                if (ch == '.') {
                    continue;
                }
                int px = x + col * scale;
                g.fill(px, py, px + scale, py + scale, ch == '+' ? highlightArgb : primaryArgb);
            }
        }
    }

    private void drawFittedCenteredText(GuiGraphicsExtractor g, String text, int centerX, int y, int maxWidth, int argb, boolean shadow) {
        int tw = this.font.width(text);
        if (tw <= maxWidth || tw <= 0) {
            g.text(this.font, text, centerX - tw / 2, y, argb, shadow);
            return;
        }
        float scale = (float) maxWidth / (float) tw;
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(centerX - (tw * scale) * 0.5f, y + (this.font.lineHeight * (1.0f - scale)) * 0.5f);
        pose.scale(scale, scale);
        g.text(this.font, text, 0, 0, argb, shadow);
        pose.popMatrix();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        if (e.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            double mx = e.x();
            double my = e.y();

            if (overPaletteIcon(mx, my)) {
                playClickSound();
                this.minecraft.gui.setScreen(new AtlasThemeScreen(this));
                return true;
            }

            if (handleServerPanelClick(mx, my)) {
                return true;
            }

            int cardIdx = hitTestDockCard(mx, my);
            if (cardIdx >= 0) {
                this.focusedIndex = cardIdx;
                activateCard(cardIdx);
                return true;
            }
        }
        return super.mouseClicked(e, dbl);
    }

    private boolean handleServerPanelClick(double mx, double my) {
        if (this.firstServer != null) {
            if (isInside(mx, my, this.actionBtnX, this.actionBtnY, this.actionBtnW, this.actionBtnH)) {
                playClickSound();
                joinFirstServer();
                return true;
            }
        } else {
            if (isInside(mx, my, this.panelX, this.panelY, this.panelW, this.panelH)) {
                playClickSound();
                openMultiplayer();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        int count = this.cards.size();
        if (count == 0) {
            return false;
        }
        int key = e.key();
        if (key == InputConstants.KEY_LEFT) {
            this.focusedIndex = (this.focusedIndex - 1 + count) % count;
            return true;
        }
        if (key == InputConstants.KEY_RIGHT) {
            this.focusedIndex = (this.focusedIndex + 1) % count;
            return true;
        }
        if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) {
            activateCard(this.focusedIndex);
            return true;
        }
        int digitIndex = digitKeyToIndex(key);
        if (digitIndex >= 0 && digitIndex < count) {
            this.focusedIndex = digitIndex;
            activateCard(digitIndex);
            return true;
        }
        return false;
    }

    private static int digitKeyToIndex(int key) {
        if (key == InputConstants.KEY_1) {
            return 0;
        }
        if (key == InputConstants.KEY_2) {
            return 1;
        }
        if (key == InputConstants.KEY_3) {
            return 2;
        }
        if (key == InputConstants.KEY_4) {
            return 3;
        }
        if (key == InputConstants.KEY_5) {
            return 4;
        }
        return -1;
    }

    private int hitTestDockCard(double mx, double my) {
        int count = this.cards.size();
        for (int i = 0; i < count; i++) {
            int cx = this.dockStartX + i * (this.cardW + this.cardGap);
            int liftPx = Math.round(this.cardLift[i] * this.maxCardLift);
            int topY = this.dockY - liftPx;
            if (mx >= cx && mx < cx + this.cardW && my >= topY && my < this.dockY + this.cardH) {
                return i;
            }
        }
        return -1;
    }

    private void activateCard(int index) {
        if (index < 0 || index >= this.cards.size()) {
            return;
        }
        playClickSound();
        this.cards.get(index).action.run();
    }

    private void playClickSound() {
        if (this.minecraft != null) {
            AbstractWidget.playButtonClickSound(this.minecraft.getSoundManager());
        }
    }

    private void openSingleplayer() {
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(new SelectWorldScreen(this));
        }
    }

    private void openMultiplayer() {
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(new JoinMultiplayerScreen(this));
        }
    }

    private void openOptions() {
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(new OptionsScreen(this, this.minecraft.options));
        }
    }

    private void openModMenu() {
        if (this.minecraft == null || MOD_MENU_CREATE_SCREEN == null) {
            return;
        }
        try {
            Object screen = MOD_MENU_CREATE_SCREEN.invoke(null, this);
            if (screen instanceof Screen modScreen) {
                this.minecraft.gui.setScreen(modScreen);
            }
        } catch (Throwable ignored) {
            // Mod Menu invocation failed; stay on AtlasScreen safely
        }
    }

    private void quitGame() {
        if (this.minecraft != null) {
            this.minecraft.stop();
        }
    }

    private void joinFirstServer() {
        if (this.minecraft == null || this.firstServer == null) {
            return;
        }
        ConnectScreen.startConnecting(
                this,
                this.minecraft,
                ServerAddress.parseString(this.firstServer.ip),
                this.firstServer,
                false,
                null
        );
    }

    private String trimToWidth(String text, int maxWidth) {
        if (text == null || text.isEmpty() || this.font.width(text) <= maxWidth) {
            return text != null ? text : "";
        }
        String ellipsis = "…";
        int ellipsisW = this.font.width(ellipsis);
        int end = text.length();
        while (end > 1 && this.font.width(text.substring(0, end)) + ellipsisW > maxWidth) {
            end--;
        }
        return text.substring(0, end) + ellipsis;
    }

    private static boolean isInside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static int withAlpha(int rgb, float alpha) {
        int a = Math.clamp(Math.round(alpha * 255.0f), 0, 255);
        return (a << 24) | (rgb & 0x00FFFFFF);
    }

    private static int lerpRgb(int rgbA, int rgbB, float t) {
        float clamped = Math.clamp(t, 0.0f, 1.0f);
        int rA = (rgbA >>> 16) & 0xFF;
        int gA = (rgbA >>> 8) & 0xFF;
        int bA = rgbA & 0xFF;
        int rB = (rgbB >>> 16) & 0xFF;
        int gB = (rgbB >>> 8) & 0xFF;
        int bB = rgbB & 0xFF;
        int r = Math.round(rA + (rB - rA) * clamped);
        int g = Math.round(gA + (gB - gA) * clamped);
        int b = Math.round(bA + (bB - bA) * clamped);
        return (r << 16) | (g << 8) | b;
    }

    private static int brightenRgb(int rgb, int delta) {
        int r = Math.min(255, ((rgb >>> 16) & 0xFF) + delta);
        int g = Math.min(255, ((rgb >>> 8) & 0xFF) + delta);
        int b = Math.min(255, (rgb & 0xFF) + delta);
        return (r << 16) | (g << 8) | b;
    }

    private static int darkenRgb(int rgb, int delta) {
        int r = Math.max(0, ((rgb >>> 16) & 0xFF) - delta);
        int g = Math.max(0, ((rgb >>> 8) & 0xFF) - delta);
        int b = Math.max(0, (rgb & 0xFF) - delta);
        return (r << 16) | (g << 8) | b;
    }
}
