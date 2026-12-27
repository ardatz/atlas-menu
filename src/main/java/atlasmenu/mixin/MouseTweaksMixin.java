package atlasmenu.mixin;

import atlasmenu.AtlasHud;
import atlasmenu.AtlasTweaks;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;

/**
 * Dragging and scrolling over slots: right drag drops one item in each slot, left drag gathers more of the held item,
 * shift drag moves every slot passed over, and the wheel moves single items between the two inventories.
 */
@Mixin(AbstractContainerScreen.class)
public abstract class MouseTweaksMixin {
    @Unique
    private static final int NONE = 0;
    @Unique
    private static final int PLACE = 1;
    @Unique
    private static final int GATHER = 2;
    @Unique
    private static final int MOVE = 3;

    @Shadow
    @Final
    protected AbstractContainerMenu menu;
    @Shadow
    protected boolean isQuickCrafting;
    @Shadow
    @Final
    protected Set<Slot> quickCraftSlots;

    @Shadow
    private Slot getHoveredSlot(double x, double y) {
        throw new AssertionError();
    }

    @Shadow
    protected abstract void slotClicked(Slot slot, int slotId, int button, ContainerInput input);

    @Unique
    private int atlasmenu$drag = NONE;
    @Unique
    private Slot atlasmenu$start;
    @Unique
    private Slot atlasmenu$last;
    /** Whether the drag has taken over from vanilla, which then must not see the release. */
    @Unique
    private boolean atlasmenu$taken;
    @Unique
    private double atlasmenu$wheel;

    @Unique
    private AbstractContainerScreen<?> atlasmenu$self() {
        return (AbstractContainerScreen<?>) (Object) this;
    }

    @Unique
    private void atlasmenu$click(Slot slot, int button, ContainerInput input) {
        slotClicked(slot, slot.index, button, input);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void atlasmenu$press(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        this.atlasmenu$drag = NONE;
        this.atlasmenu$taken = false;
        if (!AtlasHud.Option.MOUSE.on()) {
            return;
        }
        Slot slot = getHoveredSlot(event.x(), event.y());
        // a shift drag may begin between two slots, so it needs none under the mouse
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && event.hasShiftDown()) {
            this.atlasmenu$drag = MOVE;
            this.atlasmenu$start = slot;
            this.atlasmenu$last = slot;
            return;
        }
        if (slot == null || !AtlasTweaks.usable(atlasmenu$self(), slot)) {
            return;
        }
        ItemStack held = this.menu.getCarried();
        this.atlasmenu$start = slot;
        this.atlasmenu$last = slot;
        if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT && !held.isEmpty() && !event.hasShiftDown()
                && AtlasTweaks.takesOne(slot, held)) {
            atlasmenu$click(slot, 1, ContainerInput.PICKUP);
            this.atlasmenu$drag = PLACE;
            this.atlasmenu$taken = true;
            cir.setReturnValue(true);
        } else if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            if (!held.isEmpty() && slot.hasItem() && ItemStack.isSameItemSameComponents(held, slot.getItem())
                    && !AtlasTweaks.isBundle(held)) {
                // only once the mouse moves on: a plain click still puts the stack down
                this.atlasmenu$drag = GATHER;
            }
        }
    }

    @Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true)
    private void atlasmenu$dragged(MouseButtonEvent event, double dx, double dy, CallbackInfoReturnable<Boolean> cir) {
        if (this.atlasmenu$drag == NONE) {
            return;
        }
        Slot slot = getHoveredSlot(event.x(), event.y());
        if (slot != this.atlasmenu$last) {
            this.atlasmenu$last = slot;
            if (!this.atlasmenu$taken) {
                this.atlasmenu$taken = true;
                this.isQuickCrafting = false;
                this.quickCraftSlots.clear();
                // the slot the drag began on; shift on an empty hand was already moved by vanilla
                if (this.atlasmenu$start != null && !this.menu.getCarried().isEmpty()) {
                    atlasmenu$visit(this.atlasmenu$start);
                }
            }
            if (slot != null) {
                atlasmenu$visit(slot);
            }
        }
        if (this.atlasmenu$taken) {
            cir.setReturnValue(true);
        }
    }

    @Unique
    private void atlasmenu$visit(Slot slot) {
        if (!AtlasTweaks.usable(atlasmenu$self(), slot)) {
            return;
        }
        ItemStack held = this.menu.getCarried();
        if (this.atlasmenu$drag == PLACE) {
            if (!held.isEmpty() && AtlasTweaks.takesOne(slot, held)) {
                atlasmenu$click(slot, 1, ContainerInput.PICKUP);
            }
        } else if (this.atlasmenu$drag == MOVE) {
            if (slot.hasItem() && (held.isEmpty() || ItemStack.isSameItemSameComponents(held, slot.getItem()))) {
                atlasmenu$click(slot, 0, ContainerInput.QUICK_MOVE);
            }
        } else if (slot.hasItem() && ItemStack.isSameItemSameComponents(held, slot.getItem())
                && held.getCount() + slot.getItem().getCount() <= held.getMaxStackSize()) {
            if (!slot.mayPlace(held)) {
                // a result slot: one click takes it onto the stack in hand
                atlasmenu$click(slot, 0, ContainerInput.PICKUP);
            } else if (held.getCount() + slot.getItem().getCount() <= slot.getMaxStackSize(held)) {
                // put down on top, then pick the whole stack back up
                atlasmenu$click(slot, 0, ContainerInput.PICKUP);
                atlasmenu$click(slot, 0, ContainerInput.PICKUP);
            }
        }
    }

    @Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
    private void atlasmenu$release(MouseButtonEvent event, CallbackInfoReturnable<Boolean> cir) {
        boolean taken = this.atlasmenu$taken;
        this.atlasmenu$drag = NONE;
        this.atlasmenu$taken = false;
        if (taken) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
    private void atlasmenu$scrolled(double x, double y, double scrollX, double scrollY,
                                    CallbackInfoReturnable<Boolean> cir) {
        if (!AtlasHud.Option.MOUSE.on() || !this.menu.getCarried().isEmpty()) {
            return;
        }
        Slot slot = getHoveredSlot(x, y);
        if (slot == null || !slot.hasItem() || AtlasTweaks.isBundle(slot.getItem())
                || !AtlasTweaks.usable(atlasmenu$self(), slot)) {
            return;
        }
        // touchpads report fractions of a notch
        this.atlasmenu$wheel += scrollY;
        int notches = (int) this.atlasmenu$wheel;
        this.atlasmenu$wheel -= notches;
        for (int i = 0; i < Math.abs(notches) && slot.hasItem(); i++) {
            ItemStack item = slot.getItem();
            if (notches < 0) {
                // down: one item of this stack goes to the other side
                Slot to = AtlasTweaks.target(atlasmenu$self(), slot, item);
                if (to == null || !slot.mayPickup(net.minecraft.client.Minecraft.getInstance().player)
                        || !slot.mayPlace(item)) {
                    break;
                }
                atlasmenu$click(slot, 0, ContainerInput.PICKUP);
                atlasmenu$click(to, 1, ContainerInput.PICKUP);
                if (!this.menu.getCarried().isEmpty()) {
                    atlasmenu$click(slot, 0, ContainerInput.PICKUP);
                }
            } else {
                // up: one item comes over from the other side
                Slot from = AtlasTweaks.source(atlasmenu$self(), slot, item);
                if (from == null || !AtlasTweaks.takesOne(slot, item)) {
                    break;
                }
                atlasmenu$click(from, 0, ContainerInput.PICKUP);
                atlasmenu$click(slot, 1, ContainerInput.PICKUP);
                if (!this.menu.getCarried().isEmpty()) {
                    atlasmenu$click(from, 0, ContainerInput.PICKUP);
                }
            }
        }
        cir.setReturnValue(true);
    }
}
