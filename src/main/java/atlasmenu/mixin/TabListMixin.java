package atlasmenu.mixin;

import atlasmenu.AtlasHud;
import atlasmenu.AtlasTabList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerTabOverlay.class)
public abstract class TabListMixin {
    @Shadow
    private Component header;

    @Shadow
    private Component footer;

    @Shadow
    private List<PlayerInfo> getPlayerInfos() {
        throw new AssertionError();
    }

    @Shadow
    public abstract Component getNameForDisplay(PlayerInfo info);

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void atlasmenu$card(GuiGraphicsExtractor g, int screenW, Scoreboard board, Objective objective, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (AtlasHud.Option.TABLIST.on()) {
            AtlasTabList.draw(g, screenW, board, objective, getPlayerInfos(), this::getNameForDisplay, this.header, this.footer);
            ci.cancel();
        }
    }
}
