package atlasmenu.mixin;

import atlasmenu.AtlasChest;
import atlasmenu.AtlasCompass;
import atlasmenu.AtlasZoom;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Arrays;

/** Adds the compass lock key to the controls list, before the saved bindings are read. */
@Mixin(Options.class)
public class CompassKeyMixin {
    @Shadow
    @Final
    @Mutable
    public KeyMapping[] keyMappings;

    @Inject(method = "load()V", at = @At("HEAD"))
    private void atlasmenu$compassKey(CallbackInfo ci) {
        for (KeyMapping key : new KeyMapping[]{AtlasCompass.LOCK, AtlasCompass.PLACES, AtlasChest.SORT, AtlasZoom.KEY}) {
            if (!Arrays.asList(this.keyMappings).contains(key)) {
                KeyMapping[] grown = Arrays.copyOf(this.keyMappings, this.keyMappings.length + 1);
                grown[grown.length - 1] = key;
                this.keyMappings = grown;
            }
        }
    }
}
