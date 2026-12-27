package atlasmenu.mixin;

import atlasmenu.AtlasRecipeBookHook;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractRecipeBookScreen.class)
public abstract class AbstractRecipeBookScreenMixin {
    @Shadow
    @Final
    private RecipeBookComponent<?> recipeBookComponent;

    @Shadow
    private boolean widthTooNarrow;

    @Inject(method = "init()V", at = @At("HEAD"))
    private void atlasmenu$onInitHead(CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        AbstractRecipeBookScreen<?> self = (AbstractRecipeBookScreen<?>) (Object) this;
        AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) self;
        int imageWidth = acc.atlasmenu$getImageWidth();
        int gap = atlasmenu.AtlasInventoryLayout.isCompact(self.width, self.height) ? 8 : 10;
        boolean narrow = (30 + 147 + gap + imageWidth + 12) > self.width;
        if (this.recipeBookComponent instanceof AtlasRecipeBookHook hook) {
            hook.atlasmenu$configureLayout(imageWidth, gap, narrow);
        }
    }

    @Inject(method = "init()V", at = @At("RETURN"))
    private void atlasmenu$onInitReturn(CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (this.recipeBookComponent instanceof AtlasRecipeBookHook hook) {
            this.widthTooNarrow = hook.atlasmenu$isLayoutNarrow();
        }
    }
}
