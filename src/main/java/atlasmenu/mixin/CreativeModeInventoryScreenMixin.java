package atlasmenu.mixin;

import atlasmenu.AtlasCreativeLayout;
import atlasmenu.AtlasTheme;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeModeInventoryScreenMixin {
    @Shadow
    private static CreativeModeTab selectedTab;

    @Shadow
    private float scrollOffs;

    @Shadow
    private boolean scrolling;

    @Shadow
    private EditBox searchBox;

    @Shadow
    private Slot destroyItemSlot;

    @Shadow
    private boolean canScroll() {
        throw new AssertionError();
    }

    @Shadow
    protected abstract boolean insideScrollbar(double x, double y);

    @Shadow
    private void selectTab(CreativeModeTab tab) {
        throw new AssertionError();
    }

    @Shadow
    public abstract boolean isInventoryOpen();

    @Unique
    private AtlasCreativeLayout.Metrics atlasmenu$metrics;

    @Unique
    private int atlasmenu$railScroll = 0;

    @Unique
    private AtlasCreativeLayout.Metrics atlasmenu$ensureMetrics() {
        CreativeModeInventoryScreen self = (CreativeModeInventoryScreen) (Object) this;
        if (this.atlasmenu$metrics == null) {
            this.atlasmenu$metrics = AtlasCreativeLayout.applyDimensions(self);
        }
        return this.atlasmenu$metrics;
    }

    @Inject(method = "init()V", at = @At("HEAD"))
    private void atlasmenu$onInitHead(CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        CreativeModeInventoryScreen self = (CreativeModeInventoryScreen) (Object) this;
        this.atlasmenu$metrics = AtlasCreativeLayout.applyDimensions(self);
    }

    @Inject(method = "init()V", at = @At("RETURN"))
    private void atlasmenu$onInitReturn(CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        CreativeModeInventoryScreen self = (CreativeModeInventoryScreen) (Object) this;
        AtlasCreativeLayout.Metrics m = this.atlasmenu$ensureMetrics();
        AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) self;
        int lp = atlasmenu.AtlasInventoryLayout.gridCenteredLeft(self.width, m.imageWidth, m.gridCardX + m.gridCardW / 2);
        int tp = Math.clamp(acc.atlasmenu$getTopPos(), 4, Math.max(4, self.height - m.imageHeight - 4));
        acc.atlasmenu$setLeftPos(lp);
        acc.atlasmenu$setTopPos(tp);

        int maxRail = AtlasCreativeLayout.maxRailScroll(m, CreativeModeTabs.tabs().size());
        this.atlasmenu$railScroll = Math.clamp(this.atlasmenu$railScroll, 0, maxRail);

        AtlasCreativeLayout.layoutSlots(self, m, this.isInventoryOpen(), this.destroyItemSlot);
        AtlasCreativeLayout.positionSearchBox(self, m, this.searchBox);
    }

    @Inject(method = "selectTab(Lnet/minecraft/world/item/CreativeModeTab;)V", at = @At("RETURN"))
    private void atlasmenu$onSelectTabReturn(CreativeModeTab tab, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        CreativeModeInventoryScreen self = (CreativeModeInventoryScreen) (Object) this;
        AtlasCreativeLayout.Metrics m = this.atlasmenu$ensureMetrics();
        AtlasCreativeLayout.layoutSlots(self, m, this.isInventoryOpen(), this.destroyItemSlot);
        AtlasCreativeLayout.positionSearchBox(self, m, this.searchBox);
    }

    @Inject(
            method = "checkTabClicked(Lnet/minecraft/world/item/CreativeModeTab;DD)Z",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onCheckTabClicked(CreativeModeTab tab, double relX, double relY, CallbackInfoReturnable<Boolean> cir) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        AtlasCreativeLayout.Metrics m = this.atlasmenu$ensureMetrics();
        List<CreativeModeTab> tabs = CreativeModeTabs.tabs();
        cir.setReturnValue(AtlasCreativeLayout.isInTabRow(m, tabs, tab, relX, relY, this.atlasmenu$railScroll));
    }

    @Inject(
            method = "checkTabHovering(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/world/item/CreativeModeTab;II)Z",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onCheckTabHovering(GuiGraphicsExtractor g, CreativeModeTab tab, int mouseX, int mouseY, CallbackInfoReturnable<Boolean> cir) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        CreativeModeInventoryScreen self = (CreativeModeInventoryScreen) (Object) this;
        AtlasCreativeLayout.Metrics m = this.atlasmenu$ensureMetrics();
        AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) self;
        double relX = mouseX - acc.atlasmenu$getLeftPos();
        double relY = mouseY - acc.atlasmenu$getTopPos();
        List<CreativeModeTab> tabs = CreativeModeTabs.tabs();
        if (AtlasCreativeLayout.isInTabRow(m, tabs, tab, relX, relY, this.atlasmenu$railScroll)) {
            Font font = self.getFont();
            if (font != null && tab != null && tab.getDisplayName() != null) {
                g.setTooltipForNextFrame(font, tab.getDisplayName(), mouseX, mouseY);
            }
            cir.setReturnValue(true);
            return;
        }
        cir.setReturnValue(false);
    }

    @Inject(
            method = "insideScrollbar(DD)Z",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onInsideScrollbar(double mouseX, double mouseY, CallbackInfoReturnable<Boolean> cir) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (selectedTab == null || !selectedTab.canScroll() || this.isInventoryOpen()) {
            cir.setReturnValue(false);
            return;
        }
        CreativeModeInventoryScreen self = (CreativeModeInventoryScreen) (Object) this;
        AtlasCreativeLayout.Metrics m = this.atlasmenu$ensureMetrics();
        AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) self;
        int lp = acc.atlasmenu$getLeftPos();
        int tp = acc.atlasmenu$getTopPos();
        boolean inside = mouseX >= lp + m.scrollHitX
                && mouseX < lp + m.scrollHitX + m.scrollHitW
                && mouseY >= tp + m.scrollTrackY
                && mouseY < tp + m.scrollTrackY + m.scrollTrackH;
        cir.setReturnValue(inside);
    }

    @Inject(
            method = "mouseClicked(Lnet/minecraft/client/input/MouseButtonEvent;Z)Z",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onMouseClicked(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && !this.isInventoryOpen()) {
            if (this.searchBox == null || !this.searchBox.isVisible()) {
                CreativeModeInventoryScreen self = (CreativeModeInventoryScreen) (Object) this;
                AtlasCreativeLayout.Metrics m = this.atlasmenu$ensureMetrics();
                AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) self;
                double relX = event.x() - acc.atlasmenu$getLeftPos();
                double relY = event.y() - acc.atlasmenu$getTopPos();
                if (AtlasCreativeLayout.isInSearchPill(m, relX, relY)) {
                    this.selectTab(CreativeModeTabs.searchTab());
                    cir.setReturnValue(true);
                }
            }
        }
    }

    @Inject(
            method = "mouseDragged(Lnet/minecraft/client/input/MouseButtonEvent;DD)Z",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onMouseDragged(MouseButtonEvent event, double dx, double dy, CallbackInfoReturnable<Boolean> cir) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (!this.scrolling) {
            return;
        }
        CreativeModeInventoryScreen self = (CreativeModeInventoryScreen) (Object) this;
        AtlasCreativeLayout.Metrics m = this.atlasmenu$ensureMetrics();
        AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) self;
        float trackTop = acc.atlasmenu$getTopPos() + m.scrollTrackY;
        float span = Math.max(1.0f, m.scrollTrackH - 16.0f);
        this.scrollOffs = Math.clamp(((float) event.y() - trackTop - 8.0f) / span, 0.0f, 1.0f);
        self.getMenu().scrollTo(this.scrollOffs);
        cir.setReturnValue(true);
    }

    @Inject(
            method = "mouseScrolled(DDDD)Z",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onMouseScrolled(double mouseX, double mouseY, double hAmount, double vAmount, CallbackInfoReturnable<Boolean> cir) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        CreativeModeInventoryScreen self = (CreativeModeInventoryScreen) (Object) this;
        AtlasCreativeLayout.Metrics m = this.atlasmenu$ensureMetrics();
        int maxRail = AtlasCreativeLayout.maxRailScroll(m, CreativeModeTabs.tabs().size());
        if (maxRail > 0) {
            AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) self;
            double relX = mouseX - acc.atlasmenu$getLeftPos();
            double relY = mouseY - acc.atlasmenu$getTopPos();
            if (AtlasCreativeLayout.isInRail(m, relX, relY)) {
                int step = (int) Math.round(-vAmount * m.railRowH * 2);
                this.atlasmenu$railScroll = Math.clamp(this.atlasmenu$railScroll + step, 0, maxRail);
                cir.setReturnValue(true);
            }
        }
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
        CreativeModeInventoryScreen self = (CreativeModeInventoryScreen) (Object) this;
        AtlasCreativeLayout.Metrics m = this.atlasmenu$ensureMetrics();

        AtlasTheme.updateCursor(mouseX, mouseY);
        AtlasTheme.markContainerRebuilt();

        AtlasCreativeLayout.renderCreativeDashboard(
                g,
                self,
                m,
                selectedTab,
                this.searchBox,
                this.destroyItemSlot,
                this.canScroll(),
                this.scrolling,
                this.insideScrollbar(mouseX, mouseY),
                this.scrollOffs,
                this.atlasmenu$railScroll,
                mouseX,
                mouseY,
                partialTick
        );
        ci.cancel();
    }

    @Inject(
            method = "extractTabButton(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IILnet/minecraft/world/item/CreativeModeTab;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onExtractTabButton(GuiGraphicsExtractor g, int mouseX, int mouseY, CreativeModeTab tab, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        // Tabs are rendered inside the left vertical category rail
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
        // Category title and section headers are rendered inside the Atlas Creative dashboard
        ci.cancel();
    }
}
