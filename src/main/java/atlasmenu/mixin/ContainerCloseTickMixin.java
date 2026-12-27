package atlasmenu.mixin;

import atlasmenu.AtlasContainerAnimHook;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Finishes a delayed container close outside of rendering, once per frame. */
@Mixin(Minecraft.class)
public class ContainerCloseTickMixin {
    @Inject(method = "runTick", at = @At("HEAD"))
    private void atlasmenu$finishContainerClose(boolean advanceGameTime, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (((Minecraft) (Object) this).gui.screen() instanceof AtlasContainerAnimHook container) {
            container.atlasmenu$finishCloseIfDue();
        }
    }
}
