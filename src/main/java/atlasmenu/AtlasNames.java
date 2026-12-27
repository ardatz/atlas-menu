package atlasmenu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.locale.Language;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Searching in two languages: the name shown in the game's language also finds the thing by its name in the other one
 * (English and Turkish), so "wood" and "odun" both work whichever language the game is in.
 */
public final class AtlasNames {
    private static Language built;
    private static Map<String, Set<String>> alternatives = Map.of();

    private AtlasNames() {
    }

    /** Lower case without Turkish accents, so "kilic" finds "Kılıç". */
    public static String fold(String s) {
        String lower = s.replace('İ', 'i').toLowerCase(Locale.ROOT);
        StringBuilder out = new StringBuilder(lower.length());
        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            int at = "çğıöşüâî".indexOf(c);
            out.append(at < 0 ? c : "cgiosuai".charAt(at));
        }
        return out.toString();
    }

    /** The active languages changed: rebuild on the next search. */
    public static synchronized void reset() {
        built = null;
    }

    private static synchronized Map<String, Set<String>> map() {
        Language current = Language.getInstance();
        if (current == built) {
            return alternatives;
        }
        Minecraft mc = Minecraft.getInstance();
        String selected = mc.getLanguageManager().getSelected();
        Map<String, Set<String>> map = new HashMap<>();
        for (String code : AtlasLanguages.active()) {
            if (code.equals(selected)) {
                continue;
            }
            ClientLanguage other = ClientLanguage.loadFrom(mc.getResourceManager(), List.of(code), false);
            // only the keys that name something searchable
            for (String key : current instanceof ClientLanguage c ? keys(c) : Set.<String>of()) {
                if (key.startsWith("item.") || key.startsWith("block.") || key.startsWith("entity.")
                        || key.startsWith("enchantment.") || key.startsWith("effect.") || key.startsWith("key.")
                        || key.startsWith("options.") || key.startsWith("controls.")) {
                    if (other.has(key)) {
                        String name = current.getOrDefault(key);
                        String alt = other.getOrDefault(key, name);
                        if (!alt.equals(name) && alt.indexOf('%') < 0) {
                            map.computeIfAbsent(fold(name), k -> new LinkedHashSet<>()).add(alt);
                        }
                    }
                }
            }
        }
        alternatives = map;
        built = current;
        return map;
    }

    private static Set<String> keys(ClientLanguage language) {
        return ((atlasmenu.mixin.ClientLanguageAccessor) language).atlasmenu$storage().keySet();
    }

    /** Extra words that should find {@code shown}: its other-language names, plus accent-free spellings. */
    public static List<String> extra(String shown) {
        List<String> out = new ArrayList<>(2);
        String folded = fold(shown);
        if (!folded.equals(shown.toLowerCase(Locale.ROOT))) {
            out.add(folded);
        }
        for (String alt : map().getOrDefault(folded, Set.of())) {
            out.add(alt);
            String plain = fold(alt);
            if (!plain.equals(alt.toLowerCase(Locale.ROOT))) {
                out.add(plain);
            }
        }
        return out;
    }

    /** Whether the typed text finds this label, in either language. */
    public static boolean matches(String label, String query) {
        String wanted = fold(query.trim());
        if (wanted.isEmpty() || fold(label).contains(wanted)) {
            return true;
        }
        int colon = label.indexOf(": ");
        for (String alt : extra(colon < 0 ? label : label.substring(0, colon))) {
            if (fold(alt).contains(wanted)) {
                return true;
            }
        }
        return false;
    }
}
