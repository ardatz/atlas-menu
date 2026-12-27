package atlasmenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** The drumstick, redrawn: whole, half (the right side, as the bar fills from the right) or empty. 9x9. */
final class AtlasFoodIcon {
    private static final String[] SHAPE = {
            ".####....",
            "#hhmm#...",
            "#hmmmm#..",
            "#mmmmm#..",
            "#mmmdd#..",
            ".#ddd#b#.",
            "..###bbb#",
            ".....#bb#",
            "......##.",
    };
    private static final int HALF_FROM = 3;
    private static final int OUTLINE = 0xFF141022;
    private static final int EMPTY = 0xFF2A2442;
    private static final int RIM = 0xFFFFD21F;

    /** highlight, meat, shade, bone */
    static final int[] MEAT = {0xFFF0A868, 0xFFC0622C, 0xFF84391A, 0xFFF6EDD2};
    static final int[] SICK = {0xFFB9C86A, 0xFF7F9038, 0xFF55621F, 0xFFE4E8C8};
    static final int[] RED = {0xFFFF9A90, 0xFFE0342F, 0xFF9C1A1A, 0xFFF6EDD2};
    static final int[] GOLD = {0xFFFFF6B0, 0xFFFFD21F, 0xFFD09000, 0xFFFFF8D0};

    private AtlasFoodIcon() {
    }

    /** The dark, unfilled drumstick. */
    static void empty(GuiGraphicsExtractor g, int x, int y) {
        draw(g, x, y, null, 0, 255);
    }

    static void full(GuiGraphicsExtractor g, int x, int y, int[] colors, int alpha) {
        draw(g, x, y, colors, 0, alpha);
    }

    static void half(GuiGraphicsExtractor g, int x, int y, int[] colors, int alpha) {
        draw(g, x, y, colors, HALF_FROM, alpha);
    }

    /** A golden rim over the drumstick's outline: the hidden saturation; {@code half} rims the right side only. */
    static void rim(GuiGraphicsExtractor g, int x, int y, boolean half, int alpha) {
        AtlasShapes pixels = new AtlasShapes();
        for (int row = 0; row < SHAPE.length; row++) {
            String line = SHAPE[row];
            for (int col = half ? HALF_FROM : 0; col < line.length(); col++) {
                if (line.charAt(col) == '#') {
                    pixels.rect(x + col, y + row, x + col + 1, y + row + 1, (alpha << 24) | (RIM & 0xFFFFFF));
                }
            }
        }
        pixels.draw(g);
    }

    private static void draw(GuiGraphicsExtractor g, int x, int y, int[] colors, int from, int alpha) {
        AtlasShapes pixels = new AtlasShapes();
        for (int row = 0; row < SHAPE.length; row++) {
            String line = SHAPE[row];
            for (int col = from; col < line.length(); col++) {
                int color = switch (line.charAt(col)) {
                    case '#' -> colors == null ? OUTLINE : 0;
                    case 'h' -> colors == null ? EMPTY : colors[0];
                    case 'm' -> colors == null ? EMPTY : colors[1];
                    case 'd' -> colors == null ? EMPTY : colors[2];
                    case 'b' -> colors == null ? EMPTY : colors[3];
                    default -> 0;
                };
                if (color != 0) {
                    pixels.rect(x + col, y + row, x + col + 1, y + row + 1, (alpha << 24) | (color & 0xFFFFFF));
                }
            }
        }
        pixels.draw(g);
    }
}
