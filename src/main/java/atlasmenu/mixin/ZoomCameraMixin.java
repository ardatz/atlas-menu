package atlasmenu.mixin;

import atlasmenu.AtlasZoom;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public class ZoomCameraMixin {
    @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
    private void atlasmenu$zoom(float partialTick, CallbackInfoReturnable<Float> cir) {
        float zoom = AtlasZoom.update();
        if (zoom > 1.0f) {
            cir.setReturnValue(cir.getReturnValue() / zoom);
        }
    }
}
