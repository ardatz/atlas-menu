package atlasmenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Matrix3x2fStack;

/**
 * Single unified open animation state and coordinate transform for all container screens.
 * Everything inside a container UI (panel, cards, slots, items, widgets, recipe book,
 * 3D entity model, and scissor clips) shares this exact transform and progress value.
 */
public final class AtlasContainerAnim {
    public static final float DURATION_SEC = 0.18f;
    private static final float START_SCALE = 0.93f;
    private static final float START_SLIDE_Y = 12.0f;

    private static boolean active = false;
    private static GuiGraphicsExtractor activeGraphics = null;
    private static float activePivotX = 0.0f;
    private static float activePivotY = 0.0f;
    private static float activeScale = 1.0f;
    private static float activeSlideY = 0.0f;

    private AtlasContainerAnim() {
    }

    public static float computeEase(long startNanos) {
        if (startNanos == 0L) {
            return 0.0f;
        }
        float elapsed = Math.max(0L, System.nanoTime() - startNanos) / 1_000_000_000.0f;
        float t = Math.clamp(elapsed / DURATION_SEC, 0.0f, 1.0f);
        float inv = 1.0f - t;
        return 1.0f - inv * inv * inv;
    }

    public static void beginTransform(GuiGraphicsExtractor g, int screenW, int screenH, float intro) {
        if (active) {
            endTransform(activeGraphics);
        }
        if (g == null || intro >= 0.9995f) {
            return;
        }
        float clamped = Math.clamp(intro, 0.0f, 1.0f);
        float pivotX = screenW * 0.5f;
        float pivotY = screenH * 0.5f;
        float scale = START_SCALE + (1.0f - START_SCALE) * clamped;
        float slideY = (1.0f - clamped) * START_SLIDE_Y;

        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(pivotX, pivotY + slideY);
        pose.scale(scale, scale);
        pose.translate(-pivotX, -pivotY);

        active = true;
        activeGraphics = g;
        activePivotX = pivotX;
        activePivotY = pivotY;
        activeScale = scale;
        activeSlideY = slideY;
    }

    public static void endTransform(GuiGraphicsExtractor g) {
        if (!active) {
            return;
        }
        GuiGraphicsExtractor target = (g != null && g == activeGraphics) ? g : activeGraphics;
        active = false;
        activeGraphics = null;
        activeScale = 1.0f;
        activeSlideY = 0.0f;
        if (target != null) {
            target.pose().popMatrix();
        }
    }

    public static boolean isActiveFor(GuiGraphicsExtractor g) {
        return active && g != null && g == activeGraphics;
    }

    public static float getScale() {
        return active ? activeScale : 1.0f;
    }

    public static float transformX(float x) {
        return active ? (activePivotX + (x - activePivotX) * activeScale) : x;
    }

    public static float transformY(float y) {
        return active ? (activePivotY + activeSlideY + (y - activePivotY) * activeScale) : y;
    }

    public static int transformRoundX(int x) {
        return Math.round(transformX(x));
    }

    public static int transformRoundY(int y) {
        return Math.round(transformY(y));
    }

    public static int transformFloorX(int x) {
        return (int) Math.floor(transformX(x));
    }

    public static int transformFloorY(int y) {
        return (int) Math.floor(transformY(y));
    }

    public static int transformCeilX(int x) {
        return (int) Math.ceil(transformX(x));
    }

    public static int transformCeilY(int y) {
        return (int) Math.ceil(transformY(y));
    }
}
