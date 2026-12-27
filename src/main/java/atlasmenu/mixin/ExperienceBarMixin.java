package atlasmenu.mixin;

import atlasmenu.AtlasHud;
import atlasmenu.AtlasOverlays;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.contextualbar.ContextualBar;
import net.minecraft.client.gui.contextualbar.ExperienceBar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ExperienceBar.class)
public class ExperienceBarMixin {
    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void atlasmenu$bar(GuiGraphicsExtractor g, DeltaTracker delta, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (AtlasHud.Option.HOTBAR.on()) {
            ContextualBar self = (ContextualBar) this;
            AtlasOverlays.experienceBar(g, self.left(Minecraft.getInstance().getWindow()), self.top(Minecraft.getInstance().getWindow()));
            ci.cancel();
        }
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void atlasmenu$noVanillaProgress(GuiGraphicsExtractor g, DeltaTracker delta, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (AtlasHud.Option.HOTBAR.on()) {
            ci.cancel();
        }
    }
}
