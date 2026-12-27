package atlasmenu;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.FontOptionsScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.language.LanguageInfo;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** All languages on the left, search at the top, the active ones on the right with the shown language first. */
public class AtlasLanguageScreen extends Screen {
    private static final int ROW = 18;
    private static final int STEP = 20;

    private final Screen parent;
    private final List<String> active;
    private final List<String> before;
    private String query = "";
    private int panelX;
    private int panelW;
    private int leftW;
    private int rightX;
    private int rightW;
    private int listY;
    private int listH;
    private int scroll;
    private int activeScroll;

    public AtlasLanguageScreen(Screen parent) {
        super(Component.literal(AtlasLang.t("Dil")));
        this.parent = parent;
        this.active = new ArrayList<>(AtlasLanguages.active());
        this.before = List.copyOf(this.active);
    }

    @Override
    protected void init() {
        this.panelW = Math.min(this.width - 8, 500);
        this.panelX = (this.width - this.panelW) / 2;
        this.leftW = (this.panelW - 30) * 11 / 20;
        this.rightX = this.panelX + 20 + this.leftW;
        this.rightW = this.panelW - 30 - this.leftW;
        this.listY = 46;
        this.listH = this.height - this.listY - 38;

        int searchW = Math.min(180, this.panelW - 150);
        EditBox search = new EditBox(this.font, (this.width - searchW) / 2, 9, searchW, 16,
                Component.literal(AtlasLang.t("Dil ara...")));
        search.setHint(Component.literal(AtlasLang.t("Dil ara...")));
        search.setValue(this.query);
        search.setResponder(q -> {
            this.query = q;
            this.scroll = 0;
        });
        addRenderableWidget(search);
        setInitialFocus(search);

        int by = this.height - 30;
        addRenderableWidget(Button.builder(Component.translatable("options.font"),
                        b -> this.minecraft.gui.setScreen(new FontOptionsScreen(this, this.minecraft.options)))
                .bounds(this.width / 2 - 154, by, 150, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> apply())
                .bounds(this.width / 2 + 4, by, 150, 20).build());
    }

    private String name(String code) {
        LanguageInfo info = this.minecraft.getLanguageManager().getLanguages().get(code);
        return info == null ? code : info.toComponent().getString();
    }

    /** The languages not yet active that match the search. */
    private List<String> others() {
        List<String> out = new ArrayList<>();
        String wanted = AtlasNames.fold(this.query.trim());
        for (Map.Entry<String, LanguageInfo> e : this.minecraft.getLanguageManager().getLanguages().entrySet()) {
            if (!this.active.contains(e.getKey())
                    && (AtlasNames.fold(e.getValue().toComponent().getString()).contains(wanted)
                    || e.getKey().contains(wanted))) {
                out.add(e.getKey());
            }
        }
        return out;
    }

    private void apply() {
        boolean changed = !this.active.equals(this.before);
        AtlasLanguages.save(this.active);
        if (changed) {
            String shown = this.active.get(0);
            this.minecraft.getLanguageManager().setSelected(shown);
            this.minecraft.options.languageCode = shown;
            this.minecraft.options.save();
            // also rebuilds the search indexes, ours and JEI's
            AtlasNames.reset();
            this.minecraft.reloadResourcePacks();
        }
        onClose();
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.parent);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        AtlasTheme.drawScreenBackdrop(g, this.width, this.height, this.minecraft.level != null);
        AtlasOptionRows.panel(g, AtlasLang.t("Dil"), this.width, this.height, 500);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void card(GuiGraphicsExtractor g, int x, int y, int w, boolean lit, boolean chosen) {
        AtlasTheme.fillRoundedRectGradient(g, x, y, w, ROW, 5, 0xEB221E3D, 0xEB1A1730);
        if (lit) {
            AtlasTheme.fillRoundedRect(g, x + 1, y + 1, w - 2, ROW - 2, 4, 0x21E39A55);
        }
        AtlasTheme.drawRoundedStroke(g, x, y, w, ROW, 5, lit ? 0xFFE39A55 : chosen ? 0xFF49D0C0 : 0x99453868);
    }

    /** A small square button at the end of an active row. */
    private void small(GuiGraphicsExtractor g, String glyph, int x, int y, boolean enabled, int mouseX, int mouseY) {
        boolean lit = enabled && inside(mouseX, mouseY, x, y, 14, 14);
        AtlasTheme.fillRoundedRect(g, x, y, 14, 14, 4, lit ? 0xFF3A2C4E : 0xFF26213F);
        AtlasTheme.drawRoundedStroke(g, x, y, 14, 14, 4, lit ? 0xFFE39A55 : 0x99453868);
        g.text(this.font, glyph, x + 7 - this.font.width(glyph) / 2, y + 3,
                enabled ? 0xFFEDE8F5 : 0xFF605878, false);
    }

    private static int maxScroll(int rows, int view) {
        return Math.max(0, rows * STEP - 2 - view);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        int left = this.panelX + 10;
        AtlasOptionRows.header(g, AtlasLang.t("Tüm diller"), left, this.listY - 13);
        AtlasOptionRows.header(g, AtlasLang.t("Aktif diller"), this.rightX, this.listY - 13);
        boolean inList = mouseY >= this.listY && mouseY < this.listY + this.listH;

        List<String> others = others();
        this.scroll = Math.clamp(this.scroll, 0, maxScroll(others.size(), this.listH));
        g.enableScissor(left, this.listY, left + this.leftW, this.listY + this.listH);
        for (int i = 0; i < others.size(); i++) {
            int y = this.listY + i * STEP - this.scroll;
            if (y + ROW < this.listY || y > this.listY + this.listH) {
                continue;
            }
            boolean lit = inList && inside(mouseX, mouseY, left, y, this.leftW - 6, ROW);
            card(g, left, y, this.leftW - 6, lit, false);
            g.text(this.font, AtlasCustomScreen.trimToWidth(this.font, name(others.get(i)), this.leftW - 30),
                    left + 8, y + 5, 0xFFEDE8F5, false);
            g.text(this.font, "+", left + this.leftW - 18, y + 5, lit ? 0xFFE39A55 : 0xFF8FE3D7, false);
        }
        g.disableScissor();
        if (maxScroll(others.size(), this.listH) > 0) {
            int content = others.size() * STEP;
            int thumb = Math.max(14, this.listH * this.listH / content);
            int ty = this.listY + (this.listH - thumb) * this.scroll / maxScroll(others.size(), this.listH);
            AtlasTheme.fillRoundedRect(g, left + this.leftW - 3, this.listY, 3, this.listH, 1, 0x880B0918);
            AtlasTheme.fillRoundedRect(g, left + this.leftW - 3, ty, 3, thumb, 1, 0xFF49D0C0);
        }

        int activeH = this.listH - 34;
        this.activeScroll = Math.clamp(this.activeScroll, 0, maxScroll(this.active.size(), activeH));
        g.enableScissor(this.rightX, this.listY, this.rightX + this.rightW, this.listY + activeH);
        for (int i = 0; i < this.active.size(); i++) {
            int y = this.listY + i * STEP - this.activeScroll;
            String code = this.active.get(i);
            card(g, this.rightX, y, this.rightW, false, i == 0);
            g.text(this.font, AtlasCustomScreen.trimToWidth(this.font, name(code), this.rightW - 60),
                    this.rightX + 8, y + 5, i == 0 ? 0xFF8FE3D7 : 0xFFEDE8F5, false);
            small(g, "▲", this.rightX + this.rightW - 48, y + 2, i > 0, mouseX, mouseY);
            small(g, "▼", this.rightX + this.rightW - 32, y + 2, i < this.active.size() - 1, mouseX, mouseY);
            small(g, "✕", this.rightX + this.rightW - 16, y + 2, !code.equals(AtlasLanguages.ENGLISH), mouseX,
                    mouseY);
        }
        g.disableScissor();

        int note = this.listY + this.listH - 24;
        g.textWithWordWrap(this.font, Component.literal(AtlasLang.t(
                        "Üstteki dil arayüzde görünür. Eşya araması hepsinde çalışır.")),
                this.rightX, note, this.rightW, 0xFF9C93B8, false);

        super.extractRenderState(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && my >= this.listY && my < this.listY + this.listH) {
            int left = this.panelX + 10;
            List<String> others = others();
            for (int i = 0; i < others.size(); i++) {
                if (inside(mx, my, left, this.listY + i * STEP - this.scroll, this.leftW - 6, ROW)) {
                    // a language just added is the one to show
                    this.active.add(0, others.get(i));
                    this.activeScroll = 0;
                    click();
                    return true;
                }
            }
            for (int i = 0; i < this.active.size(); i++) {
                int y = this.listY + i * STEP - this.activeScroll + 2;
                if (i > 0 && inside(mx, my, this.rightX + this.rightW - 48, y, 14, 14)) {
                    this.active.add(i - 1, this.active.remove(i));
                } else if (i < this.active.size() - 1 && inside(mx, my, this.rightX + this.rightW - 32, y, 14, 14)) {
                    this.active.add(i + 1, this.active.remove(i));
                } else if (!this.active.get(i).equals(AtlasLanguages.ENGLISH)
                        && inside(mx, my, this.rightX + this.rightW - 16, y, 14, 14)) {
                    this.active.remove(i);
                } else {
                    continue;
                }
                click();
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private void click() {
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        if (mx >= this.rightX) {
            this.activeScroll -= (int) (scrollY * STEP);
        } else {
            this.scroll -= (int) (scrollY * STEP * 2);
        }
        return true;
    }
}
