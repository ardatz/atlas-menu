package atlasmenu.mixin;

import atlasmenu.AtlasTheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EditBox.class)
public abstract class EditBoxMixin {
    @Shadow
    private boolean bordered;

    @Shadow
    private boolean isEditable;

    @Shadow
    public abstract boolean isVisible();

    @Inject(
            method = "extractWidgetRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            at = @At("TAIL")
    )
    private void atlasmenu$afterExtractEditBox(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (!this.isVisible() || !this.bordered || AtlasTheme.isCurrentScreenSodium()) {
            return;
        }
        AbstractWidget self = (AbstractWidget) (Object) this;
        int r = Math.min(6, Math.max(3, self.getHeight() / 4));
        if (!self.isActive() || !this.isEditable) {
            AtlasTheme.drawRoundedStroke(g, self.getX(), self.getY(), self.getWidth(), self.getHeight(), r, AtlasTheme.BORDER_DISABLED);
        } else if (self.isHovered() && !self.isFocused()) {
            AtlasTheme.drawRoundedStroke(g, self.getX(), self.getY(), self.getWidth(), self.getHeight(), r, AtlasTheme.BORDER_HOVER_SOFT);
        }
    }
}
