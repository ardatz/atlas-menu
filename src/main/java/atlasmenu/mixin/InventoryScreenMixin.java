package atlasmenu.mixin;

import atlasmenu.AtlasInventoryLayout;
import atlasmenu.AtlasTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenPosition;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin {
    @Unique
    private AtlasInventoryLayout.Metrics atlasmenu$metrics;

    @Inject(method = "init()V", at = @At("HEAD"))
    private void atlasmenu$onInitHead(CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.player != null && mc.player.hasInfiniteMaterials()) {
            return;
        }
        InventoryScreen self = (InventoryScreen) (Object) this;
        this.atlasmenu$metrics = AtlasInventoryLayout.applySurvivalLayout(self);
    }

    @Inject(method = "init()V", at = @At("RETURN"))
    private void atlasmenu$onInitReturn(CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (this.atlasmenu$metrics == null) {
            return;
        }
        InventoryScreen self = (InventoryScreen) (Object) this;
        AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) self;
        int lp = acc.atlasmenu$getLeftPos();
        int tp = acc.atlasmenu$getTopPos();
        int iw = acc.atlasmenu$getImageWidth();
        int ih = acc.atlasmenu$getImageHeight();

        // the screen is not yet current while it initialises, so the book's hook cannot place it then
        if (!((AbstractRecipeBookScreenAccessor) self).atlasmenu$getRecipeBookComponent().isVisible()) {
            lp = AtlasInventoryLayout.gridCenteredLeft(self.width, iw,
                    this.atlasmenu$metrics.invCardX + this.atlasmenu$metrics.invCardW / 2);
            acc.atlasmenu$setLeftPos(lp);
        }

        if (lp + iw > self.width - 4) {
            lp = Math.max(4, self.width - iw - 4);
            acc.atlasmenu$setLeftPos(lp);
        }
        if (lp < 4) {
            acc.atlasmenu$setLeftPos(4);
        }
        if (tp + ih > self.height - 4) {
            tp = Math.max(4, self.height - ih - 4);
            acc.atlasmenu$setTopPos(tp);
        }
        if (tp < 4) {
            acc.atlasmenu$setTopPos(4);
        }
    }

    /** Opening or closing the book on a narrow screen changes the panel's width, so the screen is laid out again. */
    @Inject(method = "containerTick()V", at = @At("HEAD"))
    private void atlasmenu$fitBook(CallbackInfo ci) {
        InventoryScreen self = (InventoryScreen) (Object) this;
        if (atlasmenu.AtlasVanilla.on() || this.atlasmenu$metrics == null || Minecraft.getInstance().player.hasInfiniteMaterials()) {
            return;
        }
        if (AtlasInventoryLayout.computeMetrics(self.width, self.height).slim != this.atlasmenu$metrics.slim) {
            self.resize(self.width, self.height);
        }
    }

    @Inject(
            method = "getRecipeBookButtonPosition()Lnet/minecraft/client/gui/navigation/ScreenPosition;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onGetRecipeBookButtonPosition(CallbackInfoReturnable<ScreenPosition> cir) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        InventoryScreen self = (InventoryScreen) (Object) this;
        if (this.atlasmenu$metrics == null) {
            this.atlasmenu$metrics = AtlasInventoryLayout.computeMetrics(self.width, self.height);
        }
        AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) self;
        cir.setReturnValue(new ScreenPosition(
                acc.atlasmenu$getLeftPos() + this.atlasmenu$metrics.recipeBtnX,
                acc.atlasmenu$getTopPos() + this.atlasmenu$metrics.recipeBtnY
        ));
    }

    @Inject(
            method = "extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onExtractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        InventoryScreen self = (InventoryScreen) (Object) this;
        if (this.atlasmenu$metrics == null) {
            this.atlasmenu$metrics = AtlasInventoryLayout.applySurvivalLayout(self);
        }

        AtlasTheme.updateCursor(mouseX, mouseY);
        AtlasTheme.markContainerRebuilt();

        // In narrow mode (e.g. 480x270) when the recipe book is open, hide the dashboard behind the book
        AbstractRecipeBookScreenAccessor rbAcc = (AbstractRecipeBookScreenAccessor) self;
        RecipeBookComponent<?> book = rbAcc.atlasmenu$getRecipeBookComponent();
        if (rbAcc.atlasmenu$isWidthTooNarrow() && book != null && book.isVisible()) {
            ci.cancel();
            return;
        }

        AtlasInventoryLayout.renderSurvivalDashboard(
                g,
                self,
                this.atlasmenu$metrics,
                mouseX,
                mouseY
        );
        ci.cancel();
    }

    @Inject(
            method = "extractLabels(Lnet/minecraft/client/gui/GuiGraphicsExtractor;II)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onExtractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        // Labels are rendered in smooth font directly inside the Atlas dashboard
        ci.cancel();
    }
}
