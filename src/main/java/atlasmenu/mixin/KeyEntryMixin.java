package atlasmenu.mixin;

import atlasmenu.AtlasSettingsSearch;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(targets = "net.minecraft.client.gui.screens.options.controls.KeyBindsList$KeyEntry")
public abstract class KeyEntryMixin implements AtlasSettingsSearch.Searchable {
    @Shadow
    @Final
    private KeyMapping key;

    @Shadow
    @Final
    private Component name;

    @Override
    public String atlasmenu$searchText() {
        return this.name.getString() + "\n" + this.key.getTranslatedKeyMessage().getString();
    }
}
