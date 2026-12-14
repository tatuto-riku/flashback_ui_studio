package dev.tatutoriku.flashbackuistudio.chrome;

import java.util.List;

/**
 * What the extra editor chrome (toolbar, status bar, side icons, transport bar, scene
 * tabs) reads and drives. The real editor backs it with Flashback's state; the studio
 * preview backs it with a small fake replay so both draw through the same code.
 */
public interface ChromeHost {
    List<String> scenes();

    int sceneIndex();

    void selectScene(int index);

    void addScene();

    void renameScene(int index, String name);

    /** Flashback only deletes a scene that has no tracks, and never the last one. */
    boolean canDeleteScene(int index);

    void deleteScene(int index);

    int tick();

    int totalTicks();

    boolean paused();

    /** Replay ticks per second; 20 is normal speed. */
    float tickRate();

    void setTickRate(float tickRate);

    void togglePaused();

    void skipBackward();

    void skipForward();

    String replayName();

    /** 0 keeps the window's aspect ratio; 1.. are Flashback's fixed ratios in order. */
    int aspectIndex();

    void setAspectIndex(int index);

    int sizingIndex();

    void setSizingIndex(int index);

    /** Whether a toggle item (a guide, camera path or tool window) is on. */
    boolean isOn(String item);

    void toggle(String item);

    /** Runs a one-shot item: export, screenshot, preferences, hide_ui. */
    void run(String item);
}
