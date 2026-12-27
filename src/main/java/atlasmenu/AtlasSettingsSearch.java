package atlasmenu;

import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** The search box of the controls and key bind screens: hides the rows that do not match. */
public final class AtlasSettingsSearch {
    private AtlasSettingsSearch() {
    }

    /** Text of everything an entry shows or is about. */
    public interface Searchable {
        String atlasmenu$searchText();
    }

    public static EditBox box(Font font, int screenW, AbstractSelectionList<?> list) {
        int panelW = Math.min(screenW - 8, 376);
        EditBox box = new EditBox(font, (screenW + panelW) / 2 - 150, 8, 140, 16,
                Component.translatable("atlasmenu.search.settings"));
        box.setHint(Component.translatable("atlasmenu.search.settings"));
        filtering(box, list);
        return box;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void filtering(EditBox box, AbstractSelectionList<?> list) {
        List<Object> all = new ArrayList<>(list.children());
        box.setResponder(query -> {
            List<Object> shown = new ArrayList<>();
            Object header = null;
            for (Object entry : all) {
                if (isHeader(entry)) {
                    header = entry;
                } else if (query.isBlank() || text(entry).lines().anyMatch(line -> AtlasNames.matches(line, query))) {
                    if (header != null) {
                        shown.add(header);
                        header = null;
                    }
                    shown.add(entry);
                }
            }
            ((AbstractSelectionList) list).replaceEntries(shown);
            list.setScrollAmount(0.0);
        });
    }

    private static boolean isHeader(Object entry) {
        String name = entry.getClass().getSimpleName();
        return name.equals("HeaderEntry") || name.equals("CategoryEntry");
    }

    private static String text(Object entry) {
        if (entry instanceof Searchable s) {
            return s.atlasmenu$searchText();
        }
        StringBuilder out = new StringBuilder();
        if (entry instanceof ContainerEventHandler container) {
            for (GuiEventListener child : container.children()) {
                if (child instanceof AbstractWidget w) {
                    String label = w.getMessage().getString();
                    int colon = label.indexOf(": ");
                    out.append(colon < 0 ? label : label.substring(0, colon)).append('\n');
                }
            }
        }
        // each row holds up to two settings; match them one by one
        return out.toString();
    }
}
