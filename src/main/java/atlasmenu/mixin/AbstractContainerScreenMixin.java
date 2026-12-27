package atlasmenu.mixin;

import atlasmenu.AtlasContainerAnim;
import atlasmenu.AtlasContainerAnimHook;
import atlasmenu.AtlasInventoryLayout;
import atlasmenu.AtlasTheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin implements AtlasContainerAnimHook {
    @Shadow
    protected int leftPos;

    @Shadow
    protected int topPos;

    @Shadow
    @Final
    protected int imageWidth;

    @Shadow
    @Final
    protected int imageHeight;

    @Shadow
    @Final
    protected AbstractContainerMenu menu;

    @Shadow
    protected Slot hoveredSlot;

    @Unique
    private long atlasmenu$openStartNanos = 0L;

    @Override
    public long atlasmenu$getOpenStartNanos() {
        return this.atlasmenu$openStartNanos;
    }

    @Override
    public void atlasmenu$inheritOpenStartNanos(long startNanos) {
        if (startNanos != 0L && this.atlasmenu$openStartNanos == 0L) {
            this.atlasmenu$openStartNanos = startNanos;
        }
    }

    @Unique
    private long atlasmenu$closeStartNanos = 0L;

    @Unique
    private boolean atlasmenu$closingForReal = false;

    @Unique
    private static final float ATLASMENU$CLOSE_SEC = 0.14f;

    /** Escape and the inventory key land here: play the animation first, close afterwards. */
    @Inject(method = "onClose()V", at = @At("HEAD"), cancellable = true)
    private void atlasmenu$delayClose(CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (this.atlasmenu$closingForReal) {
            return;
        }
        if (this.atlasmenu$closeStartNanos == 0L) {
            this.atlasmenu$closeStartNanos = System.nanoTime();
        }
        ci.cancel();
    }

    @Override
    public void atlasmenu$finishCloseIfDue() {
        if (this.atlasmenu$closeStartNanos == 0L
                || System.nanoTime() - this.atlasmenu$closeStartNanos < (long) (ATLASMENU$CLOSE_SEC * 1.0e9f)) {
            return;
        }
        this.atlasmenu$closeStartNanos = 0L;
        this.atlasmenu$closingForReal = true;
        try {
            ((AbstractContainerScreen<?>) (Object) this).onClose();
        } finally {
            this.atlasmenu$closingForReal = false;
        }
    }

    @Override
    public float atlasmenu$getIntroProgress() {
        if (this.atlasmenu$closeStartNanos != 0L) {
            float t = Math.clamp((System.nanoTime() - this.atlasmenu$closeStartNanos) / (ATLASMENU$CLOSE_SEC * 1.0e9f), 0.0f, 1.0f);
            return 1.0f - t * t * t;
        }
        if (this.atlasmenu$openStartNanos == 0L) {
            this.atlasmenu$openStartNanos = System.nanoTime();
        }
        return AtlasContainerAnim.computeEase(this.atlasmenu$openStartNanos);
    }

    @Inject(
            method = "extractContents(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            at = @At("HEAD")
    )
    private void atlasmenu$beginContainerContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        AbstractContainerScreen<?> self = (AbstractContainerScreen<?>) (Object) this;
        AtlasTheme.updateCursor(mouseX, mouseY);
        AtlasTheme.beginContainerRender(self, this.leftPos, this.topPos, this.imageWidth, this.imageHeight, this.menu);
    }

    @Inject(
            method = "extractContents(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            at = @At("RETURN")
    )
    private void atlasmenu$endContainerContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        // the rebuilt inventories draw their own panel in extractBackground, before this method resets the flag
        AbstractContainerScreen<?> self = (AbstractContainerScreen<?>) (Object) this;
        boolean replaced = AtlasTheme.wasContainerReplaced() || AtlasTheme.isContainerRebuilt(self)
                || self instanceof InventoryScreen || self instanceof CreativeModeInventoryScreen;
        AtlasTheme.endContainerRender();
        if (!replaced) {
            AtlasTheme.drawTintedContainerFrame(g, this.leftPos, this.topPos, this.imageWidth, this.imageHeight);
        }
    }

    @Inject(
            method = "extractCarriedItem(Lnet/minecraft/client/gui/GuiGraphicsExtractor;II)V",
            at = @At("HEAD")
    )
    private void atlasmenu$beforeCarriedItem(GuiGraphicsExtractor g, int mouseX, int mouseY, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        AtlasContainerAnim.endTransform(g);
    }

    @Inject(
            method = "extractSlotHighlightBack(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onExtractSlotHighlightBack(GuiGraphicsExtractor g, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (this.hoveredSlot != null && this.hoveredSlot.isHighlightable()) {
            int pad = AtlasInventoryLayout.getSlotTilePad((AbstractContainerScreen<?>) (Object) this);
            int size = 16 + pad * 2;
            int r = pad >= 2 ? 5 : 4;
            AtlasTheme.fillRoundedRect(g, this.hoveredSlot.x - pad, this.hoveredSlot.y - pad, size, size, r, 0x30F5B971);
        }
        ci.cancel();
    }

    @Inject(
            method = "extractSlotHighlightFront(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onExtractSlotHighlightFront(GuiGraphicsExtractor g, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (this.hoveredSlot != null && this.hoveredSlot.isHighlightable()) {
            int pad = AtlasInventoryLayout.getSlotTilePad((AbstractContainerScreen<?>) (Object) this);
            int size = 16 + pad * 2;
            int r = pad >= 2 ? 5 : 4;
            AtlasTheme.drawRoundedStroke(g, this.hoveredSlot.x - pad, this.hoveredSlot.y - pad, size, size, r, 0xE8E39A55);
        }
        ci.cancel();
    }

    @Inject(method = "removed()V", at = @At("HEAD"))
    private void atlasmenu$onRemoved(CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        this.atlasmenu$closeStartNanos = 0L;
        AtlasInventoryLayout.restoreIfSaved((AbstractContainerScreen<?>) (Object) this);
    }
}
