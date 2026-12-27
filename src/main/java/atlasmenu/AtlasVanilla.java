package atlasmenu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;

/**
 * The one switch back to plain Minecraft. While it is on every Atlas mixin steps aside, as if the mod were not there.
 * What stays: the zoom key, and the "HUD" button in the options screen, to switch back.
 */
public final class AtlasVanilla {
    private AtlasVanilla() {
    }

    public static boolean on() {
        return AtlasHud.Option.VANILLA.on();
    }

    public static void toggle() {
        AtlasHud.Option.VANILLA.toggle();
        Minecraft mc = Minecraft.getInstance();
        Screen base = mc.level == null ? new TitleScreen() : new PauseScreen(true);
        // the font is a resource, so switching it takes a reload; the screen comes after, to be laid out with it
        mc.reloadResourcePacks().thenRunAsync(() -> mc.gui.setScreen(
                on() ? new OptionsScreen(base, mc.options) : new AtlasOptionsScreen(base, mc.options)), mc);
    }
}
