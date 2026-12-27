package atlasmenu.mixin;

import atlasmenu.AtlasHeading;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The locator bar moves to the top strip: the XP bar stays where it is, boss bars move below the strip. */
@Mixin(Hud.class)
public class HeadingMixin {
    @Unique
    private boolean atlasmenu$moved;

    @Inject(method = "nextContextualInfoState", at = @At("RETURN"), cancellable = true)
    private void atlasmenu$keepExperience(CallbackInfoReturnable<Object> cir) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (AtlasHeading.shown() && String.valueOf(cir.getReturnValue()).equals("LOCATOR")) {
            boolean experience = Minecraft.getInstance().gameMode.hasExperience();
            for (Object value : cir.getReturnValue().getClass().getEnumConstants()) {
                if (((Enum<?>) value).ordinal() == (experience ? 1 : 0)) {
                    cir.setReturnValue(value);
                }
            }
        }
    }

    @Inject(method = "extractBossOverlay", at = @At("HEAD"))
    private void atlasmenu$bossDown(GuiGraphicsExtractor g, DeltaTracker delta, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        this.atlasmenu$moved = AtlasHeading.shown();
        if (this.atlasmenu$moved) {
            g.pose().pushMatrix();
            g.pose().translate(0, AtlasHeading.HEIGHT);
        }
    }

    @Inject(method = "extractBossOverlay", at = @At("RETURN"))
    private void atlasmenu$bossBack(GuiGraphicsExtractor g, DeltaTracker delta, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (this.atlasmenu$moved) {
            g.pose().popMatrix();
        }
    }
}
