package atlasmenu;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2fStack;

import java.lang.reflect.Method;
import java.time.LocalDateTime;

/**
 * Shared base class and Night Atlas UI drawing/motion utilities for all custom Atlas screens.
 */
public abstract class AtlasCustomScreen extends Screen {
    protected static final float INTRO_DURATION_SEC = 0.34f;

    private static final String[] TURKISH_MONTHS = {
            "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
            "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık"
    };

    private static final String[] TURKISH_DAYS = {
            "Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi", "Pazar"
    };

    protected static final Method MOD_MENU_CREATE_SCREEN = resolveModMenuMethod();

    protected float introElapsed = 0.0f;
    protected long lastFrameNanos = 0L;
    protected float pulseTime = 0.0f;

    protected boolean compact;
    protected int layoutWidth = -1;
    protected int layoutHeight = -1;

    // Cached clock text
    private String cachedTimeText = "00:00";
    private String cachedDateText = "";
    private int lastMinute = -1;
    private int lastDayOfYear = -1;

    protected AtlasCustomScreen(Component title) {
        super(title);
    }

    private static Method resolveModMenuMethod() {
        try {
            Class<?> api = Class.forName("com.terraformersmc.modmenu.api.ModMenuApi");
            return api.getMethod("createModsScreen", Screen.class);
        } catch (Throwable ignored) {
            return null;
        }
    }

    protected static boolean hasModMenu() {
        return MOD_MENU_CREATE_SCREEN != null;
    }

    protected void openModMenuScreen() {
        if (this.minecraft == null || MOD_MENU_CREATE_SCREEN == null) {
            return;
        }
        try {
            Object screen = MOD_MENU_CREATE_SCREEN.invoke(null, this);
            if (screen instanceof Screen modScreen) {
                this.minecraft.gui.setScreen(modScreen);
            }
        } catch (Throwable ignored) {
            // Stay safely on current screen if Mod Menu invocation fails
        }
    }

    protected void resetIntro() {
        this.introElapsed = 0.0f;
        this.lastFrameNanos = System.nanoTime();
    }

    protected float stepFrameDelta() {
        long now = System.nanoTime();
        float dt = this.lastFrameNanos == 0L ? 0.016f : (now - this.lastFrameNanos) / 1_000_000_000.0f;
        this.lastFrameNanos = now;
        dt = Math.clamp(dt, 0.0f, 0.25f);
        this.pulseTime += dt;
        if (this.introElapsed < INTRO_DURATION_SEC) {
            this.introElapsed = Math.min(INTRO_DURATION_SEC, this.introElapsed + dt);
        }
        return dt;
    }

    protected float introFactor(float delaySec, float spanSec) {
        if (this.introElapsed >= delaySec + spanSec) {
            return 1.0f;
        }
        float t = Math.clamp((this.introElapsed - delaySec) / Math.max(0.01f, spanSec), 0.0f, 1.0f);
        float inv = 1.0f - t;
        return 1.0f - inv * inv * inv;
    }

    public static float easeToward(float current, float target, float speed, float dt) {
        float blend = 1.0f - (float) Math.exp(-speed * dt);
        float next = current + (target - current) * blend;
        return Math.abs(target - next) < 0.002f ? target : next;
    }

    protected void updateClockCache() {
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

    protected String getCachedTimeText() {
        return this.cachedTimeText;
    }

    protected String getCachedDateText() {
        return this.cachedDateText;
    }

    protected void playClickSound() {
        if (this.minecraft != null) {
            AbstractWidget.playButtonClickSound(this.minecraft.getSoundManager());
        }
    }

    protected static int digitKeyToIndex(int key) {
        if (key == InputConstants.KEY_1) return 0;
        if (key == InputConstants.KEY_2) return 1;
        if (key == InputConstants.KEY_3) return 2;
        if (key == InputConstants.KEY_4) return 3;
        if (key == InputConstants.KEY_5) return 4;
        if (key == InputConstants.KEY_6) return 5;
        if (key == InputConstants.KEY_7) return 6;
        if (key == InputConstants.KEY_8) return 7;
        if (key == InputConstants.KEY_9) return 8;
        return -1;
    }

    protected static boolean isInside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    protected void drawLargeHeader(GuiGraphicsExtractor g, String titleText, String subtitleText, int x, int y, int accentRgb, float intro) {
        if (intro <= 0.03f) {
            return;
        }
        int slideX = Math.round((1.0f - intro) * -14.0f);
        int hx = x + slideX;
        float titleScale = this.compact ? 1.45f : 2.10f;
        int scaledH = Math.round(this.font.lineHeight * titleScale);
        int barW = this.compact ? 2 : 3;
        int totalH = subtitleText != null && !subtitleText.isEmpty()
                ? scaledH + (this.compact ? 2 : 4) + this.font.lineHeight
                : scaledH;

        AtlasTheme.fillRoundedRect(g, hx, y + 1, barW, Math.max(2, totalH - 2), 1, withAlpha(accentRgb, intro * 0.95f));

        int tx = hx + barW + (this.compact ? 6 : 10);
        AtlasTheme.drawHeadline(g, this.font, titleText, tx, y, titleScale, withAlpha(0xFAF5EE, intro));

        if (subtitleText != null && !subtitleText.isEmpty()) {
            int subY = y + scaledH + (this.compact ? 2 : 4);
            g.text(this.font, subtitleText, tx, subY, withAlpha(0xB8AFC9, intro * 0.92f), false);
        }
    }

    protected void drawActionPill(
            GuiGraphicsExtractor g,
            int x,
            int y,
            int w,
            int h,
            String label,
            int accentRgb,
            float hover,
            boolean enabled,
            boolean primary,
            float intro
    ) {
        if (intro <= 0.03f || w <= 0 || h <= 0) {
            return;
        }
        int r = Math.min(7, Math.max(4, h / 3));
        if (!enabled) {
            AtlasTheme.fillRoundedRectGradient(g, x, y, w, h, r,
                    withAlpha(0x131122, intro * 0.72f),
                    withAlpha(0x100E1C, intro * 0.78f));
            AtlasTheme.drawRoundedStroke(g, x, y, w, h, r, withAlpha(0x2D2542, intro * 0.75f));
            drawFittedCenteredText(g, label, x + w / 2, y + (h - this.font.lineHeight) / 2 + 1, w - 8,
                    withAlpha(0x6C6480, intro * 0.90f), false);
            return;
        }

        AtlasTheme.drawSoftShadow(g, x, y, w, h, r, 2, intro * (0.45f + hover * 0.30f));

        if (primary) {
            int topRgb = lerpRgb(accentRgb, brightenRgb(accentRgb, 28), hover);
            int botRgb = lerpRgb(darkenRgb(accentRgb, 26), accentRgb, hover * 0.65f);
            AtlasTheme.fillRoundedRectGradient(g, x, y, w, h, r,
                    withAlpha(topRgb, intro * (0.88f + hover * 0.12f)),
                    withAlpha(botRgb, intro * (0.92f + hover * 0.08f)));
            AtlasTheme.drawRoundedStroke(g, x, y, w, h, r, withAlpha(lerpRgb(brightenRgb(accentRgb, 36), 0xFFFBF5, hover), intro * 0.95f));
            drawFittedCenteredText(g, label, x + w / 2, y + (h - this.font.lineHeight) / 2 + 1, w - 8,
                    withAlpha(0x0E0D1B, intro), false);
        } else {
            int topRgb = lerpRgb(0x1B1732, accentRgb, hover * 0.22f);
            int botRgb = lerpRgb(0x141126, accentRgb, hover * 0.12f);
            AtlasTheme.fillRoundedRectGradient(g, x, y, w, h, r,
                    withAlpha(topRgb, intro * (0.88f + hover * 0.10f)),
                    withAlpha(botRgb, intro * (0.93f + hover * 0.06f)));
            int borderRgb = lerpRgb(0x4E3F72, accentRgb, 0.25f + hover * 0.75f);
            AtlasTheme.drawRoundedStroke(g, x, y, w, h, r, withAlpha(borderRgb, intro * (0.72f + hover * 0.28f)));
            int padY = Math.max(3, h / 4);
            AtlasTheme.fillRoundedRect(g, x + 3, y + padY, 2, Math.max(2, h - padY * 2), 1, withAlpha(accentRgb, intro * (0.68f + hover * 0.32f)));
            int textRgb = lerpRgb(0xDCD3EC, 0xFFFBF5, hover);
            drawFittedCenteredText(g, label, x + w / 2 + 1, y + (h - this.font.lineHeight) / 2 + 1, w - 10,
                    withAlpha(textRgb, intro), true);
        }
    }

    protected void drawDescriptionBar(GuiGraphicsExtractor g, String description, int accentRgb, int y, float intro) {
        if (description == null || description.isEmpty() || intro <= 0.04f) {
            return;
        }
        int padX = this.compact ? 8 : 12;
        int pillH = this.compact ? 14 : 18;
        int maxPillW = this.width - (this.compact ? 24 : 56);
        String trimmed = trimToWidth(description, Math.max(40, maxPillW - padX * 2 - 12));
        int pillW = Math.min(maxPillW, this.font.width(trimmed) + padX * 2 + 10);
        int pillX = (this.width - pillW) / 2;

        int r = pillH / 2;
        AtlasTheme.fillRoundedRect(g, pillX, y, pillW, pillH, r, withAlpha(0x101123, intro * 0.84f));
        AtlasTheme.drawRoundedStroke(g, pillX, y, pillW, pillH, r, withAlpha(accentRgb, intro * 0.48f));
        AtlasTheme.fillCircle(g, pillX + padX + 1, y + pillH / 2, 2, withAlpha(accentRgb, intro));
        int textY = y + (pillH - this.font.lineHeight) / 2 + 1;
        g.text(this.font, trimmed, pillX + padX + 8, textY, withAlpha(0xEFE8F6, intro), false);
    }

    protected static void drawVerticalScrollbar(
            GuiGraphicsExtractor g,
            int trackX,
            int trackY,
            int trackH,
            double scrollOffset,
            double maxScroll,
            int contentH,
            int viewH,
            boolean hovered,
            float intro
    ) {
        if (maxScroll <= 0.5 || trackH <= 8 || intro <= 0.04f) {
            return;
        }
        int trackW = 5;
        AtlasTheme.fillRoundedRect(g, trackX, trackY, trackW, trackH, 2, withAlpha(0x0B0918, intro * 0.72f));

        int thumbH = Math.max(18, Math.min(trackH, (int) Math.round((double) viewH / Math.max(1, contentH) * trackH)));
        int movable = Math.max(1, trackH - thumbH);
        int thumbY = trackY + (int) Math.round((scrollOffset / maxScroll) * movable);

        int accent = hovered ? 0xE39A55 : 0x49D0C0;
        AtlasTheme.fillRoundedRect(g, trackX + 1, thumbY + 1, trackW - 2, Math.max(4, thumbH - 2), 2, withAlpha(accent, intro * (hovered ? 0.95f : 0.78f)));
    }

    public static void drawBitmapIcon(GuiGraphicsExtractor g, String[] bitmap, int x, int y, int scale, int primaryArgb, int highlightArgb) {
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

    protected void drawFittedCenteredText(GuiGraphicsExtractor g, String text, int centerX, int y, int maxWidth, int argb, boolean shadow) {
        drawFittedCenteredText(g, this.font, text, centerX, y, maxWidth, argb, shadow);
    }

    public static void drawFittedCenteredText(GuiGraphicsExtractor g, Font font, String text, int centerX, int y, int maxWidth, int argb, boolean shadow) {
        if (text == null || text.isEmpty()) {
            return;
        }
        int tw = font.width(text);
        if (tw <= maxWidth || tw <= 0 || maxWidth <= 8) {
            g.text(font, text, centerX - tw / 2, y, argb, shadow);
            return;
        }
        float scale = (float) maxWidth / (float) tw;
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(centerX - (tw * scale) * 0.5f, y + (font.lineHeight * (1.0f - scale)) * 0.5f);
        pose.scale(scale, scale);
        g.text(font, text, 0, 0, argb, shadow);
        pose.popMatrix();
    }

    protected String trimToWidth(String text, int maxWidth) {
        return trimToWidth(this.font, text, maxWidth);
    }

    public static String trimToWidth(Font font, String text, int maxWidth) {
        if (text == null || text.isEmpty() || maxWidth <= 0) {
            return "";
        }
        if (font.width(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "…";
        int ellipsisW = font.width(ellipsis);
        int end = text.length();
        while (end > 1 && font.width(text.substring(0, end)) + ellipsisW > maxWidth) {
            end--;
        }
        return text.substring(0, end) + ellipsis;
    }

    public static int withAlpha(int rgb, float alpha) {
        int a = Math.clamp(Math.round(alpha * 255.0f), 0, 255);
        return (a << 24) | (rgb & 0x00FFFFFF);
    }

    public static int lerpRgb(int rgbA, int rgbB, float t) {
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

    public static int brightenRgb(int rgb, int delta) {
        int r = Math.min(255, ((rgb >>> 16) & 0xFF) + delta);
        int g = Math.min(255, ((rgb >>> 8) & 0xFF) + delta);
        int b = Math.min(255, (rgb & 0xFF) + delta);
        return (r << 16) | (g << 8) | b;
    }

    public static int darkenRgb(int rgb, int delta) {
        int r = Math.max(0, ((rgb >>> 16) & 0xFF) - delta);
        int g = Math.max(0, ((rgb >>> 8) & 0xFF) - delta);
        int b = Math.max(0, (rgb & 0xFF) - delta);
        return (r << 16) | (g << 8) | b;
    }
}
