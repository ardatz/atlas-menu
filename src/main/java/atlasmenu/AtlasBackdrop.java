package atlasmenu;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.joml.Matrix3x2f;

import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.Locale;
import java.util.Properties;
import java.util.Random;

/**
 * The living landscape behind the menus. The sky follows the computer's clock (or a fixed time of day).
 *
 * <p>Everything is one vector mesh: coloured quads with feathered edges, handed to the GUI renderer as a
 * single element. That gives smooth outlines and sub-pixel motion, and costs one draw call.</p>
 */
public final class AtlasBackdrop {
    // ---- public settings ---------------------------------------------------------------------------------------------

    public enum Mode {
        DYNAMIC(-1), DAWN(6 * 60 + 58), DAY(12 * 60 + 15), EVENING(18 * 60 + 50), NIGHT(23 * 60 + 30);

        private final int minutes;

        Mode(int minutes) {
            this.minutes = minutes;
        }
    }

    /** Rotates the hue of everything drawn here: 0..1 is one full turn, 0 leaves the colours alone. */
    public static float hueShift = 0.0f;
    /** The menu colour the sky is washed with, and how strongly (0 keeps the sky's own colours). */
    public static int themeColor = 0;
    public static float themeStrength = 0.0f;
    private static final float THEME_WEIGHT = 0.8f;

    private static final long MODE_EASE_NANOS = 1_300_000_000L;

    private static Mode mode;
    private static Integer previewMinutes;
    private static boolean easing;
    private static long easeStart;
    private static float easeFrom;
    private static float easeDelta;

    public static Mode mode() {
        if (mode == null) {
            mode = loadMode();
        }
        return mode;
    }

    /** Selects and saves a mode; the sky glides to its new time of day the short way round the clock. */
    public static void setMode(Mode m) {
        if (m == null || m == mode()) {
            return;
        }
        long now = System.nanoTime();
        float from = minutesNow(now);
        mode = m;
        easeFrom = from;
        easeDelta = wrap(targetMinutes() - from + 720.0f, DAY_MINUTES) - 720.0f;
        easeStart = now;
        easing = true;
        saveMode();
    }

    /** Shows the sky of the given minute of the day (0..1439) at once, whatever the mode; null goes back to normal. */
    public static void setPreviewTime(Integer minutesOfDay) {
        previewMinutes = minutesOfDay;
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("atlasmenu-backdrop.properties");
    }

    private static Mode loadMode() {
        try (Reader r = Files.newBufferedReader(file())) {
            Properties p = new Properties();
            p.load(r);
            return Mode.valueOf(p.getProperty("mode", "DYNAMIC").trim().toUpperCase(Locale.ROOT));
        } catch (Exception ignored) {
            return Mode.DYNAMIC; // first run or an unknown value
        }
    }

    private static void saveMode() {
        Properties p = new Properties();
        p.setProperty("mode", mode.name());
        try (Writer w = Files.newBufferedWriter(file())) {
            p.store(w, "Atlas Menu backdrop");
        } catch (Exception e) {
            System.err.println("[atlasmenu] Backdrop settings not saved: " + e);
        }
    }

    private static float targetMinutes() {
        int fixed = mode().minutes;
        return fixed >= 0 ? fixed : (float) (LocalTime.now().toNanoOfDay() / 60.0e9);
    }

    private static float minutesNow(long now) {
        if (previewMinutes != null) {
            return wrap(previewMinutes, DAY_MINUTES);
        }
        if (easing) {
            float p = (now - easeStart) / (float) MODE_EASE_NANOS;
            if (p < 1.0f) {
                return wrap(easeFrom + easeDelta * smooth(p), DAY_MINUTES);
            }
            easing = false;
        }
        return targetMinutes();
    }

    // ---- time of day -------------------------------------------------------------------------------------------------

    private static final float DAY_MINUTES = 1440.0f;
    private static final float SUNRISE = 6 * 60 + 20; // the sun's upper edge appears
    private static final float SUNSET = 19 * 60 + 20; // and is gone again
    private static final float MOONRISE = 19 * 60 + 50;
    private static final float MOONSET = 6 * 60 + 10;

    /** Heights (fraction of the screen) of the six sky colours. */
    private static final float[] SKY_Y = {0.0f, 0.17f, 0.34f, 0.48f, 0.60f, 0.76f};

    // Colour columns: six sky stops, then these.
    private static final int FAR = 6, FRONT = 7, HAZE = 8, CLOUD_LIT = 9, CLOUD_SHADE = 10, RIM = 11, GLOW = 12, SUN = 13;
    private static final int COLORS = 14;
    // Number columns.
    private static final int STARS = 0, CLOUDS = 1, GLOW_A = 2, DAYLIGHT = 3, RIM_A = 4, FIREFLY = 5;
    private static final int VALUES = 6;

    private static final int[] KEY_TIME = {
            0, 5 * 60 + 10, 5 * 60 + 55, 6 * 60 + 20, 6 * 60 + 58, 7 * 60 + 50, 9 * 60 + 45, 13 * 60,
            16 * 60 + 30, 18 * 60 + 5, 19 * 60, 19 * 60 + 45, 20 * 60 + 45, 22 * 60 + 15
    };

    private static final int[][] KEY_COLOR = {
            // sky top ............................................. horizon | far      front     haze      cloud+    cloud-    rim       glow      sun
            {0x050817, 0x0A0F28, 0x121638, 0x221A46, 0x3A2150, 0x633052, 0x2B1D46, 0x070814, 0x3B2551, 0x453E6E, 0x1B1838, 0xE8B08C, 0x8A4C62, 0xFF9A5C},
            {0x050817, 0x0A0F28, 0x121638, 0x221A46, 0x3A2150, 0x633052, 0x2B1D46, 0x070814, 0x3B2551, 0x453E6E, 0x1B1838, 0xE8B08C, 0x8A4C62, 0xFF9A5C},
            {0x080D23, 0x0F183B, 0x1C2350, 0x392B60, 0x673864, 0xA04F60, 0x35254F, 0x090A19, 0x5C3660, 0x8A5A7C, 0x2C244C, 0xEFA583, 0xC8645C, 0xFF8A50},
            {0x0C1530, 0x18264D, 0x2D3467, 0x5B4172, 0x9C5270, 0xE48463, 0x483060, 0x0D0E21, 0x8E4F68, 0xDE8C86, 0x4C3A6A, 0xFFAE7E, 0xF07A54, 0xFF8A4C},
            {0x142449, 0x263B6B, 0x4C4E86, 0x8E6088, 0xDC8276, 0xFFB777, 0x64436F, 0x12142C, 0xCF7F78, 0xFFC4A0, 0x84618E, 0xFFC890, 0xFFA260, 0xFFB768},
            {0x1A3766, 0x2D5288, 0x5578A8, 0x8E9AB5, 0xD8B3A2, 0xFFD69C, 0x66668F, 0x16223B, 0xC3A3A6, 0xFFE6CC, 0x9A9FBE, 0xFFE0AE, 0xFFCE8A, 0xFFDC92},
            {0x18406F, 0x265A92, 0x3F7BB0, 0x69A0C6, 0x9DC1D3, 0xD6DBCC, 0x587CA3, 0x132B40, 0x98B8C8, 0xFFFFFF, 0xAAC2D8, 0xFFF0CC, 0xFFEFC4, 0xFFF0BE},
            {0x174176, 0x225D9B, 0x3A80BB, 0x63A4CF, 0x95C4DC, 0xC8E1E5, 0x5282AB, 0x112F43, 0x9BC2D4, 0xFFFFFF, 0xAECADF, 0xFFF6DA, 0xFFF6D8, 0xFFF6D0},
            {0x1A3C6E, 0x2B568E, 0x4B79A9, 0x7E9BBB, 0xBAB7B5, 0xEFCFA2, 0x66789D, 0x16283E, 0xC9B4AB, 0xFFF2DC, 0xA4ACC4, 0xFFE4B0, 0xFFDFA0, 0xFFE4A0},
            {0x182C58, 0x304276, 0x626092, 0xAA748B, 0xEA9873, 0xFFC273, 0x71557E, 0x161A33, 0xDC967C, 0xFFCB98, 0x906C98, 0xFFCB86, 0xFFB262, 0xFFC26A},
            {0x111B40, 0x25295C, 0x4F3E76, 0x924C76, 0xD9685E, 0xFF9E57, 0x563861, 0x100E25, 0xB65C60, 0xFFA17A, 0x684272, 0xFFA868, 0xFF8648, 0xFF9450},
            {0x0B112C, 0x171B46, 0x33275D, 0x623465, 0xA0475F, 0xDC7452, 0x3F2852, 0x0B0B1C, 0x7B3F5C, 0xD2747C, 0x422E5C, 0xF09468, 0xE2694C, 0xFF7C48},
            {0x070A1E, 0x0E122E, 0x1A1942, 0x32204E, 0x552A55, 0x8A3F56, 0x31204A, 0x08091A, 0x4D2B55, 0x70507A, 0x241E44, 0xE8A07E, 0xA8505A, 0xFF7C48},
            {0x050817, 0x0A0F28, 0x121638, 0x221A46, 0x3A2150, 0x633052, 0x2B1D46, 0x070814, 0x3B2551, 0x453E6E, 0x1B1838, 0xE8B08C, 0x8A4C62, 0xFF9A5C},
    };

    private static final float[][] KEY_VALUE = {
            // stars clouds glow  daylight rim fireflies
            {1.00f, 0.42f, 0.28f, 0.00f, 0.42f, 0.35f},
            {1.00f, 0.42f, 0.28f, 0.00f, 0.42f, 0.10f},
            {0.75f, 0.50f, 0.42f, 0.05f, 0.48f, 0.00f},
            {0.40f, 0.60f, 0.60f, 0.18f, 0.62f, 0.00f},
            {0.07f, 0.74f, 0.72f, 0.45f, 0.80f, 0.00f},
            {0.00f, 0.80f, 0.55f, 0.80f, 0.60f, 0.00f},
            {0.00f, 0.82f, 0.32f, 1.00f, 0.34f, 0.00f},
            {0.00f, 0.82f, 0.26f, 1.00f, 0.28f, 0.00f},
            {0.00f, 0.80f, 0.42f, 0.95f, 0.42f, 0.00f},
            {0.00f, 0.80f, 0.68f, 0.62f, 0.78f, 0.05f},
            {0.10f, 0.74f, 0.74f, 0.30f, 0.80f, 0.60f},
            {0.42f, 0.62f, 0.55f, 0.10f, 0.58f, 1.00f},
            {0.85f, 0.50f, 0.36f, 0.02f, 0.45f, 0.85f},
            {1.00f, 0.42f, 0.28f, 0.00f, 0.42f, 0.55f},
    };

    private final int[] pal = new int[COLORS];
    private final float[] val = new float[VALUES];

    private void samplePalette(float minutes) {
        int n = KEY_TIME.length;
        int a = n - 1;
        while (a > 0 && KEY_TIME[a] > minutes) {
            a--;
        }
        int b = (a + 1) % n;
        float end = b == 0 ? DAY_MINUTES : KEY_TIME[b];
        float k = Math.clamp((minutes - KEY_TIME[a]) / (end - KEY_TIME[a]), 0.0f, 1.0f);
        // Half linear, half eased: no visible change of pace at the key times, and never a standstill.
        k = 0.5f * (k + smooth(k));
        for (int i = 0; i < COLORS; i++) {
            this.pal[i] = mix(KEY_COLOR[a][i], KEY_COLOR[b][i], k);
        }
        for (int i = 0; i < VALUES; i++) {
            this.val[i] = KEY_VALUE[a][i] + (KEY_VALUE[b][i] - KEY_VALUE[a][i]) * k;
        }
    }

    // ---- shapes, computed once ---------------------------------------------------------------------------------------

    private static final int STAR_COUNT = 210;
    private static final int[] STAR_RGB = {0xFFFDF5, 0xDCEBFF, 0xFFE3B3, 0xE4D9FF};

    private static final int LAYERS = 5;
    private static final int COLS = 360;
    /** The ridges are a little wider than the screen so that parallax never uncovers an edge. */
    private static final float OVERSCAN = 0.06f;
    private static final float[] LAYER_BASE = {0.655f, 0.715f, 0.780f, 0.850f, 0.925f};
    private static final float[] LAYER_AMP = {0.170f, 0.125f, 0.095f, 0.065f, 0.050f};
    private static final float[] LAYER_FREQ = {4.2f, 5.6f, 5.0f, 3.6f, 2.6f};
    private static final float[] LAYER_ROUGH = {0.52f, 0.46f, 0.34f, 0.20f, 0.12f};
    private static final float[] LAYER_DEPTH = {0.0f, 0.30f, 0.58f, 0.82f, 1.0f};
    private static final float[] LAYER_SHIFT_X = {4.0f, 8.0f, 13.0f, 20.0f, 29.0f};
    private static final float[] LAYER_SHIFT_Y = {1.4f, 2.6f, 4.2f, 6.4f, 9.0f};

    private static final int CLOUD_COUNT = 9;
    private static final int CLOUD_COLS = 72;
    private static final int PUFFS = 6;

    private static final int PINES = 64;
    private static final int SMALL_PINES = 90;
    private static final int FIREFLIES = 26;
    private static final int BIRDS = 6;

    private static final int SEG = 48;
    private static final float[] COS = new float[SEG + 1];
    private static final float[] SIN = new float[SEG + 1];

    private static final float[] STAR_X = new float[STAR_COUNT];
    private static final float[] STAR_Y = new float[STAR_COUNT];
    private static final float[] STAR_SIZE = new float[STAR_COUNT];
    private static final float[] STAR_PHASE = new float[STAR_COUNT];
    private static final float[] STAR_FREQ = new float[STAR_COUNT];
    private static final int[] STAR_COLOR = new int[STAR_COUNT];

    private static final float[][] RIDGE = new float[LAYERS][COLS + 1];

    private static final float[] CLOUD_X = new float[CLOUD_COUNT];
    private static final float[] CLOUD_Y = new float[CLOUD_COUNT];
    private static final float[] CLOUD_W = new float[CLOUD_COUNT];
    private static final float[] CLOUD_SPEED = new float[CLOUD_COUNT];
    private static final float[] CLOUD_DEPTH = new float[CLOUD_COUNT];
    private static final float[][] PUFF_X = new float[CLOUD_COUNT][PUFFS];
    private static final float[][] PUFF_R = new float[CLOUD_COUNT][PUFFS];
    private static final float[][] PUFF_H = new float[CLOUD_COUNT][PUFFS];

    private static final float[] PINE_X = new float[PINES + SMALL_PINES];
    private static final float[] PINE_H = new float[PINES + SMALL_PINES];
    private static final float[] PINE_PHASE = new float[PINES + SMALL_PINES];

    private static final float[] FLY = new float[FIREFLIES * 6];

    /** Skyline height where the sun and the moon come up and go down. */
    private static final float RISE_X = 0.29f, SET_X = 0.71f;
    private static final float RISE_Y, SET_Y;

    static {
        for (int i = 0; i <= SEG; i++) {
            double a = i * Math.PI * 2.0 / SEG;
            COS[i] = (float) Math.cos(a);
            SIN[i] = (float) Math.sin(a);
        }
        Random rng = new Random(0x5EA_2026L);
        for (int i = 0; i < STAR_COUNT; i++) {
            STAR_X[i] = rng.nextFloat();
            STAR_Y[i] = (float) Math.pow(rng.nextFloat(), 1.35);
            float roll = rng.nextFloat();
            STAR_SIZE[i] = 0.75f + 0.75f * roll * roll + (roll > 0.955f ? 0.9f : 0.0f);
            STAR_PHASE[i] = rng.nextFloat() * 6.2832f;
            STAR_FREQ[i] = 0.5f + rng.nextFloat() * 1.5f;
            STAR_COLOR[i] = STAR_RGB[rng.nextInt(STAR_RGB.length)];
        }
        for (int l = 0; l < LAYERS; l++) {
            buildRidge(l, rng.nextInt(1 << 20));
        }
        for (int c = 0; c < CLOUD_COUNT; c++) {
            float depth = c / (float) (CLOUD_COUNT - 1); // 0 far .. 1 near
            CLOUD_DEPTH[c] = depth;
            CLOUD_X[c] = (c * 0.381966f + rng.nextFloat() * 0.08f) % 1.0f;
            CLOUD_Y[c] = 0.50f - depth * 0.22f + (rng.nextFloat() - 0.5f) * 0.05f;
            CLOUD_W[c] = 90.0f + depth * 130.0f + rng.nextFloat() * 40.0f;
            CLOUD_SPEED[c] = 0.0011f + depth * 0.0021f + rng.nextFloat() * 0.0004f;
            for (int p = 0; p < PUFFS; p++) {
                float t = (p + 0.5f) / PUFFS;
                float middle = 1.0f - Math.abs(t * 2.0f - 1.0f);
                PUFF_X[c][p] = 0.10f + t * 0.80f + (rng.nextFloat() - 0.5f) * 0.07f;
                PUFF_R[c][p] = 0.105f + middle * 0.09f + rng.nextFloat() * 0.03f;
                PUFF_H[c][p] = 0.050f + middle * 0.105f + rng.nextFloat() * 0.055f;
            }
        }
        for (int i = 0; i < PINE_X.length; i++) {
            boolean small = i >= PINES;
            // Groves: most trees gather around a few spots.
            float grove = (rng.nextInt(small ? 9 : 7) + 0.5f) / (small ? 9 : 7);
            PINE_X[i] = Math.clamp(grove + (float) rng.nextGaussian() * 0.045f, 0.0f, 1.0f);
            PINE_H[i] = small ? 7.0f + rng.nextFloat() * 8.0f : 20.0f + rng.nextFloat() * 26.0f;
            PINE_PHASE[i] = rng.nextFloat() * 6.2832f;
        }
        for (int i = 0; i < FLY.length; i++) {
            FLY[i] = rng.nextFloat();
        }
        RISE_Y = skyline(RISE_X);
        SET_Y = skyline(SET_X);
    }

    private static void buildRidge(int layer, int seed) {
        float lo = 9.0f;
        float hi = -9.0f;
        float[] out = RIDGE[layer];
        for (int c = 0; c <= COLS; c++) {
            float x = c / (float) COLS * LAYER_FREQ[layer];
            float sum = 0.0f;
            float amp = 1.0f;
            for (int o = 0; o < 5; o++) {
                float n = noise(x, seed + o * 101);
                // The far ranges are creased into peaks, the near hills stay round.
                float crease = 1.0f - Math.abs(n * 2.0f - 1.0f);
                float peaky = layer <= 1 ? 0.75f : layer == 2 ? 0.45f : 0.0f;
                sum += amp * (n + (crease - n) * peaky);
                amp *= LAYER_ROUGH[layer];
                x *= 2.07f;
            }
            out[c] = sum;
            lo = Math.min(lo, sum);
            hi = Math.max(hi, sum);
        }
        for (int c = 0; c <= COLS; c++) {
            out[c] = LAYER_BASE[layer] - (out[c] - lo) / (hi - lo) * LAYER_AMP[layer];
        }
    }

    private static float noise(float x, int seed) {
        int i = (int) Math.floor(x);
        return hash(i + seed * 7919) + (hash(i + 1 + seed * 7919) - hash(i + seed * 7919)) * smooth(x - i);
    }

    private static float hash(int n) {
        n = (n ^ 0x3D4D51CB) * 0x27D4EB2D;
        n = (n ^ (n >>> 15)) * 0x85EBCA6B;
        n ^= n >>> 13;
        return (n & 0xFFFFFF) / (float) 0x1000000;
    }

    private static float ridgeAt(int layer, float screenX) {
        float c = Math.clamp((screenX + OVERSCAN) / (1.0f + 2.0f * OVERSCAN), 0.0f, 1.0f) * COLS;
        int i = Math.min((int) c, COLS - 1);
        return RIDGE[layer][i] + (RIDGE[layer][i + 1] - RIDGE[layer][i]) * (c - i);
    }

    private static float skyline(float screenX) {
        float y = 1.0f;
        for (int l = 0; l < LAYERS; l++) {
            y = Math.min(y, ridgeAt(l, screenX));
        }
        return y;
    }

    // ---- instance API ------------------------------------------------------------------------------------------------

    private static final long START_NANOS = System.nanoTime();

    // Shared, so that nothing jumps when one screen hands over to the next.
    private static float parallaxX;
    private static float parallaxY;

    /** Finished meshes wait for the renderer until the end of the frame, so a few are kept and reused in turn. */
    private final Mesh[] meshes = {new Mesh(), new Mesh(), new Mesh(), new Mesh()};
    private int nextMesh;

    // Set at the start of each drawing pass.
    private Mesh m;
    private float w;
    private float h;
    private float unit; // 1/540 of the height: every size is given in this
    private float px; // one real screen pixel, the width of a feathered edge
    private double time;
    private float lightX;

    AtlasBackdrop() {
    }

    void update(float dt, int mouseX, int mouseY, int width, int height) {
        float targetX = width > 0 ? Math.clamp((float) mouseX / width - 0.5f, -0.5f, 0.5f) : 0.0f;
        float targetY = height > 0 ? Math.clamp((float) mouseY / height - 0.5f, -0.5f, 0.5f) : 0.0f;
        float blend = 1.0f - (float) Math.exp(-4.0f * dt);
        parallaxX += (targetX - parallaxX) * blend;
        parallaxY += (targetY - parallaxY) * blend;
    }

    /** The full landscape. */
    void render(GuiGraphicsExtractor g, int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        long now = System.nanoTime();
        begin(this.meshes[this.nextMesh], width, height, pixelSize(g), (now - START_NANOS) / 1.0e9);
        buildLandscape(minutesNow(now));
        submit(g, width, height);
    }

    /** Opaque dark sky with stars for loading screens: always night, since a ring and light text sit on it. */
    void renderDeepStarfield(GuiGraphicsExtractor g, int width, int height, float starFade) {
        if (width <= 0 || height <= 0) {
            return;
        }
        begin(this.meshes[this.nextMesh], width, height, pixelSize(g), (System.nanoTime() - START_NANOS) / 1.0e9);
        buildDeepStarfield(starFade);
        submit(g, width, height);
    }

    /** Only the stars, over whatever is already there. */
    void renderStarsOverlay(GuiGraphicsExtractor g, int width, int height, float starFade) {
        if (width <= 0 || height <= 0 || starFade <= 0.01f) {
            return;
        }
        begin(this.meshes[this.nextMesh], width, height, pixelSize(g), (System.nanoTime() - START_NANOS) / 1.0e9);
        stars(starFade, 1.0f);
        submit(g, width, height);
    }

    void begin(Mesh mesh, float width, float height, float pixel, double seconds) {
        this.m = mesh;
        mesh.clear(hueShift);
        this.w = width;
        this.h = height;
        this.unit = height / 540.0f;
        this.px = pixel;
        this.time = seconds;
    }

    private static float pixelSize(GuiGraphicsExtractor g) {
        float scale = Minecraft.getInstance().getWindow().getGuiScale();
        float pose = (float) Math.hypot(g.pose().m00(), g.pose().m01());
        return 1.0f / Math.max(0.25f, scale * pose);
    }

    void buildDeepStarfield(float starFade) {
        this.m.gradient(0, 0, this.w, this.h * 0.45f, 0xFF050714, 0xFF0D0E24);
        this.m.gradient(0, this.h * 0.45f, this.w, this.h * 0.80f, 0xFF0D0E24, 0xFF191331);
        this.m.gradient(0, this.h * 0.80f, this.w, this.h, 0xFF191331, 0xFF231639);
        milkyWay(starFade * 0.8f);
        stars(starFade, 1.0f);
        shootingStar(starFade);
    }

    void buildLandscape(float minutes) {
        samplePalette(minutes);
        float sun = wrap(minutes - SUNRISE + 60.0f, DAY_MINUTES) - 60.0f;
        float sunPath = sun / (SUNSET - SUNRISE);
        float moon = wrap(minutes - MOONRISE + 60.0f, DAY_MINUTES) - 60.0f;
        float moonPath = moon / (MOONSET + DAY_MINUTES - MOONRISE);
        boolean sunUp = sunPath < 1.08f;
        boolean moonUp = moonPath < 1.10f;

        // The side the mountains are lit from slides from the setting body to the rising one.
        float sunShare = this.val[DAYLIGHT] * 1.04f / (this.val[DAYLIGHT] + 0.04f);
        float sunX = bodyX(Math.clamp(sunPath > 1.2f && minutes < SUNRISE ? 0.0f : sunPath, 0.0f, 1.0f));
        float moonX = bodyX(Math.clamp(moonPath > 1.1f && minutes > 720.0f ? 0.0f : moonPath, 0.0f, 1.0f));
        this.lightX = moonX + (sunX - moonX) * sunShare;

        sky();
        float night = this.val[STARS];
        milkyWay(night);
        stars(night, 0.66f);
        shootingStar(night);
        horizonGlow();
        if (moonUp) {
            moon(moonPath);
        }
        if (sunUp) {
            sun(sunPath);
        }
        clouds();
        birds(this.val[DAYLIGHT]);
        for (int l = 0; l < LAYERS; l++) {
            if (l >= 3) {
                pines(l);
            }
            ridge(l);
            if (l < 3) {
                mist(l);
            }
        }
        fireflies(this.val[FIREFLY]);
        shadeForText();
    }

    // ---- sky ---------------------------------------------------------------------------------------------------------

    private void sky() {
        int rows = 30;
        int prev = this.pal[0];
        float bottom = this.h * 0.80f; // the mountains hide the rest
        for (int r = 1; r <= rows; r++) {
            int next = skyColor(r / (float) rows * 0.80f);
            this.m.gradient(0, bottom * (r - 1) / rows, this.w, bottom * r / rows, 0xFF000000 | prev, 0xFF000000 | next);
            prev = next;
        }
        this.m.gradient(0, bottom, this.w, this.h, 0xFF000000 | prev, 0xFF000000 | prev);
    }

    private int skyColor(float y) {
        int i = 0;
        while (i < SKY_Y.length - 2 && y > SKY_Y[i + 1]) {
            i++;
        }
        float k = Math.clamp((y - SKY_Y[i]) / (SKY_Y[i + 1] - SKY_Y[i]), 0.0f, 1.0f);
        return mix(this.pal[i], this.pal[i + 1], 0.6f * k + 0.4f * smooth(k));
    }

    private void horizonGlow() {
        float breathe = 0.94f + 0.06f * sin(this.time * 0.35);
        glow(this.lightX * this.w, this.h * 0.68f, this.w * 0.62f, this.h * 0.40f, this.pal[GLOW], this.val[GLOW_A] * breathe * 0.85f);
    }

    private void milkyWay(float alpha) {
        if (alpha <= 0.02f) {
            return;
        }
        for (int i = 0; i < 7; i++) {
            float t = i / 6.0f;
            float x = (0.52f + t * 0.52f) * this.w - parallaxX * 2.0f * this.unit;
            float y = (0.56f - t * 0.58f + 0.03f * sin(i * 2.4)) * this.h;
            float r = (95.0f + 30.0f * sin(i * 1.7 + 1.0)) * this.unit;
            float a = alpha * (0.075f + 0.02f * sin(this.time * 0.12 + i));
            glow(x, y, r * 1.35f, r, (i & 1) == 0 ? 0x7C7CC8 : 0xA06CA8, a);
        }
    }

    /** @param spread how far down the stars reach, as a fraction of the height */
    private void stars(float alpha, float spread) {
        if (alpha <= 0.01f) {
            return;
        }
        double drift = this.time * 0.0011;
        float dx = -parallaxX * 3.0f * this.unit;
        float dy = -parallaxY * 2.0f * this.unit;
        float minR = this.px * 1.15f;
        for (int i = 0; i < STAR_COUNT; i++) {
            float x = (float) ((STAR_X[i] + drift) % 1.0) * (this.w + 12.0f) - 6.0f + dx;
            float ny = STAR_Y[i];
            float y = ny * spread * this.h + dy;
            float twinkle = 0.62f + 0.38f * sin(this.time * STAR_FREQ[i] + STAR_PHASE[i]);
            float low = spread < 1.0f ? 1.0f - 0.85f * ny * ny : 1.0f;
            float a = alpha * twinkle * low;
            if (a < 0.02f) {
                continue;
            }
            float r = Math.max(minR, STAR_SIZE[i] * 0.95f * this.unit);
            int rgb = STAR_COLOR[i];
            dot(x, y, r, rgb, a);
            if (STAR_SIZE[i] > 1.5f) {
                dot(x, y, r * 3.2f, rgb, a * 0.22f);
                float s = r * (2.4f + 1.6f * twinkle);
                spark(x, y, s, this.px * 0.6f, rgb, a * 0.55f);
                spark(x, y, this.px * 0.6f, s, rgb, a * 0.55f);
            }
        }
    }

    private void shootingStar(float alpha) {
        if (alpha <= 0.35f) {
            return;
        }
        double slot = this.time / 11.0;
        int n = (int) Math.floor(slot);
        if (hash(n * 5 + 1) < 0.3f) {
            return;
        }
        float t = ((float) (slot - n) * 11.0f - hash(n * 5 + 2) * 8.0f) / 1.1f;
        if (t <= 0.0f || t >= 1.0f) {
            return;
        }
        boolean left = hash(n * 5 + 3) < 0.5f;
        float angle = 0.32f + hash(n * 5 + 4) * 0.35f;
        float dx = (left ? -1.0f : 1.0f) * (float) Math.cos(angle);
        float dy = (float) Math.sin(angle);
        float x0 = (left ? 0.92f - 0.35f * hash(n * 5) : 0.25f + 0.35f * hash(n * 5)) * this.w;
        float y0 = (0.05f + 0.16f * hash(n * 5 + 7)) * this.h;
        float travel = 250.0f * this.unit * (1.0f - (1.0f - t) * (1.0f - t));
        float tail = Math.min(travel, 95.0f * this.unit);
        float a = alpha * Math.min(1.0f, t * 6.0f) * (1.0f - t) * 1.2f;
        float x = x0 + dx * travel;
        float y = y0 + dy * travel;
        line(x - dx * tail, y - dy * tail, x, y, 0.0f, 1.1f * this.unit, argb(0xCFE0FF, 0.0f), argb(0xFFFFFF, a));
        dot(x, y, 3.6f * this.unit, 0xFFFFFF, a * 0.8f);
    }

    // ---- sun and moon ------------------------------------------------------------------------------------------------

    private static float bodyX(float path) {
        return RISE_X + (SET_X - RISE_X) * path;
    }

    /** The body's centre is one radius below the skyline when it rises (path 0) and when it has set (path 1). */
    private float bodyY(float path, float radius) {
        float base = (RISE_Y + (SET_Y - RISE_Y) * path) * this.h + radius;
        float peak = 0.165f * this.h;
        return base - (base - peak) * (float) Math.sin(Math.PI * path) - parallaxY * 3.0f * this.unit;
    }

    private void sun(float path) {
        float r = 22.0f * this.unit;
        float x = bodyX(path) * this.w - parallaxX * 4.0f * this.unit;
        float y = bodyY(path, r);
        int color = this.pal[SUN];
        float lowness = 1.0f - (float) Math.sin(Math.PI * Math.clamp(path, 0.0f, 1.0f));
        // Fades out once below the skyline, so its light does not shine through the mountains.
        float up = Math.clamp(1.0f - Math.max(-path, path - 1.0f) / 0.07f, 0.0f, 1.0f);
        float breathe = 1.0f + 0.03f * sin(this.time * 0.6);
        glow(x, y, r * 8.5f * breathe, r * 8.5f * breathe, color, 0.30f * up);
        rays(x, y, r * 1.1f, r * (5.6f + lowness * 2.0f), color, (0.07f + 0.09f * lowness) * up);
        glow(x, y, r * 2.7f * breathe, r * 2.7f * breathe, mix(color, 0xFFFFFF, 0.35f), 0.55f * up);
        disc(x, y, r, mix(color, 0xFFFFFF, 0.62f - 0.25f * lowness), mix(color, 0xFFFFFF, 0.30f - 0.2f * lowness), up);
    }

    private void rays(float x, float y, float r0, float r1, int rgb, float alpha) {
        int count = 14;
        double spin = this.time * 0.035;
        int clear = argb(rgb, 0.0f);
        for (int i = 0; i < count; i++) {
            double a = spin + i * Math.PI * 2.0 / count;
            float reach = r1 * (0.78f + 0.22f * sin(this.time * 0.5 + i * 2.1));
            float half = 0.105f;
            float cx = (float) Math.cos(a);
            float cy = (float) Math.sin(a);
            int c = argb(rgb, alpha);
            for (int side = -1; side <= 1; side += 2) {
                float ex = (float) Math.cos(a + side * half);
                float ey = (float) Math.sin(a + side * half);
                this.m.quad(x + cx * r0, y + cy * r0, c, x + cx * reach, y + cy * reach, clear,
                        x + ex * reach * 0.94f, y + ey * reach * 0.94f, clear, x + ex * r0, y + ey * r0, clear);
            }
        }
    }

    private void moon(float path) {
        float r = 19.0f * this.unit;
        float x = bodyX(path) * this.w - parallaxX * 4.0f * this.unit;
        float y = bodyY(path, r);
        float up = Math.clamp(1.0f - Math.max(-path, path - 1.0f) / 0.05f, 0.0f, 1.0f);
        float a = up * Math.clamp(0.25f + this.val[STARS] * 1.2f, 0.0f, 1.0f);
        float breathe = 1.0f + 0.035f * sin(this.time * 0.5);
        glow(x, y, r * 7.0f * breathe, r * 7.0f * breathe, 0xE8B79A, 0.17f * a);
        glow(x, y, r * 2.8f * breathe, r * 2.8f * breathe, 0xFBE7C2, 0.36f * a);
        disc(x, y, r, 0xFFF6E0, 0xF3DDB8, a);
        crater(x + r * 0.30f, y - r * 0.28f, r * 0.24f, a);
        crater(x - r * 0.38f, y + r * 0.10f, r * 0.30f, a);
        crater(x + r * 0.22f, y + r * 0.42f, r * 0.17f, a);
        crater(x - r * 0.10f, y - r * 0.56f, r * 0.13f, a);
        crater(x - r * 0.12f, y + r * 0.62f, r * 0.11f, a);
    }

    private void crater(float x, float y, float r, float alpha) {
        disc(x, y, r, 0xD9BE95, 0xE2C9A2, alpha * 0.55f);
    }

    // ---- clouds and birds --------------------------------------------------------------------------------------------

    private void clouds() {
        for (int c = 0; c < CLOUD_COUNT; c++) {
            float depth = CLOUD_DEPTH[c];
            float cw = CLOUD_W[c] * this.unit;
            float x = (float) ((CLOUD_X[c] + this.time * CLOUD_SPEED[c]) % 1.0) * (this.w + cw + 24.0f * this.unit) - cw - 12.0f * this.unit
                    - parallaxX * (3.0f + depth * 6.0f) * this.unit;
            float y = CLOUD_Y[c] * this.h + (1.5f * sin(this.time * 0.16 + c * 1.9) - parallaxY * (2.0f + depth * 3.0f)) * this.unit;
            float alpha = this.val[CLOUDS] * (0.62f + 0.36f * depth);
            // Distant clouds take on the colour of the sky behind them.
            int behind = skyColor(CLOUD_Y[c]);
            cloud(c, x, y, cw, mix(behind, this.pal[CLOUD_LIT], 0.62f + 0.38f * depth),
                    mix(behind, this.pal[CLOUD_SHADE], 0.55f + 0.35f * depth), alpha);
        }
    }

    private void cloud(int c, float x, float y, float cw, int lit, int shade, float alpha) {
        int litEdge = argb(lit, 0.0f);
        int lowC = argb(shade, 0.0f);
        int lit0 = 0, mid0C = 0;
        float step = 1.0f / CLOUD_COLS;
        float x0 = 0.0f, top0 = 0.0f, fe0 = this.px, base0 = 0.0f, prev = 0.0f;
        for (int i = 0; i <= CLOUD_COLS; i++) {
            float t = i * step;
            float tall = cloudTop(c, t);
            float slope = (tall - prev) / step;
            prev = tall;
            float x1 = x + t * cw;
            float top1 = y - tall * cw;
            float fe1 = Math.min(this.px * (float) Math.sqrt(1.0f + slope * slope), this.px * 4.0f);
            float base1 = 0.075f * cw * (float) Math.sqrt(Math.max(0.0f, 1.0f - (2.0f * t - 1.0f) * (2.0f * t - 1.0f)));
            // The flat ends melt away instead of ending in a thin tip.
            float solid = alpha * smooth(tall / 0.035f);
            int lit1 = argb(lit, solid);
            int mid1C = argb(shade, solid * 0.80f);
            if (i > 0 && (lit0 | lit1) >>> 24 != 0) {
                float mid0 = Math.max(top0 + fe0, y - base0 * 0.2f);
                float mid1 = Math.max(top1 + fe1, y - base1 * 0.2f);
                this.m.quad(x0, top0 - fe0 * 0.5f, litEdge, x0, top0 + fe0 * 0.5f, lit0, x1, top1 + fe1 * 0.5f, lit1, x1, top1 - fe1 * 0.5f, litEdge);
                this.m.quad(x0, top0 + fe0 * 0.5f, lit0, x0, mid0, mid0C, x1, mid1, mid1C, x1, top1 + fe1 * 0.5f, lit1);
                this.m.quad(x0, mid0, mid0C, x0, mid0 + base0, lowC, x1, mid1 + base1, lowC, x1, mid1, mid1C);
            }
            x0 = x1;
            top0 = top1;
            fe0 = fe1;
            base0 = base1;
            lit0 = lit1;
            mid0C = mid1C;
        }
    }

    /** Outline height at t (0..1 along the cloud): the highest of its slowly breathing puffs. */
    private float cloudTop(int c, float t) {
        float best = 0.0f;
        for (int p = 0; p < PUFFS; p++) {
            float d = (t - PUFF_X[c][p]) / PUFF_R[c][p];
            float inside = 1.0f - d * d;
            if (inside > 0.0f) {
                float swell = 1.0f + 0.10f * sin(this.time * 0.22 + c * 2.3 + p * 1.7);
                best = Math.max(best, PUFF_H[c][p] * swell * (0.45f * inside + 0.55f * (float) Math.sqrt(inside)));
            }
        }
        return best;
    }

    private void birds(float daylight) {
        float alpha = Math.clamp((daylight - 0.25f) * 2.0f, 0.0f, 1.0f) * 0.62f;
        if (alpha <= 0.02f) {
            return;
        }
        double slot = this.time / 44.0;
        int n = (int) Math.floor(slot);
        float t = (float) (slot - n) * 44.0f / 32.0f; // 32 s to cross, then a pause
        if (t >= 1.0f) {
            return;
        }
        boolean left = hash(n * 3 + 11) < 0.5f;
        float baseX = (left ? 1.10f - 1.20f * t : -0.10f + 1.20f * t) * this.w;
        float baseY = (0.30f + 0.12f * hash(n * 3 + 12)) * this.h + 10.0f * this.unit * sin(t * 7.0);
        int color = argb(mix(this.pal[FRONT], this.pal[FAR], 0.25f), alpha);
        for (int b = 0; b < BIRDS; b++) {
            int rank = (b + 1) / 2;
            float side = (b & 1) == 0 ? 1.0f : -1.0f;
            float back = (rank * 15.0f + 2.0f * sin(this.time * 0.8 + b * 2.0)) * this.unit;
            float x = baseX + (left ? back : -back);
            float y = baseY + (side * rank * 8.0f + 2.5f * sin(this.time * 0.9 + b * 1.3)) * this.unit;
            float size = (7.0f - rank * 0.6f) * this.unit;
            // Beats in bursts, glides in between.
            float beat = Math.clamp(0.6f + sin(this.time * 0.55 + b * 1.1), 0.0f, 1.0f);
            float flap = 0.22f + beat * 0.62f * sin(this.time * 7.5 + b * 1.7);
            float thick = 1.1f * this.unit;
            for (int s = -1; s <= 1; s += 2) {
                float ex = x + s * size * 0.52f;
                float ey = y - size * 0.55f * flap;
                line(x, y, ex, ey, thick, thick, color, color);
                line(ex, ey, x + s * size * 1.15f, ey + size * (0.16f - 0.18f * flap), thick, 0.0f, color, color);
            }
        }
    }

    // ---- land --------------------------------------------------------------------------------------------------------

    private void ridge(int l) {
        float[] ys = RIDGE[l];
        float depth = LAYER_DEPTH[l];
        int body = mix(this.pal[FAR], this.pal[FRONT], depth);
        int foot = mix(body, this.pal[HAZE], 0.62f * (1.0f - depth));
        float rimA = this.val[RIM_A] * (1.0f - 0.72f * depth);
        int rim = this.pal[RIM];
        int bodyC = 0xFF000000 | body;
        int footC = 0xFF000000 | foot;
        float x0s = -OVERSCAN * this.w - parallaxX * LAYER_SHIFT_X[l] * this.unit;
        float step = this.w * (1.0f + 2.0f * OVERSCAN) / COLS;
        float dy = -parallaxY * LAYER_SHIFT_Y[l] * this.unit;
        float line = 1.5f * this.unit;
        float band = (15.0f - 7.0f * depth) * this.unit;
        float footY = Math.min(this.h, (LAYER_BASE[l] + 0.10f) * this.h);
        float light = this.lightX * this.w;
        float reach = 1.0f / (this.w * 0.30f);

        float xa = 0.0f, ya = 0.0f, fa = 0.0f;
        int ca = 0, sa = 0;
        for (int c = 0; c <= COLS; c++) {
            float xb = x0s + c * step;
            if (xb < -step * 1.5f || xb > this.w + step * 1.5f) {
                continue;
            }
            float yb = ys[c] * this.h + dy;
            int before = Math.max(0, c - 1);
            int after = Math.min(COLS, c + 1);
            float slope = (ys[after] - ys[before]) * this.h / ((after - before) * step);
            float fb = this.px * (float) Math.sqrt(1.0f + slope * slope);
            // Brightest near the sun or moon, and on the slopes that face it.
            float d = (light - xb) * reach;
            float facing = Math.clamp(0.62f + slope * Math.clamp(d * 3.0f, -1.0f, 1.0f) * 0.55f, 0.15f, 1.0f);
            float shine = rimA * facing * (0.25f + 0.75f / (1.0f + d * d * 2.2f));
            int cb = 0xFF000000 | mix(body, rim, shine); // a crisp lit edge ...
            int sb = 0xFF000000 | mix(body, rim, shine * 0.30f); // ... and a faint sheen below it
            if (c > 0 && xb > -step * 0.5f) {
                this.m.quad(xa, ya - fa * 0.5f, ca & 0xFFFFFF, xa, ya + fa * 0.5f, ca, xb, yb + fb * 0.5f, cb, xb, yb - fb * 0.5f, cb & 0xFFFFFF);
                this.m.quad(xa, ya + fa * 0.5f, ca, xa, ya + fa * 0.5f + line, sa, xb, yb + fb * 0.5f + line, sb, xb, yb + fb * 0.5f, cb);
                this.m.quad(xa, ya + fa * 0.5f + line, sa, xa, ya + band, bodyC, xb, yb + band, bodyC, xb, yb + fb * 0.5f + line, sb);
                this.m.quad(xa, ya + band, bodyC, xa, footY, footC, xb, footY, footC, xb, yb + band, bodyC);
            }
            xa = xb;
            ya = yb;
            fa = fb;
            ca = cb;
            sa = sb;
        }
        if (footY < this.h) {
            this.m.gradient(0, footY, this.w, this.h, footC, footC);
        }
    }

    /** Thin banks of mist sliding along the valleys. */
    private void mist(int l) {
        float a = 0.20f - 0.04f * l;
        for (int i = 0; i < 2; i++) {
            float x = (0.5f + 0.42f * sin(this.time * (0.021 + 0.006 * l) + l * 2.1 + i * 2.9)) * this.w;
            float y = (LAYER_BASE[l] + 0.012f + 0.006f * sin(this.time * 0.1 + i)) * this.h - parallaxY * LAYER_SHIFT_Y[l] * this.unit;
            glow(x, y, this.w * 0.36f, 24.0f * this.unit, this.pal[HAZE], a);
        }
    }

    private void pines(int l) {
        boolean front = l == LAYERS - 1;
        int from = front ? 0 : PINES;
        int to = front ? PINES : PINES + SMALL_PINES;
        float depth = LAYER_DEPTH[l];
        int color = 0xFF000000 | mix(mix(this.pal[FAR], this.pal[FRONT], depth), this.pal[RIM], front ? 0.03f : 0.05f);
        float dx = -parallaxX * LAYER_SHIFT_X[l] * this.unit;
        float dy = -parallaxY * LAYER_SHIFT_Y[l] * this.unit;
        float gust = 0.6f + 0.4f * sin(this.time * 0.23);
        for (int i = from; i < to; i++) {
            float tall = PINE_H[i] * this.unit;
            float x = PINE_X[i] * this.w + dx;
            float y = ridgeAt(l, PINE_X[i]) * this.h + dy + tall * 0.10f;
            float sway = tall * 0.030f * gust * sin(this.time * 0.9 + PINE_PHASE[i] * 0.4 + PINE_X[i] * 9.0);
            float half = tall * 0.21f;
            if (front) {
                triangle(x + sway, y - tall, x - half * 0.55f + sway * 0.6f, y - tall * 0.58f, x + half * 0.55f + sway * 0.6f, y - tall * 0.58f, color);
                triangle(x + sway * 0.7f, y - tall * 0.76f, x - half * 0.80f + sway * 0.3f, y - tall * 0.30f, x + half * 0.80f + sway * 0.3f, y - tall * 0.30f, color);
                triangle(x + sway * 0.4f, y - tall * 0.50f, x - half, y, x + half, y, color);
            } else {
                triangle(x + sway, y - tall, x - half, y, x + half, y, color);
            }
        }
    }

    private void fireflies(float alpha) {
        if (alpha <= 0.02f) {
            return;
        }
        for (int i = 0; i < FIREFLIES; i++) {
            int k = i * 6;
            double t = this.time * (0.10 + 0.12 * FLY[k + 2]);
            float x = (FLY[k] + 0.035f * sin(t * 1.9 + FLY[k + 3] * 6.28) + 0.018f * sin(t * 4.3 + i)) * this.w
                    - parallaxX * 24.0f * this.unit;
            float y = (0.70f + 0.23f * FLY[k + 1] + 0.022f * sin(t * 2.7 + FLY[k + 4] * 6.28)) * this.h
                    - parallaxY * 8.0f * this.unit;
            float pulse = Math.max(0.0f, sin(this.time * (0.7 + 0.6 * FLY[k + 5]) + i * 2.4));
            float a = alpha * pulse * pulse;
            if (a < 0.02f) {
                continue;
            }
            dot(x, y, 9.0f * this.unit, 0xFFC766, a * 0.30f);
            dot(x, y, Math.max(1.7f * this.unit, this.px * 1.3f), 0xFFF2B8, a);
        }
    }

    /** Light text sits in the top corners and along the bottom: by day those parts are toned down. */
    private void shadeForText() {
        float day = Math.clamp(this.val[DAYLIGHT] * 1.3f, 0.0f, 1.0f);
        int shade = mix(this.pal[0], 0x060A1C, 0.55f);
        if (day > 0.01f) {
            this.m.gradient(0, 0, this.w, this.h * 0.30f, argb(shade, 0.20f * day), argb(shade, 0.0f));
            glow(this.w * 0.06f, this.h * 0.10f, this.w * 0.36f, this.h * 0.36f, shade, 0.55f * day);
            glow(this.w * 0.94f, this.h * 0.10f, this.w * 0.32f, this.h * 0.34f, shade, 0.34f * day);
        }
        this.m.gradient(0, this.h * 0.74f, this.w, this.h, argb(0x060814, 0.0f), argb(0x060814, 0.42f));
    }

    // ---- vector primitives -------------------------------------------------------------------------------------------

    /** Soft ellipse: strongest in the middle, gone at the rim. */
    private void glow(float cx, float cy, float rx, float ry, int rgb, float alpha) {
        if (alpha <= 0.004f) {
            return;
        }
        int rings = 8;
        int inner = argb(rgb, alpha);
        float r0 = 0.0f;
        for (int r = 1; r <= rings; r++) {
            float r1 = r / (float) rings;
            float fall = 1.0f - r1 * r1;
            fall = fall * fall * (1.0f - 0.45f * r1);
            int outer = argb(rgb, alpha * fall);
            for (int s = 0; s < SEG; s += 2) {
                float c0 = COS[s], s0 = SIN[s], c1 = COS[s + 2], s1 = SIN[s + 2];
                this.m.quad(cx + c0 * rx * r0, cy + s0 * ry * r0, inner, cx + c0 * rx * r1, cy + s0 * ry * r1, outer,
                        cx + c1 * rx * r1, cy + s1 * ry * r1, outer, cx + c1 * rx * r0, cy + s1 * ry * r0, inner);
            }
            r0 = r1;
            inner = outer;
        }
    }

    /** Filled circle with a soft edge of one screen pixel. */
    private void disc(float cx, float cy, float r, int centerRgb, int edgeRgb, float alpha) {
        if (alpha <= 0.004f) {
            return;
        }
        int center = argb(centerRgb, alpha);
        int edge = argb(edgeRgb, alpha);
        int clear = argb(edgeRgb, 0.0f);
        float ri = Math.max(0.0f, r - this.px * 0.5f);
        float ro = r + this.px * 0.5f;
        for (int s = 0; s < SEG; s += 2) {
            this.m.quad(cx, cy, center, cx + COS[s] * ri, cy + SIN[s] * ri, edge,
                    cx + COS[s + 1] * ri, cy + SIN[s + 1] * ri, edge, cx + COS[s + 2] * ri, cy + SIN[s + 2] * ri, edge);
        }
        for (int s = 0; s < SEG; s++) {
            this.m.quad(cx + COS[s] * ri, cy + SIN[s] * ri, edge, cx + COS[s] * ro, cy + SIN[s] * ro, clear,
                    cx + COS[s + 1] * ro, cy + SIN[s + 1] * ro, clear, cx + COS[s + 1] * ri, cy + SIN[s + 1] * ri, edge);
        }
    }

    /** Small point of light. */
    private void dot(float x, float y, float r, int rgb, float alpha) {
        int c = argb(rgb, alpha);
        int o = argb(rgb, 0.0f);
        float d = r * 0.7071f;
        for (int s = 0; s < 4; s++) {
            int k = s * SEG / 4;
            int k2 = k + SEG / 4;
            float mx = (COS[k] + COS[k2]) * d;
            float my = (SIN[k] + SIN[k2]) * d;
            this.m.quad(x, y, c, x + COS[k] * r, y + SIN[k] * r, o, x + mx, y + my, o, x + COS[k2] * r, y + SIN[k2] * r, o);
        }
    }

    /** Thin diamond, bright in the middle: one arm pair of a star's glint. */
    private void spark(float x, float y, float rx, float ry, int rgb, float alpha) {
        int c = argb(rgb, alpha);
        int o = argb(rgb, 0.0f);
        this.m.quad(x, y, c, x - rx, y, o, x, y + ry, o, x + rx, y, o);
        this.m.quad(x, y, c, x + rx, y, o, x, y - ry, o, x - rx, y, o);
    }

    /** Tapering stroke with soft sides. */
    private void line(float x0, float y0, float x1, float y1, float w0, float w1, int c0, int c1) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 0.01f) {
            return;
        }
        float nx = -dy / len;
        float ny = dx / len;
        float a0 = w0 * 0.5f, a1 = w1 * 0.5f, b0 = a0 + this.px * 0.8f, b1 = a1 + this.px * 0.8f;
        int t0 = c0 & 0xFFFFFF, t1 = c1 & 0xFFFFFF;
        this.m.quad(x0 + nx * a0, y0 + ny * a0, c0, x1 + nx * a1, y1 + ny * a1, c1, x1 - nx * a1, y1 - ny * a1, c1, x0 - nx * a0, y0 - ny * a0, c0);
        this.m.quad(x0 + nx * b0, y0 + ny * b0, t0, x1 + nx * b1, y1 + ny * b1, t1, x1 + nx * a1, y1 + ny * a1, c1, x0 + nx * a0, y0 + ny * a0, c0);
        this.m.quad(x0 - nx * a0, y0 - ny * a0, c0, x1 - nx * a1, y1 - ny * a1, c1, x1 - nx * b1, y1 - ny * b1, t1, x0 - nx * b0, y0 - ny * b0, t0);
    }

    /** Filled triangle with soft edges. */
    private void triangle(float ax, float ay, float bx, float by, float cx, float cy, int color) {
        this.m.quad(ax, ay, color, bx, by, color, cx, cy, color, cx, cy, color);
        float mx = (ax + bx + cx) / 3.0f;
        float my = (ay + by + cy) / 3.0f;
        edge(ax, ay, bx, by, mx, my, color);
        edge(bx, by, cx, cy, mx, my, color);
        edge(cx, cy, ax, ay, mx, my, color);
    }

    private void edge(float x0, float y0, float x1, float y1, float insideX, float insideY, int color) {
        float nx = y1 - y0;
        float ny = x0 - x1;
        float len = (float) Math.sqrt(nx * nx + ny * ny);
        if (len < 0.01f) {
            return;
        }
        float k = this.px * 0.9f / len;
        if (nx * (insideX - x0) + ny * (insideY - y0) > 0.0f) {
            k = -k;
        }
        int clear = color & 0xFFFFFF;
        this.m.quad(x0, y0, color, x1, y1, color, x1 + nx * k, y1 + ny * k, clear, x0 + nx * k, y0 + ny * k, clear);
    }

    // ---- maths -------------------------------------------------------------------------------------------------------

    private static float sin(double a) {
        return (float) Math.sin(a);
    }

    private static float smooth(float t) {
        float k = Math.clamp(t, 0.0f, 1.0f);
        return k * k * (3.0f - 2.0f * k);
    }

    private static float wrap(float v, float size) {
        float r = v % size;
        return r < 0.0f ? r + size : r;
    }

    private static int mix(int a, int b, float t) {
        float k = Math.clamp(t, 0.0f, 1.0f);
        int r = Math.round(((a >> 16) & 255) + (((b >> 16) & 255) - ((a >> 16) & 255)) * k);
        int g = Math.round(((a >> 8) & 255) + (((b >> 8) & 255) - ((a >> 8) & 255)) * k);
        int bl = Math.round((a & 255) + ((b & 255) - (a & 255)) * k);
        return r << 16 | g << 8 | bl;
    }

    private static int argb(int rgb, float alpha) {
        return Math.round(Math.clamp(alpha, 0.0f, 1.0f) * 255.0f) << 24 | (rgb & 0xFFFFFF);
    }

    // ---- mesh --------------------------------------------------------------------------------------------------------

    private static final Field GUI_STATE = findGuiState();

    /** GuiGraphicsExtractor has no public way to submit a mesh, so its render state is looked up by type. */
    private static Field findGuiState() {
        try {
            for (Field f : GuiGraphicsExtractor.class.getDeclaredFields()) {
                if (f.getType() == GuiRenderState.class) {
                    f.setAccessible(true);
                    return f;
                }
            }
        } catch (RuntimeException e) {
            System.err.println("[atlasmenu] Backdrop falls back to plain gradients: " + e);
        }
        return null;
    }

    private void submit(GuiGraphicsExtractor g, int width, int height) {
        Mesh mesh = this.m;
        if (mesh.count == 0) {
            return;
        }
        if (GUI_STATE != null) {
            try {
                GuiRenderState state = (GuiRenderState) GUI_STATE.get(g);
                mesh.pose.set(g.pose());
                mesh.bounds = new ScreenRectangle(0, 0, width, height).transformMaxBounds(mesh.pose);
                state.addGuiElement(mesh);
                this.nextMesh = (this.nextMesh + 1) % this.meshes.length;
                return;
            } catch (IllegalAccessException e) {
                // fall through to the plain version
            }
        }
        mesh.fillPlain(g);
    }

    /** Coloured quads, four corners each. */
    static final class Mesh implements GuiElementRenderState {
        float[] xy = new float[8 * 12000];
        int[] color = new int[4 * 12000];
        int count; // quads
        final Matrix3x2f pose = new Matrix3x2f();
        private ScreenRectangle bounds;
        private boolean tinted;
        private final float[] hue = new float[9];

        void clear(float shift) {
            this.count = 0;
            float turn = shift - (float) Math.floor(shift);
            this.tinted = turn > 0.0005f && turn < 0.9995f;
            if (this.tinted) {
                // Hue rotation that keeps the brightness, so text stays as readable as before.
                float c = (float) Math.cos(turn * Math.PI * 2.0);
                float s = (float) Math.sin(turn * Math.PI * 2.0);
                float[] q = this.hue;
                q[0] = 0.213f + c * 0.787f - s * 0.213f;
                q[1] = 0.715f - c * 0.715f - s * 0.715f;
                q[2] = 0.072f - c * 0.072f + s * 0.928f;
                q[3] = 0.213f - c * 0.213f + s * 0.143f;
                q[4] = 0.715f + c * 0.285f + s * 0.140f;
                q[5] = 0.072f - c * 0.072f - s * 0.283f;
                q[6] = 0.213f - c * 0.213f - s * 0.787f;
                q[7] = 0.715f - c * 0.715f + s * 0.715f;
                q[8] = 0.072f + c * 0.928f + s * 0.072f;
            }
        }

        void gradient(float x0, float y0, float x1, float y1, int top, int bottom) {
            quad(x0, y0, top, x0, y1, bottom, x1, y1, bottom, x1, y0, top);
        }

        void quad(float x0, float y0, int c0, float x1, float y1, int c1, float x2, float y2, int c2, float x3, float y3, int c3) {
            if (this.count * 4 == this.color.length) {
                this.xy = Arrays.copyOf(this.xy, this.xy.length * 2);
                this.color = Arrays.copyOf(this.color, this.color.length * 2);
            }
            int p = this.count * 8;
            int q = this.count * 4;
            this.count++;
            // Same winding as the game's own rectangles, whichever way the shape was described.
            boolean flip = (x2 - x0) * (y3 - y1) - (x3 - x1) * (y2 - y0) > 0.0f;
            float[] v = this.xy;
            v[p] = x0;
            v[p + 1] = y0;
            v[p + 2] = flip ? x3 : x1;
            v[p + 3] = flip ? y3 : y1;
            v[p + 4] = x2;
            v[p + 5] = y2;
            v[p + 6] = flip ? x1 : x3;
            v[p + 7] = flip ? y1 : y3;
            int[] c = this.color;
            c[q] = tint(c0);
            c[q + 1] = tint(flip ? c3 : c1);
            c[q + 2] = tint(c2);
            c[q + 3] = tint(flip ? c1 : c3);
        }

        private int tint(int argb) {
            float r = (argb >> 16) & 255;
            float g = (argb >> 8) & 255;
            float b = argb & 255;
            float wash = themeStrength * THEME_WEIGHT;
            if (wash > 0.0f) {
                // same brightness, the chosen colour
                int c = themeColor;
                float tr = (c >> 16) & 255;
                float tg = (c >> 8) & 255;
                float tb = c & 255;
                float k = (0.299f * r + 0.587f * g + 0.114f * b) / Math.max(40.0f, 0.299f * tr + 0.587f * tg + 0.114f * tb);
                r += (Math.min(255.0f, tr * k) - r) * wash;
                g += (Math.min(255.0f, tg * k) - g) * wash;
                b += (Math.min(255.0f, tb * k) - b) * wash;
                argb = (argb & 0xFF000000) | (int) r << 16 | (int) g << 8 | (int) b;
            }
            if (!this.tinted) {
                return argb;
            }
            float[] q = this.hue;
            int nr = Math.clamp((int) (q[0] * r + q[1] * g + q[2] * b + 0.5f), 0, 255);
            int ng = Math.clamp((int) (q[3] * r + q[4] * g + q[5] * b + 0.5f), 0, 255);
            int nb = Math.clamp((int) (q[6] * r + q[7] * g + q[8] * b + 0.5f), 0, 255);
            return (argb & 0xFF000000) | nr << 16 | ng << 8 | nb;
        }

        /** Only the axis-aligned gradients: used if the game ever hides its GUI render state from us. */
        void fillPlain(GuiGraphicsExtractor g) {
            for (int i = 0; i < this.count; i++) {
                int p = i * 8;
                float[] v = this.xy;
                if (v[p] == 0.0f && v[p + 2] == 0.0f && v[p + 1] == v[p + 7] && v[p + 3] == v[p + 5] && v[p + 4] == v[p + 6]) {
                    g.fillGradient(0, Math.round(v[p + 1]), Math.round(v[p + 4]), Math.round(v[p + 3]), this.color[i * 4], this.color[i * 4 + 1]);
                }
            }
        }

        @Override
        public void buildVertices(VertexConsumer out) {
            for (int i = 0, n = this.count * 4; i < n; i++) {
                out.addVertexWith2DPose(this.pose, this.xy[i * 2], this.xy[i * 2 + 1]).setColor(this.color[i]);
            }
        }

        @Override
        public RenderPipeline pipeline() {
            return RenderPipelines.GUI;
        }

        @Override
        public TextureSetup textureSetup() {
            return TextureSetup.noTexture();
        }

        @Override
        public ScreenRectangle scissorArea() {
            return null;
        }

        @Override
        public ScreenRectangle bounds() {
            return this.bounds;
        }
    }
}
