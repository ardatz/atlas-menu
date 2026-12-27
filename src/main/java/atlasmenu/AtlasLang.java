package atlasmenu;

import net.minecraft.client.Minecraft;
import net.minecraft.locale.Language;

import java.util.Locale;

/** Atlas's own texts, keyed by their Turkish wording; the language files give each language's version. */
public final class AtlasLang {
    private AtlasLang() {
    }

    public static String t(String text) {
        return Language.getInstance().getOrDefault("atlasmenu.t." + text,
                text.startsWith("yon.") ? text.substring(4) : text);
    }

    /** Capitals by the rules of the game's language: Turkish has a dotted İ. */
    public static String upper(String text) {
        boolean turkish = "tr_tr".equals(Minecraft.getInstance().getLanguageManager().getSelected());
        return text.toUpperCase(turkish ? Locale.forLanguageTag("tr") : Locale.ROOT);
    }
}
