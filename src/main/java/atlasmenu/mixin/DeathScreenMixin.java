package atlasmenu.mixin;

import atlasmenu.AtlasTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DeathScreen.class)
public class DeathScreenMixin {
    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void atlasmenu$background(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        g.fillGradient(0, 0, g.guiWidth(), g.guiHeight(), 0x90401428, 0xE8141022);
        ci.cancel();
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void atlasmenu$where(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        BlockPos pos = mc.player.blockPosition();
        String where = atlasmenu.AtlasLang.t("Öldüğün yer:  ") + pos.getX() + "  " + pos.getY() + "  " + pos.getZ();
        String hint = atlasmenu.AtlasLang.t("Kırmızı pusula seni oraya götürür");
        int w = Math.max(mc.font.width(where), mc.font.width(hint)) + 24;
        int x = (g.guiWidth() - w) / 2;
        int y = g.guiHeight() / 4 + 128;
        AtlasTheme.fillRoundedRect(g, x, y, w, 30, 7, 0xE016132B);
        AtlasTheme.drawRoundedStroke(g, x, y, w, 30, 7, 0xFFE8566B);
        g.text(mc.font, where, (g.guiWidth() - mc.font.width(where)) / 2, y + 6, 0xFFFFE0E4, true);
        g.text(mc.font, hint, (g.guiWidth() - mc.font.width(hint)) / 2, y + 17, 0xFFAFA5C6, false);
    }
}
