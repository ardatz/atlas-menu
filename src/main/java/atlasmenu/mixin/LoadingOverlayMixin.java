package atlasmenu.mixin;

import atlasmenu.AtlasScreen;
import atlasmenu.AtlasTheme;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.IntSupplier;

@Mixin(LoadingOverlay.class)
public abstract class LoadingOverlayMixin {
    @Shadow
    private float currentProgress;

    @Shadow
    private long fadeOutStart;

    @Unique
    private long atlasmenu$startMillis = -1L;

    @Unique
    private boolean atlasmenu$revealTriggered = false;

    @Inject(method = "isReadyToFadeOut()Z", at = @At("RETURN"), cancellable = true)
    private void atlasmenu$ensureBriefIntro(CallbackInfoReturnable<Boolean> cir) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (this.atlasmenu$startMillis == -1L) {
            this.atlasmenu$startMillis = Util.getMillis();
        }
        // Let the smooth opening stroke animation play briefly without ever delaying > ~0.85 s
        if (cir.getReturnValue() && (Util.getMillis() - this.atlasmenu$startMillis) < 850L) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "tick()V", at = @At("TAIL"))
    private void atlasmenu$onTick(CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (this.fadeOutStart != -1L && !this.atlasmenu$revealTriggered) {
            this.atlasmenu$revealTriggered = true;
            AtlasScreen.triggerRevealIntro();
        }
    }

    @Redirect(
            method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Ljava/util/function/IntSupplier;getAsInt()I"
            )
    )
    private int atlasmenu$brandBackgroundColor(IntSupplier supplier) {
        return atlasmenu.AtlasVanilla.on() ? supplier.getAsInt() : AtlasTheme.LOADING_BG_COLOR;
    }

    @Redirect(
            method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIIIII)V",
                    ordinal = 0
            )
    )
    private void atlasmenu$drawVectorIntroInsteadOfLogoLeft(
            GuiGraphicsExtractor g,
            RenderPipeline pipeline,
            Identifier texture,
            int x,
            int y,
            float u,
            float v,
            int width,
            int height,
            int uWidth,
            int vHeight,
            int textureWidth,
            int textureHeight,
            int color
    ) {
        if (atlasmenu.AtlasVanilla.on()) {
            g.blit(pipeline, texture, x, y, u, v, width, height, uWidth, vHeight, textureWidth, textureHeight, color);
            return;
        }
        if (this.atlasmenu$startMillis == -1L) {
            this.atlasmenu$startMillis = Util.getMillis();
        }
        float elapsedSec = Math.max(0.0f, (Util.getMillis() - this.atlasmenu$startMillis) / 1000.0f);
        float alpha = ((color >>> 24) & 0xFF) / 255.0f;
        AtlasTheme.drawLoadingIntro(g, g.guiWidth(), g.guiHeight(), elapsedSec, alpha);
    }

    @Redirect(
            method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIIIII)V",
                    ordinal = 1
            )
    )
    private void atlasmenu$suppressLogoRight(
            GuiGraphicsExtractor g,
            RenderPipeline pipeline,
            Identifier texture,
            int x,
            int y,
            float u,
            float v,
            int width,
            int height,
            int uWidth,
            int vHeight,
            int textureWidth,
            int textureHeight,
            int color
    ) {
        if (atlasmenu.AtlasVanilla.on()) {
            g.blit(pipeline, texture, x, y, u, v, width, height, uWidth, vHeight, textureWidth, textureHeight, color);
        }
        // otherwise replaced by the animated vector ATLAS opening logo above
    }

    @Inject(
            method = "extractProgressBar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIIF)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onExtractProgressBar(
            GuiGraphicsExtractor g,
            int minX,
            int minY,
            int maxX,
            int maxY,
            float opacity,
            CallbackInfo ci
    ) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        AtlasTheme.drawLoadingProgressLine(g, minX, minY, maxX, maxY, this.currentProgress, opacity);
        ci.cancel();
    }
}
