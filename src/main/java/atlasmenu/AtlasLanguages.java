package atlasmenu;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;

/**
 * The active languages: the first is the one the game shows, all of them find things in a search. English is always
 * among them, as Minecraft falls back to it anyway.
 */
public final class AtlasLanguages {
    public static final String ENGLISH = "en_us";
    private static List<String> saved;

    private AtlasLanguages() {
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("atlasmenu-languages.properties");
    }

    public static synchronized List<String> active() {
        if (saved == null) {
            Properties p = new Properties();
            try (Reader r = Files.newBufferedReader(file())) {
                p.load(r);
            } catch (Exception ignored) {
                // none saved yet: Turkish and English both search
            }
            saved = List.of(p.getProperty("active", "tr_tr,en_us").split(","));
        }
        Set<String> out = new LinkedHashSet<>();
        out.add(Minecraft.getInstance().getLanguageManager().getSelected());
        out.addAll(saved);
        out.add(ENGLISH);
        out.remove("");
        return new ArrayList<>(out);
    }

    public static synchronized void save(List<String> codes) {
        saved = List.copyOf(codes);
        Properties p = new Properties();
        p.setProperty("active", String.join(",", codes));
        try (Writer w = Files.newBufferedWriter(file())) {
            p.store(w, "Atlas Menu active languages, the shown one first");
        } catch (Exception e) {
            System.err.println("[atlasmenu] languages not saved: " + e);
        }
    }
}
