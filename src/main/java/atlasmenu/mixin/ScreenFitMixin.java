package atlasmenu.mixin;

import atlasmenu.AtlasFit;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenFitMixin {
    @Unique
    private boolean atlasmenu$fitPushed;

    @ModifyVariable(method = {"init(II)V", "resize(II)V"}, at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int atlasmenu$canvasWidth(int width) {
        if (atlasmenu.AtlasVanilla.on()) {
            return width;
        }
        return AtlasFit.toCanvas((Screen) (Object) this, width);
    }

    @ModifyVariable(method = {"init(II)V", "resize(II)V"}, at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private int atlasmenu$canvasHeight(int height) {
        if (atlasmenu.AtlasVanilla.on()) {
            return height;
        }
        return AtlasFit.toCanvas((Screen) (Object) this, height);
    }

    @Inject(method = "extractRenderStateWithTooltipAndSubtitles(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V", at = @At("HEAD"))
    private void atlasmenu$beginFit(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        float factor = AtlasFit.factor((Screen) (Object) this);
        this.atlasmenu$fitPushed = factor < 1.0f;
        if (this.atlasmenu$fitPushed) {
            g.pose().pushMatrix();
            g.pose().scale(factor, factor);
        }
    }

    @Inject(method = "extractRenderStateWithTooltipAndSubtitles(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V", at = @At("RETURN"))
    private void atlasmenu$endFit(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (this.atlasmenu$fitPushed) {
            this.atlasmenu$fitPushed = false;
            g.pose().popMatrix();
        }
    }
}
