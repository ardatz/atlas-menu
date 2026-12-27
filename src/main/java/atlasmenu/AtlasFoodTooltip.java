package atlasmenu;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.inventory.tooltip.TooltipComponent;

/** A food's tooltip picture: the hunger it restores as drumsticks, its saturation as golden ones below. */
public record AtlasFoodTooltip(int nutrition, float saturation) implements TooltipComponent, ClientTooltipComponent {

    private int hungerUnits() {
        return Math.max(0, this.nutrition);
    }

    private int saturationUnits() {
        return (int) Math.ceil(this.saturation - 0.05f);
    }

    @Override
    public int getHeight(Font font) {
        return this.saturationUnits() > 0 ? 22 : 12;
    }

    @Override
    public int getWidth(Font font) {
        return (Math.max(this.hungerUnits(), this.saturationUnits()) + 1) / 2 * 9 + 1;
    }

    @Override
    public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor g) {
        // the meat keeps its colours whatever the menu colour is
        AtlasPalette.beginRaw();
        row(g, x, y, this.hungerUnits(), AtlasFoodIcon.MEAT);
        row(g, x, y + 11, this.saturationUnits(), AtlasFoodIcon.GOLD);
        AtlasPalette.endRaw();
    }

    private static void row(GuiGraphicsExtractor g, int x, int y, int units, int[] colors) {
        for (int i = 0; i < (units + 1) / 2; i++) {
            int fx = x + i * 9;
            AtlasFoodIcon.empty(g, fx, y);
            if (units - i * 2 >= 2) {
                AtlasFoodIcon.full(g, fx, y, colors, 255);
            } else {
                AtlasFoodIcon.half(g, fx, y, colors, 255);
            }
        }
    }
}
