package atlasmenu;

import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.awt.Color;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * The menu colour. The whole UI is written in the Night Atlas palette (plum panels, teal and orange accents); this remaps
 * those colour families where the GUI draws, so every menu and HUD element follows without knowing about themes.
 */
public final class AtlasPalette {
    public enum Mode { DEFAULT, CUSTOM, DYNAMIC, RAINBOW }

    private static final Int2IntOpenHashMap CACHE = new Int2IntOpenHashMap();
    /** While above zero, colours are drawn as written (skies, colour swatches, material colours). */
    private static int raw;

    private static Mode mode = Mode.DEFAULT;
    private static int custom = 0x2F8FE0;
    private static boolean loaded;

    // the colour being applied; strength fades between the built-in palette (0) and the target (1)
    private static float hue;
    private static float sat = 0.65f;
    private static float val = 0.82f;
    private static float strength;
    private static float rainbow;
    private static long lastUpdate;

    private static Screen seenScreen;
    private static int screenColor = -1;
    private static int blockColor = -1;
    private static long blockUsedAt;

    private AtlasPalette() {
    }

    public static Mode mode() {
        load();
        return mode;
    }

    public static int custom() {
        load();
        return custom;
    }

    public static void setMode(Mode m) {
        load();
        mode = m;
        save();
    }

    /** Picks a colour; it applies at once. */
    public static void setCustom(int rgb) {
        load();
        custom = rgb & 0xFFFFFF;
        mode = Mode.CUSTOM;
        float[] c = hsb(custom);
        hue = c[0];
        sat = c[1];
        val = c[2];
        strength = 1.0f;
        CACHE.clear();
        save();
    }

    public static void beginRaw() {
        raw++;
    }

    public static void endRaw() {
        raw--;
    }

    /** Remembers the clicked block, for the dynamic colour of the screen it opens. */
    public static void usedBlock(BlockState state) {
        int color;
        if (state.getBlock() instanceof ShulkerBoxBlock shulker) {
            color = shulker.getColor() == null ? 0x9A6FB0 : shulker.getColor().getTextureDiffuseColor() & 0xFFFFFF;
        } else if (state.is(Blocks.ENDER_CHEST)) {
            color = 0x2FAE9A;
        } else if (state.is(Blocks.CHEST)) {
            color = 0xC08A40;
        } else if (state.is(Blocks.TRAPPED_CHEST)) {
            color = 0xC8504A;
        } else if (state.is(Blocks.BARREL)) {
            color = 0x9C7442;
        } else if (state.is(Blocks.HOPPER)) {
            color = 0x8C93A3;
        } else if (state.is(Blocks.FURNACE) || state.is(Blocks.BLAST_FURNACE) || state.is(Blocks.SMOKER)) {
            color = 0xE0803C;
        } else if (state.is(Blocks.ENCHANTING_TABLE)) {
            color = 0xB04AD0;
        } else if (state.is(Blocks.BREWING_STAND)) {
            color = 0xD8A838;
        } else if (state.is(Blocks.CRAFTING_TABLE)) {
            color = 0xB07A40;
        } else {
            int map = state.getBlock().defaultMapColor().col;
            color = map == 0 ? -1 : map;
        }
        blockColor = color;
        blockUsedAt = System.currentTimeMillis();
    }

    public static int map(int argb) {
        if (raw > 0 || (argb >>> 24) == 0) {
            return argb;
        }
        update();
        if (mode != Mode.RAINBOW && strength <= 0.0f) {
            return argb;
        }
        int cached = CACHE.getOrDefault(argb, -2);
        if (cached != -2) {
            return cached;
        }
        int out = transform(argb);
        CACHE.put(argb, out);
        return out;
    }

    private static int transform(int argb) {
        int alpha = argb & 0xFF000000;
        float[] c = hsb(argb);
        float h = c[0] * 360.0f;
        float s = c[1];
        float v = c[2];
        if (mode == Mode.RAINBOW) {
            return s > 0.08f ? alpha | (Color.HSBtoRGB(c[0] + rainbow, s, v) & 0xFFFFFF) : argb;
        }
        float ns;
        float nv;
        if (h >= 215.0f && h <= 300.0f && s > 0.08f) {
            // panels, borders and muted text: take the hue, keep the depth
            ns = Math.min(1.0f, s * sat / 0.65f);
            nv = v < 0.75f ? Math.min(1.0f, v * (0.7f + 0.6f * val)) : v;
        } else if (h >= 160.0f && h <= 190.0f && s > 0.3f) {
            // main accent: the picked colour itself
            ns = Math.min(1.0f, sat * s / 0.65f);
            nv = Math.min(1.0f, v * val / 0.82f);
        } else if (h >= 24.0f && h <= 34.0f && s > 0.45f) {
            // second accent: a lighter shade of it
            ns = Math.min(1.0f, sat * 0.6f * s / 0.72f);
            nv = Math.min(1.0f, v * Math.max(0.7f, val) / 0.82f * 1.15f);
        } else {
            return argb;
        }
        int themed = Color.HSBtoRGB(hue, ns, nv);
        return alpha | mix(argb, themed, strength);
    }

    private static void update() {
        long now = System.nanoTime();
        if (now - lastUpdate < 8_000_000L) {
            return;
        }
        float dt = lastUpdate == 0L ? 0.016f : Math.min(0.1f, (now - lastUpdate) / 1.0e9f);
        lastUpdate = now;
        load();
        float beforeHue = hue;
        float beforeStrength = strength;
        float beforeSat = sat;
        float beforeVal = val;
        float beforeRainbow = rainbow;

        int target = -1;
        if (mode == Mode.CUSTOM) {
            target = custom;
        } else if (mode == Mode.DYNAMIC) {
            target = dynamicColor();
        }
        float ease = 1.0f - (float) Math.exp(-dt * 9.0f);
        if (target >= 0) {
            float[] t = hsb(target);
            if (strength <= 0.01f) {
                hue = t[0];
                sat = t[1];
                val = t[2];
            } else {
                float dh = t[0] - hue;
                dh -= Math.round(dh); // the short way round the wheel
                hue = hue + dh * ease;
                sat += (t[1] - sat) * ease;
                val += (t[2] - val) * ease;
            }
            strength = Math.min(1.0f, strength + dt * 5.0f);
        } else {
            strength = Math.max(0.0f, strength - dt * 5.0f);
        }
        rainbow = mode == Mode.RAINBOW ? (now / 1.0e9f / 12.0f) % 1.0f : 0.0f;
        AtlasBackdrop.hueShift = rainbow;
        AtlasBackdrop.themeStrength = mode == Mode.RAINBOW ? 0.0f : strength;
        AtlasBackdrop.themeColor = Color.HSBtoRGB(hue, sat, val) & 0xFFFFFF;
        if (Math.abs(hue - beforeHue) > 0.0005f || Math.abs(strength - beforeStrength) > 0.001f
                || Math.abs(sat - beforeSat) > 0.001f || Math.abs(val - beforeVal) > 0.001f || rainbow != beforeRainbow) {
            CACHE.clear();
        }
    }

    /** The colour of whatever container is open, or -1 for the built-in palette. */
    private static int dynamicColor() {
        Minecraft mc = Minecraft.getInstance();
        Screen screen = mc.gui == null ? null : mc.gui.screen();
        if (screen != seenScreen) {
            seenScreen = screen;
            if (screen instanceof InventoryScreen || screen instanceof CreativeModeInventoryScreen) {
                screenColor = 0x3FB0C8;
            } else if (screen instanceof AbstractContainerScreen<?>) {
                screenColor = System.currentTimeMillis() - blockUsedAt < 2000L ? blockColor : -1;
            } else {
                screenColor = -1;
            }
        }
        return screenColor;
    }

    private static float[] hsb(int rgb) {
        return Color.RGBtoHSB((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, null);
    }

    private static int mix(int a, int b, float t) {
        int r = Math.round(((a >> 16) & 0xFF) * (1 - t) + ((b >> 16) & 0xFF) * t);
        int g = Math.round(((a >> 8) & 0xFF) * (1 - t) + ((b >> 8) & 0xFF) * t);
        int bl = Math.round((a & 0xFF) * (1 - t) + (b & 0xFF) * t);
        return (r << 16) | (g << 8) | bl;
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("atlasmenu-theme.properties");
    }

    private static void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(file())) {
            p.load(r);
            custom = Integer.parseInt(p.getProperty("color", "2F8FE0"), 16);
            mode = Mode.valueOf(p.getProperty("mode", "DEFAULT"));
        } catch (Exception ignored) {
            // first run or unreadable: the built-in colours
        }
    }

    private static void save() {
        Properties p = new Properties();
        p.setProperty("mode", mode.name());
        p.setProperty("color", Integer.toHexString(custom));
        try (Writer w = Files.newBufferedWriter(file())) {
            p.store(w, "Atlas menu colour");
        } catch (Exception e) {
            System.err.println("[atlasmenu] theme not saved: " + e);
        }
    }
}
