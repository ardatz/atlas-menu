package atlasmenu.mixin;

import atlasmenu.AtlasChest;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The search box and the sort and deposit buttons above a storage screen. */
@Mixin(AbstractContainerScreen.class)
public class ContainerToolsMixin {
    @Shadow
    protected int leftPos;

    @Shadow
    protected int topPos;

    @Unique
    private EditBox atlasmenu$search;

    @Inject(method = "init()V", at = @At("TAIL"))
    private void atlasmenu$tools(CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        AbstractContainerScreen<?> self = (AbstractContainerScreen<?>) (Object) this;
        String typed = this.atlasmenu$search == null ? "" : this.atlasmenu$search.getValue();
        this.atlasmenu$search = null;
        if (!AtlasChest.isStorage(self)) {
            return;
        }
        ScreenAccessor screen = (ScreenAccessor) self;
        int y = Math.max(2, this.topPos - 24); // clear of the frame, 5 px outside the panel
        EditBox search = new EditBox(Minecraft.getInstance().font, this.leftPos, y, 84, 16, Component.literal(atlasmenu.AtlasLang.t("Ara")));
        search.setHint(Component.literal(atlasmenu.AtlasLang.t("Ara...")));
        search.setValue(typed);
        this.atlasmenu$search = screen.atlasmenu$add(search);
        screen.atlasmenu$add(Button.builder(Component.literal(atlasmenu.AtlasLang.t("Sırala")), b -> AtlasChest.sort(self))
                .bounds(this.leftPos + 88, y, 42, 16).build());
        screen.atlasmenu$add(Button.builder(Component.literal(atlasmenu.AtlasLang.t("Boşalt")), b -> AtlasChest.deposit(self))
                .bounds(this.leftPos + 134, y, 42, 16).build());
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void atlasmenu$keys(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        // while typing, the inventory key is a letter and not "close"
        if (this.atlasmenu$search != null && this.atlasmenu$search.isFocused() && !event.isEscape()) {
            this.atlasmenu$search.keyPressed(event);
            cir.setReturnValue(true);
            return;
        }
        if (AtlasChest.SORT.matches(event) && AtlasChest.sort((AbstractContainerScreen<?>) (Object) this)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "extractSlot", at = @At("TAIL"))
    private void atlasmenu$searchDim(GuiGraphicsExtractor g, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        AtlasChest.dim(g, this.atlasmenu$search, slot);
    }
}
