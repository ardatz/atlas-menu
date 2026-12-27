package atlasmenu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Which slots the mouse tweaks may touch, and where the wheel sends an item. */
public final class AtlasTweaks {
    private AtlasTweaks() {
    }

    /** The creative item list makes and destroys items when clicked, so only the player's own slots count there. */
    public static boolean usable(AbstractContainerScreen<?> screen, Slot slot) {
        return slot.isActive() && (!(screen instanceof CreativeModeInventoryScreen) || slot.container instanceof Inventory);
    }

    /** Bundles take clicks and the wheel for themselves. */
    public static boolean isBundle(ItemStack stack) {
        return stack.has(DataComponents.BUNDLE_CONTENTS);
    }

    public static boolean takesOne(Slot slot, ItemStack item) {
        if (isBundle(item) || !slot.mayPlace(item)) {
            return false;
        }
        ItemStack there = slot.getItem();
        return there.isEmpty() || ItemStack.isSameItemSameComponents(there, item)
                && there.getCount() < slot.getMaxStackSize(item);
    }

    /**
     * The two sides of a screen: a container and the player, or in the player's own inventory the hotbar and the rest.
     * Armour and offhand slots, and the own inventory's crafting grid, are on neither.
     */
    private static int side(AbstractContainerScreen<?> screen, Slot slot) {
        boolean own = screen instanceof InventoryScreen || screen instanceof CreativeModeInventoryScreen;
        if (!(slot.container instanceof Inventory)) {
            return own ? -1 : 1;
        }
        int index = slot.getContainerSlot();
        if (index >= Inventory.INVENTORY_SIZE) {
            return -1;
        }
        return !own ? 0 : Inventory.isHotbarSlot(index) ? 2 : 3;
    }

    private static boolean across(int from, int to) {
        return from == 0 && to == 1 || from == 1 && to == 0 || from == 2 && to == 3 || from == 3 && to == 2;
    }

    /** Where one item scrolled out of the slot lands: onto a stack of its kind first, else the first empty slot. */
    public static Slot target(AbstractContainerScreen<?> screen, Slot slot, ItemStack item) {
        int side = side(screen, slot);
        Slot empty = null;
        for (Slot s : screen.getMenu().slots) {
            if (s != slot && usable(screen, s) && across(side, side(screen, s)) && takesOne(s, item)) {
                if (s.hasItem()) {
                    return s;
                }
                if (empty == null) {
                    empty = s;
                }
            }
        }
        return empty;
    }

    /** The stack on the other side one item is scrolled in from, taken from the far end. */
    public static Slot source(AbstractContainerScreen<?> screen, Slot slot, ItemStack item) {
        int side = side(screen, slot);
        var slots = screen.getMenu().slots;
        for (int i = slots.size() - 1; i >= 0; i--) {
            Slot s = slots.get(i);
            if (s != slot && usable(screen, s) && across(side, side(screen, s)) && s.hasItem()
                    && ItemStack.isSameItemSameComponents(s.getItem(), item)
                    && s.mayPickup(Minecraft.getInstance().player) && s.mayPlace(item)) {
                return s;
            }
        }
        return null;
    }
}
