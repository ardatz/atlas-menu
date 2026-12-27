package atlasmenu.mixin;

import atlasmenu.AtlasFoodTooltip;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientTooltipComponent.class)
public interface FoodPictureMixin {
    @Inject(method = "create(Lnet/minecraft/world/inventory/tooltip/TooltipComponent;)Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipComponent;",
            at = @At("HEAD"), cancellable = true)
    private static void atlasmenu$food(TooltipComponent component, CallbackInfoReturnable<ClientTooltipComponent> cir) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (component instanceof AtlasFoodTooltip food) {
            cir.setReturnValue(food);
        }
    }
}
