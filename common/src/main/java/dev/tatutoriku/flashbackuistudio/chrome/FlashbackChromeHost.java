package dev.tatutoriku.flashbackuistudio.chrome;

import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.combo_options.AspectRatio;
import com.moulberry.flashback.combo_options.Sizing;
import com.moulberry.flashback.configuration.FlashbackConfigV1;
import com.moulberry.flashback.editor.ui.windows.ExportScreenshotWindow;
import com.moulberry.flashback.editor.ui.windows.PreferencesWindow;
import com.moulberry.flashback.editor.ui.windows.StartExportWindow;
import com.moulberry.flashback.editor.ui.windows.TimelineWindow;
import com.moulberry.flashback.playback.ReplayServer;
import com.moulberry.flashback.state.EditorScene;
import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.EditorStateManager;
import com.moulberry.flashback.visuals.ReplayVisuals;
import dev.tatutoriku.flashbackuistudio.mixin.TimelineWindowAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;

import java.util.ArrayList;
import java.util.List;

/**
 * Backs the chrome with the open replay. Scene changes are queued and applied inside
 * the timeline, which already holds Flashback's scene lock, so nothing here has to take
 * the (non-reentrant) write lock itself.
 */
public final class FlashbackChromeHost implements ChromeHost {
    public static final FlashbackChromeHost INSTANCE = new FlashbackChromeHost();

    /** The Visuals window has no close button in Flashback; the side strip can hide it. */
    private static boolean visualsHidden;

    private int pendingScene = -1;
    private boolean pendingAddScene;
    private int pendingRename = -1;
    private String pendingRenameTo;
    private int pendingDelete = -1;
    private long borrowedStamp;

    public static boolean visualsHidden() {
        return visualsHidden;
    }

    /** While drawing inside the timeline, read scenes with the stamp it already holds. */
    public void borrowStamp(long stamp) {
        borrowedStamp = stamp;
    }

    public void releaseStamp() {
        borrowedStamp = 0L;
    }

    /** Applies queued scene changes; call from inside the timeline (scene lock held). */
    public void applyPending() {
        if (pendingScene < 0 && !pendingAddScene && pendingRename < 0 && pendingDelete < 0) {
            return;
        }
        EditorState state = TimelineWindowAccessor.flashbackUiStudio$editorState();
        if (state == null) {
            clearPending();
            return;
        }
        // Selected / edited keyframes belong to the current scene; Flashback's own scene
        // combo drops them by closing the keyframe popup, so do the same before switching.
        if (pendingScene >= 0 || pendingAddScene || pendingDelete >= 0) {
            TimelineWindowAccessor.flashbackUiStudio$selectedKeyframes().clear();
            TimelineWindowAccessor.flashbackUiStudio$setEditingKeyframeTrack(-1);
            TimelineWindowAccessor.flashbackUiStudio$setEditingKeyframeTick(-1);
        }
        TimelineWindowAccessor.flashbackUiStudio$upgradeToSceneWrite();
        long stamp = TimelineWindowAccessor.flashbackUiStudio$sceneStamp();
        List<EditorScene> scenes = state.getScenes(stamp);
        if (pendingRename >= 0 && pendingRename < scenes.size()) {
            scenes.get(pendingRename).name = pendingRenameTo;
            state.markDirty();
        }
        if (pendingDelete >= 0 && pendingDelete < scenes.size() && scenes.size() > 1
                && scenes.get(pendingDelete).keyframeTracks.isEmpty()) {
            int current = state.getSceneIndex();
            scenes.remove(pendingDelete);
            state.setSceneIndex(SceneIndexPolicy.afterDelete(current, pendingDelete, scenes.size()), stamp);
            state.markDirty();
        }
        if (pendingAddScene) {
            scenes.add(new EditorScene(I18n.get("flashback.default_scene_name", scenes.size() + 1)));
            state.setSceneIndex(scenes.size() - 1, stamp);
            state.markDirty();
        } else if (SceneIndexPolicy.isValidSelection(pendingScene, scenes.size())) {
            state.setSceneIndex(pendingScene, stamp);
            state.markDirty();
        }
        clearPending();
    }

    private void clearPending() {
        pendingScene = -1;
        pendingAddScene = false;
        pendingRename = -1;
        pendingRenameTo = null;
        pendingDelete = -1;
    }

    private static EditorState state() {
        return EditorStateManager.getCurrent();
    }

    private static ReplayServer server() {
        return Flashback.getReplayServer();
    }

    @Override
    public List<String> scenes() {
        EditorState state = state();
        if (state == null) {
            return List.of();
        }
        List<String> names = new ArrayList<>();
        if (borrowedStamp != 0L) {
            for (EditorScene scene : state.getScenes(borrowedStamp)) {
                names.add(scene.name);
            }
            return names;
        }
        long stamp = state.acquireRead();
        try {
            for (EditorScene scene : state.getScenes(stamp)) {
                names.add(scene.name);
            }
        } finally {
            state.release(stamp);
        }
        return names;
    }

    @Override
    public int sceneIndex() {
        EditorState state = state();
        return state == null ? -1 : state.getSceneIndex();
    }

    @Override
    public void selectScene(int index) {
        pendingScene = index;
    }

    @Override
    public void addScene() {
        pendingAddScene = true;
    }

    @Override
    public void renameScene(int index, String name) {
        pendingRename = index;
        pendingRenameTo = name;
    }

    @Override
    public boolean canDeleteScene(int index) {
        EditorState state = state();
        if (state == null) {
            return false;
        }
        long stamp = borrowedStamp != 0L ? borrowedStamp : state.acquireRead();
        try {
            List<EditorScene> scenes = state.getScenes(stamp);
            return scenes.size() > 1 && index >= 0 && index < scenes.size()
                    && scenes.get(index).keyframeTracks.isEmpty();
        } finally {
            if (borrowedStamp == 0L) {
                state.release(stamp);
            }
        }
    }

    @Override
    public void deleteScene(int index) {
        pendingDelete = index;
    }

    @Override
    public int tick() {
        ReplayServer server = server();
        return server == null ? 0 : TimelineWindow.getCursorTick();
    }

    @Override
    public int totalTicks() {
        ReplayServer server = server();
        return server == null ? 0 : server.getTotalReplayTicks();
    }

    @Override
    public boolean paused() {
        ReplayServer server = server();
        return server == null || server.replayPaused;
    }

    @Override
    public float tickRate() {
        ReplayServer server = server();
        return server == null ? 20.0f : server.getDesiredTickRate(true);
    }

    @Override
    public void setTickRate(float tickRate) {
        ReplayServer server = server();
        if (server != null) {
            server.setDesiredTickRate(tickRate, true);
        }
    }

    @Override
    public void togglePaused() {
        ReplayServer server = server();
        if (server != null) {
            TimelineWindowAccessor.flashbackUiStudio$togglePaused(server);
        }
    }

    @Override
    public void skipBackward() {
        ReplayServer server = server();
        if (server != null) {
            Integer marker = server.getMetadata().replayMarkers.floorKey(TimelineWindow.getCursorTick() - 1);
            server.goToReplayTick(marker == null ? 0 : marker);
        }
    }

    @Override
    public void skipForward() {
        ReplayServer server = server();
        if (server != null) {
            Integer marker = server.getMetadata().replayMarkers.ceilingKey(TimelineWindow.getCursorTick() + 1);
            server.goToReplayTick(marker == null ? server.getTotalReplayTicks() : marker);
        }
    }

    @Override
    public String replayName() {
        ReplayServer server = server();
        return server == null ? "" : server.getMetadata().name;
    }

    @Override
    public int aspectIndex() {
        EditorState state = state();
        if (state == null || state.replayVisuals.sizing != Sizing.CHANGE_ASPECT_RATIO) {
            return 0;
        }
        return state.replayVisuals.changeAspectRatio.ordinal() + 1;
    }

    @Override
    public void setAspectIndex(int index) {
        EditorState state = state();
        if (state == null) {
            return;
        }
        ReplayVisuals visuals = state.replayVisuals;
        if (index <= 0) {
            visuals.sizing = Sizing.KEEP_ASPECT_RATIO;
        } else {
            AspectRatio[] ratios = AspectRatio.values();
            visuals.sizing = Sizing.CHANGE_ASPECT_RATIO;
            visuals.changeAspectRatio = ratios[Math.min(ratios.length, index) - 1];
        }
        state.markDirty();
    }

    @Override
    public int sizingIndex() {
        EditorState state = state();
        return state == null ? 0 : state.replayVisuals.sizing.ordinal();
    }

    @Override
    public void setSizingIndex(int index) {
        EditorState state = state();
        if (state != null) {
            Sizing[] values = Sizing.values();
            state.replayVisuals.sizing = values[Math.max(0, Math.min(values.length - 1, index))];
            state.markDirty();
        }
    }

    @Override
    public boolean isOn(String item) {
        EditorState state = state();
        return switch (item) {
            case "rule_of_thirds" -> state != null && state.replayVisuals.ruleOfThirdsGuide;
            case "center_guide" -> state != null && state.replayVisuals.centerGuide;
            case "camera_path" -> state != null && state.replayVisuals.cameraPath;
            case "visuals" -> !visualsHidden;
            case "player_list", "movement", "render_filter" ->
                    Flashback.getConfig().internal.openedWindows.contains(item);
            default -> false;
        };
    }

    @Override
    public void toggle(String item) {
        EditorState state = state();
        switch (item) {
            case "rule_of_thirds", "center_guide", "camera_path" -> {
                if (state == null) {
                    return;
                }
                ReplayVisuals visuals = state.replayVisuals;
                if (item.equals("rule_of_thirds")) {
                    visuals.ruleOfThirdsGuide = !visuals.ruleOfThirdsGuide;
                } else if (item.equals("center_guide")) {
                    visuals.centerGuide = !visuals.centerGuide;
                } else {
                    visuals.cameraPath = !visuals.cameraPath;
                }
                state.markDirty();
            }
            case "visuals" -> visualsHidden = !visualsHidden;
            case "player_list", "movement", "render_filter" -> {
                FlashbackConfigV1 config = Flashback.getConfig();
                if (!config.internal.openedWindows.remove(item)) {
                    config.internal.openedWindows.add(item);
                }
                config.delayedSaveToDefaultFolder();
            }
            default -> {
            }
        }
    }

    @Override
    public void run(String item) {
        switch (item) {
            case "export" -> StartExportWindow.open();
            case "screenshot" -> ExportScreenshotWindow.open();
            case "preferences" -> PreferencesWindow.open();
            case "hide_ui" -> Minecraft.getInstance().options.hideGui = true;
            default -> {
            }
        }
    }

    private FlashbackChromeHost() {
    }
}
