package atlasmenu.mixin;

import atlasmenu.AtlasCompass;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class CompassTickMixin {
    @Inject(method = "tick()V", at = @At("TAIL"))
    private void atlasmenu$compassTick(CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        AtlasCompass.tick();
    }
}
