package dev.tatutoriku.flashbackuistudio.dev.mixin;

import com.moulberry.flashback.editor.ui.CustomImGuiImplGlfw;
import com.moulberry.flashback.editor.ui.ReplayUI;
import dev.tatutoriku.flashbackuistudio.dev.DevHarness;
import imgui.moulberry90.ImGuiIO;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CustomImGuiImplGlfw.class, remap = false)
public abstract class HarnessInputMixin {
    @Inject(method = "updateMousePosAndButtons", at = @At("RETURN"))
    private void flashbackUiStudio$harnessMouse(CallbackInfo ci) {
        if (!DevHarness.mouseOverride) {
            return;
        }
        ImGuiIO io = ReplayUI.getIO();
        io.setMousePos(DevHarness.mouseX, DevHarness.mouseY);
        if (!DevHarness.overrideButtons) {
            return;
        }
        io.setMouseDown(0, DevHarness.leftDown);
        boolean once = DevHarness.rightClickOnce;
        DevHarness.rightClickOnce = false;
        io.setMouseDown(1, DevHarness.rightDown || once);
    }
}
