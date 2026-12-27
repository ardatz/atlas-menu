package atlasmenu.mixin;

import atlasmenu.AtlasTheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelLoadingScreen.class)
public abstract class LevelLoadingScreenMixin {
    @Shadow
    private LevelLoadTracker loadTracker;

    @Shadow
    private float smoothedProgress;

    @Shadow
    private long lastNarration;

    @Shadow
    private LevelLoadingScreen.Reason reason;

    @Inject(
            method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onExtractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        AtlasTheme.updateCursor(mouseX, mouseY);
        Screen self = (Screen) (Object) this;

        long now = Util.getMillis();
        if (now - this.lastNarration > 2000L) {
            this.lastNarration = now;
            self.triggerImmediateNarration(false);
        }

        boolean hasProgress = this.loadTracker != null && this.loadTracker.hasProgress();
        float progress = hasProgress ? Math.clamp(this.smoothedProgress, 0.0f, 1.0f) : -1.0f;

        String reasonName = this.reason != null ? this.reason.name() : "";
        String title;
        String subtitle;
        if (reasonName.contains("NETHER")) {
            title = atlasmenu.AtlasLang.t("Nether'a Geçiliyor");
            subtitle = atlasmenu.AtlasLang.t("Alevli boyut hazırlanıyor...");
        } else if (reasonName.contains("END")) {
            title = atlasmenu.AtlasLang.t("End Boyutuna Geçiliyor");
            subtitle = atlasmenu.AtlasLang.t("Boşluk adaları yükleniyor...");
        } else {
            title = atlasmenu.AtlasLang.t("Dünya Yükleniyor");
            subtitle = hasProgress ? atlasmenu.AtlasLang.t("Arazi ve yığınlar hazırlanıyor...") : atlasmenu.AtlasLang.t("Sunucuya bağlanılıyor...");
        }

        AtlasTheme.drawAtlasWaitingScreen(g, self.getFont(), self.width, self.height, title, subtitle, progress, true);
        ci.cancel();
    }

    @Inject(
            method = "extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onExtractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        AtlasTheme.updateCursor(mouseX, mouseY);
        Screen self = (Screen) (Object) this;
        AtlasTheme.drawScreenBackdrop(g, self.width, self.height, false);
        ci.cancel();
    }

    @Inject(
            method = "drawProgressBar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIIF)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onDrawProgressBar(
            GuiGraphicsExtractor g,
            int a,
            int b,
            int c,
            int d,
            float progress,
            CallbackInfo ci
    ) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        // Replaced by Atlas waiting screen in extractRenderState
        ci.cancel();
    }
}
