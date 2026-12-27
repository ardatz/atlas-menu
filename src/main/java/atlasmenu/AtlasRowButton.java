package atlasmenu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** A settings row: name on the left, current value on the right, and either a switch or a "chosen" outline. */
final class AtlasRowButton extends AbstractButton {
    private static final int SWITCH_W = 18;
    private static final int SWITCH_H = 10;

    private final String label;
    private final Supplier<String> value;
    private final BooleanSupplier on;
    private final boolean toggle;
    private final Runnable action;

    private float hover;
    private float state;
    private long lastNanos;

    AtlasRowButton(int x, int y, int w, int h, String label, Supplier<String> value, BooleanSupplier on, boolean toggle, Runnable action) {
        super(x, y, w, h, message(label, value.get()));
        this.label = label;
        this.value = value;
        this.on = on;
        this.toggle = toggle;
        this.action = action;
        this.state = on.getAsBoolean() ? 1.0f : 0.0f;
    }

    @Override
    public void onPress(InputWithModifiers input) {
        this.action.run();
        setMessage(message(this.label, this.value.get()));
    }

    /** Only read aloud; the row draws the two parts itself. */
    private static Component message(String label, String value) {
        return Component.literal(value.isEmpty() ? label : label + ": " + value);
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        long now = System.nanoTime();
        float dt = this.lastNanos == 0L ? 0.016f : Math.min(0.05f, (now - this.lastNanos) / 1.0e9f);
        this.lastNanos = now;
        // focus left behind by a mouse click is not shown, or the last clicked row would stay lit
        boolean lit = isHovered() || isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard();
        this.hover = AtlasCustomScreen.easeToward(this.hover, lit ? 1.0f : 0.0f, 16.0f, dt);
        this.state = AtlasCustomScreen.easeToward(this.state, this.on.getAsBoolean() ? 1.0f : 0.0f, 16.0f, dt);

        Font font = Minecraft.getInstance().font;
        int x = getX();
        int y = getY();
        int w = getWidth();
        int h = getHeight();
        int textY = y + (h - font.lineHeight) / 2 + 1;

        // accents are laid over the base colours, not blended into them: a blend would leave the themed hue ranges
        AtlasTheme.fillRoundedRectGradient(g, x, y, w, h, 5, 0xEB1E1A36, 0xEB151229);
        AtlasTheme.fillRoundedRect(g, x + 1, y + 1, w - 2, h - 2, 4, AtlasTheme.withAlpha(0xE39A55, this.hover * 0.13f));
        AtlasTheme.drawRoundedStroke(g, x, y, w, h, 5, 0xD14E3F72);
        float outline = this.toggle ? this.hover : Math.max(this.hover * 0.7f, this.state);
        AtlasTheme.drawRoundedStroke(g, x, y, w, h, 5, AtlasTheme.withAlpha(0xE39A55, outline));

        int right = x + w - 8;
        if (this.toggle) {
            int sx = right - SWITCH_W;
            int sy = y + (h - SWITCH_H) / 2;
            AtlasTheme.fillRoundedRect(g, sx, sy, SWITCH_W, SWITCH_H, 5, 0xFF2A2442);
            AtlasTheme.drawRoundedStroke(g, sx, sy, SWITCH_W, SWITCH_H, 5, 0xFF6B5994);
            AtlasTheme.fillRoundedRect(g, sx, sy, SWITCH_W, SWITCH_H, 5, AtlasTheme.withAlpha(0x49D0C0, this.state));
            int knob = sx + 5 + Math.round((SWITCH_W - 10) * this.state);
            AtlasTheme.fillCircle(g, knob, sy + SWITCH_H / 2, 3, this.state > 0.5f ? 0xFFFAF5EE : AtlasTheme.TEXT_MUTED);
            right = sx - 7;
        } else {
            AtlasTheme.fillRoundedRect(g, x + 3, y + 5, 2, h - 10, 1, AtlasTheme.withAlpha(0xE39A55, this.state));
        }

        String shown = this.value.get();
        int valueX = right - font.width(shown);
        g.text(font, shown, valueX, textY, this.on.getAsBoolean() ? 0xFFD6CCE6 : AtlasTheme.TEXT_MUTED, false);
        g.text(font, AtlasCustomScreen.trimToWidth(font, this.label, valueX - x - 18), x + 10, textY,
                this.hover > 0.5f ? 0xFFFFFBF5 : AtlasTheme.TEXT_LIGHT, true);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
