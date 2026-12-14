package dev.tatutoriku.flashbackuistudio.mixin;

import com.moulberry.flashback.editor.ui.CustomImGuiImplGl3;
import com.moulberry.flashback.editor.ui.ImGuiHelper;
import com.moulberry.flashback.editor.ui.ReplayUI;
import dev.tatutoriku.flashbackuistudio.screen.ThemeStudioImGui;
import dev.tatutoriku.flashbackuistudio.screen.ThemeStudioScreen;
import imgui.moulberry90.ImDrawData;
import imgui.moulberry90.ImGui;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ReplayUI.class, remap = false)
public abstract class ReplayUIStudioFrameMixin {
    @Shadow
    @Final
    private static CustomImGuiImplGl3 imguiGl3;

    @Shadow
    private static void transitionActiveState(boolean active) {
        throw new AssertionError();
    }

    @Inject(method = "drawOverlayInternal", at = @At("HEAD"), cancellable = true)
    private static void flashbackUiStudio$drawStudioFrame(CallbackInfo ci) {
        if (!(Minecraft.getInstance().screen instanceof ThemeStudioScreen studio)) {
            return;
        }

        ReplayUI.imguiGlfw.updateReleaseAllKeys(false);
        ReplayUI.imguiGlfw.newFrame();
        imguiGl3.newFrame();
        ImGui.newFrame();

        ThemeStudioImGui.render(studio);

        ImGui.render();
        ImGuiHelper.endFrame();
        long context = GLFW.glfwGetCurrentContext();
        ImGui.updatePlatformWindows();
        ImGui.renderPlatformWindowsDefault();
        GLFW.glfwMakeContextCurrent(context);
        ImDrawData drawData = ImGui.getDrawData();
        if (drawData != null) {
            imguiGl3.renderDrawData(drawData);
        }
        transitionActiveState(true);
        ci.cancel();
    }
}
