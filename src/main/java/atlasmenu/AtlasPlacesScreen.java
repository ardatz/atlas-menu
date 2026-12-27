package atlasmenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Saved places of the current world and dimension; picking one points the compass at it. */
public final class AtlasPlacesScreen extends Screen {
    private int page;
    private int listY;
    private String typed = "";

    public AtlasPlacesScreen() {
        super(Component.literal(atlasmenu.AtlasLang.t("Kayıtlı Yerler")));
    }

    @Override
    protected void init() {
        int w = 240;
        int x = (this.width - w) / 2;
        // fewer rows on short windows (GUI scale 4), so the first field stays below the title
        int perPage = this.height < 250 ? 5 : this.height < 300 ? 6 : 7;
        int y = this.height < 300 ? 36 : this.height / 2 - 118;

        EditBox name = new EditBox(this.font, x, y, w - 98, 20, Component.literal(atlasmenu.AtlasLang.t("Yer adı")));
        name.setMaxLength(24);
        name.setHint(Component.literal(atlasmenu.AtlasLang.t("Yer adı (köy, maden...)")));
        name.setValue(this.typed);
        name.setResponder(v -> this.typed = v);
        addRenderableWidget(name);
        addRenderableWidget(Button.builder(Component.literal(atlasmenu.AtlasLang.t("Buraya kaydet")), b -> {
            AtlasCompass.savePlace(this.typed);
            this.typed = "";
            rebuildWidgets();
        }).bounds(x + w - 94, y, 94, 20).build());

        addRenderableWidget(new AtlasRowButton(x, y + 26, w, 20, atlasmenu.AtlasLang.t("Ev / portal (otomatik)"), () -> "",
                () -> AtlasCompass.selectedPlace() == null, false, () -> AtlasCompass.selectPlace(null)));

        this.listY = y + 52;
        List<String> places = AtlasCompass.places();
        int pages = Math.max(1, (places.size() + perPage - 1) / perPage);
        this.page = Math.clamp(this.page, 0, pages - 1);
        for (int i = 0; i < perPage && this.page * perPage + i < places.size(); i++) {
            String place = places.get(this.page * perPage + i);
            int ry = this.listY + i * 22;
            addRenderableWidget(new AtlasRowButton(x, ry, w - 38, 20, place, () -> AtlasCompass.placeDistance(place) + "m",
                    () -> place.equals(AtlasCompass.selectedPlace()), false, () -> AtlasCompass.selectPlace(place)));
            addRenderableWidget(Button.builder(Component.literal(atlasmenu.AtlasLang.t("Sil")), b -> {
                AtlasCompass.deletePlace(place);
                rebuildWidgets();
            }).bounds(x + w - 34, ry, 34, 20).build());
        }
        int by = this.listY + perPage * 22 + 4;
        if (pages > 1) {
            addRenderableWidget(Button.builder(Component.literal("<"), b -> {
                this.page--;
                rebuildWidgets();
            }).bounds(x, by, 30, 20).build());
            addRenderableWidget(Button.builder(Component.literal(">"), b -> {
                this.page++;
                rebuildWidgets();
            }).bounds(x + w - 30, by, 30, 20).build());
        }
        addRenderableWidget(Button.builder(Component.literal(atlasmenu.AtlasLang.t("Tamam")), b -> onClose()).bounds(x + 34, by, w - 68, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(g, mouseX, mouseY, partialTick);
        if (AtlasCompass.places().isEmpty()) {
            String hint = atlasmenu.AtlasLang.t("Bulunduğun yeri adlandırıp kaydet");
            g.text(this.font, hint, (this.width - this.font.width(hint)) / 2, this.listY + 50, AtlasTheme.TEXT_MUTED, false);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
