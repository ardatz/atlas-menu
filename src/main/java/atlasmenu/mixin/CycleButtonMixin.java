package atlasmenu.mixin;

import atlasmenu.AtlasOptionRows;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.network.chat.CommonComponents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CycleButton.class)
public abstract class CycleButtonMixin {
    @Shadow
    private Object value;

    @Inject(method = "extractContents", at = @At("HEAD"), cancellable = true)
    private void atlasmenu$row(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (AtlasOptionRows.active()) {
            AbstractWidget self = (AbstractWidget) (Object) this;
            String text = self.getMessage().getString();
            boolean onOff = text.endsWith(": " + CommonComponents.OPTION_ON.getString())
                    || text.endsWith(": " + CommonComponents.OPTION_OFF.getString());
            AtlasOptionRows.row(g, self, onOff && this.value instanceof Boolean b ? b : null);
            ci.cancel();
        }
    }
}
