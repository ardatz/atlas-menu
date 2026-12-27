package atlasmenu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;

/**
 * The vanilla option screens drawn as Atlas rows: name on the left, value on the right, switches for on/off and a thin
 * track for sliders. Only the drawing is replaced, so the clickable areas stay where vanilla put them.
 */
public final class AtlasOptionRows {
    private AtlasOptionRows() {
    }

    public static boolean active() {
        return Minecraft.getInstance().gui.screen() instanceof OptionsSubScreen;
    }

    /** {name, value} from "name: value"; the value is empty when there is only a name. */
    private static String[] split(String message) {
        int i = message.indexOf(": ");
        return i < 0 ? new String[] {message, ""} : new String[] {message.substring(0, i), message.substring(i + 2)};
    }

    private static boolean lit(AbstractWidget w) {
        return w.isActive() && (w.isHovered()
                || w.isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard());
    }

    private static void card(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean lit) {
        AtlasTheme.fillRoundedRectGradient(g, x, y, w, h, 5, 0xEB221E3D, 0xEB1A1730);
        if (lit) {
            AtlasTheme.fillRoundedRect(g, x + 1, y + 1, w - 2, h - 2, 4, 0x21E39A55);
        }
        AtlasTheme.drawRoundedStroke(g, x, y, w, h, 5, lit ? 0xFFE39A55 : 0x99453868);
    }

    private static void texts(GuiGraphicsExtractor g, String name, String value, int x, int textY, int right,
            boolean enabled) {
        Font font = Minecraft.getInstance().font;
        int nameColour = enabled ? AtlasTheme.TEXT_LIGHT : 0xFF756C90;
        if (value.isEmpty()) {
            g.text(font, AtlasCustomScreen.trimToWidth(font, name, right - x - 8), x + 8, textY, nameColour, false);
            return;
        }
        String shown = AtlasCustomScreen.trimToWidth(font, value, Math.max(20, (right - x) * 3 / 5));
        int valueX = right - font.width(shown);
        g.text(font, shown, valueX, textY, enabled ? 0xFF8FE3D7 : 0xFF756C90, false);
        g.text(font, AtlasCustomScreen.trimToWidth(font, name, valueX - x - 14), x + 8, textY, nameColour, false);
    }

    /** A button that carries a value. {@code toggle} is null unless the value is on/off. */
    public static void row(GuiGraphicsExtractor g, AbstractWidget w, Boolean toggle) {
        int x = w.getX();
        int y = w.getY();
        int width = w.getWidth();
        int h = w.getHeight();
        String[] parts = split(w.getMessage().getString());
        card(g, x, y, width, h, lit(w));
        int textY = y + (h - 9) / 2 + 1;
        int right = x + width - 7;
        if (toggle != null) {
            int sx = right - 18;
            int sy = y + (h - 10) / 2;
            AtlasTheme.fillRoundedRect(g, sx, sy, 18, 10, 5, toggle && w.isActive() ? 0xFF49D0C0 : 0xFF2A2442);
            AtlasTheme.drawRoundedStroke(g, sx, sy, 18, 10, 5, toggle ? 0xFF49D0C0 : 0xFF6B5994);
            AtlasTheme.fillCircle(g, sx + (toggle ? 13 : 5), sy + 5, 3, toggle ? 0xFFFAF5EE : AtlasTheme.TEXT_MUTED);
            texts(g, parts[0], "", x, textY, sx, w.isActive());
        } else {
            texts(g, parts[0], parts[1], x, textY, right, w.isActive());
        }
    }

    public static void slider(GuiGraphicsExtractor g, AbstractWidget w, double value) {
        int x = w.getX();
        int y = w.getY();
        int width = w.getWidth();
        int h = w.getHeight();
        String[] parts = split(w.getMessage().getString());
        boolean lit = lit(w);
        card(g, x, y, width, h, lit);
        texts(g, parts[0], parts[1], x, y + 4, x + width - 7, w.isActive());
        // the handle vanilla drags is 8 wide, so its middle runs from x + 4 to x + width - 4
        int trackY = y + h - 5;
        int knob = x + 4 + (int) Math.round(Math.clamp(value, 0.0, 1.0) * (width - 8));
        AtlasTheme.fillRoundedRect(g, x + 4, trackY, width - 8, 2, 1, 0xFF352C58);
        AtlasTheme.fillRoundedRect(g, x + 4, trackY, Math.max(2, knob - x - 4), 2, 1,
                w.isActive() ? 0xFF49D0C0 : 0xFF4A4068);
        AtlasTheme.fillCircle(g, knob, trackY + 1, lit ? 3 : 2, lit ? 0xFFE39A55 : 0xFFFAF5EE);
    }

    /** The single panel behind an option screen, with the title inside it like the inventory screens. */
    public static void panel(GuiGraphicsExtractor g, String title, int screenW, int screenH, int maxWidth) {
        Font font = Minecraft.getInstance().font;
        int w = Math.min(screenW - 8, maxWidth);
        int x = (screenW - w) / 2;
        int y = 4;
        int h = screenH - 8;
        AtlasTheme.drawSoftShadow(g, x, y, w, h, 10, 5, 0.8f);
        AtlasTheme.fillRoundedRectGradient(g, x, y, w, h, 10, 0xF2161229, 0xF21B1635);
        AtlasTheme.drawRoundedStroke(g, x, y, w, h, 10, 0xC05B4A85);
        AtlasTheme.fillRoundedRect(g, x + 12, y + 1, w - 24, 1, 0, 0x8049D0C0);
        if (!title.isEmpty()) {
            AtlasTheme.fillRoundedRect(g, x + 10, y + 7, 3, 11, 1, 0xFFE39A55);
            g.text(font, title, x + 18, y + 9, 0xFFFAF5EE, true);
        }
    }

    public static void header(GuiGraphicsExtractor g, String text, int x, int y) {
        Font font = Minecraft.getInstance().font;
        AtlasTheme.fillCircle(g, x + 3, y + 4, 2, 0xFFE39A55);
        g.text(font, AtlasLang.upper(text), x + 10, y, 0xFFA79DC0, false);
    }
}
