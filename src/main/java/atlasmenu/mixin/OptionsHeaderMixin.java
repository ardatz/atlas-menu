package atlasmenu.mixin;

import atlasmenu.AtlasOptionRows;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.components.FocusableTextWidget;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.gui.components.OptionsList$HeaderEntry")
public abstract class OptionsHeaderMixin {
    @Shadow
    @Final
    private FocusableTextWidget widget;

    @Inject(method = "extractContent", at = @At("HEAD"), cancellable = true)
    private void atlasmenu$header(GuiGraphicsExtractor g, int mouseX, int mouseY, boolean hovered, float partialTick,
            CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        LayoutElement self = (LayoutElement) (Object) this;
        AtlasOptionRows.header(g, this.widget.getMessage().getString(), self.getX() + 2,
                self.getY() + self.getHeight() - 13);
        ci.cancel();
    }
}
