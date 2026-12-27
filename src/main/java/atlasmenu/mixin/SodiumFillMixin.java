package atlasmenu.mixin;

import atlasmenu.AtlasTheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sodium's (and Reese's) video settings draw flat boxes; give those the Atlas colours and rounded rows. */
@Mixin(GuiGraphicsExtractor.class)
public abstract class SodiumFillMixin {
    @Unique
    private static boolean atlasmenu$drawing;

    @Inject(method = "fill(IIIII)V", at = @At("HEAD"), cancellable = true)
    private void atlasmenu$themeSodium(int x0, int y0, int x1, int y1, int colour, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (atlasmenu$drawing || !AtlasTheme.isCurrentScreenSodium()) {
            return;
        }
        atlasmenu$drawing = true;
        try {
            AtlasTheme.fillSodium((GuiGraphicsExtractor) (Object) this, x0, y0, x1, y1, colour);
        } finally {
            atlasmenu$drawing = false;
        }
        ci.cancel();
    }
}
