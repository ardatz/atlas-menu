package atlasmenu.mixin;

import atlasmenu.AtlasSettingsSearch;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.gui.screens.options.controls.ControlsScreen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(OptionsSubScreen.class)
public abstract class SettingsSearchMixin extends Screen {
    @Unique
    private String atlasmenu$query = "";

    private SettingsSearchMixin() {
        super(null);
    }

    @Inject(method = "init", at = @At("RETURN"))
    private void atlasmenu$search(CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        Object self = this;
        net.minecraft.client.gui.components.AbstractSelectionList<?> list = null;
        if (self instanceof ControlsScreen) {
            list = ((OptionsSubScreenAccessor) self).atlasmenu$list();
        } else if (self instanceof KeyBindsScreen) {
            list = ((KeyBindsScreenAccessor) self).atlasmenu$keys();
        }
        if (list == null) {
            return;
        }
        EditBox box = AtlasSettingsSearch.box(this.font, this.width, list);
        // keep what was typed when the window is resized
        box.setValue(this.atlasmenu$query);
        java.util.function.Consumer<String> remember = q -> this.atlasmenu$query = q;
        ((EditBoxAccessor) box).atlasmenu$setResponder(((EditBoxAccessor) box).atlasmenu$responder().andThen(remember));
        this.addRenderableWidget(box);
    }
}
