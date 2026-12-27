package atlasmenu;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Hold the key to zoom, scroll to change how far; eased both ways. */
public final class AtlasZoom {
    public static final KeyMapping KEY = new KeyMapping("key.atlasmenu.zoom", InputConstants.Type.KEYBOARD,
            InputConstants.KEY_C, KeyMapping.Category.MISC);

    private static final double DEFAULT = 4.0;
    private static double chosen = DEFAULT;
    private static double current = 1.0;
    private static long lastNanos;

    private AtlasZoom() {
    }

    public static boolean active() {
        return KEY.isDown() && Minecraft.getInstance().gui.screen() == null;
    }

    /** The magnification for this frame. */
    public static float update() {
        long now = System.nanoTime();
        double dt = lastNanos == 0L ? 0.016 : Math.min(0.1, (now - lastNanos) / 1.0e9);
        lastNanos = now;
        boolean on = active();
        double target = on ? chosen : 1.0;
        // eased on a log scale, so zooming in and out feels equally quick at any strength
        current = Math.exp(Math.log(current) + (Math.log(target) - Math.log(current)) * (1.0 - Math.exp(-dt * 14.0)));
        if (!on && current < 1.005) {
            current = 1.0;
            chosen = DEFAULT;
        }
        return (float) current;
    }

    public static double current() {
        return current;
    }

    public static void scroll(double amount) {
        chosen = Math.clamp(chosen * Math.pow(1.25, amount), 1.5, 30.0);
    }

    public static void draw(GuiGraphicsExtractor g) {
        if (!active()) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        String text = String.format("%.1fx", current);
        int w = font.width(text) + 10;
        int x = (g.guiWidth() - w) / 2;
        int y = g.guiHeight() / 2 + 14;
        AtlasTheme.fillRoundedRect(g, x, y, w, 12, 4, 0x8016132B);
        AtlasTheme.drawRoundedStroke(g, x, y, w, 12, 4, 0x806B5994);
        g.text(font, text, x + 5, y + 2, 0xFFEDE8F5, true);
    }
}
