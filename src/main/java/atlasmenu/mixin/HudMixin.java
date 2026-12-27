package atlasmenu.mixin;

import atlasmenu.AtlasCompass;
import atlasmenu.AtlasHeading;
import atlasmenu.AtlasZoom;
import atlasmenu.AtlasHud;
import atlasmenu.AtlasOverlays;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.contextualbar.ContextualBar;
import net.minecraft.resources.Identifier;
import net.minecraft.world.scores.Objective;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public class HudMixin {
    @Inject(method = "extractPlayerHealth(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", at = @At("HEAD"), cancellable = true)
    private void atlasmenu$survivalBars(GuiGraphicsExtractor g, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (AtlasHud.Option.VANILLA.on()) {
            return;
        }
        AtlasHud.drawSurvival(g);
        ci.cancel();
    }

    /** Survival draws the mount with its own bar above the food. */
    @Inject(method = "extractVehicleHealth", at = @At("HEAD"), cancellable = true)
    private void atlasmenu$noVehicleHearts(GuiGraphicsExtractor g, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (!AtlasHud.Option.VANILLA.on() && mc.gameMode != null && mc.gameMode.canHurtPlayer()) {
            ci.cancel();
        }
    }

    @Inject(method = "extractEffects(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V",
            at = @At("HEAD"), cancellable = true)
    private void atlasmenu$effectCards(GuiGraphicsExtractor g, DeltaTracker delta, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        AtlasCompass.draw(g, delta.getGameTimeDeltaPartialTick(false));
        AtlasHeading.draw(g, delta);
        AtlasZoom.draw(g);
        if (AtlasHud.Option.DURABILITY.on()) {
            AtlasOverlays.durability(g);
        }
        if (AtlasHud.Option.EFFECTS.on()) {
            AtlasHud.drawEffects(g);
            ci.cancel();
        }
    }

    @Redirect(method = "extractItemHotbar", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
    private void atlasmenu$hotbar(GuiGraphicsExtractor g, RenderPipeline pipeline, Identifier sprite, int x, int y, int w, int h) {
        if (atlasmenu.AtlasVanilla.on() || !AtlasHud.Option.HOTBAR.on() || !AtlasOverlays.hotbarSprite(g, sprite.getPath(), x, y)) {
            g.blitSprite(pipeline, sprite, x, y, w, h);
        }
    }

    @Redirect(method = "extractHotbarAndDecorations", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/contextualbar/ContextualBar;extractExperienceLevel(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;I)V"))
    private void atlasmenu$level(GuiGraphicsExtractor g, Font font, int level) {
        if (!atlasmenu.AtlasVanilla.on() && AtlasHud.Option.HOTBAR.on()) {
            AtlasOverlays.experienceLevel(g, font, level);
        } else {
            ContextualBar.extractExperienceLevel(g, font, level);
        }
    }

    @Inject(method = "displayScoreboardSidebar", at = @At("HEAD"), cancellable = true)
    private void atlasmenu$sidebar(GuiGraphicsExtractor g, Objective objective, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (AtlasHud.Option.SIDEBAR.on()) {
            AtlasOverlays.sidebar(g, objective);
            ci.cancel();
        }
    }
}
