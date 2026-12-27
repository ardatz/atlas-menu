package atlasmenu.mixin;

import atlasmenu.AtlasContainerAnim;
import atlasmenu.AtlasTheme;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.model.object.book.BookModel;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.joml.Quaternionfc;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiGraphicsExtractorMixin {
    @Shadow
    private Minecraft minecraft;

    @Unique
    private boolean atlasmenu$tintingBlit;

    @Unique
    private boolean atlasmenu$transformingEntity;

    @Shadow
    public abstract void entity(
            EntityRenderState renderState,
            float scale,
            Vector3fc translation,
            Quaternionfc rotation,
            Quaternionfc overrideCameraAngle,
            int x0,
            int y0,
            int x1,
            int y1
    );

    @Shadow
    private void innerBlit(
            RenderPipeline pipeline,
            Identifier texture,
            int a,
            int b,
            int c,
            int d,
            float u0,
            float u1,
            float v0,
            float v1,
            int color
    ) {
        throw new AssertionError();
    }

    @Unique
    private boolean atlasmenu$isSodiumActive() {
        return this.minecraft != null
                && this.minecraft.gui != null
                && AtlasTheme.isSodiumScreen(this.minecraft.gui.screen());
    }

    // -------------------------------------------------------------------------
    // Container open animation: sync scissor clips, 3D entity draws, and deferred tooltips
    // -------------------------------------------------------------------------

    @Inject(
            method = "entity(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;FLorg/joml/Vector3fc;Lorg/joml/Quaternionfc;Lorg/joml/Quaternionfc;IIII)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onEntity(
            EntityRenderState renderState,
            float scale,
            Vector3fc translation,
            Quaternionfc rotation,
            Quaternionfc overrideCameraAngle,
            int x0,
            int y0,
            int x1,
            int y1,
            CallbackInfo ci
    ) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (this.atlasmenu$transformingEntity || !AtlasContainerAnim.isActiveFor((GuiGraphicsExtractor) (Object) this)) {
            return;
        }
        float animScale = AtlasContainerAnim.getScale();
        int tx0 = AtlasContainerAnim.transformRoundX(x0);
        int ty0 = AtlasContainerAnim.transformRoundY(y0);
        int tx1 = AtlasContainerAnim.transformRoundX(x1);
        int ty1 = AtlasContainerAnim.transformRoundY(y1);
        if (x1 > x0 && tx1 <= tx0) {
            tx1 = tx0 + 1;
        }
        if (y1 > y0 && ty1 <= ty0) {
            ty1 = ty0 + 1;
        }
        this.atlasmenu$transformingEntity = true;
        try {
            this.entity(renderState, scale * animScale, translation, rotation, overrideCameraAngle, tx0, ty0, tx1, ty1);
        } finally {
            this.atlasmenu$transformingEntity = false;
        }
        ci.cancel();
    }

    /** The enchanting table's book is a picture-in-picture like the player model: it ignores the pose too. */
    @Inject(
            method = "book(Lnet/minecraft/client/model/object/book/BookModel;Lnet/minecraft/resources/Identifier;FFFIIII)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onBook(BookModel model, Identifier texture, float scale, float open, float flip,
                                  int x0, int y0, int x1, int y1, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (this.atlasmenu$transformingEntity || !AtlasContainerAnim.isActiveFor((GuiGraphicsExtractor) (Object) this)) {
            return;
        }
        this.atlasmenu$transformingEntity = true;
        try {
            this.book(model, texture, scale * AtlasContainerAnim.getScale(), open, flip,
                    AtlasContainerAnim.transformRoundX(x0), AtlasContainerAnim.transformRoundY(y0),
                    AtlasContainerAnim.transformRoundX(x1), AtlasContainerAnim.transformRoundY(y1));
        } finally {
            this.atlasmenu$transformingEntity = false;
        }
        ci.cancel();
    }

    @Shadow
    public abstract void book(BookModel model, Identifier texture, float scale, float open, float flip, int x0, int y0, int x1, int y1);

    @Inject(
            method = "extractDeferredElements(IIF)V",
            at = @At("HEAD")
    )
    private void atlasmenu$beforeDeferredElements(int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        AtlasContainerAnim.endTransform((GuiGraphicsExtractor) (Object) this);
    }

    // -------------------------------------------------------------------------
    // Widget / Toast / Popup / Container sprite replacements
    // -------------------------------------------------------------------------

    @Inject(
            method = "blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onBlitSprite(
            RenderPipeline pipeline,
            Identifier sprite,
            int x,
            int y,
            int width,
            int height,
            CallbackInfo ci
    ) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (atlasmenu$isSodiumActive()) {
            return;
        }
        if (AtlasTheme.tryDrawSprite((GuiGraphicsExtractor) (Object) this, sprite, x, y, width, height, 0xFFFFFFFF)) {
            ci.cancel();
        }
    }

    @Inject(
            method = "blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIIF)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onBlitSpriteAlpha(
            RenderPipeline pipeline,
            Identifier sprite,
            int x,
            int y,
            int width,
            int height,
            float alpha,
            CallbackInfo ci
    ) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (atlasmenu$isSodiumActive()) {
            return;
        }
        int color = AtlasTheme.withAlpha(0xFFFFFF, alpha);
        if (AtlasTheme.tryDrawSprite((GuiGraphicsExtractor) (Object) this, sprite, x, y, width, height, color)) {
            ci.cancel();
        }
    }

    @Inject(
            method = "blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onBlitSpriteColored(
            RenderPipeline pipeline,
            Identifier sprite,
            int x,
            int y,
            int width,
            int height,
            int color,
            CallbackInfo ci
    ) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (atlasmenu$isSodiumActive()) {
            return;
        }
        if (AtlasTheme.tryDrawSprite((GuiGraphicsExtractor) (Object) this, sprite, x, y, width, height, color)) {
            ci.cancel();
        }
    }

    @Inject(
            method = "blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIIIIII)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onBlitSpriteCropped10(
            RenderPipeline pipeline,
            Identifier sprite,
            int texW,
            int texH,
            int u,
            int v,
            int x,
            int y,
            int width,
            int height,
            CallbackInfo ci
    ) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (atlasmenu$isSodiumActive()) {
            return;
        }
        if (AtlasTheme.tryDrawCroppedSprite((GuiGraphicsExtractor) (Object) this, sprite, texW, texH, u, v, x, y, width, height, 0xFFFFFFFF)) {
            ci.cancel();
        }
    }

    @Inject(
            method = "blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIIIIIII)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onBlitSpriteCropped11(
            RenderPipeline pipeline,
            Identifier sprite,
            int texW,
            int texH,
            int u,
            int v,
            int x,
            int y,
            int width,
            int height,
            int color,
            CallbackInfo ci
    ) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (atlasmenu$isSodiumActive()) {
            return;
        }
        if (AtlasTheme.tryDrawCroppedSprite((GuiGraphicsExtractor) (Object) this, sprite, texW, texH, u, v, x, y, width, height, color)) {
            ci.cancel();
        }
    }

    // -------------------------------------------------------------------------
    // Container panel replacements & Menu / separator / tab-header textures
    // -------------------------------------------------------------------------

    @Inject(
            method = "blit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIII)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onBlit10(
            RenderPipeline pipeline,
            Identifier texture,
            int x,
            int y,
            float u,
            float v,
            int width,
            int height,
            int textureWidth,
            int textureHeight,
            CallbackInfo ci
    ) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (atlasmenu$isSodiumActive()) {
            return;
        }
        GuiGraphicsExtractor self = (GuiGraphicsExtractor) (Object) this;
        if (AtlasTheme.tryDrawReplacedContainerTexture(self, texture, x, y, u, v, width, height)
                || AtlasTheme.tryDrawBlitTexture(self, texture, x, y, width, height, 0xFFFFFFFF)) {
            ci.cancel();
        }
    }

    @Inject(
            method = "blit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIII)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onBlit11(
            RenderPipeline pipeline,
            Identifier texture,
            int x,
            int y,
            float u,
            float v,
            int width,
            int height,
            int textureWidth,
            int textureHeight,
            int color,
            CallbackInfo ci
    ) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (atlasmenu$isSodiumActive()) {
            return;
        }
        GuiGraphicsExtractor self = (GuiGraphicsExtractor) (Object) this;
        if (AtlasTheme.tryDrawReplacedContainerTexture(self, texture, x, y, u, v, width, height)
                || AtlasTheme.tryDrawBlitTexture(self, texture, x, y, width, height, color)) {
            ci.cancel();
        }
    }

    @Inject(
            method = "blit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIIII)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onBlit12(
            RenderPipeline pipeline,
            Identifier texture,
            int x,
            int y,
            float u,
            float v,
            int width,
            int height,
            int uWidth,
            int vHeight,
            int textureWidth,
            int textureHeight,
            CallbackInfo ci
    ) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (atlasmenu$isSodiumActive()) {
            return;
        }
        GuiGraphicsExtractor self = (GuiGraphicsExtractor) (Object) this;
        if (AtlasTheme.tryDrawReplacedContainerTexture(self, texture, x, y, u, v, width, height)
                || AtlasTheme.tryDrawBlitTexture(self, texture, x, y, width, height, 0xFFFFFFFF)) {
            ci.cancel();
        }
    }

    @Inject(
            method = "blit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIIIII)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onBlit13(
            RenderPipeline pipeline,
            Identifier texture,
            int x,
            int y,
            float u,
            float v,
            int width,
            int height,
            int uWidth,
            int vHeight,
            int textureWidth,
            int textureHeight,
            int color,
            CallbackInfo ci
    ) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (atlasmenu$isSodiumActive()) {
            return;
        }
        GuiGraphicsExtractor self = (GuiGraphicsExtractor) (Object) this;
        if (AtlasTheme.tryDrawReplacedContainerTexture(self, texture, x, y, u, v, width, height)
                || AtlasTheme.tryDrawBlitTexture(self, texture, x, y, width, height, color)) {
            ci.cancel();
        }
    }

    // -------------------------------------------------------------------------
    // Special container panel multiply tinting (fallback for special widgets)
    // -------------------------------------------------------------------------

    @Inject(
            method = "innerBlit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIIFFFFI)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$onInnerBlit(
            RenderPipeline pipeline,
            Identifier texture,
            int a,
            int b,
            int c,
            int d,
            float u0,
            float u1,
            float v0,
            float v1,
            int color,
            CallbackInfo ci
    ) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (this.atlasmenu$tintingBlit || texture == null || atlasmenu$isSodiumActive()) {
            return;
        }
        if (AtlasTheme.isContainerTexture(texture)) {
            int tinted = AtlasTheme.multiplyArgb(color, AtlasTheme.CONTAINER_TINT);
            this.atlasmenu$tintingBlit = true;
            try {
                this.innerBlit(pipeline, texture, a, b, c, d, u0, u1, v0, v1, tinted);
            } finally {
                this.atlasmenu$tintingBlit = false;
            }
            ci.cancel();
        }
    }

    // -------------------------------------------------------------------------
    // Suppress small centered vanilla titles on Atlas-framed screens
    // -------------------------------------------------------------------------

    @Inject(
            method = "centeredText(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$suppressCenteredStringTitle(Font font, String text, int centerX, int y, int color, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (AtlasTheme.shouldSuppressCenteredTitle(text, centerX, y)) {
            ci.cancel();
        }
    }

    @Inject(
            method = "centeredText(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void atlasmenu$suppressCenteredComponentTitle(Font font, Component text, int centerX, int y, int color, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (AtlasTheme.shouldSuppressCenteredTitle(text, centerX, y)) {
            ci.cancel();
        }
    }

    // -------------------------------------------------------------------------
    // Container dark-grey label text (0x404040 -> light text)
    // -------------------------------------------------------------------------

    @ModifyVariable(
            method = "text(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)V",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 2
    )
    private int atlasmenu$remapStringTextColor(int color) {
        if (atlasmenu.AtlasVanilla.on()) {
            return color;
        }
        return this.atlasmenu$maybeRemapContainerText(color);
    }

    @ModifyVariable(
            method = "text(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)V",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 2
    )
    private int atlasmenu$remapStringTextColorShadow(int color) {
        if (atlasmenu.AtlasVanilla.on()) {
            return color;
        }
        return this.atlasmenu$maybeRemapContainerText(color);
    }

    @ModifyVariable(
            method = "text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;III)V",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 2
    )
    private int atlasmenu$remapSequenceTextColor(int color) {
        if (atlasmenu.AtlasVanilla.on()) {
            return color;
        }
        return this.atlasmenu$maybeRemapContainerText(color);
    }

    @ModifyVariable(
            method = "text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 2
    )
    private int atlasmenu$remapSequenceTextColorShadow(int color) {
        if (atlasmenu.AtlasVanilla.on()) {
            return color;
        }
        return this.atlasmenu$maybeRemapContainerText(color);
    }

    @ModifyVariable(
            method = "text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 2
    )
    private int atlasmenu$remapComponentTextColor(int color) {
        if (atlasmenu.AtlasVanilla.on()) {
            return color;
        }
        return this.atlasmenu$maybeRemapContainerText(color);
    }

    @ModifyVariable(
            method = "text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 2
    )
    private int atlasmenu$remapComponentTextColorShadow(int color) {
        if (atlasmenu.AtlasVanilla.on()) {
            return color;
        }
        return this.atlasmenu$maybeRemapContainerText(color);
    }

    @Unique
    private int atlasmenu$maybeRemapContainerText(int color) {
        if (this.minecraft != null
                && this.minecraft.gui != null
                && this.minecraft.gui.screen() instanceof AbstractContainerScreen<?>) {
            return AtlasTheme.remapContainerTextColor(color);
        }
        return color;
    }
}
