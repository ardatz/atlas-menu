package atlasmenu.mixin;

import atlasmenu.AtlasTheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TooltipRenderUtil.class)
public abstract class TooltipRenderUtilMixin {
    @Inject(
            method = "extractTooltipBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIILnet/minecraft/resources/Identifier;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void atlasmenu$onExtractTooltipBackground(
            GuiGraphicsExtractor g,
            int x,
            int y,
            int width,
            int height,
            Identifier style,
            CallbackInfo ci
    ) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        AtlasTheme.drawTooltipBackground(g, x, y, width, height);
        ci.cancel();
    }
}
