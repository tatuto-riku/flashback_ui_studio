package dev.tatutoriku.flashbackuistudio.dev.mixin;

import com.moulberry.flashback.editor.SelectedKeyframes;
import com.moulberry.flashback.editor.ui.ReplayUI;
import com.moulberry.flashback.editor.ui.windows.TimelineWindow;
import com.moulberry.flashback.state.EditorScene;
import com.moulberry.flashback.state.KeyframeTrack;
import dev.tatutoriku.flashbackuistudio.dev.DevHarness;
import imgui.moulberry90.ImGui;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(value = TimelineWindow.class, remap = false)
public abstract class HarnessTimelineMixin {
    @Shadow private static EditorScene editorScene;
    @Shadow private static int editingKeyframeTrack;
    @Shadow private static int editingKeyframeTick;
    @Shadow @Final private static List<SelectedKeyframes> selectedKeyframesList;

    @Shadow
    private static int replayTickToTimelineX(int tick) {
        throw new AssertionError();
    }

    @Inject(method = "renderKeyframes", at = @At("HEAD"))
    private static void flashbackUiStudio$harnessTarget(float x, float y, float mouseX, int minTicks,
                                                        float availableTicks, int totalTicks, CallbackInfo ci) {
        if (!DevHarness.wantTarget || editorScene == null || editorScene.keyframeTracks.isEmpty()) {
            return;
        }
        KeyframeTrack track = editorScene.keyframeTracks.getFirst();
        Integer tick = track.keyframesByTick.ceilingKey(minTicks + 1);
        if (tick == null) {
            return;
        }
        float lineHeight = ImGui.getTextLineHeightWithSpacing() + ImGui.getStyle().getItemSpacingY();
        DevHarness.targetX = x + replayTickToTimelineX(tick);
        DevHarness.targetY = y + 2.0f + 0.5f * lineHeight;
        DevHarness.wantTarget = false;
    }

    @Inject(method = "renderInner", at = @At("HEAD"))
    private static void flashbackUiStudio$harnessFrame(CallbackInfo ci) {
        if (DevHarness.logFrames <= 0) {
            return;
        }
        DevHarness.logFrames--;
        DevHarness.log("frame " + ImGui.getFrameCount() + " popupOpen=" + ImGui.isPopupOpen("##KeyframePopup")
                + " anyPopup=" + ImGui.isPopupOpen("", 3072) + " mouseDown1=" + ImGui.isMouseDown(1)
                + " clicked1=" + ImGui.isMouseClicked(1) + " editing=" + editingKeyframeTrack + "/" + editingKeyframeTick
                + " selected=" + selectedKeyframesList.size() + " hovered=" + ImGui.isWindowHovered(32));
    }

    @Inject(method = "renderKeyframeOptionsPopup", at = @At("HEAD"))
    private static void flashbackUiStudio$harnessPopup(int totalTicks, CallbackInfo ci) {
        if (DevHarness.logFrames > 0) {
            DevHarness.log("  popup body: editing=" + editingKeyframeTrack + "/" + editingKeyframeTick
                    + " selected=" + selectedKeyframesList.size() + " wantText=" + ReplayUI.getIO().getWantTextInput());
        }
    }

    @Inject(method = "renderKeyframeOptionsPopup", at = @At(value = "INVOKE",
            target = "Limgui/moulberry90/ImGui;closeCurrentPopup()V"), require = 0)
    private static void flashbackUiStudio$harnessClose(int totalTicks, CallbackInfo ci) {
        if (DevHarness.logFrames > 0) {
            DevHarness.log("  closeCurrentPopup in renderKeyframeOptionsPopup", new Throwable());
        }
    }
}
