package dev.tatutoriku.flashbackuistudio.mixin;

import com.moulberry.flashback.editor.ui.CustomImGuiImplGlfw;
import com.moulberry.flashback.editor.ui.ReplayUI;
import dev.tatutoriku.flashbackuistudio.screen.StudioKeyState;
import dev.tatutoriku.flashbackuistudio.screen.ThemeStudioImGui;
import dev.tatutoriku.flashbackuistudio.screen.ThemeStudioScreen;
import imgui.moulberry90.ImGuiIO;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CustomImGuiImplGlfw.class, remap = false)
public abstract class CustomImGuiImplGlfwMixin {
    @Shadow
    protected abstract int glfwKeyToImGuiKey(int glfwKey);

    @Shadow
    protected abstract void updateKeyModifiers(long windowId);

    @Inject(method = "keyCallback", at = @At("HEAD"), cancellable = true)
    private void flashbackUiStudio$routeKeysToImGui(
            long windowId, int key, int scancode, int action, int mods, CallbackInfo ci
    ) {
        if (!(Minecraft.getInstance().screen instanceof ThemeStudioScreen studio)) {
            return;
        }
        if (key < 32 || key > 348) {
            return;
        }

        ImGuiIO io = ReplayUI.getIO();
        updateKeyModifiers(windowId);

        // Flashback normally forwards special keys to Minecraft whenever a
        // Screen is open. Delete also fails to mutate InputTextMultiline on
        // some GLFW/ImGui combinations even after rerouting it. Apply it via
        // the editor callback so both a selection and the next character are
        // deleted using ImGui's own buffer positions.
        if (key == GLFW.GLFW_KEY_DELETE) {
            if (action == GLFW.GLFW_RELEASE && ThemeStudioImGui.isEditorActive()) {
                ci.cancel();
                return;
            }
            if (action != GLFW.GLFW_RELEASE && ThemeStudioImGui.deleteFromEditor()) {
                ci.cancel();
                return;
            }
        }

        int imGuiKey = glfwKeyToImGuiKey(key);
        boolean pressed = action != 0;
        io.addKeyEvent(imGuiKey, pressed);
        io.setKeyEventNativeData(imGuiKey, key, scancode);
        StudioKeyState.track(imGuiKey, pressed);

        if (key == 256 && action == 1 && !io.getWantTextInput() && !ThemeStudioImGui.consumeEscape()) {
            studio.closeToParent();
        }
        ci.cancel();
    }
}
