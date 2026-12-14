package dev.tatutoriku.flashbackuistudio.screen;

import com.moulberry.flashback.editor.ui.ReplayUI;
import it.unimi.dsi.fastutil.ints.IntArraySet;
import it.unimi.dsi.fastutil.ints.IntSet;

/**
 * Keys the studio passed down to Dear ImGui. When the studio closes, the matching
 * key-up usually goes to Minecraft instead (e.g. the Escape that closed it), which
 * left ImGui believing the key was still held: a stuck Escape then repeated as
 * "cancel" in the replay editor and closed Flashback's keyframe popup immediately.
 */
public final class StudioKeyState {
    private static final IntSet DOWN = new IntArraySet();

    public static void track(int imGuiKey, boolean pressed) {
        if (pressed) {
            DOWN.add(imGuiKey);
        } else {
            DOWN.remove(imGuiKey);
        }
    }

    /**
     * Drops the studio's pending input and releases every key, so the replay editor
     * starts with a clean keyboard (no stale Escape press or held key).
     */
    public static void releaseAll() {
        var io = ReplayUI.getIO();
        io.clearEventsQueue();
        io.clearInputKeys();
        DOWN.clear();
    }

    private StudioKeyState() {
    }
}
