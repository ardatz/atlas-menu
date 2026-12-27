package atlasmenu.mixin;

import atlasmenu.AtlasHud;
import atlasmenu.AtlasTheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The input line: a rounded panel with the theme's border. */
@Mixin(ChatScreen.class)
public class ChatScreenMixin {
    @Redirect(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"))
    private void atlasmenu$inputPanel(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int color) {
        if (atlasmenu.AtlasVanilla.on() || !AtlasHud.Option.CHAT.on()) {
            g.fill(x0, y0, x1, y1, color);
            return;
        }
        AtlasTheme.fillRoundedRect(g, x0, y0, x1 - x0, y1 - y0, 5, 0xE616132B);
        AtlasTheme.drawRoundedStroke(g, x0, y0, x1 - x0, y1 - y0, 5, 0xCC6B5994);
        g.fill(x0 + 5, y1 - 1, x0 + 45, y1, 0xFF49D0C0);
    }
}
