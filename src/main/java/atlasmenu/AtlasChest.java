package atlasmenu;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Sorting, depositing and searching in storage screens.
 *
 * <p>Server plugins build shops and menus out of chest screens, where a click buys or runs something. The tools are
 * therefore only offered when the screen follows a right click on a real storage block.
 */
public final class AtlasChest {
    public static final KeyMapping SORT = new KeyMapping("key.atlasmenu.sort", InputConstants.Type.KEYBOARD,
            InputConstants.KEY_Z, KeyMapping.Category.INVENTORY);

    private static long storageClickedAt;
    private static int storageMenuId = -1;

    private AtlasChest() {
    }

    public static void storageClicked() {
        storageClickedAt = System.currentTimeMillis();
    }

    /** Whether this screen is a chest, barrel or shulker box the player opened by hand. */
    public static boolean isStorage(AbstractContainerScreen<?> screen) {
        if (!(screen instanceof ContainerScreen || screen instanceof ShulkerBoxScreen)) {
            return false;
        }
        int id = screen.getMenu().containerId;
        if (System.currentTimeMillis() - storageClickedAt < 2000L) {
            storageClickedAt = 0L;
            storageMenuId = id;
        }
        return id == storageMenuId;
    }

    /** Sorts the chest, or the main inventory in the survival inventory screen. */
    public static boolean sort(AbstractContainerScreen<?> screen) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.isSpectator()) {
            return false;
        }
        AbstractContainerMenu menu = screen.getMenu();
        boolean own = screen instanceof InventoryScreen;
        if (!own && !isStorage(screen)) {
            return false;
        }
        if (!menu.getCarried().isEmpty()) {
            return true;
        }
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < menu.slots.size(); i++) {
            Slot slot = menu.slots.get(i);
            boolean inInventory = slot.container instanceof Inventory;
            boolean wanted = own ? inInventory && slot.getContainerSlot() >= 9 && slot.getContainerSlot() < 36 : !inInventory;
            // clicking a stack onto a bundle puts it inside: bundles stay where they are
            if (wanted && slot.mayPickup(player) && !slot.getItem().has(DataComponents.BUNDLE_CONTENTS)) {
                slots.add(i);
            }
        }
        merge(menu, player, slots);
        Comparator<ItemStack> order = Comparator.<ItemStack, Boolean>comparing(ItemStack::isEmpty)
                .thenComparing(s -> BuiltInRegistries.ITEM.getKey(s.getItem()).toString())
                .thenComparing(s -> s.getHoverName().getString())
                .thenComparing(s -> -s.getCount());
        for (int k = 0; k < slots.size(); k++) {
            int best = k;
            for (int j = k + 1; j < slots.size(); j++) {
                if (order.compare(item(menu, slots.get(j)), item(menu, slots.get(best))) < 0) {
                    best = j;
                }
            }
            if (best != k && order.compare(item(menu, slots.get(best)), item(menu, slots.get(k))) != 0) {
                click(menu, player, slots.get(best));
                click(menu, player, slots.get(k));
                if (!menu.getCarried().isEmpty()) {
                    click(menu, player, slots.get(best));
                }
            }
        }
        return true;
    }

    private static void merge(AbstractContainerMenu menu, LocalPlayer player, List<Integer> slots) {
        for (int a = 0; a < slots.size(); a++) {
            for (int b = a + 1; b < slots.size(); b++) {
                ItemStack first = item(menu, slots.get(a));
                if (first.isEmpty() || first.getCount() >= first.getMaxStackSize()) {
                    break;
                }
                if (ItemStack.isSameItemSameComponents(first, item(menu, slots.get(b)))) {
                    click(menu, player, slots.get(b));
                    click(menu, player, slots.get(a));
                    if (!menu.getCarried().isEmpty()) {
                        click(menu, player, slots.get(b));
                    }
                }
            }
        }
    }

    /** Shift-clicks the main inventory (not the hotbar) into the chest. */
    public static void deposit(AbstractContainerScreen<?> screen) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.gameMode == null || mc.player.isSpectator() || !isStorage(screen)) {
            return;
        }
        AbstractContainerMenu menu = screen.getMenu();
        for (int i = 0; i < menu.slots.size(); i++) {
            Slot slot = menu.slots.get(i);
            if (slot.container instanceof Inventory && slot.getContainerSlot() >= 9 && slot.getContainerSlot() < 36
                    && slot.hasItem()) {
                mc.gameMode.handleContainerInput(menu.containerId, i, 0, ContainerInput.QUICK_MOVE, mc.player);
            }
        }
    }

    /** Darkens the slots that do not match what is typed in the search box. */
    public static void dim(GuiGraphicsExtractor g, EditBox search, Slot slot) {
        if (search == null || search.getValue().isBlank() || !slot.isActive()) {
            return;
        }
        String query = fold(search.getValue().trim());
        ItemStack stack = slot.getItem();
        boolean match = !stack.isEmpty() && (fold(stack.getHoverName().getString()).contains(query)
                || BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().replace('_', ' ').contains(query));
        if (match) {
            g.outline(slot.x - 1, slot.y - 1, 18, 18, 0xFFE39A55);
        } else {
            g.fill(slot.x - 1, slot.y - 1, slot.x + 17, slot.y + 17, 0xC0100E1E);
        }
    }

    private static String fold(String s) {
        return s.toLowerCase(Locale.ROOT).replace('ı', 'i').replace("̇", "");
    }

    private static ItemStack item(AbstractContainerMenu menu, int index) {
        return menu.slots.get(index).getItem();
    }

    private static void click(AbstractContainerMenu menu, LocalPlayer player, int index) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gameMode != null) {
            mc.gameMode.handleContainerInput(menu.containerId, index, 0, ContainerInput.PICKUP, player);
        }
    }
}
