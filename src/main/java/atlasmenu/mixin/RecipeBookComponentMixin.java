package atlasmenu.mixin;

import atlasmenu.AtlasRecipeBookHook;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RecipeBookComponent.class)
public abstract class RecipeBookComponentMixin implements AtlasRecipeBookHook {
    @Unique
    private static final int ATLAS_TAB_RAIL_W = 30;
    @Unique
    private static final int ATLAS_BOOK_W = 147;
    @Unique
    private static final int ATLAS_BOOK_H = 166;

    @Shadow
    private int xOffset;

    @Shadow
    private int width;

    @Shadow
    private int height;

    @Shadow
    private boolean widthTooNarrow;

    @Shadow
    public abstract boolean isVisible();

    @Shadow
    private int getXOrigin() {
        throw new AssertionError();
    }

    @Shadow
    private int getYOrigin() {
        throw new AssertionError();
    }

    @Unique
    private boolean atlasmenu$configured;

    @Unique
    private int atlasmenu$containerImageWidth = 176;

    @Unique
    private int atlasmenu$gap = 10;

    @Unique
    private boolean atlasmenu$narrow;

    @Override
    public void atlasmenu$configureLayout(int containerImageWidth, int gap, boolean narrow) {
        this.atlasmenu$configured = true;
        this.atlasmenu$containerImageWidth = containerImageWidth;
        this.atlasmenu$gap = gap;
        this.atlasmenu$narrow = narrow;
    }

    @Override
    public boolean atlasmenu$isLayoutNarrow() {
        return this.atlasmenu$configured ? this.atlasmenu$narrow : this.widthTooNarrow;
    }

    @ModifyVariable(
            method = "init(IILnet/minecraft/client/Minecraft;Z)V",
            at = @At("HEAD"),
            argsOnly = true
    )
    private boolean atlasmenu$overrideWidthTooNarrow(boolean widthTooNarrow) {
        if (atlasmenu.AtlasVanilla.on()) {
            return widthTooNarrow;
        }
        return this.atlasmenu$configured ? this.atlasmenu$narrow : widthTooNarrow;
    }

    @Inject(
            method = "initVisuals()V",
            at = @At(
                    value = "FIELD",
                    target = "Lnet/minecraft/client/gui/screens/recipebook/RecipeBookComponent;xOffset:I",
                    opcode = Opcodes.PUTFIELD,
                    shift = At.Shift.AFTER
            )
    )
    private void atlasmenu$afterSetXOffset(CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        int bookX;
        if (this.widthTooNarrow) {
            int unitW = ATLAS_TAB_RAIL_W + ATLAS_BOOK_W;
            int unitLeft = Math.max(4, (this.width - unitW) / 2);
            bookX = unitLeft + ATLAS_TAB_RAIL_W;
        } else {
            int iw = this.atlasmenu$configured ? this.atlasmenu$containerImageWidth : 176;
            int gap = this.atlasmenu$configured ? this.atlasmenu$gap : 10;
            int totalW = ATLAS_TAB_RAIL_W + ATLAS_BOOK_W + gap + iw;
            int unitLeft = Math.max(4, (this.width - totalW) / 2);
            bookX = unitLeft + ATLAS_TAB_RAIL_W;
        }
        this.xOffset = (this.width - ATLAS_BOOK_W) / 2 - bookX;
    }

    @Inject(
            method = "updateScreenPosition(II)I",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onUpdateScreenPosition(int screenWidth, int imageWidth, CallbackInfoReturnable<Integer> cir) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (this.isVisible() && !this.widthTooNarrow) {
            int gap = this.atlasmenu$configured ? this.atlasmenu$gap : 10;
            int totalW = ATLAS_TAB_RAIL_W + ATLAS_BOOK_W + gap + imageWidth;
            int unitLeft = Math.max(4, (screenWidth - totalW) / 2);
            int bookX = unitLeft + ATLAS_TAB_RAIL_W;
            cir.setReturnValue(bookX + ATLAS_BOOK_W + gap);
        } else {
            // with the book closed the survival inventory centres on its item grid, not on the whole panel
            if (net.minecraft.client.Minecraft.getInstance().gui.screen()
                    instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen screen) {
                atlasmenu.AtlasInventoryLayout.Metrics m =
                        atlasmenu.AtlasInventoryLayout.computeMetrics(screen.width, screen.height);
                cir.setReturnValue(atlasmenu.AtlasInventoryLayout.gridCenteredLeft(
                        screenWidth, imageWidth, m.invCardX + m.invCardW / 2));
            } else {
                cir.setReturnValue((screenWidth - imageWidth) / 2);
            }
        }
    }

    @Inject(
            method = "isOffsetNextToMainGUI()Z",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onIsOffsetNextToMainGUI(CallbackInfoReturnable<Boolean> cir) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        cir.setReturnValue(!this.widthTooNarrow);
    }

    @Inject(
            method = "hasClickedOutside(DDIIII)Z",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onHasClickedOutside(
            double mouseX,
            double mouseY,
            int leftPos,
            int topPos,
            int imageWidth,
            int imageHeight,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (!this.isVisible()) {
            cir.setReturnValue(true);
            return;
        }
        boolean outsideMain = this.widthTooNarrow
                || mouseX < leftPos
                || mouseY < topPos
                || mouseX >= leftPos + imageWidth
                || mouseY >= topPos + imageHeight;
        int bx = this.getXOrigin();
        int by = this.getYOrigin();
        boolean insideBookUnit = mouseX >= bx - ATLAS_TAB_RAIL_W
                && mouseX < bx + ATLAS_BOOK_W
                && mouseY >= by
                && mouseY < by + ATLAS_BOOK_H;
        cir.setReturnValue(outsideMain && !insideBookUnit);
    }
}
