package atlasmenu;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Switches for the Atlas HUD. */
public final class AtlasHudScreen extends Screen {
    private final Screen parent;

    public AtlasHudScreen(Screen parent) {
        super(Component.literal(atlasmenu.AtlasLang.t("HUD")));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int w = 190;
        int x = this.width / 2 - w - 4;
        int x2 = this.width / 2 + 4;
        int y = this.height / 2 - 112;
        int footer = y + 220; // a little apart from the switches
        String original = atlasmenu.AtlasLang.t("Orijinal Minecraft görünümü");
        if (AtlasVanilla.on()) {
            addRenderableWidget(new net.minecraft.client.gui.components.StringWidget((this.width - this.font.width(this.title)) / 2, y,
                    this.font.width(this.title), 9, this.title, this.font));
            addRenderableWidget(Button.builder(Component.literal(original + ": " + atlasmenu.AtlasLang.t("Açık")),
                    b -> AtlasVanilla.toggle()).bounds(this.width / 2 - 100, y + 24, 200, 20).build());
            addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
                    .bounds(this.width / 2 - 100, y + 52, 200, 20).build());
            return;
        }
        row(AtlasHud.Option.HEALTH_BAR, atlasmenu.AtlasLang.t("Can"), atlasmenu.AtlasLang.t("Çubuk"), atlasmenu.AtlasLang.t("Kalp"), x, y, w);
        row(AtlasHud.Option.FOOD_BAR, atlasmenu.AtlasLang.t("Açlık"), atlasmenu.AtlasLang.t("Çubuk"), atlasmenu.AtlasLang.t("Simge"), x, y + 24, w);
        row(AtlasHud.Option.SATURATION, atlasmenu.AtlasLang.t("Gizli açlık"), atlasmenu.AtlasLang.t("Açık"), atlasmenu.AtlasLang.t("Kapalı"), x, y + 48, w);
        row(AtlasHud.Option.ARMOR_COLORS, atlasmenu.AtlasLang.t("Zırh rengi"), atlasmenu.AtlasLang.t("Malzeme"), atlasmenu.AtlasLang.t("Tek renk"), x, y + 72, w);
        row(AtlasHud.Option.EFFECTS, atlasmenu.AtlasLang.t("Efekt kartları"), atlasmenu.AtlasLang.t("Açık"), atlasmenu.AtlasLang.t("Kapalı"), x, y + 96, w);
        row(AtlasHud.Option.HOTBAR, atlasmenu.AtlasLang.t("Hotbar ve XP"), atlasmenu.AtlasLang.t("Temalı"), atlasmenu.AtlasLang.t("Klasik"), x, y + 120, w);
        row(AtlasHud.Option.CHAT, atlasmenu.AtlasLang.t("Sohbet teması"), atlasmenu.AtlasLang.t("Açık"), atlasmenu.AtlasLang.t("Kapalı"), x2, y, w);
        row(AtlasHud.Option.COMPASS, atlasmenu.AtlasLang.t("Ev ve portal pusulası"), atlasmenu.AtlasLang.t("Açık"), atlasmenu.AtlasLang.t("Kapalı"), x2, y + 24, w);
        row(AtlasHud.Option.HEADING, atlasmenu.AtlasLang.t("Üst pusula çubuğu"), atlasmenu.AtlasLang.t("Açık"), atlasmenu.AtlasLang.t("Kapalı"), x2, y + 48, w);
        row(AtlasHud.Option.INFO, atlasmenu.AtlasLang.t("Koordinat ve saat"), atlasmenu.AtlasLang.t("Açık"), atlasmenu.AtlasLang.t("Kapalı"), x2, y + 72, w);
        row(AtlasHud.Option.TABLIST, atlasmenu.AtlasLang.t("Tab listesi"), atlasmenu.AtlasLang.t("Temalı"), atlasmenu.AtlasLang.t("Klasik"), x2, y + 96, w);
        row(AtlasHud.Option.BOSS, atlasmenu.AtlasLang.t("Boss barı"), atlasmenu.AtlasLang.t("Temalı"), atlasmenu.AtlasLang.t("Klasik"), x2, y + 120, w);
        row(AtlasHud.Option.SIDEBAR, atlasmenu.AtlasLang.t("Skor tablosu"), atlasmenu.AtlasLang.t("Temalı"), atlasmenu.AtlasLang.t("Klasik"), x2, y + 144, w);
        row(AtlasHud.Option.DURABILITY, atlasmenu.AtlasLang.t("Kırılma uyarısı"), atlasmenu.AtlasLang.t("Açık"), atlasmenu.AtlasLang.t("Kapalı"), x, y + 144, w);
        addRenderableWidget(new AtlasRowButton(x2, y + 192, w, 20, original,
                () -> atlasmenu.AtlasLang.t("Kapalı"), () -> false, true, AtlasVanilla::toggle));
        row(AtlasHud.Option.MOUSE, atlasmenu.AtlasLang.t("Fare kolaylıkları"), atlasmenu.AtlasLang.t("Açık"), atlasmenu.AtlasLang.t("Kapalı"), x, y + 168, w);
        addRenderableWidget(Button.builder(Component.literal(atlasmenu.AtlasLang.t("Kayıtlı yerler")),
                b -> this.minecraft.gui.setScreen(new AtlasPlacesScreen())).bounds(x2, y + 168, w, 20).build());
        addRenderableWidget(Button.builder(Component.literal(atlasmenu.AtlasLang.t("Tema ve renkler")),
                b -> this.minecraft.gui.setScreen(new AtlasThemeScreen(this))).bounds(x, footer, w, 20).build());
        addRenderableWidget(Button.builder(Component.literal(atlasmenu.AtlasLang.t("Tamam")), b -> onClose()).bounds(x2, footer, w, 20).build());
    }

    private void row(AtlasHud.Option option, String name, String on, String off, int x, int y, int w) {
        addRenderableWidget(new AtlasRowButton(x, y, w, 20, name, () -> option.on() ? on : off, option::on, true, option::toggle));
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.parent);
    }
}
