package atlasmenu.mixin;

import atlasmenu.AtlasHudScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The way into the HUD menu from Minecraft's own options screen, the only trace of Atlas in the original look. */
@Mixin(OptionsScreen.class)
public abstract class VanillaHudButtonMixin extends Screen {
    private VanillaHudButtonMixin() {
        super(null);
    }

    @Inject(method = "init", at = @At("RETURN"))
    private void atlasmenu$hudButton(CallbackInfo ci) {
        this.addRenderableWidget(Button.builder(Component.literal("HUD"),
                b -> this.minecraft.gui.setScreen(new AtlasHudScreen(this))).bounds(6, 6, 60, 20).build());
    }
}
