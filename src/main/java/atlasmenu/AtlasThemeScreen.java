package atlasmenu;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.awt.Color;

/** Main screen sky and menu colour: chips, ready colours and a colour picker. */
public final class AtlasThemeScreen extends Screen {
    private static final int W = 300;
    private static final int H = 240;
    private static final int PAD = 12;
    // rows, from the top of the panel; drawing and clicks share them
    private static final int SKY_Y = 38;
    private static final int MODE_Y = 77;
    private static final int PRESET_Y = 101;
    private static final int PICK_Y = 130;
    private static final int DONE_Y = 214;
    private static final int CHIP_H = 18;
    private static final int PICK_W = 180;
    private static final int PICK_H = 60;

    private static final String[] SKY_NAMES = {"Dinamik", "Sabah", "Gündüz", "Akşam", "Gece"};
    private static final AtlasBackdrop.Mode[] SKY = {AtlasBackdrop.Mode.DYNAMIC, AtlasBackdrop.Mode.DAWN,
            AtlasBackdrop.Mode.DAY, AtlasBackdrop.Mode.EVENING, AtlasBackdrop.Mode.NIGHT};
    private static final String[] MODE_NAMES = {"Varsayılan", "Dinamik", "Gökkuşağı"};
    private static final AtlasPalette.Mode[] MODES = {AtlasPalette.Mode.DEFAULT, AtlasPalette.Mode.DYNAMIC, AtlasPalette.Mode.RAINBOW};
    private static final int[] PRESETS = {0x2F8FE0, 0x3FAE5C, 0xE0475A, 0xF08A3C, 0xE56FB5};
    private static final String[] PRESET_NAMES = {"Okyanus", "Orman", "Kızıl", "Gün batımı", "Gül"};

    private final Screen parent;
    private final AtlasBackdrop backdrop = new AtlasBackdrop();
    private long lastFrame;
    private long lastHoverFrame;
    private float hoverDt;
    private final float[] hover = new float[SKY.length + MODES.length + PRESETS.length + 1];
    private int left;
    private int top;
    private float pickHue;
    private float pickSat;
    private float pickVal;
    private int dragging; // 1 = saturation/brightness square, 2 = hue bar

    public AtlasThemeScreen(Screen parent) {
        super(Component.literal(atlasmenu.AtlasLang.t("Tema ve Renkler")));
        this.parent = parent;
        int c = AtlasPalette.custom();
        float[] hsb = Color.RGBtoHSB((c >> 16) & 0xFF, (c >> 8) & 0xFF, c & 0xFF, null);
        this.pickHue = hsb[0];
        this.pickSat = hsb[1];
        this.pickVal = hsb[2];
    }

    @Override
    protected void init() {
        this.left = (this.width - W) / 2;
        this.top = (this.height - H) / 2;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        if (this.minecraft.level != null) {
            g.fill(0, 0, this.width, this.height, 0x90080612);
            return;
        }
        long now = System.nanoTime();
        float dt = this.lastFrame == 0L ? 0.016f : Math.min(0.05f, (now - this.lastFrame) / 1.0e9f);
        this.lastFrame = now;
        this.backdrop.update(dt, mouseX, mouseY, this.width, this.height);
        this.backdrop.render(g, this.width, this.height);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        long now = System.nanoTime();
        this.hoverDt = this.lastHoverFrame == 0L ? 0.016f : Math.min(0.05f, (now - this.lastHoverFrame) / 1.0e9f);
        this.lastHoverFrame = now;

        int x = this.left;
        int y = this.top;
        int in = x + PAD;
        AtlasTheme.drawSoftShadow(g, x, y, W, H, 10, 6, 0.9f);
        AtlasTheme.fillRoundedRectGradient(g, x, y, W, H, 10, 0xF41A1633, 0xF6110E23);
        AtlasTheme.drawRoundedStroke(g, x, y, W, H, 10, 0xC06B5994);
        AtlasTheme.fillRoundedRect(g, in, y + 9, 3, 10, 1, AtlasTheme.ACCENT_ORANGE);
        g.text(this.font, atlasmenu.AtlasLang.t("Tema ve Renkler"), in + 8, y + 10, 0xFFFAF5EE, true);

        g.text(this.font, atlasmenu.AtlasLang.t("Ana ekran"), in, y + SKY_Y - 12, AtlasTheme.TEXT_MUTED, false);
        for (int i = 0; i < SKY.length; i++) {
            chip(g, i, in + i * 56, y + SKY_Y, 52, AtlasLang.t(SKY_NAMES[i]), AtlasBackdrop.mode() == SKY[i], mouseX, mouseY);
        }

        g.text(this.font, atlasmenu.AtlasLang.t("Menü rengi"), in, y + MODE_Y - 12, AtlasTheme.TEXT_MUTED, false);
        for (int i = 0; i < MODES.length; i++) {
            chip(g, SKY.length + i, in + i * 94, y + MODE_Y, 88, AtlasLang.t(MODE_NAMES[i]), AtlasPalette.mode() == MODES[i], mouseX, mouseY);
        }

        boolean customMode = AtlasPalette.mode() == AtlasPalette.Mode.CUSTOM;
        AtlasPalette.beginRaw();
        for (int i = 0; i < PRESETS.length; i++) {
            int sx = in + i * 56;
            int sy = y + PRESET_Y;
            boolean on = customMode && AtlasPalette.custom() == PRESETS[i];
            float h = hover(SKY.length + MODES.length + i, inside(mouseX, mouseY, sx, sy, 52, CHIP_H));
            AtlasTheme.fillRoundedRect(g, sx, sy, 52, CHIP_H, 5, 0xFF000000 | PRESETS[i]);
            AtlasTheme.drawRoundedStroke(g, sx, sy, 52, CHIP_H, 5, 0x38000000);
            AtlasTheme.drawRoundedStroke(g, sx - 1, sy - 1, 54, CHIP_H + 2, 6, AtlasTheme.withAlpha(0xFFFFFF, on ? 1.0f : h * 0.6f));
            small(g, AtlasLang.t(PRESET_NAMES[i]), sx + 26, sy + 5.7f, 46);
        }
        AtlasPalette.endRaw();

        // colour picker: saturation and brightness in the square, hue in the bar below
        int px = in;
        int py = y + PICK_Y;
        int hy = py + PICK_H + 6;
        AtlasTheme.drawRoundedStroke(g, px - 1, py - 1, PICK_W + 2, PICK_H + 2, 2, 0xC06B5994);
        AtlasTheme.drawRoundedStroke(g, px - 1, hy - 1, PICK_W + 2, 12, 2, 0xC06B5994);
        AtlasPalette.beginRaw();
        for (int i = 0; i < PICK_W; i += 2) {
            int top = 0xFF000000 | Color.HSBtoRGB(this.pickHue, i / (float) (PICK_W - 2), 1.0f);
            g.fillGradient(px + i, py, px + i + 2, py + PICK_H, top, 0xFF000000);
        }
        for (int i = 0; i < PICK_W; i++) {
            g.fill(px + i, hy, px + i + 1, hy + 10, 0xFF000000 | Color.HSBtoRGB(i / (float) PICK_W, 0.85f, 1.0f));
        }
        int cx = px + Math.round(this.pickSat * (PICK_W - 1));
        int cy = py + Math.round((1.0f - this.pickVal) * (PICK_H - 1));
        g.outline(cx - 3, cy - 3, 7, 7, 0xFFFFFFFF);
        g.outline(cx - 2, cy - 2, 5, 5, 0xFF000000);
        int hx = px + Math.round(this.pickHue * (PICK_W - 1));
        g.outline(hx - 3, hy - 3, 7, 16, 0xFF000000);
        g.outline(hx - 2, hy - 2, 5, 14, 0xFFFFFFFF);
        int swatchX = px + PICK_W + 12;
        AtlasTheme.fillRoundedRect(g, swatchX, py, 84, 40, 6, 0xFF000000 | AtlasPalette.custom());
        AtlasPalette.endRaw();
        // outlined like a chosen chip only while the picked colour is the one in use
        AtlasTheme.drawRoundedStroke(g, swatchX, py, 84, 40, 6, customMode ? AtlasTheme.ACCENT_ORANGE : 0xC06B5994);
        g.text(this.font, atlasmenu.AtlasLang.t("Seçilen"), swatchX, py + 48, AtlasTheme.TEXT_MUTED, false);
        g.text(this.font, String.format("#%06X", AtlasPalette.custom()), swatchX, py + 60, AtlasTheme.TEXT_LIGHT, false);

        // the one primary action, filled like "Tamam" in the settings
        int dx = x + W / 2 - 50;
        int dy = y + DONE_Y;
        float h = hover(this.hover.length - 1, inside(mouseX, mouseY, dx, dy, 100, CHIP_H));
        AtlasTheme.fillRoundedRectGradient(g, dx, dy, 100, CHIP_H, 5, 0xFF49D0C0, 0xFF2FA599);
        AtlasTheme.fillRoundedRect(g, dx, dy, 100, CHIP_H, 5, AtlasTheme.withAlpha(0xFFFFFF, h * 0.18f));
        AtlasTheme.drawRoundedStroke(g, dx, dy, 100, CHIP_H, 5, AtlasTheme.withAlpha(0xFFFBF5, 0.25f + h * 0.7f));
        g.text(this.font, atlasmenu.AtlasLang.t("Tamam"), dx + (100 - this.font.width(atlasmenu.AtlasLang.t("Tamam"))) / 2, dy + 5, 0xFF0E0D1B, false);
    }

    /** Eased 0..1 hover of the control with this index. */
    private float hover(int index, boolean over) {
        this.hover[index] = AtlasCustomScreen.easeToward(this.hover[index], over ? 1.0f : 0.0f, 16.0f, this.hoverDt);
        return this.hover[index];
    }

    private void chip(GuiGraphicsExtractor g, int index, int x, int y, int w, String label, boolean on, int mouseX, int mouseY) {
        float h = hover(index, inside(mouseX, mouseY, x, y, w, CHIP_H));
        AtlasTheme.fillRoundedRect(g, x, y, w, CHIP_H, 5, on ? 0xFF332B57 : 0xD01C1933);
        AtlasTheme.fillRoundedRect(g, x, y, w, CHIP_H, 5, AtlasTheme.withAlpha(0x4A3D6B, h * 0.35f));
        AtlasTheme.drawRoundedStroke(g, x, y, w, CHIP_H, 5, on ? AtlasTheme.ACCENT_ORANGE : 0xC04A3D6B);
        if (!on) {
            AtlasTheme.drawRoundedStroke(g, x, y, w, CHIP_H, 5, AtlasTheme.withAlpha(0x49D0C0, h));
        }
        g.text(this.font, label, x + (w - this.font.width(label)) / 2, y + 5, on || h > 0.5f ? 0xFFFFFFFF : 0xFFCFC7E0, false);
    }

    /** Slightly reduced text centred on {@code cx}, shrunk further if it would not fit. */
    private void small(GuiGraphicsExtractor g, String text, float cx, float y, int maxW) {
        int raw = Math.max(1, this.font.width(text));
        float scale = Math.min(0.85f, maxW / (float) raw);
        AtlasTheme.drawHeadline(g, this.font, text, cx - raw * scale * 0.5f, y, scale, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) {
            return false;
        }
        double mx = event.x();
        double my = event.y();
        int x = this.left;
        int y = this.top;
        for (int i = 0; i < SKY.length; i++) {
            if (inside(mx, my, x + PAD + i * 56, y + SKY_Y, 52, CHIP_H)) {
                click();
                AtlasBackdrop.setMode(SKY[i]);
                return true;
            }
        }
        for (int i = 0; i < MODES.length; i++) {
            if (inside(mx, my, x + PAD + i * 94, y + MODE_Y, 88, CHIP_H)) {
                click();
                AtlasPalette.setMode(MODES[i]);
                return true;
            }
        }
        for (int i = 0; i < PRESETS.length; i++) {
            if (inside(mx, my, x + PAD + i * 56, y + PRESET_Y, 52, CHIP_H)) {
                float[] hsb = Color.RGBtoHSB((PRESETS[i] >> 16) & 0xFF, (PRESETS[i] >> 8) & 0xFF, PRESETS[i] & 0xFF, null);
                this.pickHue = hsb[0];
                this.pickSat = hsb[1];
                this.pickVal = hsb[2];
                click();
                AtlasPalette.setCustom(PRESETS[i]);
                return true;
            }
        }
        if (inside(mx, my, x + PAD, y + PICK_Y, PICK_W, PICK_H)) {
            this.dragging = 1;
        } else if (inside(mx, my, x + PAD, y + PICK_Y + PICK_H + 4, PICK_W, 14)) {
            this.dragging = 2;
        } else if (inside(mx, my, x + W / 2 - 50, y + DONE_Y, 100, CHIP_H)) {
            click();
            onClose();
            return true;
        } else {
            return false;
        }
        pick(mx, my);
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (this.dragging == 0) {
            return false;
        }
        pick(event.x(), event.y());
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        this.dragging = 0;
        return super.mouseReleased(event);
    }

    private void pick(double mx, double my) {
        float fx = (float) Math.clamp((mx - this.left - PAD) / (PICK_W - 1), 0.0, 1.0);
        if (this.dragging == 1) {
            this.pickSat = fx;
            this.pickVal = 1.0f - (float) Math.clamp((my - this.top - PICK_Y) / (PICK_H - 1), 0.0, 1.0);
        } else {
            this.pickHue = fx * 0.999f;
        }
        AtlasPalette.setCustom(Color.HSBtoRGB(this.pickHue, this.pickSat, this.pickVal));
    }

    private void click() {
        AbstractWidget.playButtonClickSound(this.minecraft.getSoundManager());
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.parent);
    }
}
