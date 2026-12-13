package dev.tatutoriku.flashbackuistudio.mixin;

import com.moulberry.flashback.editor.ui.windows.TimelineWindow;
import com.moulberry.flashback.playback.ReplayServer;
import com.moulberry.flashback.editor.SelectedKeyframes;
import com.moulberry.flashback.state.EditorState;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Reaches the timeline's private helpers for the transport bar and scene tabs. */
@Mixin(value = TimelineWindow.class, remap = false)
public interface TimelineWindowAccessor {
    @Invoker("togglePaused")
    static void flashbackUiStudio$togglePaused(ReplayServer replayServer) {
        throw new AssertionError();
    }

    @Invoker("upgradeToSceneWrite")
    static void flashbackUiStudio$upgradeToSceneWrite() {
        throw new AssertionError();
    }

    @Accessor("editorSceneStamp")
    static long flashbackUiStudio$sceneStamp() {
        throw new AssertionError();
    }

    @Accessor("editingKeyframeTrack")
    static void flashbackUiStudio$setEditingKeyframeTrack(int track) {
        throw new AssertionError();
    }

    @Accessor("editingKeyframeTick")
    static void flashbackUiStudio$setEditingKeyframeTick(int tick) {
        throw new AssertionError();
    }

    @Accessor("selectedKeyframesList")
    static List<SelectedKeyframes> flashbackUiStudio$selectedKeyframes() {
        throw new AssertionError();
    }

    @Accessor("editorState")
    static EditorState flashbackUiStudio$editorState() {
        throw new AssertionError();
    }
}
