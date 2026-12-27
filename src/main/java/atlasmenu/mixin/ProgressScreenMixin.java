package atlasmenu.mixin;

import atlasmenu.AtlasTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ProgressScreen.class)
public abstract class ProgressScreenMixin {
    @Shadow
    private Component header;

    @Shadow
    private Component stage;

    @Shadow
    private int progress;

    @Shadow
    private boolean stop;

    @Shadow
    @Final
    private boolean clearScreenAfterStop;

    @Inject(
            method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onExtractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (this.stop) {
            if (this.clearScreenAfterStop) {
                Minecraft mc = Minecraft.getInstance();
                if (mc != null && mc.gui != null) {
                    mc.gui.setScreen(null);
                }
            }
            ci.cancel();
            return;
        }
        Screen self = (Screen) (Object) this;
        String titleText = (this.header != null && !this.header.getString().isBlank())
                ? this.header.getString()
                : atlasmenu.AtlasLang.t("Hazırlanıyor...");
        String stageText = this.stage != null ? this.stage.getString() : "";
        float prog = this.progress > 0 ? Math.clamp(this.progress / 100.0f, 0.0f, 1.0f) : -1.0f;

        AtlasTheme.drawAtlasWaitingScreen(g, self.getFont(), self.width, self.height, titleText, stageText, prog, true);
        ci.cancel();
    }
}
