package atlasmenu;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModOrigin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.AlertScreen;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Asks on the main menu whether to take a newer release; nothing is downloaded without a yes. Off with
 * {@code -Datlas.update=false}, and whenever the mod is not a jar in the mods folder.
 */
public final class AtlasUpdatePrompt {
    private AtlasUpdatePrompt() {
    }

    private static final AtlasUpdate CORE = new AtlasUpdate("ardatz/atlas-menu", "atlas-menu-[0-9][0-9.]*\\.jar");
    private static boolean started;
    private static boolean asked;
    private static volatile AtlasUpdate.Release found;
    private static Path jar;

    /** Every client tick. */
    public static void tick() {
        if (!started) {
            started = true;
            check();
        }
        AtlasUpdate.Release release = found;
        if (release == null || asked) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Screen menu = mc.gui.screen();
        if (!(menu instanceof TitleScreen || menu != null && menu.getClass().getName().equals("atlasmenu.AtlasScreen"))) {
            return;
        }
        asked = true;
        mc.gui.setScreen(new ConfirmScreen(yes -> {
            if (yes) {
                install(release, menu);
            } else {
                mc.gui.setScreen(menu);
            }
        }, Component.literal("Atlas Menu"), Component.literal(String.format(AtlasLang.t("Yeni sürüm var: %s. Güncellensin mi?"), release.version())), Component.literal(AtlasLang.t("Güncelle")), Component.literal(AtlasLang.t("Sonra"))));
    }

    private static void check() {
        if ("false".equals(System.getProperty("atlas.update"))) {
            return;
        }
        ModContainer mod = FabricLoader.getInstance().getModContainer("atlasmenu").orElse(null);
        if (mod == null || mod.getOrigin().getKind() != ModOrigin.Kind.PATH || mod.getOrigin().getPaths().size() != 1) {
            return;
        }
        jar = mod.getOrigin().getPaths().getFirst().toAbsolutePath().normalize();
        Path mods = FabricLoader.getInstance().getGameDir().resolve("mods").toAbsolutePath().normalize();
        if (!Files.isRegularFile(jar) || !jar.toString().endsWith(".jar") || !mods.equals(jar.getParent())) {
            return;
        }
        String current = mod.getMetadata().getVersion().getFriendlyString();
        Thread.ofPlatform().daemon().name("atlasmenu-update-check").start(() -> {
            try {
                found = CORE.newer(current);
            } catch (Exception e) {
                System.out.println("[atlasmenu] no update check: " + e);
            }
        });
    }

    private static void install(AtlasUpdate.Release release, Screen menu) {
        Minecraft mc = Minecraft.getInstance();
        Runnable back = () -> mc.gui.setScreen(menu);
        mc.gui.setScreen(new AlertScreen(back, Component.literal("Atlas Menu"), Component.literal(AtlasLang.t("İndiriliyor..."))));
        Path folder = FabricLoader.getInstance().getGameDir().resolve("atlas-update").resolve("atlasmenu");
        Thread.ofPlatform().daemon().name("atlasmenu-update-download").start(() -> {
            Component result;
            try {
                Path staged = CORE.download(release, folder);
                AtlasUpdate.installOnExit(jar, staged, jar.resolveSibling(release.file()));
                result = Component.literal(AtlasLang.t("İndirildi. Oyunu kapatınca kurulacak."));
            } catch (Exception e) {
                System.out.println("[atlasmenu] update failed: " + e);
                result = Component.literal(AtlasLang.t("Güncelleme indirilemedi. Daha sonra yeniden sorulacak."));
            }
            Component text = result;
            mc.execute(() -> mc.gui.setScreen(new AlertScreen(back, Component.literal("Atlas Menu"), text)));
        });
    }
}
