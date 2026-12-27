package atlasmenu;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelResource;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

/**
 * The always-on compass in the top left corner. In the overworld it points home (the last bed slept in), in the nether at
 * the portal the player came through. The lock key pins the shown target so later beds or portals do not replace it.
 */
public final class AtlasCompass {
    public static final KeyMapping LOCK = new KeyMapping("key.atlasmenu.compass_lock", InputConstants.Type.KEYBOARD,
            InputConstants.KEY_B, KeyMapping.Category.MISC);

    private static final int CARD_W = 50;
    private static final int CARD_H = 66;
    private static final int TEAL = 0xFF49D0C0;
    private static final int ORANGE = 0xFFE39A55;
    private static final int TEXT = 0xFFEDE8F5;
    private static final int MUTED = 0xFFAFA5C6;

    private static final Properties DATA = new Properties();
    private static boolean loaded;
    private static ResourceKey<Level> lastDimension;
    private static int portalSearchTicks;
    private static boolean dead;
    private static int aliveTicks;
    public static final KeyMapping PLACES = new KeyMapping("key.atlasmenu.places", InputConstants.Type.KEYBOARD,
            InputConstants.KEY_N, KeyMapping.Category.MISC);

    private AtlasCompass() {
    }

    // ---- targets -----------------------------------------------------------------------------------------------------

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (mc.level == null || player == null) {
            lastDimension = null;
            portalSearchTicks = 0;
            return;
        }
        ResourceKey<Level> dimension = mc.level.dimension();
        if (lastDimension != null && lastDimension != dimension) {
            portalSearchTicks = dimension == Level.NETHER ? 200 : 0;
        }
        lastDimension = dimension;

        if (dimension == Level.OVERWORLD && player.isSleeping()) {
            player.getSleepingPos().ifPresent(bed -> remember(dimension, bed));
        }
        // the arrival position comes a few ticks after the new level; a portal block next to it tells a portal from a /tp
        if (portalSearchTicks > 0) {
            portalSearchTicks--;
            BlockPos feet = player.blockPosition();
            for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-2, -1, -2), feet.offset(2, 2, 2))) {
                if (mc.level.getBlockState(pos).is(Blocks.NETHER_PORTAL)) {
                    remember(dimension, feet);
                    portalSearchTicks = 0;
                    break;
                }
            }
        }
        forgetGone(mc, dimension);
        // the place of death gets its own compass until the player is back there
        if (player.isDeadOrDying()) {
            if (!dead) {
                dead = true;
                put(key(dimension, "death"), player.blockPosition());
            }
            aliveTicks = 0;
        } else {
            dead = false;
            aliveTicks++;
            int[] death = parse(DATA.getProperty(key(dimension, "death")));
            if (death != null && aliveTicks > 40
                    && player.distanceToSqr(death[0] + 0.5, death[1], death[2] + 0.5) < 25.0) {
                DATA.remove(key(dimension, "death"));
                save();
                player.sendOverlayMessage(Component.literal(atlasmenu.AtlasLang.t("Öldüğün yere ulaştın")));
            }
        }
        while (PLACES.consumeClick()) {
            mc.gui.setScreen(new AtlasPlacesScreen());
        }
        while (LOCK.consumeClick()) {
            toggleLock(player, dimension);
        }
    }

    /**
     * Drops a home or portal target whose bed or portal has been broken. It can only be told while the chunk is loaded,
     * so a target broken from far away disappears on the next visit.
     */
    private static void forgetGone(Minecraft mc, ResourceKey<Level> dimension) {
        boolean nether = dimension == Level.NETHER;
        if (!nether && dimension != Level.OVERWORLD) {
            return;
        }
        for (String kind : new String[]{"last", "pin"}) {
            String key = key(dimension, kind);
            int[] at = parse(DATA.getProperty(key));
            if (at == null || !mc.level.getChunkSource().hasChunk(at[0] >> 4, at[2] >> 4)) {
                continue;
            }
            BlockPos pos = new BlockPos(at[0], at[1], at[2]);
            boolean there = false;
            if (nether) {
                // the portal target is where the player arrived, so the portal blocks are around it
                for (BlockPos near : BlockPos.betweenClosed(pos.offset(-2, -1, -2), pos.offset(2, 2, 2))) {
                    there |= mc.level.getBlockState(near).is(Blocks.NETHER_PORTAL);
                }
            } else {
                there = mc.level.getBlockState(pos).getBlock() instanceof BedBlock;
            }
            if (!there) {
                DATA.remove(key);
                save();
            }
        }
    }

    // ---- saved places ------------------------------------------------------------------------------------------------

    private static void put(String key, BlockPos pos) {
        DATA.setProperty(key, pos.getX() + "," + pos.getY() + "," + pos.getZ());
        save();
    }

    private static ResourceKey<Level> here() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? Level.OVERWORLD : mc.level.dimension();
    }

    public static List<String> places() {
        String prefix = key(here(), "place.");
        return DATA.stringPropertyNames().stream().filter(k -> k.startsWith(prefix))
                .map(k -> k.substring(prefix.length())).sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }

    public static void savePlace(String name) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            String clean = name.isBlank() ? atlasmenu.AtlasLang.t("Yer ") + (places().size() + 1) : name.trim();
            put(key(here(), "place." + clean), player.blockPosition());
        }
    }

    public static void deletePlace(String name) {
        DATA.remove(key(here(), "place." + name));
        if (name.equals(selectedPlace())) {
            DATA.remove(key(here(), "selected"));
        }
        save();
    }

    public static void selectPlace(String name) {
        if (name == null) {
            DATA.remove(key(here(), "selected"));
        } else {
            DATA.setProperty(key(here(), "selected"), name);
        }
        save();
    }

    public static String selectedPlace() {
        return DATA.getProperty(key(here(), "selected"));
    }

    public static int placeDistance(String name) {
        LocalPlayer player = Minecraft.getInstance().player;
        int[] p = parse(DATA.getProperty(key(here(), "place." + name)));
        if (player == null || p == null) {
            return 0;
        }
        return (int) Math.round(Math.hypot(p[0] + 0.5 - player.getX(), p[2] + 0.5 - player.getZ()));
    }

    /**
     * A right click on a bed in the overworld sets the respawn point even when sleeping is refused (daytime, monsters), so
     * it counts as home. Sneaking with something in hand places a block against the bed instead.
     */
    public static void usedBlock(LocalPlayer player, BlockPos pos) {
        Level level = player.level();
        boolean placing = player.isSecondaryUseActive()
                && !(player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty());
        Block block = level.getBlockState(pos).getBlock();
        AtlasPalette.usedBlock(level.getBlockState(pos));
        if (!player.isSpectator() && !placing && (block instanceof ChestBlock || block instanceof BarrelBlock
                || block instanceof ShulkerBoxBlock || block instanceof EnderChestBlock)) {
            AtlasChest.storageClicked();
        }
        if (level.dimension() == Level.OVERWORLD && !player.isSpectator() && !placing
                && level.getBlockState(pos).getBlock() instanceof BedBlock) {
            remember(Level.OVERWORLD, pos);
        }
    }

    private static void toggleLock(LocalPlayer player, ResourceKey<Level> dimension) {
        String pin = key(dimension, "pin");
        String message;
        if (DATA.remove(pin) != null) {
            message = atlasmenu.AtlasLang.t("Pusula kilidi açıldı");
        } else {
            String last = DATA.getProperty(key(dimension, "last"));
            if (last == null) {
                message = atlasmenu.AtlasLang.t("Kilitlenecek hedef yok");
            } else {
                DATA.setProperty(pin, last);
                message = atlasmenu.AtlasLang.t("Pusula kilitlendi");
            }
        }
        save();
        player.sendOverlayMessage(Component.literal(message));
    }

    private static void remember(ResourceKey<Level> dimension, BlockPos pos) {
        load();
        String value = pos.getX() + "," + pos.getY() + "," + pos.getZ();
        if (!value.equals(DATA.setProperty(key(dimension, "last"), value))) {
            save();
        }
    }

    /** Targets are kept per server or singleplayer world, per dimension. */
    private static String key(ResourceKey<Level> dimension, String kind) {
        load();
        Minecraft mc = Minecraft.getInstance();
        String world = "?";
        if (mc.getSingleplayerServer() != null) {
            world = "sp:" + mc.getSingleplayerServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName();
        } else if (mc.getCurrentServer() != null) {
            world = "mp:" + mc.getCurrentServer().ip;
        }
        return world + "|" + dimension.identifier() + "|" + kind;
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("atlasmenu-compass.properties");
    }

    private static void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        try (Reader r = Files.newBufferedReader(file())) {
            DATA.load(r);
        } catch (Exception ignored) {
            // nothing saved yet
        }
    }

    private static void save() {
        try (Writer w = Files.newBufferedWriter(file())) {
            DATA.store(w, "Atlas compass targets");
        } catch (Exception e) {
            System.err.println("[atlasmenu] compass not saved: " + e);
        }
    }

    // ---- drawing -----------------------------------------------------------------------------------------------------

    public static void draw(GuiGraphicsExtractor g, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.debugEntries.isOverlayVisible()) {
            return;
        }
        ResourceKey<Level> dimension = mc.level.dimension();
        boolean nether = dimension == Level.NETHER;
        float yaw = player.getViewYRot(partialTick);
        int x = 4;
        int y = 4;
        boolean compass = AtlasHud.Option.COMPASS.on();
        String selected = DATA.getProperty(key(dimension, "selected"));
        String place = selected == null ? null : DATA.getProperty(key(dimension, "place." + selected));
        // the end has no home or portal, only saved places
        if (compass && (nether || dimension == Level.OVERWORLD || place != null)) {
            String pinned = DATA.getProperty(key(dimension, "pin"));
            String value = place != null ? place : pinned != null ? pinned : DATA.getProperty(key(dimension, "last"));
            int accent = place != null ? TEAL : nether ? 0xFFB77BE8 : ORANGE;
            String name = place != null ? selected : nether ? atlasmenu.AtlasLang.t("Portal") : atlasmenu.AtlasLang.t("Ev");
            String empty = nether ? atlasmenu.AtlasLang.t("Portal yok") : atlasmenu.AtlasLang.t("Yatakta uyu");
            card(g, player, x, y, yaw, parse(value), name, empty, accent, place == null && pinned != null);
            y += CARD_H + 3;
        }
        if (AtlasHud.Option.INFO.on()) {
            y += info(g, x, y) + 3;
        }
        int[] death = parse(DATA.getProperty(key(dimension, "death")));
        if (compass && death != null) {
            card(g, player, x, y, yaw, death, atlasmenu.AtlasLang.t("Ölüm"), "", 0xFFE8566B, false);
        }
    }

    private static void card(GuiGraphicsExtractor g, LocalPlayer player, int x, int y, float yaw, int[] target,
                             String name, String empty, int accent, boolean locked) {
        int cx = x + CARD_W / 2;
        int cy = y + 26;
        AtlasTheme.fillRoundedRect(g, x, y, CARD_W, CARD_H, 7, 0xD016132B);
        AtlasTheme.drawRoundedStroke(g, x, y, CARD_W, CARD_H, 7, accent == 0xFFE8566B ? accent : locked ? ORANGE : 0xB06B5994);
        AtlasTheme.fillCircle(g, cx, cy, 21, 0xC04A3D6B);
        AtlasTheme.fillCircle(g, cx, cy, 20, 0xF0141126);
        Font font = Minecraft.getInstance().font;
        // the cardinal letters turn with the view; up is where the player looks
        String[] letters = {AtlasLang.t("yon.G"), AtlasLang.t("yon.B"), AtlasLang.t("yon.K"), AtlasLang.t("yon.D")}; // yaw 0 = south, 90 = west
        for (int i = 0; i < 4; i++) {
            double a = Math.toRadians(i * 90.0 - yaw);
            int lx = cx + (int) Math.round(Math.sin(a) * 15.0);
            int ly = cy - (int) Math.round(Math.cos(a) * 15.0);
            small(g, font, letters[i], lx, ly - 3, i == 2 ? TEAL : MUTED);
        }
        String line;
        if (target == null) {
            line = empty;
        } else {
            double dx = target[0] + 0.5 - player.getX();
            double dz = target[2] + 0.5 - player.getZ();
            int distance = (int) Math.round(Math.sqrt(dx * dx + dz * dz));
            String far = distance >= 10000 ? distance / 1000 + "km" : distance + "m";
            line = name + " " + far;
            if (font.width(line) * 0.7f > CARD_W - 4) {
                line = far;
                small(g, font, AtlasCustomScreen.trimToWidth(font, name, (int) ((CARD_W - 4) / 0.7f)), cx, y + 47, accent);
            }
            if (distance <= 2) {
                AtlasTheme.fillCircle(g, cx, cy, 4, accent);
            } else {
                double bearing = Math.toDegrees(Math.atan2(-dx, dz));
                needle(g, cx, cy, (float) Math.toRadians(bearing - yaw), accent);
            }
        }
        small(g, font, line, cx, y + 55, TEXT);
        if (locked) {
            // padlock
            g.fill(x + CARD_W - 8, y + 3, x + CARD_W - 5, y + 4, ORANGE);
            g.fill(x + CARD_W - 9, y + 4, x + CARD_W - 8, y + 6, ORANGE);
            g.fill(x + CARD_W - 5, y + 4, x + CARD_W - 4, y + 6, ORANGE);
            g.fill(x + CARD_W - 10, y + 6, x + CARD_W - 3, y + 10, ORANGE);
        }
    }

    /** Coordinates, the clock and the time left until night or morning. Returns the panel's height. */
    private static int info(GuiGraphicsExtractor g, int x, int y) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        BlockPos pos = player.blockPosition();
        long time = Math.floorMod(mc.level.getOverworldClockTime(), 24000L);
        int minutes = (int) ((time + 6000L) % 24000L * 60L / 1000L);
        boolean night = time >= 13000L && time < 23000L;
        long ticks = night ? 23000L - time : Math.floorMod(13000L - time, 24000L);
        long seconds = ticks / 20L;
        String[] lines = {
                pos.getX() + " " + pos.getY() + " " + pos.getZ(),
                String.format("%02d:%02d", minutes / 60, minutes % 60),
                (night ? atlasmenu.AtlasLang.t("Sabaha ") : atlasmenu.AtlasLang.t("Geceye ")) + seconds / 60 + ":" + String.format("%02d", seconds % 60)
        };
        Font font = mc.font;
        int w = CARD_W;
        for (String line : lines) {
            w = Math.max(w, (int) Math.ceil(font.width(line) * 0.7f) + 8);
        }
        AtlasTheme.fillRoundedRect(g, x, y, w, 28, 5, 0xD016132B);
        AtlasTheme.drawRoundedStroke(g, x, y, w, 28, 5, 0xB06B5994);
        small(g, font, lines[0], x + w / 2, y + 3, TEXT);
        small(g, font, lines[1], x + w / 2, y + 11, night ? 0xFFB9A8FF : 0xFFFFE27A);
        small(g, font, lines[2], x + w / 2, y + 19, MUTED);
        return 28;
    }

    /** An arrow from the centre, turned clockwise from "up" by {@code angle}. */
    private static void needle(GuiGraphicsExtractor g, int cx, int cy, float angle, int color) {
        g.pose().pushMatrix();
        g.pose().translate(cx, cy);
        g.pose().rotate(angle);
        for (int row = 0; row < 9; row++) {
            int half = (row + 2) / 2;
            g.fill(-half, -11 + row, half, -10 + row, color);
        }
        g.fill(-1, -2, 1, 7, 0xFF6B5994);
        g.pose().popMatrix();
        AtlasTheme.fillCircle(g, cx, cy, 2, TEXT);
    }

    private static int[] parse(String value) {
        if (value == null) {
            return null;
        }
        try {
            String[] p = value.split(",");
            return new int[]{Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2])};
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Small text centred on {@code cx}. */
    private static void small(GuiGraphicsExtractor g, Font font, String text, int cx, int y, int color) {
        g.pose().pushMatrix();
        g.pose().translate(cx - font.width(text) * 0.35f, y);
        g.pose().scale(0.7f, 0.7f);
        g.text(font, text, 0, 0, color, true);
        g.pose().popMatrix();
    }
}
