package dev.tatutoriku.flashbackuistudio.mixin;

import com.moulberry.flashback.editor.ui.ReplayUI;
import dev.tatutoriku.flashbackuistudio.theme.FlashbackStyleBridge;
import imgui.moulberry90.ImGui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ReplayUI.class, remap = false)
public abstract class ReplayUILiveStyleMixin {
    @Inject(method = "drawOverlayInternal", at = @At("HEAD"))
    private static void flashbackUiStudio$refreshTheme(CallbackInfo ci) {
        FlashbackStyleBridge.apply(ImGui.getStyle());
    }
}

