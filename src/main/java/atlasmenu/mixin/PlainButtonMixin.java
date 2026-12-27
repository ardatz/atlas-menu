package atlasmenu.mixin;

import atlasmenu.AtlasOptionRows;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.gui.components.Button$Plain")
public abstract class PlainButtonMixin {
    @Inject(method = "extractContents", at = @At("HEAD"), cancellable = true)
    private void atlasmenu$row(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        AbstractWidget self = (AbstractWidget) (Object) this;
        if (AtlasOptionRows.active() && self.getMessage().getString().contains(": ")) {
            AtlasOptionRows.row(g, self, null);
            ci.cancel();
        }
    }
}
