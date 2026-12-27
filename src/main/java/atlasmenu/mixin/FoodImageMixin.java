package atlasmenu.mixin;

import atlasmenu.AtlasFoodTooltip;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

@Mixin(ItemStack.class)
public class FoodImageMixin {
    @Inject(method = "getTooltipImage", at = @At("RETURN"), cancellable = true)
    private void atlasmenu$food(CallbackInfoReturnable<Optional<TooltipComponent>> cir) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        FoodProperties food = ((ItemStack) (Object) this).get(DataComponents.FOOD);
        if (food != null && cir.getReturnValue().isEmpty()) {
            cir.setReturnValue(Optional.of(new AtlasFoodTooltip(food.nutrition(), food.saturation())));
        }
    }
}
