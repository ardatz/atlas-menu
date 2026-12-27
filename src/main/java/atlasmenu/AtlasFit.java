package atlasmenu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Our full-page menus are laid out on a canvas of at least 960x540 and shrunk to fit the window,
 * so a large GUI scale never forces them to scroll.
 */
public final class AtlasFit {
    private static final float DESIGN_W = 960.0f;
    private static final float DESIGN_H = 540.0f;

    private AtlasFit() {
    }

    /** Factor (at most 1) that the given screen is drawn with. */
    public static float factor(Screen screen) {
        if (!(screen instanceof AtlasCustomScreen)) {
            return 1.0f;
        }
        var window = Minecraft.getInstance().getWindow();
        return Math.min(1.0f, Math.min(window.getGuiScaledWidth() / DESIGN_W, window.getGuiScaledHeight() / DESIGN_H));
    }

    /** Window size in GUI pixels converted to the screen's own canvas size. */
    public static int toCanvas(Screen screen, int size) {
        return (int) Math.ceil(size / factor(screen) - 0.001f);
    }
}
