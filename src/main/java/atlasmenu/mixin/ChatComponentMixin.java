package atlasmenu.mixin;

import atlasmenu.AtlasHud;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Chat lines sit on the theme's plum with a teal edge instead of on plain black. */
@Mixin(ChatComponent.class)
public class ChatComponentMixin {
    @Redirect(method = "lambda$extractRenderState$1",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;fill(IIIII)V"))
    private static void atlasmenu$lineBackground(ChatComponent.ChatGraphicsAccess access, int x0, int y0, int x1, int y1, int color) {
        if (atlasmenu.AtlasVanilla.on() || !AtlasHud.Option.CHAT.on()) {
            access.fill(x0, y0, x1, y1, color);
            return;
        }
        int alpha = color >>> 24;
        access.fill(x0, y0, x1, y1, Math.min(255, alpha * 7 / 5) << 24 | 0x1A1531);
        // the left edge is taken by vanilla's message tag, so the accent closes the right one
        access.fill(x1 - 2, y0, x1, y1, Math.min(255, alpha * 2) << 24 | 0x49D0C0);
    }
}
