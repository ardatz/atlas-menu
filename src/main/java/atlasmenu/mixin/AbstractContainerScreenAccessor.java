package atlasmenu.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
    @Mutable
    @Accessor("imageWidth")
    void atlasmenu$setImageWidth(int width);

    @Mutable
    @Accessor("imageHeight")
    void atlasmenu$setImageHeight(int height);

    @Accessor("imageWidth")
    int atlasmenu$getImageWidth();

    @Accessor("imageHeight")
    int atlasmenu$getImageHeight();

    @Accessor("leftPos")
    int atlasmenu$getLeftPos();

    @Accessor("topPos")
    int atlasmenu$getTopPos();

    @Accessor("leftPos")
    void atlasmenu$setLeftPos(int leftPos);

    @Accessor("topPos")
    void atlasmenu$setTopPos(int topPos);
}
