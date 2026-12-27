package atlasmenu.mixin;

import atlasmenu.AtlasContainerAnimHook;
import atlasmenu.AtlasMultiplayerScreen;
import atlasmenu.AtlasOptionsScreen;
import atlasmenu.AtlasPauseScreen;
import atlasmenu.AtlasScreen;
import atlasmenu.AtlasSelectWorldScreen;
import atlasmenu.AtlasTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;

@Mixin(Gui.class)
public abstract class GuiMixin {
    @Shadow
    private Minecraft minecraft;

    @Shadow
    private boolean clientLevelTeardownInProgress;

    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void atlasmenu$onSetScreen(Screen screen, CallbackInfo ci) {
        if (atlasmenu.AtlasVanilla.on()) {
            return;
        }
        if (screen instanceof TitleScreen
                || (screen == null && this.minecraft != null && this.minecraft.level == null && !this.clientLevelTeardownInProgress)) {
            ((Gui) (Object) this).setScreen(new AtlasScreen());
            ci.cancel();
            return;
        }
        if (screen == null || this.minecraft == null) {
            return;
        }
        if (screen instanceof AbstractContainerScreen<?>
                && ((Gui) (Object) this).screen() instanceof AbstractContainerScreen<?> prev
                && prev instanceof AtlasContainerAnimHook prevHook
                && screen instanceof AtlasContainerAnimHook nextHook) {
            long prevStart = prevHook.atlasmenu$getOpenStartNanos();
            if (prevStart != 0L) {
                nextHook.atlasmenu$inheritOpenStartNanos(prevStart);
            }
        }

        Class<?> cls = screen.getClass();
        if (cls == PauseScreen.class && ((PauseScreen) screen).showsPauseMenu()) {
            ((Gui) (Object) this).setScreen(new AtlasPauseScreen());
            ci.cancel();
            return;
        }
        if (cls == SelectWorldScreen.class) {
            Screen parent = ((SelectWorldScreenAccessor) screen).atlasmenu$getLastScreen();
            ((Gui) (Object) this).setScreen(new AtlasSelectWorldScreen(parent));
            ci.cancel();
            return;
        }
        if (cls == JoinMultiplayerScreen.class) {
            Screen parent = ((JoinMultiplayerScreenAccessor) screen).atlasmenu$getLastScreen();
            ((Gui) (Object) this).setScreen(new AtlasMultiplayerScreen(parent));
            ci.cancel();
            return;
        }
        if (cls == OptionsScreen.class) {
            Screen parent = ((OptionsScreen) screen).getLastScreen();
            ((Gui) (Object) this).setScreen(new AtlasOptionsScreen(parent, this.minecraft.options));
            ci.cancel();
            return;
        }
        if (cls == net.minecraft.client.gui.screens.options.LanguageSelectScreen.class) {
            Screen parent = atlasmenu$extractLastScreen(screen, ((Gui) (Object) this).screen());
            ((Gui) (Object) this).setScreen(new atlasmenu.AtlasLanguageScreen(parent));
            ci.cancel();
            return;
        }
        if (cls == VideoSettingsScreen.class && AtlasTheme.hasSodiumVideoScreen()) {
            Screen parent = atlasmenu$extractLastScreen(screen, ((Gui) (Object) this).screen());
            Screen sodium = AtlasTheme.tryCreateSodiumVideoScreen(parent);
            if (sodium != null) {
                ((Gui) (Object) this).setScreen(sodium);
                ci.cancel();
            }
        }
    }

    @Unique
    private static Screen atlasmenu$extractLastScreen(Screen videoScreen, Screen fallback) {
        Class<?> c = videoScreen.getClass();
        while (c != null && c != Object.class) {
            try {
                Field f = c.getDeclaredField("lastScreen");
                if (Screen.class.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    Object val = f.get(videoScreen);
                    if (val instanceof Screen s) {
                        return s;
                    }
                    return null;
                }
            } catch (NoSuchFieldException ignored) {
                // Keep walking superclass hierarchy
            } catch (Throwable ignored) {
                break;
            }
            c = c.getSuperclass();
        }
        return fallback;
    }
}
