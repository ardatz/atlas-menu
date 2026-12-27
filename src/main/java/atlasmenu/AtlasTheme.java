package atlasmenu;

import atlasmenu.mixin.AbstractContainerScreenAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.joml.Matrix3x2fStack;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

public final class AtlasTheme {
    // Core Night Atlas palette
    public static final int LOADING_BG_COLOR = 0xFF050714;

    public static final int PANEL_TOP = 0xF01C1933;
    public static final int PANEL_BOTTOM = 0xF0141126;
    public static final int PANEL_HOVER_TOP = 0xF6292247;
    public static final int PANEL_HOVER_BOTTOM = 0xF61B1633;
    public static final int PANEL_DISABLED_TOP = 0xCC131122;
    public static final int PANEL_DISABLED_BOTTOM = 0xCC100E1C;

    public static final int FIELD_TOP = 0xEE0E0C1D;
    public static final int FIELD_BOTTOM = 0xEE141127;
    public static final int FIELD_FOCUSED_TOP = 0xF5141128;
    public static final int FIELD_FOCUSED_BOTTOM = 0xF51B1634;

    public static final int BORDER_PLUM = 0xFF4A3D6B;
    public static final int BORDER_PLUM_BRIGHT = 0xFF6B5994;
    public static final int BORDER_HOVER_SOFT = 0xCC7B66A8;
    public static final int BORDER_DISABLED = 0xFF2D2542;

    public static final int ACCENT_ORANGE = 0xFFE39A55;
    public static final int ACCENT_ORANGE_WASH = 0x2EE39A55;
    public static final int ACCENT_TEAL = 0xFF49D0C0;
    public static final int ACCENT_TEAL_WASH = 0x2E49D0C0;

    public static final int TEXT_LIGHT = 0xFFEDE8F5;
    public static final int TEXT_MUTED = 0xFFAFA5C6;
    public static final int CONTAINER_TINT = 0xFF46406E;

    // Shared backdrop instance (no per-frame allocation)
    private static final AtlasBackdrop SHARED_BACKDROP = new AtlasBackdrop();
    private static long lastBackdropNanos = 0L;
    private static int lastCursorX = 0;
    private static int lastCursorY = 0;
    private static boolean cursorKnown = false;

    // Waiting screen animation clock & rotating Turkish tips
    private static long waitingStartNanos = System.nanoTime();
    private static final String[] TURKISH_TIPS = {
            "İpucu: Envanterde eşyaları hızlı taşımak için Shift + Sol Tık kullanabilirsin.",
            "İpucu: F tuşuyla ana elindeki ve diğer elindeki eşyaları anında değiştirebilirsin.",
            "İpucu: Kalkanını sağ tıkla tutarak iskelet oklarını ve patlamaları engelleyebilirsin.",
            "İpucu: Görüntü ayarlarından görüş mesafesini ayarlamak performansı belirgin biçimde artırır.",
            "İpucu: F3 + G tuşlarıyla yığın (chunk) sınırlarını görüntüleyebilirsin.",
            "İpucu: Yataklar Nether ve End boyutlarında patlar — uyurken dikkatli ol!",
            "İpucu: Yanında bir su kovası taşımak yüksekten düşerken hayatını kurtarabilir.",
            "İpucu: Fırında odun yakarak kömür bulamadığın anlarda odun kömürü üretebilirsin.",
            "İpucu: Ana menüde 1-5 tuşlarıyla ekranlara hızlıca geçiş yapabilirsin.",
            "İpucu: Meşale ve fenerler karanlık mağaralarda canavar doğmasını engeller."
    };

    // Sodium VideoSettingsScreen reflection cache
    private static final Method SODIUM_CREATE_VIDEO_SCREEN = resolveSodiumVideoScreenMethod();

    // Transient per-draw widget flags (client render thread only)
    private static boolean scrollbarHighlighted = false;
    private static float lastSliderAlpha = 1.0f;
    private static boolean buttonHoverOverride = false;
    private static float buttonHoverProgress = 0.0f;


    // Last joined world / server name cache for PauseScreen info block
    private static String lastJoinedWorldName = null;
    private static String lastJoinedServerName = null;

    // Framed-screen centered-title suppression context (client render thread only)
    private static boolean suppressingFramedTitle = false;
    private static String activeFramedTitleText = null;
    private static int activeFramedScreenWidth = 0;

    // Active container render context (client render thread only)
    private static AbstractContainerScreen<?> activeContainerScreen = null;
    private static AbstractContainerMenu activeContainerMenu = null;
    private static int activeContainerLeft = 0;
    private static int activeContainerTop = 0;
    private static int activeContainerW = 0;
    private static int activeContainerH = 0;
    private static boolean activeContainerReplaced = false;
    private static boolean activeContainerPanelDrawn = false;
    private static boolean containerBackdropSuppressed = false;

    // Smooth vector strokes for startup "ATLAS" wordmark (normalized [0..1] per letter box)
    // Format: each entry is {x0, y0, x1, y1}
    private static final float[][][] ATLAS_VECTOR_LETTERS = {
            // A
            {
                    {0.08f, 1.00f, 0.50f, 0.00f},
                    {0.50f, 0.00f, 0.92f, 1.00f},
                    {0.23f, 0.66f, 0.77f, 0.66f}
            },
            // T
            {
                    {0.04f, 0.03f, 0.96f, 0.03f},
                    {0.50f, 0.03f, 0.50f, 1.00f}
            },
            // L
            {
                    {0.14f, 0.00f, 0.14f, 0.97f},
                    {0.14f, 0.97f, 0.90f, 0.97f}
            },
            // A
            {
                    {0.08f, 1.00f, 0.50f, 0.00f},
                    {0.50f, 0.00f, 0.92f, 1.00f},
                    {0.23f, 0.66f, 0.77f, 0.66f}
            },
            // S (13 smooth curve segments)
            {
                    {0.85f, 0.16f, 0.71f, 0.05f},
                    {0.71f, 0.05f, 0.49f, 0.02f},
                    {0.49f, 0.02f, 0.27f, 0.07f},
                    {0.27f, 0.07f, 0.14f, 0.19f},
                    {0.14f, 0.19f, 0.15f, 0.34f},
                    {0.15f, 0.34f, 0.31f, 0.45f},
                    {0.31f, 0.45f, 0.69f, 0.55f},
                    {0.69f, 0.55f, 0.85f, 0.66f},
                    {0.85f, 0.66f, 0.86f, 0.81f},
                    {0.86f, 0.81f, 0.73f, 0.93f},
                    {0.73f, 0.93f, 0.51f, 0.98f},
                    {0.51f, 0.98f, 0.28f, 0.95f},
                    {0.28f, 0.95f, 0.14f, 0.83f}
            }
    };

    private enum SpriteKind {
        BUTTON,
        BUTTON_HIGHLIGHTED,
        BUTTON_DISABLED,
        SLIDER,
        SLIDER_HIGHLIGHTED,
        SLIDER_HANDLE,
        SLIDER_HANDLE_HIGHLIGHTED,
        TEXT_FIELD,
        TEXT_FIELD_HIGHLIGHTED,
        PREEDIT,
        CHECKBOX,
        CHECKBOX_HIGHLIGHTED,
        CHECKBOX_SELECTED,
        CHECKBOX_SELECTED_HIGHLIGHTED,
        TAB,
        TAB_HIGHLIGHTED,
        TAB_SELECTED,
        TAB_SELECTED_HIGHLIGHTED,
        SCROLLER_BACKGROUND,
        SCROLLER,
        CROSS_BUTTON,
        CROSS_BUTTON_HIGHLIGHTED,
        LOCKED_BUTTON,
        LOCKED_BUTTON_HIGHLIGHTED,
        LOCKED_BUTTON_DISABLED,
        UNLOCKED_BUTTON,
        UNLOCKED_BUTTON_HIGHLIGHTED,
        UNLOCKED_BUTTON_DISABLED,
        SLOT_FRAME,
        POPUP_BACKGROUND,
        TOAST_DARK_ORANGE,
        TOAST_DARK_TEAL,
        TOAST_LIGHT_TEAL,
        TOAST_LIGHT_ORANGE,
        SLOT_HIGHLIGHT_BACK,
        SLOT_HIGHLIGHT_FRONT,
        RECIPE_BUTTON,
        RECIPE_BUTTON_HIGHLIGHTED,
        EMPTY_HELMET,
        EMPTY_CHESTPLATE,
        EMPTY_LEGGINGS,
        EMPTY_BOOTS,
        EMPTY_SHIELD,
        ANVIL_TEXT_FIELD,
        ANVIL_TEXT_FIELD_DISABLED,
        CONTAINER_ERROR
    }

    private enum BlitKind {
        MENU_BACKGROUND,
        INWORLD_MENU_BACKGROUND,
        LIST_BACKGROUND,
        INWORLD_LIST_BACKGROUND,
        HEADER_SEPARATOR,
        FOOTER_SEPARATOR,
        TAB_HEADER_BACKGROUND
    }

    private static final Map<Identifier, SpriteKind> SPRITES = new HashMap<>(64);
    private static final Map<Identifier, BlitKind> BLIT_TEXTURES = new HashMap<>(16);
    private static final Map<Identifier, Boolean> CONTAINER_TEXTURE_CACHE = new HashMap<>(64);
    private static final int MAX_CONTAINER_CACHE_SIZE = 256;

    static {
        // Buttons
        regSprite("widget/button", SpriteKind.BUTTON);
        regSprite("widget/button_highlighted", SpriteKind.BUTTON_HIGHLIGHTED);
        regSprite("widget/button_disabled", SpriteKind.BUTTON_DISABLED);
        regSprite("widget/realms_button", SpriteKind.BUTTON);
        regSprite("widget/realms_button_highlighted", SpriteKind.BUTTON_HIGHLIGHTED);
        regSprite("widget/realms_button_disabled", SpriteKind.BUTTON_DISABLED);

        // Sliders
        regSprite("widget/slider", SpriteKind.SLIDER);
        regSprite("widget/slider_highlighted", SpriteKind.SLIDER_HIGHLIGHTED);
        regSprite("widget/slider_handle", SpriteKind.SLIDER_HANDLE);
        regSprite("widget/slider_handle_highlighted", SpriteKind.SLIDER_HANDLE_HIGHLIGHTED);

        // Text fields
        regSprite("widget/text_field", SpriteKind.TEXT_FIELD);
        regSprite("widget/text_field_highlighted", SpriteKind.TEXT_FIELD_HIGHLIGHTED);
        regSprite("widget/preedit", SpriteKind.PREEDIT);

        // Checkboxes
        regSprite("widget/checkbox", SpriteKind.CHECKBOX);
        regSprite("widget/checkbox_highlighted", SpriteKind.CHECKBOX_HIGHLIGHTED);
        regSprite("widget/checkbox_selected", SpriteKind.CHECKBOX_SELECTED);
        regSprite("widget/checkbox_selected_highlighted", SpriteKind.CHECKBOX_SELECTED_HIGHLIGHTED);

        // Tabs
        regSprite("widget/tab", SpriteKind.TAB);
        regSprite("widget/tab_highlighted", SpriteKind.TAB_HIGHLIGHTED);
        regSprite("widget/tab_selected", SpriteKind.TAB_SELECTED);
        regSprite("widget/tab_selected_highlighted", SpriteKind.TAB_SELECTED_HIGHLIGHTED);

        // Scrollbars
        regSprite("widget/scroller_background", SpriteKind.SCROLLER_BACKGROUND);
        regSprite("widget/scroller", SpriteKind.SCROLLER);

        // Auxiliary buttons & slot frames
        regSprite("widget/cross_button", SpriteKind.CROSS_BUTTON);
        regSprite("widget/cross_button_highlighted", SpriteKind.CROSS_BUTTON_HIGHLIGHTED);
        regSprite("widget/locked_button", SpriteKind.LOCKED_BUTTON);
        regSprite("widget/locked_button_highlighted", SpriteKind.LOCKED_BUTTON_HIGHLIGHTED);
        regSprite("widget/locked_button_disabled", SpriteKind.LOCKED_BUTTON_DISABLED);
        regSprite("widget/unlocked_button", SpriteKind.UNLOCKED_BUTTON);
        regSprite("widget/unlocked_button_highlighted", SpriteKind.UNLOCKED_BUTTON_HIGHLIGHTED);
        regSprite("widget/unlocked_button_disabled", SpriteKind.UNLOCKED_BUTTON_DISABLED);
        regSprite("widget/slot_frame", SpriteKind.SLOT_FRAME);

        // Popups & Toasts
        regSprite("popup/background", SpriteKind.POPUP_BACKGROUND);
        regSprite("toast/advancement", SpriteKind.TOAST_DARK_ORANGE);
        regSprite("toast/system", SpriteKind.TOAST_DARK_TEAL);
        regSprite("toast/now_playing", SpriteKind.TOAST_DARK_TEAL);
        regSprite("toast/recipe", SpriteKind.TOAST_LIGHT_TEAL);
        regSprite("toast/tutorial", SpriteKind.TOAST_LIGHT_ORANGE);

        // Container & Recipe Book sprites
        regSprite("container/slot_highlight_back", SpriteKind.SLOT_HIGHLIGHT_BACK);
        regSprite("container/slot_highlight_front", SpriteKind.SLOT_HIGHLIGHT_FRONT);
        regSprite("recipe_book/button", SpriteKind.RECIPE_BUTTON);
        regSprite("recipe_book/button_highlighted", SpriteKind.RECIPE_BUTTON_HIGHLIGHTED);
        regSprite("container/slot/helmet", SpriteKind.EMPTY_HELMET);
        regSprite("container/slot/chestplate", SpriteKind.EMPTY_CHESTPLATE);
        regSprite("container/slot/leggings", SpriteKind.EMPTY_LEGGINGS);
        regSprite("container/slot/boots", SpriteKind.EMPTY_BOOTS);
        regSprite("container/slot/shield", SpriteKind.EMPTY_SHIELD);
        regSprite("container/anvil/text_field", SpriteKind.ANVIL_TEXT_FIELD);
        regSprite("container/anvil/text_field_disabled", SpriteKind.ANVIL_TEXT_FIELD_DISABLED);
        regSprite("container/anvil/error", SpriteKind.CONTAINER_ERROR);
        regSprite("container/grindstone/error", SpriteKind.CONTAINER_ERROR);
        regSprite("container/smithing/error", SpriteKind.CONTAINER_ERROR);

        // Menu / list / separator textures
        regBlit("textures/gui/menu_background.png", BlitKind.MENU_BACKGROUND);
        regBlit("textures/gui/inworld_menu_background.png", BlitKind.INWORLD_MENU_BACKGROUND);
        regBlit("textures/gui/menu_list_background.png", BlitKind.LIST_BACKGROUND);
        regBlit("textures/gui/inworld_menu_list_background.png", BlitKind.INWORLD_LIST_BACKGROUND);
        regBlit("textures/gui/header_separator.png", BlitKind.HEADER_SEPARATOR);
        regBlit("textures/gui/inworld_header_separator.png", BlitKind.HEADER_SEPARATOR);
        regBlit("textures/gui/footer_separator.png", BlitKind.FOOTER_SEPARATOR);
        regBlit("textures/gui/inworld_footer_separator.png", BlitKind.FOOTER_SEPARATOR);
        regBlit("textures/gui/tab_header_background.png", BlitKind.TAB_HEADER_BACKGROUND);
    }

    private AtlasTheme() {
    }

    private static void regSprite(String path, SpriteKind kind) {
        SPRITES.put(Identifier.withDefaultNamespace(path), kind);
    }

    private static void regBlit(String path, BlitKind kind) {
        BLIT_TEXTURES.put(Identifier.withDefaultNamespace(path), kind);
    }

    // -------------------------------------------------------------------------
    // Sodium VideoSettingsScreen Integration (Requirement 5)
    // -------------------------------------------------------------------------

    private static Method resolveSodiumVideoScreenMethod() {
        try {
            Class<?> cls = Class.forName("net.caffeinemc.mods.sodium.client.gui.VideoSettingsScreen");
            return cls.getMethod("createScreen", Screen.class);
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static boolean hasSodiumVideoScreen() {
        return SODIUM_CREATE_VIDEO_SCREEN != null;
    }

    public static Screen tryCreateSodiumVideoScreen(Screen parent) {
        if (SODIUM_CREATE_VIDEO_SCREEN == null) {
            return null;
        }
        try {
            Object created = SODIUM_CREATE_VIDEO_SCREEN.invoke(null, parent);
            if (created instanceof Screen s) {
                return s;
            }
        } catch (Throwable ignored) {
            // Fall back to vanilla VideoSettingsScreen
        }
        return null;
    }

    public static Screen createVideoSettingsScreen(Screen parent, Minecraft mc, Options options) {
        Screen sodium = tryCreateSodiumVideoScreen(parent);
        if (sodium != null) {
            return sodium;
        }
        return new VideoSettingsScreen(parent, mc, options);
    }

    public static boolean isSodiumScreen(Screen screen) {
        if (screen == null) {
            return false;
        }
        String name = screen.getClass().getName();
        return name.startsWith("net.caffeinemc.mods.sodium.") || name.startsWith("me.jellysquid.mods.sodium.")
                || name.startsWith("me.flashyreese.mods.reeses_sodium_options."); // Reese's replaces Sodium's screen
    }

    /** A box drawn by Sodium's screen, recoloured into the Atlas plum and teal and rounded if it is row sized. */
    public static void fillSodium(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int colour) {
        int a = colour >>> 24;
        int r = colour >> 16 & 0xFF;
        int gr = colour >> 8 & 0xFF;
        int b = colour & 0xFF;
        int high = Math.max(r, Math.max(gr, b));
        int low = Math.min(r, Math.min(gr, b));
        boolean grey = high - low < 24;
        int rgb = colour & 0xFFFFFF;
        if (grey && high < 0x60) {
            rgb = high < 0x10 ? 0x1C1833 : 0x2C2550;
            a = a == 0 ? 0 : Math.max(a, 0xB0) + (0xF0 - Math.max(a, 0xB0)) / 2;
        } else if (grey && high < 0xE0) {
            rgb = 0x6B5994;
        } else if (gr > r + 40 && b > r + 30) {
            rgb = 0x49D0C0;
        }
        int c = a << 24 | rgb;
        int w = x1 - x0;
        int h = y1 - y0;
        if (w >= 24 && h >= 12 && h <= 40) {
            fillRoundedRect(g, x0, y0 + 1, w, h - 1, 4, c);
        } else {
            g.fill(x0, y0, x1, y1, c);
        }
    }

    public static boolean isCurrentScreenSodium() {
        Minecraft mc = Minecraft.getInstance();
        return mc != null && mc.gui != null && isSodiumScreen(mc.gui.screen());
    }

    // -------------------------------------------------------------------------
    // Shared Modern Rounded-Rect & Vector Primitives (Requirement 1)
    // -------------------------------------------------------------------------

    private static int cornerInset(int radius, int row) {
        double dy = radius - row - 0.5;
        double span = Math.sqrt(Math.max(0.0, (double) radius * radius - dy * dy));
        return Math.max(0, radius - (int) Math.floor(span + 0.15));
    }

    public static void fillRoundedRect(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int argb) {
        if (w <= 0 || h <= 0 || ((argb >>> 24) & 0xFF) == 0) {
            return;
        }
        int r = Math.min(radius, Math.min(w / 2, h / 2));
        if (r <= 1) {
            g.fill(x, y, x + w, y + h, argb);
            return;
        }
        AtlasShapes shape = new AtlasShapes();
        for (int i = 0; i < r; i++) {
            int inset = cornerInset(r, i);
            int x1 = x + inset;
            int x2 = x + w - inset;
            if (x2 > x1) {
                shape.rect(x1, y + i, x2, y + i + 1, argb);
                int by = y + h - 1 - i;
                if (by > y + i) {
                    shape.rect(x1, by, x2, by + 1, argb);
                }
            }
        }
        if (y + r < y + h - r) {
            shape.rect(x, y + r, x + w, y + h - r, argb);
        }
        shape.draw(g);
    }

    public static void fillRoundedRectGradient(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int topArgb, int botArgb) {
        if (w <= 0 || h <= 0) {
            return;
        }
        if (((topArgb >>> 24) & 0xFF) == 0 && ((botArgb >>> 24) & 0xFF) == 0) {
            return;
        }
        int r = Math.min(radius, Math.min(w / 2, h / 2));
        if (r <= 1) {
            g.fillGradient(x, y, x + w, y + h, topArgb, botArgb);
            return;
        }
        AtlasShapes shape = new AtlasShapes();
        float denom = Math.max(1.0f, (float) (h - 1));
        for (int i = 0; i < r; i++) {
            int inset = cornerInset(r, i);
            int x1 = x + inset;
            int x2 = x + w - inset;
            if (x2 > x1) {
                int topRowCol = lerpArgb(topArgb, botArgb, i / denom);
                shape.rect(x1, y + i, x2, y + i + 1, topRowCol);
                int bottomRowIdx = h - 1 - i;
                if (bottomRowIdx > i) {
                    int botRowCol = lerpArgb(topArgb, botArgb, bottomRowIdx / denom);
                    shape.rect(x1, y + bottomRowIdx, x2, y + bottomRowIdx + 1, botRowCol);
                }
            }
        }
        int midTop = y + r;
        int midBot = y + h - r;
        if (midBot > midTop) {
            int cTop = lerpArgb(topArgb, botArgb, r / denom);
            int cBot = lerpArgb(topArgb, botArgb, (h - 1 - r) / denom);
            shape.gradient(x, midTop, x + w, midBot, cTop, cBot);
        }
        shape.draw(g);
    }

    public static void drawRoundedStroke(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int argb) {
        if (w <= 1 || h <= 1 || ((argb >>> 24) & 0xFF) == 0) {
            return;
        }
        int r = Math.min(radius, Math.min(w / 2, h / 2));
        if (r <= 1) {
            g.outline(x, y, w, h, argb);
            return;
        }
        AtlasShapes shape = new AtlasShapes();
        int inset0 = cornerInset(r, 0);
        // Top and bottom flat edges
        if (w - inset0 * 2 > 0) {
            shape.rect(x + inset0, y, x + w - inset0, y + 1, argb);
            shape.rect(x + inset0, y + h - 1, x + w - inset0, y + h, argb);
        }
        // Left and right flat vertical edges
        if (y + r < y + h - r) {
            shape.rect(x, y + r, x + 1, y + h - r, argb);
            shape.rect(x + w - 1, y + r, x + w, y + h - r, argb);
        }
        // Connected corner arc pixels
        int prevInset = inset0;
        for (int i = 1; i < r; i++) {
            int curInset = cornerInset(r, i);
            int spanEnd = Math.max(curInset + 1, prevInset);
            // Top-left & top-right
            shape.rect(x + curInset, y + i, x + spanEnd, y + i + 1, argb);
            shape.rect(x + w - spanEnd, y + i, x + w - curInset, y + i + 1, argb);
            // Bottom-left & bottom-right
            int by = y + h - 1 - i;
            if (by > y + i) {
                shape.rect(x + curInset, by, x + spanEnd, by + 1, argb);
                shape.rect(x + w - spanEnd, by, x + w - curInset, by + 1, argb);
            }
            prevInset = curInset;
        }
        shape.draw(g);
    }

    public static void drawSoftShadow(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int spread, float alpha) {
        if (w <= 2 || h <= 2 || alpha <= 0.01f || spread <= 0) {
            return;
        }
        int s3 = Math.max(2, spread);
        int s2 = Math.max(1, (spread * 2) / 3);
        int s1 = Math.max(1, spread / 3);
        fillRoundedRect(g, x - s3, y - s3 + 2, w + s3 * 2, h + s3 * 2, radius + s3, withAlpha(0x03020A, alpha * 0.09f));
        fillRoundedRect(g, x - s2, y - s2 + 2, w + s2 * 2, h + s2 * 2, radius + s2, withAlpha(0x03020A, alpha * 0.16f));
        fillRoundedRect(g, x - s1, y - s1 + 1, w + s1 * 2, h + s1 * 2, radius + s1, withAlpha(0x03020A, alpha * 0.24f));
    }

    /**
     * Headline text at any scale. The font's own shadow grows with the scale and turns into a second, muddy copy of
     * large letters; this one stays a short dark offset.
     */
    public static void drawHeadline(GuiGraphicsExtractor g, Font font, String text, float x, float y, float scale, int argb) {
        float offset = 1.0f + (scale - 1.0f) * 0.25f;
        int shadow = withAlpha(0x07060F, ((argb >>> 24) & 0xFF) / 255.0f * 0.62f);
        Matrix3x2fStack pose = g.pose();
        for (int pass = 0; pass < 2; pass++) {
            float shift = pass == 0 ? offset : 0.0f;
            pose.pushMatrix();
            pose.translate(x + shift, y + shift);
            pose.scale(scale, scale);
            g.text(font, text, 0, 0, pass == 0 ? shadow : argb, false);
            pose.popMatrix();
        }
    }

    public static void fillCircle(GuiGraphicsExtractor g, int cx, int cy, int radius, int argb) {
        if (radius <= 0 || ((argb >>> 24) & 0xFF) == 0) {
            return;
        }
        fillRoundedRect(g, cx - radius, cy - radius, radius * 2, radius * 2, radius, argb);
    }

    public static void drawRotatedQuad(GuiGraphicsExtractor g, float x1, float y1, float x2, float y2, float thickness, int argb) {
        if (((argb >>> 24) & 0xFF) == 0 || thickness <= 0.05f) {
            return;
        }
        float dx = x2 - x1;
        float dy = y2 - y1;
        float len = (float) Math.hypot(dx, dy);
        if (len < 0.1f) {
            return;
        }
        float angle = (float) Math.atan2(dy, dx);
        float cap = thickness * 0.22f;
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(x1, y1);
        pose.rotate(angle);
        pose.translate(-cap, -thickness * 0.5f);
        pose.scale(len + cap * 2.0f, thickness);
        g.fill(0, 0, 1, 1, argb);
        pose.popMatrix();
    }

    public static void drawRingArc(
            GuiGraphicsExtractor g,
            float cx,
            float cy,
            float radius,
            float thickness,
            float startRad,
            float sweepRad,
            int segments,
            int argb
    ) {
        if (segments <= 0 || Math.abs(sweepRad) < 0.002f || ((argb >>> 24) & 0xFF) == 0) {
            return;
        }
        float step = sweepRad / segments;
        float prevX = cx + (float) Math.cos(startRad) * radius;
        float prevY = cy + (float) Math.sin(startRad) * radius;
        for (int i = 1; i <= segments; i++) {
            float ang = startRad + step * i;
            float nx = cx + (float) Math.cos(ang) * radius;
            float ny = cy + (float) Math.sin(ang) * radius;
            drawRotatedQuad(g, prevX, prevY, nx, ny, thickness, argb);
            prevX = nx;
            prevY = ny;
        }
    }

    public static void drawSlotTile(GuiGraphicsExtractor g, int x, int y, int size, int radius, float alpha, boolean elevated, int accentRgb) {
        if (size <= 2 || alpha <= 0.01f) {
            return;
        }
        int top = elevated ? withAlpha(0x211B3D, alpha * 0.94f) : withAlpha(0x0D0B1D, alpha * 0.88f);
        int bot = elevated ? withAlpha(0x18132F, alpha * 0.96f) : withAlpha(0x141129, alpha * 0.92f);
        fillRoundedRectGradient(g, x, y, size, size, radius, top, bot);
        int border = accentRgb != 0 ? withAlpha(accentRgb, alpha * 0.72f) : withAlpha(0x3B305C, alpha * 0.85f);
        drawRoundedStroke(g, x, y, size, size, radius, border);
    }

    // -------------------------------------------------------------------------
    // Smooth Vector UI Icons (No Blocky Bitmaps)
    // -------------------------------------------------------------------------

    public static void drawVectorCheck(GuiGraphicsExtractor g, float cx, float cy, float size, float thick, int argb) {
        float x0 = cx - size * 0.42f;
        float y0 = cy + size * 0.02f;
        float x1 = cx - size * 0.08f;
        float y1 = cy + size * 0.36f;
        float x2 = cx + size * 0.44f;
        float y2 = cy - size * 0.34f;
        drawRotatedQuad(g, x0, y0, x1, y1, thick, argb);
        drawRotatedQuad(g, x1, y1, x2, y2, thick, argb);
    }

    public static void drawVectorCross(GuiGraphicsExtractor g, float cx, float cy, float radius, float thick, int argb) {
        drawRotatedQuad(g, cx - radius, cy - radius, cx + radius, cy + radius, thick, argb);
        drawRotatedQuad(g, cx + radius, cy - radius, cx - radius, cy + radius, thick, argb);
    }

    public static void drawVectorChevronRight(GuiGraphicsExtractor g, float cx, float cy, float size, float thick, int argb) {
        drawRotatedQuad(g, cx - size * 0.4f, cy - size * 0.6f, cx + size * 0.35f, cy, thick, argb);
        drawRotatedQuad(g, cx + size * 0.35f, cy, cx - size * 0.4f, cy + size * 0.6f, thick, argb);
    }

    public static void drawVectorArrowRight(GuiGraphicsExtractor g, float x, float cy, float length, float headSize, float thick, int argb) {
        float endX = x + length;
        drawRotatedQuad(g, x, cy, endX - 1.0f, cy, thick, argb);
        drawRotatedQuad(g, endX - headSize, cy - headSize * 0.75f, endX, cy, thick, argb);
        drawRotatedQuad(g, endX - headSize, cy + headSize * 0.75f, endX, cy, thick, argb);
    }

    public static void drawVectorPlus(GuiGraphicsExtractor g, float cx, float cy, float halfLen, float thick, int argb) {
        drawRotatedQuad(g, cx - halfLen, cy, cx + halfLen, cy, thick, argb);
        drawRotatedQuad(g, cx, cy - halfLen, cx, cy + halfLen, thick, argb);
    }

    public static void drawVectorLock(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean locked, int argb) {
        int bw = Math.max(6, Math.min(w - 6, 8));
        int bh = Math.max(5, Math.min(h - 8, 6));
        int bx = x + (w - bw) / 2;
        int by = y + h / 2;
        fillRoundedRect(g, bx, by, bw, bh, 2, argb);
        int shackleR = Math.max(2, bw / 2 - 1);
        float scx = x + w * 0.5f + (locked ? 0.0f : 1.5f);
        float scy = by + 0.5f;
        float start = (float) Math.PI;
        float sweep = locked ? (float) Math.PI : (float) (Math.PI * 0.68);
        drawRingArc(g, scx, scy, shackleR, 1.3f, start, sweep, 8, argb);
    }

    public static void drawVectorBook(GuiGraphicsExtractor g, int x, int y, int w, int h, int argb) {
        float cx = x + w * 0.5f;
        float cy = y + h * 0.5f;
        float hw = Math.min(w, h) * 0.28f;
        float hh = Math.min(w, h) * 0.24f;
        // Spine
        drawRotatedQuad(g, cx, cy - hh * 0.85f, cx, cy + hh, 1.2f, argb);
        // Left page
        drawRotatedQuad(g, cx - hw, cy - hh, cx, cy - hh * 0.75f, 1.2f, argb);
        drawRotatedQuad(g, cx - hw, cy - hh, cx - hw, cy + hh * 0.85f, 1.2f, argb);
        drawRotatedQuad(g, cx - hw, cy + hh * 0.85f, cx, cy + hh, 1.2f, argb);
        // Right page
        drawRotatedQuad(g, cx + hw, cy - hh, cx, cy - hh * 0.75f, 1.2f, argb);
        drawRotatedQuad(g, cx + hw, cy - hh, cx + hw, cy + hh * 0.85f, 1.2f, argb);
        drawRotatedQuad(g, cx + hw, cy + hh * 0.85f, cx, cy + hh, 1.2f, argb);
    }

    public static void drawVectorFlame(GuiGraphicsExtractor g, int x, int y, int w, int h, float fillFrac, int baseArgb, int hotArgb) {
        if (fillFrac <= 0.01f) {
            return;
        }
        int cx = x + w / 2;
        int bottom = y + h;
        int maxH = Math.max(4, h);
        int activeH = Math.max(1, Math.round(maxH * Math.clamp(fillFrac, 0.0f, 1.0f)));
        int topY = bottom - activeH;
        g.enableScissor(x - 1, topY, x + w + 1, bottom + 1);
        // Outer teardrop built from soft circles + pointed tip
        fillCircle(g, cx, bottom - 4, 4, baseArgb);
        drawRotatedQuad(g, cx - 3.0f, bottom - 5.0f, cx, y + 1.5f, 2.2f, baseArgb);
        drawRotatedQuad(g, cx + 3.0f, bottom - 5.0f, cx, y + 1.5f, 2.2f, baseArgb);
        // Inner bright core
        fillCircle(g, cx, bottom - 3, 2, hotArgb);
        drawRotatedQuad(g, cx, bottom - 3.0f, cx, y + 5.0f, 1.4f, hotArgb);
        g.disableScissor();
    }

    public static void drawVectorTrash(GuiGraphicsExtractor g, int x, int y, int size, int argb) {
        float cx = x + size * 0.5f;
        float top = y + size * 0.24f;
        float bot = y + size * 0.78f;
        float hw = size * 0.24f;
        // Lid
        drawRotatedQuad(g, cx - hw * 1.25f, top, cx + hw * 1.25f, top, 1.3f, argb);
        drawRotatedQuad(g, cx - hw * 0.45f, top - 2.0f, cx + hw * 0.45f, top - 2.0f, 1.3f, argb);
        // Can body
        drawRotatedQuad(g, cx - hw, top + 2.0f, cx - hw * 0.8f, bot, 1.2f, argb);
        drawRotatedQuad(g, cx + hw, top + 2.0f, cx + hw * 0.8f, bot, 1.2f, argb);
        drawRotatedQuad(g, cx - hw * 0.8f, bot, cx + hw * 0.8f, bot, 1.2f, argb);
    }

    public static void drawVectorSearch(GuiGraphicsExtractor g, float cx, float cy, float r, int argb) {
        drawRingArc(g, cx, cy, r, 1.2f, 0.0f, (float) (Math.PI * 2.0), 14, argb);
        drawRotatedQuad(g, cx + r * 0.72f, cy + r * 0.72f, cx + r * 1.55f, cy + r * 1.55f, 1.4f, argb);
    }

    public static void drawVectorArmorSilhouette(GuiGraphicsExtractor g, SpriteKind kind, int x, int y, int w, int h, float alpha) {
        int col = withAlpha(0x7B6EA0, alpha * 0.48f);
        float cx = x + w * 0.5f;
        float cy = y + h * 0.5f;
        switch (kind) {
            case EMPTY_HELMET -> {
                drawRingArc(g, cx, cy + 1.0f, 4.5f, 1.3f, (float) Math.PI, (float) Math.PI, 10, col);
                drawRotatedQuad(g, cx - 4.5f, cy + 1.0f, cx - 4.5f, cy + 4.5f, 1.3f, col);
                drawRotatedQuad(g, cx + 4.5f, cy + 1.0f, cx + 4.5f, cy + 4.5f, 1.3f, col);
                drawRotatedQuad(g, cx - 4.5f, cy + 2.0f, cx + 4.5f, cy + 2.0f, 1.1f, col);
            }
            case EMPTY_CHESTPLATE -> {
                drawRotatedQuad(g, cx - 5.0f, cy - 3.5f, cx - 2.0f, cy - 4.5f, 1.3f, col);
                drawRotatedQuad(g, cx + 5.0f, cy - 3.5f, cx + 2.0f, cy - 4.5f, 1.3f, col);
                drawRotatedQuad(g, cx - 5.0f, cy - 3.5f, cx - 3.5f, cy + 4.5f, 1.3f, col);
                drawRotatedQuad(g, cx + 5.0f, cy - 3.5f, cx + 3.5f, cy + 4.5f, 1.3f, col);
                drawRotatedQuad(g, cx - 3.5f, cy + 4.5f, cx + 3.5f, cy + 4.5f, 1.3f, col);
            }
            case EMPTY_LEGGINGS -> {
                drawRotatedQuad(g, cx - 4.0f, cy - 4.5f, cx + 4.0f, cy - 4.5f, 1.3f, col);
                drawRotatedQuad(g, cx - 4.0f, cy - 4.5f, cx - 3.5f, cy + 4.5f, 1.3f, col);
                drawRotatedQuad(g, cx + 4.0f, cy - 4.5f, cx + 3.5f, cy + 4.5f, 1.3f, col);
                drawRotatedQuad(g, cx, cy - 1.0f, cx - 1.0f, cy + 4.5f, 1.2f, col);
                drawRotatedQuad(g, cx, cy - 1.0f, cx + 1.0f, cy + 4.5f, 1.2f, col);
            }
            case EMPTY_BOOTS -> {
                drawRotatedQuad(g, cx - 4.0f, cy - 2.5f, cx - 4.0f, cy + 3.5f, 1.3f, col);
                drawRotatedQuad(g, cx - 4.5f, cy + 3.5f, cx - 1.5f, cy + 3.5f, 1.5f, col);
                drawRotatedQuad(g, cx + 4.0f, cy - 2.5f, cx + 4.0f, cy + 3.5f, 1.3f, col);
                drawRotatedQuad(g, cx + 1.5f, cy + 3.5f, cx + 4.5f, cy + 3.5f, 1.5f, col);
            }
            case EMPTY_SHIELD -> {
                drawRotatedQuad(g, cx - 4.2f, cy - 4.5f, cx + 4.2f, cy - 4.5f, 1.3f, col);
                drawRotatedQuad(g, cx - 4.2f, cy - 4.5f, cx - 3.8f, cy + 0.8f, 1.3f, col);
                drawRotatedQuad(g, cx + 4.2f, cy - 4.5f, cx + 3.8f, cy + 0.8f, 1.3f, col);
                drawRotatedQuad(g, cx - 3.8f, cy + 0.8f, cx, cy + 5.0f, 1.3f, col);
                drawRotatedQuad(g, cx + 3.8f, cy + 0.8f, cx, cy + 5.0f, 1.3f, col);
            }
            default -> {
            }
        }
    }

    // -------------------------------------------------------------------------
    // State / Cursor / Session Helpers
    // -------------------------------------------------------------------------

    public static void updateCursor(int mouseX, int mouseY) {
        lastCursorX = mouseX;
        lastCursorY = mouseY;
        cursorKnown = true;
    }

    public static void setScrollbarHighlighted(boolean highlighted) {
        scrollbarHighlighted = highlighted;
    }

    public static float getLastSliderAlpha() {
        return lastSliderAlpha;
    }

    public static void beginButtonHover(float hoverProgress) {
        buttonHoverOverride = true;
        buttonHoverProgress = Math.clamp(hoverProgress, 0.0f, 1.0f);
    }

    public static void endButtonHover() {
        buttonHoverOverride = false;
        buttonHoverProgress = 0.0f;
    }

    public static void setLastJoinedWorldName(String name) {
        lastJoinedWorldName = (name != null && !name.isBlank()) ? name : null;
    }

    public static void setLastJoinedServerName(String name) {
        lastJoinedServerName = (name != null && !name.isBlank()) ? name : null;
    }

    public static String resolveSessionName(Minecraft mc) {
        if (mc == null) {
            return atlasmenu.AtlasLang.t("Atlas Oturumu");
        }
        if (mc.isLocalServer()) {
            IntegratedServer server = mc.getSingleplayerServer();
            if (server != null) {
                try {
                    Method getWorldData = server.getClass().getMethod("getWorldData");
                    Object worldData = getWorldData.invoke(server);
                    if (worldData != null) {
                        Method getLevelName = worldData.getClass().getMethod("getLevelName");
                        Object name = getLevelName.invoke(worldData);
                        if (name instanceof String s && !s.isBlank()) {
                            return s;
                        }
                    }
                } catch (Throwable ignored) {
                    // Fall back to tracked name
                }
            }
            return lastJoinedWorldName != null ? lastJoinedWorldName : atlasmenu.AtlasLang.t("Tek Oyunculu Dünya");
        }
        try {
            Method getCurrentServer = mc.getClass().getMethod("getCurrentServer");
            Object data = getCurrentServer.invoke(mc);
            if (data instanceof ServerData sd) {
                if (sd.name != null && !sd.name.isBlank()) {
                    return sd.name;
                }
                if (sd.ip != null && !sd.ip.isBlank()) {
                    return sd.ip;
                }
            }
        } catch (Throwable ignored) {
            // Fall back to tracked name
        }
        return lastJoinedServerName != null ? lastJoinedServerName : atlasmenu.AtlasLang.t("Çok Oyunculu Sunucu");
    }

    public static void beginFramedTitleSuppression(Component title, int screenWidth) {
        if (title != null) {
            String raw = title.getString();
            if (raw != null && !raw.isBlank()) {
                suppressingFramedTitle = true;
                activeFramedTitleText = raw;
                activeFramedScreenWidth = screenWidth;
                return;
            }
        }
        suppressingFramedTitle = false;
        activeFramedTitleText = null;
        activeFramedScreenWidth = 0;
    }

    public static void endFramedTitleSuppression() {
        suppressingFramedTitle = false;
        activeFramedTitleText = null;
        activeFramedScreenWidth = 0;
    }

    public static boolean shouldSuppressCenteredTitle(String text, int centerX, int y) {
        if (!suppressingFramedTitle || activeFramedTitleText == null || text == null) {
            return false;
        }
        if (y < 0 || y > 48) {
            return false;
        }
        if (Math.abs(centerX - activeFramedScreenWidth / 2) > 12) {
            return false;
        }
        return text.equals(activeFramedTitleText);
    }

    public static boolean shouldSuppressCenteredTitle(Component text, int centerX, int y) {
        return text != null && shouldSuppressCenteredTitle(text.getString(), centerX, y);
    }

    // -------------------------------------------------------------------------
    // Container Render Context & Generic Replacement (Requirement 2)
    // -------------------------------------------------------------------------

    public static void beginContainerRender(
            AbstractContainerScreen<?> screen,
            int leftPos,
            int topPos,
            int imageWidth,
            int imageHeight,
            AbstractContainerMenu menu
    ) {
        activeContainerScreen = screen;
        activeContainerMenu = menu;
        activeContainerLeft = leftPos;
        activeContainerTop = topPos;
        activeContainerW = imageWidth;
        activeContainerH = imageHeight;
        activeContainerReplaced = false;
        activeContainerPanelDrawn = false;
    }

    private static AbstractContainerScreen<?> rebuiltScreen;

    /** True when this screen's panel was drawn in code, so it needs no frame around the vanilla texture. */
    public static boolean isContainerRebuilt(AbstractContainerScreen<?> screen) {
        return rebuiltScreen == screen;
    }

    public static void markContainerRebuilt() {
        activeContainerReplaced = true;
        activeContainerPanelDrawn = true;
    }

    public static boolean wasContainerReplaced() {
        return activeContainerReplaced;
    }

    public static void endContainerRender() {
        activeContainerScreen = null;
        activeContainerMenu = null;
        activeContainerReplaced = false;
        activeContainerPanelDrawn = false;
    }

    public static void setContainerBackdropSuppressed(boolean suppressed) {
        containerBackdropSuppressed = suppressed;
    }

    private static String matchReplaceableContainer(Identifier texture) {
        if (texture == null) {
            return null;
        }
        String path = texture.getPath();
        if (path.endsWith("textures/gui/recipe_book.png")) {
            return "recipe_book";
        }
        if (!path.startsWith("textures/gui/container/")) {
            return null;
        }
        String file = path.substring("textures/gui/container/".length());
        return switch (file) {
            case "generic_54.png",
                 "shulker_box.png",
                 "dispenser.png",
                 "hopper.png",
                 "crafting_table.png",
                 "furnace.png",
                 "blast_furnace.png",
                 "smoker.png",
                 "anvil.png",
                 "grindstone.png",
                 "smithing.png",
                 "brewing_stand.png" -> file;
            default -> null;
        };
    }

    public static boolean tryDrawReplacedContainerTexture(
            GuiGraphicsExtractor g,
            Identifier texture,
            int x,
            int y,
            float u,
            float v,
            int width,
            int height
    ) {
        String key = matchReplaceableContainer(texture);
        if (key == null) {
            return false;
        }
        if ("recipe_book".equals(key)) {
            if (width >= 100 && height >= 100) {
                int railW = 30;
                int unitX = x - railW;
                int unitW = width + railW;
                // Unified outer glass panel covering integrated tab rail + recipe book body
                drawSoftShadow(g, unitX, y, unitW, height, 9, 6, 0.88f);
                fillRoundedRectGradient(g, unitX, y, unitW, height, 9, 0xF218152E, 0xF5110E22);
                // Slightly deeper left tab rail background inside the unified unit
                fillRoundedRect(g, unitX + 1, y + 1, railW, height - 2, 8, 0xCC0D0A1B);
                // Crisp vertical divider separating attached tabs from recipe body
                g.fill(x, y + 6, x + 1, y + height - 6, 0x88524378);
                // Outer stroke & top luminous accent bar across unified unit
                drawRoundedStroke(g, unitX, y, unitW, height, 9, 0xCC584980);
                fillRoundedRect(g, unitX + 12, y + 1, Math.max(12, unitW - 24), 2, 1, 0x9949D0C0);
                // Magnifier icon beside the search field
                drawVectorSearch(g, x + 15.5f, y + 19.5f, 3.0f, 0xCCA79DC4);
                // Inner recipe grid card
                if (width > 24 && height > 44) {
                    fillRoundedRect(g, x + 9, y + 29, width - 18, height - 38, 6, 0x990D0B1D);
                    drawRoundedStroke(g, x + 9, y + 29, width - 18, height - 38, 6, 0x66403464);
                }
            } else {
                // Small recipe book sub-part -> subtle pill
                fillRoundedRect(g, x, y, width, height, 3, 0x88141128);
            }
            return true;
        }

        if (activeContainerScreen == null || activeContainerMenu == null) {
            // the panel texture is drawn with the background, before extractContents sets the context
            Minecraft mc = Minecraft.getInstance();
            if (!(mc.gui.screen() instanceof AbstractContainerScreen<?> screen)) {
                return false;
            }
            AbstractContainerScreenAccessor at = (AbstractContainerScreenAccessor) screen;
            beginContainerRender(screen, at.atlasmenu$getLeftPos(), at.atlasmenu$getTopPos(),
                    at.atlasmenu$getImageWidth(), at.atlasmenu$getImageHeight(), screen.getMenu());
        }

        rebuiltScreen = activeContainerScreen;
        activeContainerReplaced = true;
        if (activeContainerPanelDrawn) {
            // Suppress second half blit (e.g. generic_54.png draws top & bottom separately)
            return true;
        }
        activeContainerPanelDrawn = true;

        int px = activeContainerLeft;
        int py = activeContainerTop;
        int pw = activeContainerW;
        int ph = activeContainerH;

        // Soft outer shadow + modern rounded container panel
        drawSoftShadow(g, px, py, pw, ph, 10, 6, 0.90f);
        fillRoundedRectGradient(g, px, py, pw, ph, 10, 0xF41A1633, 0xF6110E23);
        drawRoundedStroke(g, px, py, pw, ph, 10, 0xCC5A4B84);
        // Subtle top rim shimmer
        fillRoundedRect(g, px + 14, py + 1, Math.max(12, pw - 28), 2, 1, 0x8849D0C0);

        // Draw rounded slot tile behind every active slot
        for (Slot slot : activeContainerMenu.slots) {
            if (slot != null && slot.isActive() && slot.x >= -4 && slot.y >= -4 && slot.x < pw && slot.y < ph) {
                drawSlotTile(g, px + slot.x - 1, py + slot.y - 1, 18, 4, 1.0f, false, 0);
            }
        }

        // Static code-drawn tracks / glyphs for specialized generic containers
        int trackCol = 0xAA4D4172;
        switch (key) {
            case "crafting_table.png" -> drawVectorArrowRight(g, px + 90, py + 43, 21, 5.5f, 2.0f, trackCol);
            case "furnace.png", "blast_furnace.png", "smoker.png" -> {
                drawVectorFlame(g, px + 56, py + 36, 14, 14, 1.0f, 0x443D325E, 0x44504278);
                drawVectorArrowRight(g, px + 79, py + 42, 23, 5.5f, 2.2f, trackCol);
            }
            case "anvil.png" -> {
                drawVectorPlus(g, px + 56, py + 55, 5.5f, 2.0f, trackCol);
                drawVectorArrowRight(g, px + 101, py + 55, 21, 5.5f, 2.0f, trackCol);
            }
            case "grindstone.png" -> drawVectorArrowRight(g, px + 95, py + 42, 22, 5.5f, 2.0f, trackCol);
            case "smithing.png" -> {
                drawVectorPlus(g, px + 55, py + 55, 5.0f, 1.8f, trackCol);
                drawVectorArrowRight(g, px + 70, py + 55, 20, 5.0f, 2.0f, trackCol);
            }
            case "brewing_stand.png" -> {
                fillRoundedRect(g, px + 60, py + 44, 18, 4, 2, 0x88120F24);
                drawRoundedStroke(g, px + 60, py + 44, 18, 4, 2, 0x664A3D6B);
                fillRoundedRect(g, px + 99, py + 16, 4, 28, 2, 0x88120F24);
                drawRoundedStroke(g, px + 99, py + 16, 4, 28, 2, 0x664A3D6B);
            }
            default -> {
            }
        }
        return true;
    }

    public static boolean tryDrawCroppedSprite(
            GuiGraphicsExtractor g,
            Identifier sprite,
            int texW,
            int texH,
            int u,
            int v,
            int x,
            int y,
            int w,
            int h,
            int color
    ) {
        if (sprite == null || w <= 0 || h <= 0) {
            return false;
        }
        String path = sprite.getPath();
        float alpha = ((color >>> 24) & 0xFF) / 255.0f;
        if (alpha <= 0.01f) {
            return true;
        }

        if (path.endsWith("/lit_progress")) {
            float frac = texH > 0 ? Math.clamp((float) h / (float) texH, 0.0f, 1.0f) : 1.0f;
            int fullY = y - v;
            drawVectorFlame(g, x, fullY, Math.max(12, texW), Math.max(12, texH), frac,
                    withAlpha(0xF58A3C, alpha), withAlpha(0xFFE082, alpha));
            return true;
        }
        if (path.endsWith("/burn_progress")) {
            int fullW = Math.max(w, texW);
            float frac = fullW > 0 ? Math.clamp((float) w / (float) fullW, 0.0f, 1.0f) : 1.0f;
            int cy = y + h / 2;
            int barW = Math.max(1, Math.round((fullW - 2) * frac));
            fillRoundedRectGradient(g, x, cy - 2, barW, 4, 2,
                    withAlpha(0x49D0C0, alpha), withAlpha(0xE39A55, alpha));
            if (frac > 0.72f) {
                float headAlpha = ((frac - 0.72f) / 0.28f) * alpha;
                drawVectorArrowRight(g, x, cy, fullW - 1, 5.5f, 2.2f, withAlpha(0xF6B970, headAlpha));
            }
            return true;
        }
        if (path.endsWith("/fuel_length")) {
            fillRoundedRect(g, x, y, w, h, 2, withAlpha(0xF5A65B, alpha));
            return true;
        }
        if (path.endsWith("/brew_progress")) {
            fillRoundedRect(g, x + 2, y, Math.max(3, w - 4), h, 2, withAlpha(0x49D0C0, alpha));
            return true;
        }
        if (path.endsWith("/bubbles")) {
            int count = Math.max(1, h / 6);
            for (int i = 0; i < count; i++) {
                int bx = x + 3 + ((i * 5) % Math.max(3, w - 5));
                int by = y + h - 3 - i * 5;
                if (by >= y) {
                    fillCircle(g, bx, by, 2, withAlpha(0x49D0C0, alpha * 0.85f));
                }
            }
            return true;
        }
        return false;
    }

    public static void drawTintedContainerFrame(GuiGraphicsExtractor g, int leftPos, int topPos, int imageWidth, int imageHeight) {
        if (imageWidth <= 0 || imageHeight <= 0) {
            return;
        }
        int pad = 5;
        int fx = leftPos - pad;
        int fy = topPos - pad;
        int fw = imageWidth + pad * 2;
        int fh = imageHeight + pad * 2;
        drawSoftShadow(g, fx, fy, fw, fh, 8, 5, 0.70f);
        drawRoundedStroke(g, fx, fy, fw, fh, 8, 0xCC5E4E88);
    }

    // -------------------------------------------------------------------------
    // Screen & Loading Backdrops
    // -------------------------------------------------------------------------

    private static void stepSharedBackdrop(int width, int height) {
        long now = System.nanoTime();
        float dt = 0.0f;
        if (lastBackdropNanos == 0L) {
            lastBackdropNanos = now;
            dt = 0.016f;
        } else {
            long deltaNanos = now - lastBackdropNanos;
            if (deltaNanos >= 2_000_000L) {
                lastBackdropNanos = now;
                dt = Math.clamp(deltaNanos / 1_000_000_000.0f, 0.0f, 0.05f);
            }
        }
        int mx = cursorKnown ? lastCursorX : width / 2;
        int my = cursorKnown ? lastCursorY : height / 2;
        if (dt > 0.0f) {
            SHARED_BACKDROP.update(dt, mx, my, width, height);
        }
    }

    private static void renderBackdrop(GuiGraphicsExtractor g, int width, int height) {
        stepSharedBackdrop(width, height);
        SHARED_BACKDROP.render(g, width, height);
    }

    public static void drawScreenBackdrop(GuiGraphicsExtractor g, int width, int height, boolean inWorld) {
        if (width <= 0 || height <= 0 || containerBackdropSuppressed) {
            return;
        }
        if (inWorld) {
            g.fillGradient(0, 0, width, height, 0xA40A0919, 0xBC15112A);
        } else {
            renderBackdrop(g, width, height);
            g.fillGradient(0, 0, width, height, 0x8C0A0818, 0xAE130F26);
        }
    }

    public static void drawContainerDimBackdrop(GuiGraphicsExtractor g, int width, int height, boolean inWorld, float intro) {
        if (width <= 0 || height <= 0) {
            return;
        }
        float fade = Math.clamp(intro, 0.0f, 1.0f);
        if (fade <= 0.001f) {
            return;
        }
        if (inWorld) {
            g.fillGradient(0, 0, width, height, scaleAlpha(0xA40A0919, fade), scaleAlpha(0xBC15112A, fade));
        } else {
            renderBackdrop(g, width, height);
            g.fillGradient(0, 0, width, height, scaleAlpha(0x8C0A0818, fade), scaleAlpha(0xAE130F26, fade));
        }
    }

    public static void drawSubRegionBackground(GuiGraphicsExtractor g, int x, int y, int width, int height, boolean inWorld) {
        if (width <= 0 || height <= 0) {
            return;
        }
        if (inWorld) {
            g.fillGradient(x, y, x + width, y + height, 0xA8110E22, 0xBC18142E);
        } else {
            g.fillGradient(x, y, x + width, y + height, 0xCC120F24, 0xDC191530);
        }
    }

    public static boolean tryDrawMenuBackgroundTexture(GuiGraphicsExtractor g, Identifier texture, int x, int y, int width, int height) {
        BlitKind kind = BLIT_TEXTURES.get(texture);
        if (kind == null) {
            return false;
        }
        if (kind == BlitKind.MENU_BACKGROUND || kind == BlitKind.INWORLD_MENU_BACKGROUND) {
            boolean inWorld = kind == BlitKind.INWORLD_MENU_BACKGROUND || isInWorld();
            if (x == 0 && y == 0 && width >= g.guiWidth() && height >= g.guiHeight()) {
                drawScreenBackdrop(g, width, height, inWorld);
            } else {
                drawSubRegionBackground(g, x, y, width, height, inWorld);
            }
            return true;
        }
        if (kind == BlitKind.LIST_BACKGROUND || kind == BlitKind.INWORLD_LIST_BACKGROUND) {
            boolean inWorld = kind == BlitKind.INWORLD_LIST_BACKGROUND || isInWorld();
            drawListBackground(g, x, y, width, height, inWorld);
            return true;
        }
        return false;
    }

    public static boolean tryDrawBlitTexture(GuiGraphicsExtractor g, Identifier texture, int x, int y, int width, int height, int color) {
        if (texture == null || width <= 0 || height <= 0) {
            return false;
        }
        BlitKind kind = BLIT_TEXTURES.get(texture);
        if (kind == null) {
            return false;
        }
        float alpha = ((color >>> 24) & 0xFF) / 255.0f;
        if (alpha <= 0.01f) {
            return true;
        }
        switch (kind) {
            case MENU_BACKGROUND, INWORLD_MENU_BACKGROUND -> {
                boolean inWorld = kind == BlitKind.INWORLD_MENU_BACKGROUND || isInWorld();
                if (x == 0 && y == 0 && width >= g.guiWidth() && height >= g.guiHeight()) {
                    drawScreenBackdrop(g, width, height, inWorld);
                } else {
                    drawSubRegionBackground(g, x, y, width, height, inWorld);
                }
            }
            case LIST_BACKGROUND, INWORLD_LIST_BACKGROUND -> {
                boolean inWorld = kind == BlitKind.INWORLD_LIST_BACKGROUND || isInWorld();
                drawListBackground(g, x, y, width, height, inWorld);
            }
            case HEADER_SEPARATOR -> drawHorizontalSeparator(g, x, y, width, height, true, alpha);
            case FOOTER_SEPARATOR -> drawHorizontalSeparator(g, x, y, width, height, false, alpha);
            case TAB_HEADER_BACKGROUND -> {
                g.fillGradient(x, y, x + width, y + height,
                        scaleAlpha(0xD40E0C1F, alpha),
                        scaleAlpha(0xE618142E, alpha));
                g.fill(x, y + height - 1, x + width, y + height, scaleAlpha(0x664A3D6B, alpha));
            }
        }
        return true;
    }

    // -------------------------------------------------------------------------
    // Lists & Separators
    // -------------------------------------------------------------------------

    public static void drawListBackground(GuiGraphicsExtractor g, int x, int y, int width, int height, boolean inWorld) {
        if (width <= 0 || height <= 0) {
            return;
        }
        int top = inWorld ? 0x800D0B1D : 0x9C110E24;
        int bot = inWorld ? 0x92131026 : 0xB017132D;
        g.fillGradient(x, y, x + width, y + height, top, bot);
        int shadeH = Math.min(6, height / 4);
        if (shadeH > 0) {
            g.fillGradient(x, y, x + width, y + shadeH, 0x3805040C, 0x0005040C);
            g.fillGradient(x, y + height - shadeH, x + width, y + height, 0x0005040C, 0x3805040C);
        }
    }

    public static void drawListSeparators(GuiGraphicsExtractor g, int x, int topY, int bottomY, int width) {
        // none: the panel already frames the list, and lines across it read as vanilla
    }

    private static void drawHorizontalSeparator(GuiGraphicsExtractor g, int x, int y, int width, int height, boolean header, float alpha) {
        int lineY = header ? (y + Math.max(0, height - 1)) : y;
        g.fill(x, lineY, x + width, lineY + 1, scaleAlpha(0x664A3D6B, alpha));
        int accentW = Math.min(width / 3, 140);
        if (accentW > 8) {
            int ax = x + (width - accentW) / 2;
            g.fill(ax, lineY, ax + accentW, lineY + 1, scaleAlpha(0x5549D0C0, alpha));
        }
    }

    public static void drawListSelection(GuiGraphicsExtractor g, int x, int y, int width, int height, boolean focused) {
        if (width <= 0 || height <= 0) {
            return;
        }
        fillRoundedRectGradient(g, x, y, width, height, 6, 0xCC241E40, 0xCC1B1633);
        int border = focused ? ACCENT_ORANGE : BORDER_PLUM_BRIGHT;
        drawRoundedStroke(g, x, y, width, height, 6, border);
        int barColor = focused ? ACCENT_ORANGE : ACCENT_TEAL;
        fillRoundedRect(g, x + 2, y + 4, 2, Math.max(2, height - 8), 1, barColor);
    }

    public static void drawListHover(GuiGraphicsExtractor g, int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        fillRoundedRect(g, x, y, width, height, 6, 0x263A2F5E);
    }

    // -------------------------------------------------------------------------
    // Widgets via GuiGraphicsExtractor.blitSprite
    // -------------------------------------------------------------------------

    public static boolean tryDrawSprite(GuiGraphicsExtractor g, Identifier id, int x, int y, int width, int height, int color) {
        if (id == null || width <= 0 || height <= 0) {
            return false;
        }
        float alpha = ((color >>> 24) & 0xFF) / 255.0f;
        SpriteKind kind = SPRITES.get(id);
        if (kind == null) {
            return tryDrawDynamicRecipeBookSprite(g, id.getPath(), x, y, width, height, alpha);
        }
        if (alpha <= 0.01f) {
            return true;
        }

        switch (kind) {
            case BUTTON -> drawButton(g, x, y, width, height, false, false, alpha);
            case BUTTON_HIGHLIGHTED -> drawButton(g, x, y, width, height, true, false, alpha);
            case BUTTON_DISABLED -> drawButton(g, x, y, width, height, false, true, alpha);

            case SLIDER -> {
                lastSliderAlpha = alpha;
                drawSliderTrack(g, x, y, width, height, false, alpha);
            }
            case SLIDER_HIGHLIGHTED -> {
                lastSliderAlpha = alpha;
                drawSliderTrack(g, x, y, width, height, true, alpha);
            }
            case SLIDER_HANDLE -> drawSliderHandle(g, x, y, width, height, false, alpha);
            case SLIDER_HANDLE_HIGHLIGHTED -> drawSliderHandle(g, x, y, width, height, true, alpha);

            case TEXT_FIELD, ANVIL_TEXT_FIELD -> drawTextField(g, x, y, width, height, false, alpha);
            case TEXT_FIELD_HIGHLIGHTED -> drawTextField(g, x, y, width, height, true, alpha);
            case ANVIL_TEXT_FIELD_DISABLED -> {
                fillRoundedRect(g, x, y, width, height, 5, scaleAlpha(0xCC100E1E, alpha));
                drawRoundedStroke(g, x, y, width, height, 5, scaleAlpha(BORDER_DISABLED, alpha));
            }
            case PREEDIT -> {
                fillRoundedRect(g, x, y, width, height, 4, scaleAlpha(0xEE18152E, alpha));
                drawRoundedStroke(g, x, y, width, height, 4, scaleAlpha(ACCENT_TEAL, alpha));
            }

            case CHECKBOX -> drawCheckbox(g, x, y, width, height, false, false, alpha);
            case CHECKBOX_HIGHLIGHTED -> drawCheckbox(g, x, y, width, height, false, true, alpha);
            case CHECKBOX_SELECTED -> drawCheckbox(g, x, y, width, height, true, false, alpha);
            case CHECKBOX_SELECTED_HIGHLIGHTED -> drawCheckbox(g, x, y, width, height, true, true, alpha);

            case TAB -> drawTab(g, x, y, width, height, false, false, alpha);
            case TAB_HIGHLIGHTED -> drawTab(g, x, y, width, height, false, true, alpha);
            case TAB_SELECTED -> drawTab(g, x, y, width, height, true, false, alpha);
            case TAB_SELECTED_HIGHLIGHTED -> drawTab(g, x, y, width, height, true, true, alpha);

            case SCROLLER_BACKGROUND -> drawScrollerBackground(g, x, y, width, height, alpha);
            case SCROLLER -> drawScrollerThumb(g, x, y, width, height, scrollbarHighlighted, alpha);

            case CROSS_BUTTON -> drawCrossIconButton(g, x, y, width, height, TEXT_LIGHT, false, alpha);
            case CROSS_BUTTON_HIGHLIGHTED -> drawCrossIconButton(g, x, y, width, height, ACCENT_ORANGE, true, alpha);
            case LOCKED_BUTTON -> drawLockIconButton(g, x, y, width, height, true, ACCENT_ORANGE, false, false, alpha);
            case LOCKED_BUTTON_HIGHLIGHTED -> drawLockIconButton(g, x, y, width, height, true, 0xFFFFC178, true, false, alpha);
            case LOCKED_BUTTON_DISABLED -> drawLockIconButton(g, x, y, width, height, true, 0xFF7B7291, false, true, alpha);
            case UNLOCKED_BUTTON -> drawLockIconButton(g, x, y, width, height, false, ACCENT_TEAL, false, false, alpha);
            case UNLOCKED_BUTTON_HIGHLIGHTED -> drawLockIconButton(g, x, y, width, height, false, 0xFF7AE8DC, true, false, alpha);
            case UNLOCKED_BUTTON_DISABLED -> drawLockIconButton(g, x, y, width, height, false, 0xFF7B7291, false, true, alpha);

            case SLOT_FRAME -> drawSlotTile(g, x, y, Math.min(width, height), 4, alpha, false, 0);

            case POPUP_BACKGROUND -> drawPopupBackground(g, x, y, width, height, alpha);

            case TOAST_DARK_ORANGE -> drawDarkToast(g, x, y, width, height, ACCENT_ORANGE, alpha);
            case TOAST_DARK_TEAL -> drawDarkToast(g, x, y, width, height, ACCENT_TEAL, alpha);
            case TOAST_LIGHT_TEAL -> drawLightToast(g, x, y, width, height, ACCENT_TEAL, alpha);
            case TOAST_LIGHT_ORANGE -> drawLightToast(g, x, y, width, height, ACCENT_ORANGE, alpha);

            case SLOT_HIGHLIGHT_BACK -> fillRoundedRect(g, x + 3, y + 3, Math.max(2, width - 6), Math.max(2, height - 6), 4, withAlpha(0xEDE8F5, alpha * 0.16f));
            case SLOT_HIGHLIGHT_FRONT -> drawRoundedStroke(g, x + 3, y + 3, Math.max(2, width - 6), Math.max(2, height - 6), 4, withAlpha(0xE39A55, alpha * 0.85f));

            case RECIPE_BUTTON -> drawRecipeBookButton(g, x, y, width, height, false, alpha);
            case RECIPE_BUTTON_HIGHLIGHTED -> drawRecipeBookButton(g, x, y, width, height, true, alpha);

            case EMPTY_HELMET, EMPTY_CHESTPLATE, EMPTY_LEGGINGS, EMPTY_BOOTS, EMPTY_SHIELD ->
                    drawVectorArmorSilhouette(g, kind, x, y, width, height, alpha);

            case CONTAINER_ERROR ->
                    drawVectorCross(g, x + width * 0.5f, y + height * 0.5f, Math.min(width, height) * 0.34f, 2.2f, withAlpha(0xF87171, alpha));
        }
        return true;
    }

    private static boolean tryDrawDynamicRecipeBookSprite(GuiGraphicsExtractor g, String path, int x, int y, int w, int h, float alpha) {
        if (!path.startsWith("recipe_book/")) {
            return false;
        }
        if (alpha <= 0.01f) {
            return true;
        }
        boolean highlighted = path.contains("highlighted");
        if (path.contains("page_forward")) {
            fillRoundedRect(g, x, y, w, h, 4, withAlpha(highlighted ? 0x2B244B : 0x1A1633, alpha * 0.92f));
            drawRoundedStroke(g, x, y, w, h, 4, withAlpha(highlighted ? 0xE39A55 : 0x56477C, alpha));
            drawVectorChevronRight(g, x + w * 0.5f, y + h * 0.5f, Math.min(w, h) * 0.36f, 1.4f, withAlpha(highlighted ? 0xFAF5EE : 0xB8AFC9, alpha));
            return true;
        }
        if (path.contains("page_backward")) {
            fillRoundedRect(g, x, y, w, h, 4, withAlpha(highlighted ? 0x2B244B : 0x1A1633, alpha * 0.92f));
            drawRoundedStroke(g, x, y, w, h, 4, withAlpha(highlighted ? 0xE39A55 : 0x56477C, alpha));
            float cx = x + w * 0.5f;
            float cy = y + h * 0.5f;
            float sz = Math.min(w, h) * 0.36f;
            int col = withAlpha(highlighted ? 0xFAF5EE : 0xB8AFC9, alpha);
            drawRotatedQuad(g, cx + sz * 0.4f, cy - sz * 0.6f, cx - sz * 0.35f, cy, 1.4f, col);
            drawRotatedQuad(g, cx - sz * 0.35f, cy, cx + sz * 0.4f, cy + sz * 0.6f, 1.4f, col);
            return true;
        }
        if (path.contains("filter_")) {
            boolean enabled = path.contains("enabled");
            int top = enabled ? 0x223845 : (highlighted ? 0x2A2348 : 0x191630);
            int stroke = highlighted ? 0xE39A55 : (enabled ? 0x49D0C0 : 0x4E3F72);
            fillRoundedRect(g, x, y, w, h, 5, withAlpha(top, alpha * 0.94f));
            drawRoundedStroke(g, x, y, w, h, 5, withAlpha(stroke, alpha));
            if (enabled) {
                drawVectorCheck(g, x + w * 0.5f, y + h * 0.5f, Math.min(w, h) * 0.52f, 1.5f, withAlpha(0x49D0C0, alpha));
            } else {
                fillCircle(g, x + w / 2, y + h / 2, 2, withAlpha(0x8F85A8, alpha));
            }
            return true;
        }
        if (path.contains("tab")) {
            boolean sel = path.contains("selected") || highlighted;
            // Attached flush inside the unified 30px left tab rail
            int tx = x + 3;
            int ty = y + 2;
            int tw = Math.max(18, w - 8);
            int th = Math.max(16, h - 4);
            fillRoundedRectGradient(g, tx, ty, tw, th, 5,
                    withAlpha(sel ? 0x2A234A : 0x17132B, alpha * 0.96f),
                    withAlpha(sel ? 0x1E1938 : 0x120F23, alpha * 0.96f));
            drawRoundedStroke(g, tx, ty, tw, th, 5,
                    withAlpha(sel ? 0xE39A55 : 0x453868, alpha * 0.90f));
            if (sel) {
                fillRoundedRect(g, tx + 1, ty + 4, 2, Math.max(4, th - 8), 1, withAlpha(0xE39A55, alpha));
            }
            return true;
        }
        if (path.contains("overlay_recipe")) {
            drawSoftShadow(g, x, y, w, h, 7, 4, alpha * 0.88f);
            fillRoundedRectGradient(g, x, y, w, h, 7, withAlpha(0x1C1835, alpha * 0.96f), withAlpha(0x131026, alpha * 0.97f));
            drawRoundedStroke(g, x, y, w, h, 7, withAlpha(0x695796, alpha * 0.92f));
            return true;
        }
        if (path.contains("crafting_overlay") || path.contains("furnace_overlay")) {
            boolean craftable = !path.contains("disabled");
            int top = craftable ? (highlighted ? 0x2B244B : 0x1E1A39) : 0x261522;
            int stroke = highlighted ? 0xE39A55 : (craftable ? 0x49D0C0 : 0x7A4458);
            fillRoundedRect(g, x + 1, y + 1, Math.max(4, w - 2), Math.max(4, h - 2), 5, withAlpha(top, alpha * 0.94f));
            drawRoundedStroke(g, x + 1, y + 1, Math.max(4, w - 2), Math.max(4, h - 2), 5, withAlpha(stroke, alpha * 0.92f));
            return true;
        }
        if (path.contains("slot_")) {
            boolean craftable = !path.contains("uncraftable");
            drawSlotTile(g, x + 1, y + 1, Math.max(4, Math.min(w, h) - 2), 5, alpha,
                    craftable, craftable ? 0x49D0C0 : 0x7A4458);
            return true;
        }
        return false;
    }

    private static void drawRecipeBookButton(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean highlighted, float alpha) {
        int r = 5;
        int top = highlighted ? 0x2B234A : 0x1B1734;
        int bot = highlighted ? 0x20193B : 0x141128;
        fillRoundedRectGradient(g, x, y, w, h, r, withAlpha(top, alpha * 0.94f), withAlpha(bot, alpha * 0.96f));
        drawRoundedStroke(g, x, y, w, h, r, withAlpha(highlighted ? 0xE39A55 : 0x574880, alpha * 0.95f));
        drawVectorBook(g, x, y, w, h, withAlpha(highlighted ? 0xF7BE7C : 0x49D0C0, alpha));
    }

    private static void drawButton(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean highlighted, boolean disabled, float alpha) {
        int r = Math.min(6, Math.max(3, h / 4));
        if (disabled) {
            fillRoundedRectGradient(g, x, y, w, h, r, scaleAlpha(PANEL_DISABLED_TOP, alpha), scaleAlpha(PANEL_DISABLED_BOTTOM, alpha));
            drawRoundedStroke(g, x, y, w, h, r, scaleAlpha(BORDER_DISABLED, alpha));
            return;
        }

        float hover = buttonHoverOverride ? buttonHoverProgress : (highlighted ? 1.0f : 0.0f);

        // Soft ambient shadow
        if (w > 12 && h > 10) {
            drawSoftShadow(g, x, y, w, h, r, 2, alpha * (0.45f + hover * 0.25f));
        }

        int topRgb = AtlasCustomScreen.lerpRgb(0x1E1A36, 0x2E244D, hover);
        int botRgb = AtlasCustomScreen.lerpRgb(0x151229, 0x20183A, hover);
        float bgAlpha = (0.92f + hover * 0.06f) * alpha;
        fillRoundedRectGradient(g, x, y, w, h, r, AtlasCustomScreen.withAlpha(topRgb, bgAlpha), AtlasCustomScreen.withAlpha(botRgb, bgAlpha));

        // Subtle luminous top hairline
        if (w > 12 && h > 6) {
            g.fill(x + r, y + 1, x + w - r, y + 2, scaleAlpha(0x387868A8, alpha));
        }

        // Eased warm hover wash
        if (hover > 0.02f && w > 8 && h > 6) {
            fillRoundedRect(g, x + 1, y + 1, w - 2, h - 2, Math.max(2, r - 1),
                    AtlasCustomScreen.withAlpha(0xE39A55, hover * alpha * 0.13f));
        }

        // Thin 1px rounded stroke
        int borderRgb = AtlasCustomScreen.lerpRgb(0x4E3F72, 0xE39A55, hover);
        drawRoundedStroke(g, x, y, w, h, r, AtlasCustomScreen.withAlpha(borderRgb, (0.82f + hover * 0.18f) * alpha));
    }

    private static void drawSliderTrack(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean highlighted, float alpha) {
        int r = Math.min(6, Math.max(3, h / 4));
        fillRoundedRectGradient(g, x, y, w, h, r, scaleAlpha(FIELD_TOP, alpha), scaleAlpha(FIELD_BOTTOM, alpha));
        if (w > 10 && h > 6) {
            // groove under the label, where the progress line runs
            fillRoundedRect(g, x + 4, y + h - 3, w - 8, 2, 1, scaleAlpha(0x66312852, alpha));
        }
        drawRoundedStroke(g, x, y, w, h, r, scaleAlpha(highlighted ? ACCENT_ORANGE : BORDER_PLUM, alpha));
    }

    public static void drawSliderProgress(GuiGraphicsExtractor g, int x, int y, int w, int h, double value, boolean active, boolean highlighted) {
        if (w <= 6 || h <= 6) {
            return;
        }
        float alpha = lastSliderAlpha;
        if (alpha <= 0.01f) {
            return;
        }
        int r = Math.min(5, Math.max(2, h / 4));
        int fillW = (int) Math.round(Math.clamp(value, 0.0, 1.0) * (w - 4));
        if (fillW > 2) {
            int wash = active ? (highlighted ? 0x30E39A55 : 0x2C49D0C0) : 0x203E345A;
            int bar = active ? (highlighted ? ACCENT_ORANGE : ACCENT_TEAL) : 0xFF4A4068;
            fillRoundedRect(g, x + 2, y + 2, fillW, h - 4, Math.max(2, r - 1), scaleAlpha(wash, alpha));
            if (h > 6) {
                fillRoundedRect(g, x + 4, y + h - 3, Math.max(2, fillW - 3), 2, 1, scaleAlpha(bar, alpha));
            }
        }
        if (!active) {
            drawRoundedStroke(g, x, y, w, h, r, scaleAlpha(BORDER_DISABLED, alpha));
        }
    }

    private static void drawSliderHandle(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean highlighted, float alpha) {
        int r = Math.min(4, Math.max(2, Math.min(w, h) / 2));
        int top = highlighted ? 0xFF3E3062 : 0xFF2E264F;
        int bot = highlighted ? 0xFF2A2147 : 0xFF211B3B;
        int border = highlighted ? ACCENT_ORANGE : ACCENT_TEAL;
        fillRoundedRectGradient(g, x, y + 1, w, Math.max(2, h - 2), r, scaleAlpha(top, alpha), scaleAlpha(bot, alpha));
        drawRoundedStroke(g, x, y + 1, w, Math.max(2, h - 2), r, scaleAlpha(border, alpha));
    }

    private static void drawTextField(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean focused, float alpha) {
        int r = Math.min(6, Math.max(3, h / 4));
        if (focused) {
            fillRoundedRectGradient(g, x, y, w, h, r, scaleAlpha(FIELD_FOCUSED_TOP, alpha), scaleAlpha(FIELD_FOCUSED_BOTTOM, alpha));
            drawRoundedStroke(g, x, y, w, h, r, scaleAlpha(ACCENT_ORANGE, alpha));
        } else {
            fillRoundedRectGradient(g, x, y, w, h, r, scaleAlpha(FIELD_TOP, alpha), scaleAlpha(FIELD_BOTTOM, alpha));
            drawRoundedStroke(g, x, y, w, h, r, scaleAlpha(BORDER_PLUM, alpha));
        }
    }

    private static void drawCheckbox(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean selected, boolean highlighted, float alpha) {
        int r = Math.min(5, Math.max(3, Math.min(w, h) / 4));
        fillRoundedRectGradient(g, x, y, w, h, r,
                scaleAlpha(highlighted ? PANEL_HOVER_TOP : FIELD_TOP, alpha),
                scaleAlpha(highlighted ? PANEL_HOVER_BOTTOM : PANEL_BOTTOM, alpha));
        if (selected) {
            fillRoundedRect(g, x + 1, y + 1, w - 2, h - 2, Math.max(2, r - 1),
                    scaleAlpha(highlighted ? ACCENT_ORANGE_WASH : ACCENT_TEAL_WASH, alpha));
        }
        int border = highlighted ? ACCENT_ORANGE : (selected ? ACCENT_TEAL : BORDER_PLUM);
        drawRoundedStroke(g, x, y, w, h, r, scaleAlpha(border, alpha));

        if (selected) {
            int checkColor = scaleAlpha(highlighted ? 0xFFF7BE7C : ACCENT_TEAL, alpha);
            drawVectorCheck(g, x + w * 0.5f, y + h * 0.5f, Math.min(w, h) * 0.62f, 1.6f, checkColor);
        }
    }

    private static void drawTab(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean selected, boolean highlighted, float alpha) {
        int r = 6;
        if (selected) {
            int top = highlighted ? 0xF5292249 : 0xF2201B3C;
            int bot = highlighted ? 0xF51E1938 : 0xF2181430;
            fillRoundedRectGradient(g, x, y, w, h, r, scaleAlpha(top, alpha), scaleAlpha(bot, alpha));
            int accent = highlighted ? ACCENT_ORANGE : ACCENT_TEAL;
            drawRoundedStroke(g, x, y, w, h, r, scaleAlpha(highlighted ? ACCENT_ORANGE : BORDER_PLUM_BRIGHT, alpha));
            fillRoundedRect(g, x + 6, y + 1, Math.max(4, w - 12), 2, 1, scaleAlpha(accent, alpha));
        } else {
            int top = highlighted ? 0xEB221C3D : 0xDD131024;
            int bot = highlighted ? 0xEB1B1633 : 0xDD17132C;
            fillRoundedRectGradient(g, x, y + 2, w, Math.max(4, h - 2), r, scaleAlpha(top, alpha), scaleAlpha(bot, alpha));
            int border = highlighted ? ACCENT_ORANGE : BORDER_PLUM;
            drawRoundedStroke(g, x, y + 2, w, Math.max(4, h - 2), r, scaleAlpha(border, alpha * 0.85f));
        }
    }

    private static void drawScrollerBackground(GuiGraphicsExtractor g, int x, int y, int w, int h, float alpha) {
        int r = Math.max(2, w / 2);
        fillRoundedRect(g, x, y, w, h, r, scaleAlpha(0x880B0918, alpha));
    }

    private static void drawScrollerThumb(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean highlighted, float alpha) {
        int r = Math.max(2, w / 2);
        int col = highlighted ? ACCENT_ORANGE : ACCENT_TEAL;
        fillRoundedRect(g, x + 1, y + 1, Math.max(2, w - 2), Math.max(4, h - 2), r,
                scaleAlpha(withAlpha(col, highlighted ? 0.92f : 0.68f), alpha));
    }

    private static void drawCrossIconButton(GuiGraphicsExtractor g, int x, int y, int w, int h, int iconColor, boolean highlighted, float alpha) {
        drawButton(g, x, y, w, h, highlighted, false, alpha);
        drawVectorCross(g, x + w * 0.5f, y + h * 0.5f, Math.min(w, h) * 0.22f, 1.5f, scaleAlpha(iconColor, alpha));
    }

    private static void drawLockIconButton(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean locked, int iconColor, boolean highlighted, boolean disabled, float alpha) {
        drawButton(g, x, y, w, h, highlighted, disabled, alpha);
        drawVectorLock(g, x, y, w, h, locked, scaleAlpha(iconColor, alpha));
    }

    private static void drawPopupBackground(GuiGraphicsExtractor g, int x, int y, int w, int h, float alpha) {
        drawSoftShadow(g, x, y, w, h, 8, 5, alpha * 0.85f);
        fillRoundedRectGradient(g, x, y, w, h, 8, scaleAlpha(0xF617142D, alpha), scaleAlpha(0xF61D1836, alpha));
        drawRoundedStroke(g, x, y, w, h, 8, scaleAlpha(BORDER_PLUM_BRIGHT, alpha));
        if (w > 16 && h > 6) {
            fillRoundedRect(g, x + 10, y + 1, w - 20, 2, 1, scaleAlpha(ACCENT_ORANGE, alpha * 0.85f));
        }
    }

    private static void drawDarkToast(GuiGraphicsExtractor g, int x, int y, int w, int h, int accentColor, float alpha) {
        drawSoftShadow(g, x, y, w, h, 7, 4, alpha * 0.80f);
        fillRoundedRectGradient(g, x, y, w, h, 7, scaleAlpha(0xF416132B, alpha), scaleAlpha(0xF61D1836, alpha));
        drawRoundedStroke(g, x, y, w, h, 7, scaleAlpha(BORDER_PLUM, alpha));
        if (w > 10 && h > 8) {
            fillRoundedRect(g, x + 3, y + 5, 2, h - 10, 1, scaleAlpha(accentColor, alpha));
        }
    }

    private static void drawLightToast(GuiGraphicsExtractor g, int x, int y, int w, int h, int accentColor, float alpha) {
        drawSoftShadow(g, x, y, w, h, 7, 4, alpha * 0.70f);
        fillRoundedRectGradient(g, x, y, w, h, 7, scaleAlpha(0xF4DFD8EE, alpha), scaleAlpha(0xF4CBC1E0, alpha));
        drawRoundedStroke(g, x, y, w, h, 7, scaleAlpha(BORDER_PLUM, alpha));
        if (w > 10 && h > 8) {
            fillRoundedRect(g, x + 3, y + 5, 2, h - 10, 1, scaleAlpha(accentColor, alpha));
        }
    }

    // -------------------------------------------------------------------------
    // Tooltips (Rounded, Soft Shadow, Thin 1px Stroke)
    // -------------------------------------------------------------------------

    public static void drawTooltipBackground(GuiGraphicsExtractor g, int x, int y, int width, int height) {
        int bx = x - 5;
        int by = y - 5;
        int bw = width + 10;
        int bh = height + 10;
        int r = 6;

        drawSoftShadow(g, bx, by, bw, bh, r, 4, 0.88f);
        fillRoundedRectGradient(g, bx, by, bw, bh, r, 0xF5151229, 0xF71C1736);
        drawRoundedStroke(g, bx, by, bw, bh, r, 0xD85E4E8A);
        if (bw > 16 && bh > 6) {
            fillRoundedRect(g, bx + 6, by + 1, bw - 12, 1, 0, 0xAA49D0C0);
        }
    }

    // -------------------------------------------------------------------------
    // Shared Atlas Frame for Vanilla Sub-Screens (Rounded, No Corner Marks)
    // -------------------------------------------------------------------------

    public static void drawSharedMenuFrame(
            GuiGraphicsExtractor g,
            Font font,
            Component title,
            int screenW,
            int screenH,
            int panelX,
            int panelY,
            int panelW,
            int panelH,
            boolean drawHeaderTitle,
            int headerTitleMaxW,
            float intro
    ) {
        if (intro <= 0.02f || screenW <= 0 || screenH <= 0) {
            return;
        }
        boolean compact = screenW < 640 || screenH < 360;

        if (panelW >= 40 && panelH >= 28) {
            int slideY = Math.round((1.0f - intro) * 8.0f);
            int r = compact ? 7 : 10;
            drawSoftShadow(g, panelX, panelY + slideY, panelW, panelH, r, compact ? 3 : 5, intro * 0.78f);
            fillRoundedRectGradient(g, panelX, panelY + slideY, panelW, panelH, r,
                    AtlasCustomScreen.withAlpha(0x131027, intro * 0.78f),
                    AtlasCustomScreen.withAlpha(0x1A1533, intro * 0.84f));
            drawRoundedStroke(g, panelX, panelY + slideY, panelW, panelH, r,
                    AtlasCustomScreen.withAlpha(0x5B4A85, intro * 0.70f));
            if (panelW > 28) {
                fillRoundedRect(g, panelX + 12, panelY + slideY + 1, panelW - 24, 1, 0,
                        AtlasCustomScreen.withAlpha(0x49D0C0, intro * 0.32f));
            }
        }

        if (drawHeaderTitle && font != null && title != null) {
            String raw = title.getString();
            if (raw != null && !raw.isBlank()) {
                int marginX = compact ? 12 : 24;
                int headerY = compact ? 6 : 9;
                int slideX = Math.round((1.0f - intro) * -14.0f);
                int hx = marginX + slideX;

                float scale = compact ? 1.25f : 1.65f;
                int rawW = font.width(raw);
                int availW = Math.max(40, headerTitleMaxW - (compact ? 14 : 20));
                if (rawW * scale > availW && rawW > 0) {
                    scale = Math.max(0.85f, (float) availW / (float) rawW);
                }
                int scaledH = Math.round(font.lineHeight * scale);
                int barW = compact ? 2 : 3;

                fillRoundedRect(g, hx, headerY, barW, scaledH, 1, AtlasCustomScreen.withAlpha(0xE39A55, intro * 0.95f));

                int tx = hx + barW + (compact ? 6 : 9);
                drawHeadline(g, font, raw, tx, headerY, scale, AtlasCustomScreen.withAlpha(0xFAF5EE, intro));

                int lineY = headerY + scaledH + (compact ? 3 : 5);
                int accentLineW = Math.min(screenW - marginX * 2, Math.max(80, Math.round(rawW * scale) + 28));
                fillRoundedRect(g, hx, lineY, accentLineW, 1, 0, AtlasCustomScreen.withAlpha(0x49D0C0, intro * 0.45f));
            }
        }
    }

    // -------------------------------------------------------------------------
    // World Loading & Waiting Screens (Requirement 3)
    // -------------------------------------------------------------------------

    public static void drawAtlasWaitingScreen(
            GuiGraphicsExtractor g,
            Font font,
            int width,
            int height,
            String title,
            String subtitle,
            float progress,
            boolean drawBackdrop
    ) {
        if (width <= 0 || height <= 0) {
            return;
        }
        boolean compact = width < 640 || height < 360;
        float t = (System.nanoTime() - waitingStartNanos) / 1_000_000_000.0f;

        stepSharedBackdrop(width, height);
        if (drawBackdrop) {
            SHARED_BACKDROP.renderDeepStarfield(g, width, height, 0.95f);
            // Soft radial atmospheric centerpiece glow
            int cx = width / 2;
            int cy = (int) (height * 0.41f);
            fillCircle(g, cx, cy, compact ? 52 : 84, 0x0C49D0C0);
            fillCircle(g, cx, cy, compact ? 34 : 56, 0x10E39A55);
        }

        int cx = width / 2;
        int ringCy = (int) (height * (compact ? 0.37f : 0.39f));
        float outerR = compact ? 24.0f : 36.0f;
        float innerR = compact ? 17.5f : 26.5f;

        // Subtle outer track ring
        drawRingArc(g, cx, ringCy, outerR, compact ? 1.4f : 1.8f, 0.0f, (float) (Math.PI * 2.0), 40, 0x404B3E70);

        // Determinate progress arc on outer track
        if (progress >= 0.0f) {
            float clamped = Math.clamp(progress, 0.0f, 1.0f);
            if (clamped > 0.005f) {
                int segs = Math.max(4, Math.round(clamped * 36.0f));
                drawRingArc(g, cx, ringCy, outerR, compact ? 2.2f : 2.8f,
                        (float) (-Math.PI * 0.5), clamped * (float) (Math.PI * 2.0), segs, 0xD8E39A55);
            }
        }

        // Animated primary sweeping amber orbit arc
        float rot1 = t * 2.1f;
        drawRingArc(g, cx, ringCy, outerR, compact ? 2.1f : 2.6f, rot1, 1.85f, 18, 0xFFF3B068);
        // Counter-rotating inner teal arc
        float rot2 = -t * 2.85f + 1.2f;
        drawRingArc(g, cx, ringCy, innerR, compact ? 1.6f : 2.0f, rot2, 1.55f, 16, 0xE849D0C0);

        // Orbiting glowing satellite dot
        float satAng = rot1 + 1.85f;
        int sx = Math.round(cx + (float) Math.cos(satAng) * outerR);
        int sy = Math.round(ringCy + (float) Math.sin(satAng) * outerR);
        fillCircle(g, sx, sy, compact ? 4 : 5, 0x35F7C98A);
        fillCircle(g, sx, sy, compact ? 2 : 3, 0xFFFFF2DB);

        // Center content: large smooth percentage OR pulsing diamond emblem
        if (progress >= 0.0f && font != null) {
            int pct = Math.clamp(Math.round(progress * 100.0f), 0, 100);
            String pctText = pct + "%";
            float pctScale = compact ? 1.35f : 1.95f;
            int rawW = font.width(pctText);
            drawHeadline(g, font, pctText, cx - (rawW * pctScale) * 0.5f,
                    ringCy - (font.lineHeight * pctScale) * 0.5f + 1.0f, pctScale, 0xFFFAF5EE);
        } else {
            float pulse = 0.65f + 0.35f * (float) Math.sin(t * 3.4f);
            float d = (compact ? 4.0f : 6.0f) * (0.88f + 0.12f * pulse);
            int diaCol = withAlpha(0x49D0C0, 0.72f + 0.28f * pulse);
            drawRotatedQuad(g, cx, ringCy - d, cx + d, ringCy, 1.5f, diaCol);
            drawRotatedQuad(g, cx + d, ringCy, cx, ringCy + d, 1.5f, diaCol);
            drawRotatedQuad(g, cx, ringCy + d, cx - d, ringCy, 1.5f, diaCol);
            drawRotatedQuad(g, cx - d, ringCy, cx, ringCy - d, 1.5f, diaCol);
            fillCircle(g, cx, ringCy, compact ? 2 : 3, withAlpha(0xF6B970, pulse));
        }

        // Smooth Title & Subtitle
        int titleY = ringCy + Math.round(outerR) + (compact ? 14 : 22);
        if (font != null && title != null && !title.isBlank()) {
            float titleScale = compact ? 1.15f : 1.50f;
            int rawW = font.width(title);
            int maxW = width - 48;
            if (rawW * titleScale > maxW && rawW > 0) {
                titleScale = Math.max(0.85f, (float) maxW / (float) rawW);
            }
            drawHeadline(g, font, title, cx - (rawW * titleScale) * 0.5f, titleY, titleScale, 0xFFFAF5EE);
            titleY += Math.round(font.lineHeight * titleScale) + (compact ? 5 : 8);
        }

        if (font != null && subtitle != null && !subtitle.isBlank()) {
            String sub = AtlasCustomScreen.trimToWidth(font, subtitle, width - 48);
            g.text(font, sub, cx - font.width(sub) / 2, titleY, 0xFFB8AFC9, false);
            titleY += font.lineHeight + (compact ? 8 : 12);
        } else {
            titleY += (compact ? 6 : 10);
        }

        // Sleek thin progress line
        int barW = compact ? Math.min(200, width - 64) : Math.min(280, width - 120);
        int barH = compact ? 3 : 4;
        int barX = cx - barW / 2;
        int barY = titleY;
        fillRoundedRect(g, barX, barY, barW, barH, barH / 2, 0xAA17132E);
        drawRoundedStroke(g, barX, barY, barW, barH, barH / 2, 0x554E3F73);

        if (progress >= 0.0f) {
            float clamped = Math.clamp(progress, 0.0f, 1.0f);
            int fillW = Math.round(barW * clamped);
            if (fillW > 1) {
                fillRoundedRectGradient(g, barX, barY, fillW, barH, barH / 2, 0xFFE39A55, 0xFF49D0C0);
                fillCircle(g, barX + fillW, barY + barH / 2, barH, 0x4449D0C0);
            }
        } else {
            // Smooth indeterminate gliding comet
            float phase = (t * 0.62f) % 1.0f;
            float eased = phase < 0.5f ? (2.0f * phase * phase) : (1.0f - (float) Math.pow(-2.0f * phase + 2.0f, 2.0) * 0.5f);
            int cometW = Math.max(24, barW / 3);
            int startX = barX + Math.round((barW - cometW) * eased);
            fillRoundedRectGradient(g, startX, barY, cometW, barH, barH / 2, 0xFF49D0C0, 0xFFE39A55);
        }

        // Rotating Turkish tips pill at the bottom
        drawRotatingTurkishTip(g, font, width, height, t, compact);
    }

    public static void drawConnectingScreenBackdrop(GuiGraphicsExtractor g, Font font, int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        boolean compact = width < 640 || height < 360;
        float t = (System.nanoTime() - waitingStartNanos) / 1_000_000_000.0f;

        stepSharedBackdrop(width, height);
        SHARED_BACKDROP.renderDeepStarfield(g, width, height, 0.95f);

        int cx = width / 2;
        int ringCy = height / 2 - (compact ? 8 : 6);
        float outerR = compact ? 18.0f : 26.0f;
        float innerR = compact ? 12.5f : 18.5f;

        fillCircle(g, cx, ringCy, compact ? 36 : 56, 0x0C49D0C0);
        drawRingArc(g, cx, ringCy, outerR, 1.5f, 0.0f, (float) (Math.PI * 2.0), 32, 0x404B3E70);
        float rot1 = t * 2.2f;
        drawRingArc(g, cx, ringCy, outerR, 2.2f, rot1, 1.85f, 16, 0xFFF3B068);
        drawRingArc(g, cx, ringCy, innerR, 1.6f, -t * 2.8f, 1.55f, 14, 0xE849D0C0);

        // Thin indeterminate line right below ring
        int barW = compact ? 160 : 220;
        int barH = 3;
        int barX = cx - barW / 2;
        int barY = ringCy + Math.round(outerR) + (compact ? 8 : 12);
        fillRoundedRect(g, barX, barY, barW, barH, 1, 0xAA17132E);
        float phase = (t * 0.65f) % 1.0f;
        int cometW = Math.max(24, barW / 3);
        int startX = barX + Math.round((barW - cometW) * phase);
        fillRoundedRect(g, startX, barY, cometW, barH, 1, 0xFF49D0C0);

        drawRotatingTurkishTip(g, font, width, height, t, compact);
    }

    private static void drawRotatingTurkishTip(GuiGraphicsExtractor g, Font font, int width, int height, float t, boolean compact) {
        if (font == null || TURKISH_TIPS.length == 0) {
            return;
        }
        float tipPeriod = 4.6f;
        int idx = ((int) Math.floor(t / tipPeriod)) % TURKISH_TIPS.length;
        if (idx < 0) {
            idx = 0;
        }
        float local = t % tipPeriod;
        float tipAlpha = 1.0f;
        if (local < 0.45f) {
            tipAlpha = local / 0.45f;
        } else if (local > tipPeriod - 0.45f) {
            tipAlpha = (tipPeriod - local) / 0.45f;
        }
        tipAlpha = Math.clamp(tipAlpha, 0.0f, 1.0f);
        if (tipAlpha <= 0.02f) {
            return;
        }

        int maxPillW = width - (compact ? 24 : 72);
        int padX = compact ? 10 : 14;
        int pillH = compact ? 18 : 22;
        String tip = AtlasCustomScreen.trimToWidth(font, AtlasLang.t(TURKISH_TIPS[idx]), Math.max(40, maxPillW - padX * 2 - 12));
        int pillW = Math.min(maxPillW, font.width(tip) + padX * 2 + 12);
        int pillX = (width - pillW) / 2;
        int pillY = height - (compact ? 14 : 24) - pillH;

        fillRoundedRect(g, pillX, pillY, pillW, pillH, pillH / 2, withAlpha(0x131026, tipAlpha * 0.82f));
        drawRoundedStroke(g, pillX, pillY, pillW, pillH, pillH / 2, withAlpha(0x4E3F74, tipAlpha * 0.65f));
        fillCircle(g, pillX + padX + 1, pillY + pillH / 2, 2, withAlpha(0x49D0C0, tipAlpha));
        g.text(font, tip, pillX + padX + 9, pillY + (pillH - font.lineHeight) / 2 + 1, withAlpha(0xDCD4EC, tipAlpha * 0.94f), false);
    }

    // -------------------------------------------------------------------------
    // Startup LoadingOverlay Opening Animation (Requirement 4, No Font Needed)
    // -------------------------------------------------------------------------

    public static void drawLoadingIntro(GuiGraphicsExtractor g, int width, int height, float elapsedSec, float alpha) {
        if (width <= 0 || height <= 0 || alpha <= 0.01f) {
            return;
        }
        stepSharedBackdrop(width, height);

        float starFade = Math.clamp(elapsedSec / 0.36f, 0.0f, 1.0f) * alpha;
        if (alpha >= 0.99f) {
            SHARED_BACKDROP.renderDeepStarfield(g, width, height, starFade);
        } else {
            SHARED_BACKDROP.renderStarsOverlay(g, width, height, starFade * 0.75f);
        }

        boolean compact = width < 640 || height < 360;
        float revealLift = alpha < 0.99f ? (1.0f - alpha) * -14.0f : 0.0f;
        float revealScale = alpha < 0.99f ? (1.0f + (1.0f - alpha) * 0.05f) : 1.0f;

        // Ambient soft glow behind the vector logo
        float glowIn = Math.clamp((elapsedSec - 0.12f) / 0.55f, 0.0f, 1.0f) * alpha;
        int cx = width / 2;
        int cy = Math.round(height * 0.44f + revealLift);
        if (glowIn > 0.01f) {
            int gw = Math.round((compact ? 130 : 210) * revealScale);
            int gh = Math.round((compact ? 38 : 62) * revealScale);
            fillRoundedRect(g, cx - gw / 2, cy - gh / 2, gw, gh, gh / 2, withAlpha(0x49D0C0, glowIn * 0.07f));
            fillRoundedRect(g, cx - (gw * 2) / 5, cy - (gh * 2) / 5, (gw * 4) / 5, (gh * 4) / 5, gh / 3, withAlpha(0xE39A55, glowIn * 0.10f));
        }

        // Smooth vector "ATLAS" drawn stroke by stroke with rotated thin quads
        int letterCount = ATLAS_VECTOR_LETTERS.length;
        float letterW = (compact ? 22.0f : 34.0f) * revealScale;
        float letterH = (compact ? 28.0f : 44.0f) * revealScale;
        float letterGap = (compact ? 9.0f : 15.0f) * revealScale;
        float totalW = letterCount * letterW + (letterCount - 1) * letterGap;
        float startX = cx - totalW * 0.5f;
        float startY = cy - letterH * 0.5f;
        float strokeThick = (compact ? 2.4f : 3.4f) * revealScale;

        for (int li = 0; li < letterCount; li++) {
            float letterStart = 0.08f + li * 0.095f;
            float letterDur = 0.36f;
            float letterT = Math.clamp((elapsedSec - letterStart) / letterDur, 0.0f, 1.0f);
            if (letterT <= 0.001f) {
                continue;
            }
            // Ease-out cubic for letter reveal
            float inv = 1.0f - letterT;
            float easedLetter = 1.0f - inv * inv * inv;

            float[][] segs = ATLAS_VECTOR_LETTERS[li];
            float totalLen = 0.0f;
            for (float[] s : segs) {
                totalLen += (float) Math.hypot(s[2] - s[0], s[3] - s[1]);
            }
            float targetLen = totalLen * easedLetter;
            float accum = 0.0f;
            float lx = startX + li * (letterW + letterGap);

            int glowCol = withAlpha(li % 2 == 0 ? 0xE39A55 : 0x49D0C0, alpha * 0.28f);
            int coreCol = withAlpha(0xFAF5EE, alpha * 0.98f);

            for (float[] s : segs) {
                float segLen = (float) Math.hypot(s[2] - s[0], s[3] - s[1]);
                if (segLen <= 0.0001f) {
                    continue;
                }
                if (accum >= targetLen) {
                    break;
                }
                float localFrac = Math.clamp((targetLen - accum) / segLen, 0.0f, 1.0f);
                float x1 = lx + s[0] * letterW;
                float y1 = startY + s[1] * letterH;
                float x2 = lx + (s[0] + (s[2] - s[0]) * localFrac) * letterW;
                float y2 = startY + (s[1] + (s[3] - s[1]) * localFrac) * letterH;

                // Soft bloom stroke underneath + crisp vector stroke on top
                drawRotatedQuad(g, x1, y1, x2, y2, strokeThick * 2.35f, glowCol);
                drawRotatedQuad(g, x1, y1, x2, y2, strokeThick, coreCol);

                // Luminous drawing spark at active pen tip
                if (localFrac < 0.99f && alpha > 0.2f) {
                    fillCircle(g, Math.round(x2), Math.round(y2), compact ? 3 : 4, withAlpha(0x49D0C0, alpha * 0.45f));
                    fillCircle(g, Math.round(x2), Math.round(y2), compact ? 1 : 2, withAlpha(0xFFFFFF, alpha));
                }
                accum += segLen;
            }
        }

        // Expanding twin-tone accent hairline below the vector logo
        float lineT = Math.clamp((elapsedSec - 0.34f) / 0.42f, 0.0f, 1.0f);
        if (lineT > 0.01f) {
            float inv = 1.0f - lineT;
            float lineEased = 1.0f - inv * inv * inv;
            int halfLineW = Math.round((totalW * 0.52f) * lineEased);
            int lineY = Math.round(startY + letterH + (compact ? 10.0f : 15.0f));
            if (halfLineW > 1) {
                fillRoundedRect(g, cx - halfLineW, lineY, halfLineW, 2, 1, withAlpha(0xE39A55, alpha * 0.90f));
                fillRoundedRect(g, cx, lineY, halfLineW, 2, 1, withAlpha(0x49D0C0, alpha * 0.90f));
            }
        }
    }

    public static void drawLoadingProgressLine(GuiGraphicsExtractor g, int minX, int minY, int maxX, int maxY, float progress, float opacity) {
        if (opacity <= 0.01f || maxX <= minX || maxY <= minY) {
            return;
        }
        int cx = (minX + maxX) / 2;
        int cy = (minY + maxY) / 2;
        int w = Math.min(maxX - minX, 260);
        int h = 3;
        int x1 = cx - w / 2;
        int y1 = cy - 1;

        fillRoundedRect(g, x1, y1, w, h, 1, withAlpha(0x181430, opacity * 0.85f));
        drawRoundedStroke(g, x1, y1, w, h, 1, withAlpha(0x4E3F73, opacity * 0.48f));

        float clamped = Math.clamp(progress, 0.0f, 1.0f);
        int fillW = Math.round(w * clamped);
        if (fillW > 1) {
            fillRoundedRectGradient(g, x1, y1, fillW, h, 1, withAlpha(0xE39A55, opacity), withAlpha(0x49D0C0, opacity));
            fillCircle(g, x1 + fillW, y1 + 1, 3, withAlpha(0x49D0C0, opacity * 0.45f));
            fillCircle(g, x1 + fillW, y1 + 1, 1, withAlpha(0xFFFFFF, opacity));
        }
    }

    // -------------------------------------------------------------------------
    // Container Tinting & Label Text Recoloring
    // -------------------------------------------------------------------------

    public static boolean isContainerTexture(Identifier texture) {
        if (texture == null) {
            return false;
        }
        Boolean cached = CONTAINER_TEXTURE_CACHE.get(texture);
        if (cached != null) {
            return cached;
        }
        String str = texture.toString();
        boolean match = str.contains("textures/gui/container/") || str.endsWith("textures/gui/recipe_book.png");
        if (CONTAINER_TEXTURE_CACHE.size() < MAX_CONTAINER_CACHE_SIZE) {
            CONTAINER_TEXTURE_CACHE.put(texture, match);
        }
        return match;
    }

    public static int remapContainerTextColor(int color) {
        int rgb = color & 0x00FFFFFF;
        if (rgb == 0x404040 || rgb == 0x3F3F3F) {
            return (color & 0xFF000000) | (TEXT_LIGHT & 0x00FFFFFF);
        }
        return color;
    }

    // -------------------------------------------------------------------------
    // Color & Environment Helpers
    // -------------------------------------------------------------------------

    private static boolean isInWorld() {
        Minecraft mc = Minecraft.getInstance();
        return mc != null && mc.level != null;
    }

    public static int withAlpha(int rgb, float alpha) {
        int a = Math.clamp(Math.round(alpha * 255.0f), 0, 255);
        return (a << 24) | (rgb & 0x00FFFFFF);
    }

    public static int scaleAlpha(int argb, float factor) {
        int baseA = (argb >>> 24) & 0xFF;
        int scaledA = Math.clamp(Math.round(baseA * factor), 0, 255);
        return (scaledA << 24) | (argb & 0x00FFFFFF);
    }

    public static int lerpArgb(int argbA, int argbB, float t) {
        float c = Math.clamp(t, 0.0f, 1.0f);
        int aA = (argbA >>> 24) & 0xFF;
        int rA = (argbA >>> 16) & 0xFF;
        int gA = (argbA >>> 8) & 0xFF;
        int bA = argbA & 0xFF;
        int aB = (argbB >>> 24) & 0xFF;
        int rB = (argbB >>> 16) & 0xFF;
        int gB = (argbB >>> 8) & 0xFF;
        int bB = argbB & 0xFF;
        int a = Math.round(aA + (aB - aA) * c);
        int r = Math.round(rA + (rB - rA) * c);
        int g = Math.round(gA + (gB - gA) * c);
        int b = Math.round(bA + (bB - bA) * c);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static int multiplyArgb(int a, int b) {
        int alpha = (((a >>> 24) & 0xFF) * ((b >>> 24) & 0xFF)) / 255;
        int red = (((a >>> 16) & 0xFF) * ((b >>> 16) & 0xFF)) / 255;
        int green = (((a >>> 8) & 0xFF) * ((b >>> 8) & 0xFF)) / 255;
        int blue = ((a & 0xFF) * (b & 0xFF)) / 255;
        return (alpha << 24) | (red << 16) | (green << 8) | blue;
    }
}
