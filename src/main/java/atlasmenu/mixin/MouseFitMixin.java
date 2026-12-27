package atlasmenu.mixin;

import atlasmenu.AtlasFit;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Clicks, hovering, dragging and scrolling all get their position from these two methods. */
@Mixin(MouseHandler.class)
public class MouseFitMixin {
    @Inject(method = {"getScaledXPos(Lcom/mojang/blaze3d/platform/Window;D)D", "getScaledYPos(Lcom/mojang/blaze3d/platform/Window;D)D"},
            at = @At("RETURN"), cancellable = true)
    private static void atlasmenu$toCanvas(Window window, double position, CallbackInfoReturnable<Double> cir) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gui == null) {
            return;
        }
        float factor = AtlasFit.factor(minecraft.gui.screen());
        if (factor < 1.0f) {
            cir.setReturnValue(cir.getReturnValueD() / factor);
        }
    }
}
