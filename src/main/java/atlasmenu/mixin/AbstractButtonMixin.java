package atlasmenu.mixin;

import atlasmenu.AtlasCustomScreen;
import atlasmenu.AtlasTheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractButton.class)
public abstract class AbstractButtonMixin {
    @Unique
    private float atlasmenu$hoverProgress = 0.0f;

    @Unique
    private long atlasmenu$lastNanos = 0L;

    @Inject(
            method = "extractDefaultSprite(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("HEAD")
    )
    private void atlasmenu$beforeExtractDefaultSprite(GuiGraphicsExtractor g, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (AtlasTheme.isCurrentScreenSodium()) {
            return;
        }
        AbstractWidget self = (AbstractWidget) (Object) this;
        long now = System.nanoTime();
        float dt = this.atlasmenu$lastNanos == 0L ? 0.016f : (now - this.atlasmenu$lastNanos) / 1_000_000_000.0f;
        this.atlasmenu$lastNanos = now;
        dt = Math.clamp(dt, 0.0f, 0.05f);

        float target = (self.isActive() && self.isHoveredOrFocused()) ? 1.0f : 0.0f;
        this.atlasmenu$hoverProgress = AtlasCustomScreen.easeToward(this.atlasmenu$hoverProgress, target, 16.0f, dt);
        AtlasTheme.beginButtonHover(this.atlasmenu$hoverProgress);
    }

    @Inject(
            method = "extractDefaultSprite(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("RETURN")
    )
    private void atlasmenu$afterExtractDefaultSprite(GuiGraphicsExtractor g, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        AtlasTheme.endButtonHover();
    }
}
