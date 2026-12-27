package atlasmenu.mixin;

import net.minecraft.server.packs.repository.PackCompatibility;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * No "made for an older version" marking or confirmation for packs. Kept in the original look too: the game unloads a
 * pack it finds incompatible that was never confirmed, so switching this off would drop packs.
 */
@Mixin(PackCompatibility.class)
public class PackCompatibilityMixin {
    @Inject(method = "isCompatible", at = @At("HEAD"), cancellable = true)
    private void atlasmenu$compatible(CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(true);
    }
}
