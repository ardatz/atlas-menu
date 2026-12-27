package atlasmenu.mixin;

import atlasmenu.AtlasTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.layouts.LayoutElement;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSelectionList.class)
public abstract class AbstractSelectionListMixin {
    @Shadow
    @Final
    protected Minecraft minecraft;

    @Inject(
            method = "extractListBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onExtractListBackground(GuiGraphicsExtractor g, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (AtlasTheme.isCurrentScreenSodium()) {
            return;
        }
        AbstractWidget self = (AbstractWidget) (Object) this;
        boolean inWorld = this.minecraft != null && this.minecraft.level != null;
        String screen = this.minecraft.gui.screen() == null ? "" : this.minecraft.gui.screen().getClass().getName();
        if (atlasmenu.AtlasOptionRows.active() || screen.endsWith(".PackSelectionScreen")
                || screen.endsWith(".modmenu.gui.ModsScreen")) {
            ci.cancel();
            return;
        }
        AtlasTheme.drawListBackground(g, self.getX(), self.getY(), self.getWidth(), self.getHeight(), inWorld);
        ci.cancel();
    }

    @Inject(
            method = "extractListSeparators(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onExtractListSeparators(GuiGraphicsExtractor g, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (AtlasTheme.isCurrentScreenSodium()) {
            return;
        }
        AbstractWidget self = (AbstractWidget) (Object) this;
        AtlasTheme.drawListSeparators(g, self.getX(), self.getY(), self.getBottom(), self.getWidth());
        ci.cancel();
    }

    @Inject(
            method = "extractSelection(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/components/AbstractSelectionList$Entry;I)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onExtractSelection(GuiGraphicsExtractor g, @Coerce LayoutElement entry, int outlineColor, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (AtlasTheme.isCurrentScreenSodium()) {
            return;
        }
        AbstractWidget self = (AbstractWidget) (Object) this;
        AtlasTheme.drawListSelection(g, entry.getX(), entry.getY(), entry.getWidth(), entry.getHeight(), self.isFocused());
        ci.cancel();
    }

    @Inject(
            method = "extractItem(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIFLnet/minecraft/client/gui/components/AbstractSelectionList$Entry;)V",
            at = @At("HEAD")
    )
    private void atlasmenu$onExtractItem(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick, @Coerce LayoutElement entry, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (AtlasTheme.isCurrentScreenSodium()) {
            return;
        }
        if (entry != null && mouseX >= entry.getX() && mouseX < entry.getX() + entry.getWidth()
                && mouseY >= entry.getY() && mouseY < entry.getY() + entry.getHeight()) {
            AtlasTheme.drawListHover(g, entry.getX(), entry.getY(), entry.getWidth(), entry.getHeight());
        }
    }
}
