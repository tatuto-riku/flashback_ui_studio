package dev.tatutoriku.flashbackuistudio.mixin;

import com.moulberry.flashback.editor.ui.ReplayUIDefaults;
import dev.tatutoriku.flashbackuistudio.theme.FlashbackDefaults;
import dev.tatutoriku.flashbackuistudio.theme.FlashbackStyleBridge;
import imgui.moulberry90.ImGuiStyle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ReplayUIDefaults.class, remap = false)
public abstract class ReplayUIDefaultsMixin {
    @Inject(method = "applyStyle", at = @At("TAIL"))
    private static void flashbackUiStudio$applySavedTheme(ImGuiStyle style, CallbackInfo ci) {
        // Remember Flashback's stock style first: theme properties that are left out keep it.
        FlashbackDefaults.capture(style);
        FlashbackStyleBridge.invalidate();
        FlashbackStyleBridge.apply(style);
    }
}

