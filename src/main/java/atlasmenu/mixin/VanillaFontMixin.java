package atlasmenu.mixin;

import atlasmenu.AtlasVanilla;
import com.mojang.blaze3d.font.GlyphProvider;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.client.gui.font.providers.TrueTypeGlyphProviderDefinition;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** In the original look Atlas's font provides no glyphs, which leaves Minecraft's own. */
@Mixin(TrueTypeGlyphProviderDefinition.class)
public abstract class VanillaFontMixin {
    @Shadow
    @Final
    private Identifier location;

    @Inject(method = "load", at = @At("HEAD"), cancellable = true)
    private void atlasmenu$noFont(CallbackInfoReturnable<GlyphProvider> cir) {
        if (AtlasVanilla.on() && this.location.getNamespace().equals("atlasmenu")) {
            cir.setReturnValue(() -> IntSet.of());
        }
    }
}
