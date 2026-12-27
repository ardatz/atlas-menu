package atlasmenu.mixin;

import atlasmenu.AtlasTheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractScrollArea;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractScrollArea.class)
public abstract class AbstractScrollAreaMixin {
    @Shadow
    private boolean scrolling;

    @Shadow
    protected abstract boolean scrollable();

    @Shadow
    protected abstract boolean isOverScrollbar(double mouseX, double mouseY);

    @Inject(
            method = "extractScrollbar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;II)V",
            at = @At("HEAD")
    )
    private void atlasmenu$beforeExtractScrollbar(GuiGraphicsExtractor g, int mouseX, int mouseY, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (AtlasTheme.isCurrentScreenSodium()) {
            return;
        }
        boolean highlighted = this.scrollable() && (this.scrolling || this.isOverScrollbar(mouseX, mouseY));
        AtlasTheme.setScrollbarHighlighted(highlighted);
    }

    @Inject(
            method = "extractScrollbar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;II)V",
            at = @At("RETURN")
    )
    private void atlasmenu$afterExtractScrollbar(GuiGraphicsExtractor g, int mouseX, int mouseY, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        AtlasTheme.setScrollbarHighlighted(false);
    }
}
