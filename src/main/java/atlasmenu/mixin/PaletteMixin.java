package atlasmenu.mixin;

import atlasmenu.AtlasPalette;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The points every GUI rectangle, text and tinted texture goes through: the menu colour is applied here. */
@Mixin(value = GuiGraphicsExtractor.class, priority = 900)
public class PaletteMixin {
    @ModifyVariable(method = "innerFill", at = @At("HEAD"), argsOnly = true, ordinal = 4)
    private int atlasmenu$fill(int color) {
        if (atlasmenu.AtlasVanilla.on()) {
            return color;
        }
        return AtlasPalette.map(color);
    }

    @ModifyVariable(method = "innerFill", at = @At("HEAD"), argsOnly = true)
    private Integer atlasmenu$fillBottom(Integer color) {
        if (atlasmenu.AtlasVanilla.on()) {
            return color;
        }
        return color == null ? null : AtlasPalette.map(color);
    }

    @ModifyVariable(method = "text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private int atlasmenu$text(int color) {
        if (atlasmenu.AtlasVanilla.on()) {
            return color;
        }
        return AtlasPalette.map(color);
    }

    @ModifyVariable(method = "innerBlit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lcom/mojang/renderpearl/api/textures/GpuTextureView;Lcom/mojang/renderpearl/api/textures/GpuSampler;IIIIFFFFI)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 4)
    private int atlasmenu$tint(int color) {
        if (atlasmenu.AtlasVanilla.on()) {
            return color;
        }
        return AtlasPalette.map(color);
    }
}
