package dev.tatutoriku.flashbackuistudio.mixin;

import com.moulberry.flashback.editor.ui.windows.VisualsWindow;
import dev.tatutoriku.flashbackuistudio.chrome.FlashbackChromeHost;
import dev.tatutoriku.flashbackuistudio.theme.DockLayout;
import dev.tatutoriku.flashbackuistudio.theme.ThemeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = VisualsWindow.class, remap = false)
public abstract class VisualsWindowLayoutMixin {
    /** The side icon strip can hide the Visuals window, which Flashback always shows. */
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private static void flashbackUiStudio$hide(CallbackInfo ci) {
        if (FlashbackChromeHost.visualsHidden()
                && ThemeManager.activeTheme().list("side_icons.items").contains("visuals")) {
            ci.cancel();
        }
    }

    @Inject(method = "render", at = @At(value = "INVOKE",
            target = "Limgui/moulberry90/ImGui;begin(Ljava/lang/String;)Z", shift = At.Shift.AFTER))
    private static void flashbackUiStudio$layout(CallbackInfo ci) {
        DockLayout.afterBegin(false);
    }
}
