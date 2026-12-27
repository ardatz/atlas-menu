package atlasmenu.mixin;

import atlasmenu.AtlasContainerAnim;
import atlasmenu.AtlasContainerAnimHook;
import atlasmenu.AtlasCustomScreen;
import atlasmenu.AtlasScreen;
import atlasmenu.AtlasTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

@Mixin(Screen.class)
public abstract class ScreenMixin {
    @Shadow
    @Final
    protected Component title;

    @Shadow
    protected Minecraft minecraft;

    @Shadow
    public int width;

    @Shadow
    public int height;

    @Shadow
    @Final
    private List<Renderable> renderables;

    @Shadow
    @Final
    protected Font font;

    @Unique
    private long atlasmenu$introStartNanos = 0L;

    @Unique
    private boolean atlasmenu$frameDrawnThisFrame = false;

    @Unique
    private List<Renderable> atlasmenu$hiddenTitleWidgets = null;

    @Unique
    private boolean atlasmenu$isCustomAtlasScreen() {
        return (Object) this instanceof AtlasScreen || (Object) this instanceof AtlasCustomScreen;
    }

    @Unique
    private boolean atlasmenu$isChatScreen() {
        return this.getClass().getName().endsWith("ChatScreen");
    }

    @Unique
    private boolean atlasmenu$isSodiumScreen() {
        return AtlasTheme.isSodiumScreen((Screen) (Object) this);
    }

    @Unique
    private boolean atlasmenu$isWaitingScreen() {
        return (Object) this instanceof LevelLoadingScreen
                || (Object) this instanceof ProgressScreen
                || (Object) this instanceof GenericMessageScreen
                || (Object) this instanceof ConnectScreen;
    }

    @Unique
    private boolean atlasmenu$usesAtlasFrame() {
        if (atlasmenu$isCustomAtlasScreen() || atlasmenu$isChatScreen() || atlasmenu$isSodiumScreen() || atlasmenu$isWaitingScreen()) {
            return false;
        }
        if ((Object) this instanceof AbstractContainerScreen<?>
                || (Object) this instanceof AdvancementsScreen) {
            return false;
        }
        if ((Object) this instanceof PauseScreen ps && !ps.showsPauseMenu()) {
            return false;
        }
        return true;
    }

    @Unique
    private float atlasmenu$getIntroFactor() {
        if (this.atlasmenu$introStartNanos == 0L) {
            this.atlasmenu$introStartNanos = System.nanoTime();
        }
        float elapsed = (System.nanoTime() - this.atlasmenu$introStartNanos) / 1_000_000_000.0f;
        float t = Math.clamp(elapsed / 0.30f, 0.0f, 1.0f);
        float inv = 1.0f - t;
        return 1.0f - inv * inv * inv;
    }

    @Unique
    private boolean atlasmenu$isTitleStringWidget(Renderable r) {
        if (!(r instanceof StringWidget sw) || this.title == null) {
            return false;
        }
        Component msg = sw.getMessage();
        if (msg == null) {
            return false;
        }
        String titleText = this.title.getString();
        if (titleText == null || titleText.isBlank() || !titleText.equals(msg.getString())) {
            return false;
        }
        boolean inHeader = sw.getY() >= 0 && sw.getY() <= 44;
        boolean isConfirmTitle = ((Object) this instanceof ConfirmScreen) && sw.getY() < this.height / 2;
        if (!inHeader && !isConfirmTitle) {
            return false;
        }
        int cx = sw.getX() + sw.getWidth() / 2;
        return Math.abs(cx - this.width / 2) <= 36;
    }

    @Unique
    private boolean atlasmenu$isModMenu() {
        return this.getClass().getName().equals("com.terraformersmc.modmenu.gui.ModsScreen");
    }

    /** Width of the single panel for screens drawn like the inventory; 0 for the others. */
    @Unique
    private int atlasmenu$panelWidth() {
        if ((Object) this instanceof net.minecraft.client.gui.screens.options.OptionsSubScreen) {
            return 376;
        }
        if ((Object) this instanceof net.minecraft.client.gui.screens.packs.PackSelectionScreen) {
            return 446;
        }
        return atlasmenu$isModMenu() ? Integer.MAX_VALUE : 0;
    }

    @Unique
    private boolean atlasmenu$hasTopTabBar() {
        if (atlasmenu$panelWidth() > 0) {
            return false;
        }
        if (this.renderables == null) {
            return false;
        }
        for (Renderable r : this.renderables) {
            if (atlasmenu$isTitleStringWidget(r)) {
                continue;
            }
            if (r instanceof LayoutElement le) {
                if (le.getY() < 18 && le.getWidth() > 40) {
                    return true;
                }
            }
        }
        return false;
    }

    @Unique
    private void atlasmenu$drawSharedFrameIfNeeded(GuiGraphicsExtractor g) {
        if (this.atlasmenu$frameDrawnThisFrame || !atlasmenu$usesAtlasFrame()) {
            return;
        }
        this.atlasmenu$frameDrawnThisFrame = true;

        int panelMax = atlasmenu$panelWidth();
        if (panelMax > 0) {
            // Mod Menu writes its own title
            atlasmenu.AtlasOptionRows.panel(g, atlasmenu$isModMenu() ? "" : this.title.getString(),
                    this.width, this.height, panelMax);
            return;
        }

        boolean compact = this.width < 640 || this.height < 360;
        boolean hasTopTabs = atlasmenu$hasTopTabBar();
        boolean drawHeader = !hasTopTabs && this.title != null && !this.title.getString().isBlank();
        int headerBottom = hasTopTabs ? 26 : (compact ? 24 : 34);

        int marginX = compact ? 12 : 24;
        int headerTitleMaxW = this.width - marginX * 2;

        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        boolean foundAny = false;

        if (this.renderables != null) {
            for (Renderable r : this.renderables) {
                if (atlasmenu$isTitleStringWidget(r)) {
                    continue;
                }
                if (r instanceof LayoutElement le) {
                    int lx = le.getX();
                    int ly = le.getY();
                    int lw = le.getWidth();
                    int lh = le.getHeight();
                    if (lw <= 0 || lh <= 0) {
                        continue;
                    }
                    if (drawHeader && ly < headerBottom + 4 && lx > marginX + 24) {
                        headerTitleMaxW = Math.min(headerTitleMaxW, lx - marginX - 10);
                    }
                    if (le instanceof AbstractSelectionList<?>) {
                        int listLeft = Math.max(12, lx + 12);
                        int listRight = Math.min(this.width - 12, lx + lw - 12);
                        minX = Math.min(minX, listLeft);
                        maxX = Math.max(maxX, listRight);
                        minY = Math.min(minY, ly);
                        maxY = Math.max(maxY, ly + lh);
                        foundAny = true;
                    } else if (ly >= headerBottom - 6) {
                        minX = Math.min(minX, lx);
                        minY = Math.min(minY, ly);
                        maxX = Math.max(maxX, lx + lw);
                        maxY = Math.max(maxY, ly + lh);
                        foundAny = true;
                    }
                }
            }
        }

        int panelX;
        int panelY;
        int panelW;
        int panelH;
        if (foundAny && maxX > minX && maxY > minY) {
            int padX = compact ? 8 : 16;
            int padY = compact ? 6 : 12;
            panelX = Math.max(8, minX - padX);
            panelY = Math.max(headerBottom + 3, minY - padY);
            int panelRight = Math.min(this.width - 8, maxX + padX);
            int panelBottom = Math.min(this.height - 8, maxY + padY);
            panelW = Math.max(0, panelRight - panelX);
            panelH = Math.max(0, panelBottom - panelY);
        } else {
            panelW = Math.min(this.width - 28, compact ? 360 : 440);
            panelH = Math.min(this.height - headerBottom - 26, compact ? 150 : 220);
            panelX = (this.width - panelW) / 2;
            panelY = headerBottom + Math.max(6, (this.height - headerBottom - panelH) / 2);
        }

        float intro = atlasmenu$getIntroFactor();
        AtlasTheme.drawSharedMenuFrame(
                g,
                this.font,
                this.title,
                this.width,
                this.height,
                panelX,
                panelY,
                panelW,
                panelH,
                drawHeader,
                headerTitleMaxW,
                intro
        );
    }

    @Inject(method = "init(II)V", at = @At("HEAD"))
    private void atlasmenu$onInit(int width, int height, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (this.atlasmenu$introStartNanos == 0L) {
            this.atlasmenu$introStartNanos = System.nanoTime();
        }
    }

    @Inject(
            method = "extractRenderStateWithTooltipAndSubtitles(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            at = @At("HEAD")
    )
    private void atlasmenu$beforeFullRender(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        AtlasTheme.updateCursor(mouseX, mouseY);
        this.atlasmenu$frameDrawnThisFrame = false;
        if ((Object) this instanceof AbstractContainerScreen<?> container) {
            boolean inWorld = this.minecraft != null && this.minecraft.level != null;
            float intro = ((AtlasContainerAnimHook) container).atlasmenu$getIntroProgress();
            AtlasTheme.drawContainerDimBackdrop(g, this.width, this.height, inWorld, intro);
            AtlasTheme.setContainerBackdropSuppressed(true);
            AtlasContainerAnim.beginTransform(g, this.width, this.height, intro);
            return;
        }
        if (atlasmenu$usesAtlasFrame() && !atlasmenu$hasTopTabBar()) {
            AtlasTheme.beginFramedTitleSuppression(this.title, this.width);
        }
    }

    @Inject(
            method = "extractRenderStateWithTooltipAndSubtitles(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            at = @At("RETURN")
    )
    private void atlasmenu$afterFullRender(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if ((Object) this instanceof AbstractContainerScreen<?>) {
            AtlasContainerAnim.endTransform(g);
            AtlasTheme.setContainerBackdropSuppressed(false);
        }
        if (atlasmenu$usesAtlasFrame()) {
            float intro = atlasmenu$getIntroFactor();
            if (intro < 0.99f) {
                float fade = (1.0f - intro) * 0.42f;
                g.fill(0, 0, this.width, this.height, AtlasCustomScreen.withAlpha(0x090818, fade));
            }
        }
        AtlasTheme.endFramedTitleSuppression();
    }

    @Inject(
            method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$beforeExtractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        AtlasTheme.updateCursor(mouseX, mouseY);
        if ((Object) this instanceof GenericMessageScreen) {
            String msg = (this.title != null && !this.title.getString().isBlank())
                    ? this.title.getString()
                    : atlasmenu.AtlasLang.t("Lütfen bekleyin...");
            AtlasTheme.drawAtlasWaitingScreen(g, this.font, this.width, this.height, msg, "", -1.0f, true);
            ci.cancel();
            return;
        }
        if (!atlasmenu$usesAtlasFrame() || atlasmenu$hasTopTabBar() || this.renderables == null) {
            return;
        }
        for (int i = this.renderables.size() - 1; i >= 0; i--) {
            Renderable r = this.renderables.get(i);
            if (atlasmenu$isTitleStringWidget(r)) {
                if (this.atlasmenu$hiddenTitleWidgets == null) {
                    this.atlasmenu$hiddenTitleWidgets = new ArrayList<>(2);
                }
                this.atlasmenu$hiddenTitleWidgets.add(r);
                this.renderables.remove(i);
            }
        }
    }

    @Inject(
            method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            at = @At("RETURN")
    )
    private void atlasmenu$afterExtractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (this.atlasmenu$hiddenTitleWidgets != null && !this.atlasmenu$hiddenTitleWidgets.isEmpty()) {
            if (this.renderables != null) {
                this.renderables.addAll(this.atlasmenu$hiddenTitleWidgets);
            }
            this.atlasmenu$hiddenTitleWidgets.clear();
        }
    }

    @Inject(
            method = "extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onExtractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (atlasmenu$isCustomAtlasScreen() || atlasmenu$isChatScreen()) {
            return;
        }
        if (atlasmenu$isSodiumScreen()) {
            AtlasTheme.drawScreenBackdrop(g, this.width, this.height,
                    this.minecraft != null && this.minecraft.level != null);
            ci.cancel();
            return;
        }
        AtlasTheme.updateCursor(mouseX, mouseY);
        if ((Object) this instanceof ConnectScreen) {
            AtlasTheme.drawConnectingScreenBackdrop(g, this.font, this.width, this.height);
            ci.cancel();
            return;
        }
        boolean inWorld = this.minecraft != null && this.minecraft.level != null;
        AtlasTheme.drawScreenBackdrop(g, this.width, this.height, inWorld);
        atlasmenu$drawSharedFrameIfNeeded(g);
        ci.cancel();
    }

    @Inject(
            method = "extractPanorama(Lnet/minecraft/client/gui/GuiGraphicsExtractor;F)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onExtractPanorama(GuiGraphicsExtractor g, float partialTick, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (atlasmenu$isCustomAtlasScreen() || atlasmenu$isSodiumScreen()) {
            return;
        }
        AtlasTheme.drawScreenBackdrop(g, this.width, this.height, false);
        ci.cancel();
    }

    @Inject(
            method = "extractBlurredBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onExtractBlurredBackground(GuiGraphicsExtractor g, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (atlasmenu$isCustomAtlasScreen() || atlasmenu$isSodiumScreen()) {
            return;
        }
        ci.cancel();
    }

    @Inject(
            method = "extractMenuBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onExtractMenuBackgroundFull(GuiGraphicsExtractor g, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (atlasmenu$isCustomAtlasScreen() || atlasmenu$isSodiumScreen()) {
            return;
        }
        boolean inWorld = this.minecraft != null && this.minecraft.level != null;
        AtlasTheme.drawScreenBackdrop(g, this.width, this.height, inWorld);
        atlasmenu$drawSharedFrameIfNeeded(g);
        ci.cancel();
    }

    @Inject(
            method = "extractMenuBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIII)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onExtractMenuBackgroundRect(GuiGraphicsExtractor g, int x, int y, int w, int h, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (atlasmenu$isCustomAtlasScreen() || atlasmenu$isSodiumScreen()) {
            return;
        }
        boolean inWorld = this.minecraft != null && this.minecraft.level != null;
        if (x == 0 && y == 0 && w >= this.width && h >= this.height) {
            AtlasTheme.drawScreenBackdrop(g, this.width, this.height, inWorld);
            atlasmenu$drawSharedFrameIfNeeded(g);
        } else {
            AtlasTheme.drawSubRegionBackground(g, x, y, w, h, inWorld);
        }
        ci.cancel();
    }

    @Inject(
            method = "extractTransparentBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onExtractTransparentBackground(GuiGraphicsExtractor g, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (atlasmenu$isCustomAtlasScreen() || atlasmenu$isSodiumScreen()) {
            return;
        }
        boolean inWorld = this.minecraft != null && this.minecraft.level != null;
        AtlasTheme.drawScreenBackdrop(g, this.width, this.height, inWorld);
        atlasmenu$drawSharedFrameIfNeeded(g);
        ci.cancel();
    }

    @Inject(
            method = "extractMenuBackgroundTexture(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/resources/Identifier;IIFFII)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void atlasmenu$onExtractMenuBackgroundTexture(
            GuiGraphicsExtractor g,
            Identifier texture,
            int x,
            int y,
            float u,
            float v,
            int width,
            int height,
            CallbackInfo ci
    ) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (AtlasTheme.isCurrentScreenSodium()) {
            return;
        }
        if (texture != null && AtlasTheme.tryDrawMenuBackgroundTexture(g, texture, x, y, width, height)) {
            ci.cancel();
        }
    }
}
