package dev.tatutoriku.flashbackuistudio.dev;

import com.moulberry.flashback.editor.ui.ReplayUI;
import dev.tatutoriku.flashbackuistudio.FlashbackUiStudioClient;
import dev.tatutoriku.flashbackuistudio.chrome.EditorChrome;
import dev.tatutoriku.flashbackuistudio.chrome.FlashbackChromeHost;
import dev.tatutoriku.flashbackuistudio.theme.TemplateLibrary;
import dev.tatutoriku.flashbackuistudio.theme.ThemeManager;
import dev.tatutoriku.flashbackuistudio.theme.ThemeTemplate;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Development-only test driver, enabled with {@code -Dflashbackuistudio.harness=true}
 * (the {@code runHarness} Gradle task). It opens the first replay in the run folder,
 * applies a theme, takes screenshots and right-clicks a keyframe, logging what the
 * keyframe popup does. Its mixins are not applied unless the property is set.
 */
public final class DevHarness {
    public static final boolean ENABLED = Boolean.getBoolean("flashbackuistudio.harness");

    // Mouse override read by the CustomImGuiImplGlfw harness mixin.
    public static volatile boolean mouseOverride;
    public static volatile float mouseX;
    public static volatile float mouseY;
    public static volatile boolean rightDown;
    public static volatile boolean leftDown;
    /** Presses the right button for exactly one ImGui frame, like a quick real click. */
    public static volatile boolean rightClickOnce;
    /** When false only the position is overridden and buttons come from the GLFW callbacks. */
    public static volatile boolean overrideButtons;

    // Target computed inside the timeline renderer.
    public static volatile boolean wantTarget;
    public static volatile float targetX = Float.NaN;
    public static volatile float targetY = Float.NaN;

    public static volatile String pendingScreenshot;
    public static volatile int logFrames;

    private static final List<Step> STEPS = new ArrayList<>();
    private static int ticks;
    private static int stepIndex;
    private static int stepTicks;
    private static Path corruptedStatePath;
    private static String originalStateSource;

    public static void init() {
        if (!ENABLED) {
            return;
        }
        String[] themes = System.getProperty("flashbackuistudio.harness.themes", "builtin:pro_editor").split(",");
        if (Boolean.getBoolean("flashbackuistudio.harness.studioFirst")) {
            STEPS.add(new Step("open studio", 0, () -> Minecraft.getInstance().screen instanceof TitleScreen && ticks > 40,
                    () -> FlashbackUiStudioClient.openStudio(Minecraft.getInstance())));
            STEPS.add(new Step("shot studio", 20, () -> true, () -> pendingScreenshot = "studio_templates"));
            STEPS.add(new Step("escape press", 20, () -> true, () -> ReplayUI.imguiGlfw.keyCallback(
                    Minecraft.getInstance().getWindow().getWindow(), 256, 1, 1, 0)));
            STEPS.add(new Step("escape release", 2, () -> true, () -> ReplayUI.imguiGlfw.keyCallback(
                    Minecraft.getInstance().getWindow().getWindow(), 256, 1, 0, 0)));
            STEPS.add(new Step("back on title", 10, () -> true,
                    () -> log("screen after studio: " + Minecraft.getInstance().screen)));
        }
        STEPS.add(new Step("open replay", 0, () -> Minecraft.getInstance().screen instanceof TitleScreen && ticks > 40,
                DevHarness::openReplay));
        STEPS.add(new Step("wait for editor", 0, ReplayUI::isActive, () -> { }));
        STEPS.add(new Step("settle", 160, () -> true, () -> { }));
        if (Boolean.getBoolean("flashbackuistudio.harness.sceneRepair")) {
            STEPS.add(new Step("verify repaired scene index", 0, () -> true, () -> {
                int index = FlashbackChromeHost.INSTANCE.sceneIndex();
                int count = FlashbackChromeHost.INSTANCE.scenes().size();
                requireValidScene("after loading corrupted state", index, count);
                restoreCorruptedStateFile();
                log("scene index repair test passed: index=" + index + ", count=" + count);
            }));
        }
        if (Boolean.getBoolean("flashbackuistudio.harness.sceneDelete")) {
            STEPS.add(new Step("add deletion test scene", 0, () -> true,
                    () -> FlashbackChromeHost.INSTANCE.addScene()));
            STEPS.add(new Step("verify added scene", 5, () -> true, () -> {
                int index = FlashbackChromeHost.INSTANCE.sceneIndex();
                int count = FlashbackChromeHost.INSTANCE.scenes().size();
                requireValidScene("after add", index, count);
                log("scene deletion test after add: index=" + index + ", count=" + count);
            }));
            STEPS.add(new Step("rename deletion test scene", 0, () -> true, () -> {
                int index = FlashbackChromeHost.INSTANCE.sceneIndex();
                FlashbackChromeHost.INSTANCE.renameScene(index, "Deletion regression test");
            }));
            STEPS.add(new Step("verify renamed scene", 5, () -> true, () -> {
                int index = FlashbackChromeHost.INSTANCE.sceneIndex();
                int count = FlashbackChromeHost.INSTANCE.scenes().size();
                requireValidScene("after rename", index, count);
                log("scene deletion test after rename: index=" + index + ", count=" + count);
            }));
            STEPS.add(new Step("delete current empty scene", 0, () -> true, () -> {
                int index = FlashbackChromeHost.INSTANCE.sceneIndex();
                if (!FlashbackChromeHost.INSTANCE.canDeleteScene(index)) {
                    throw new IllegalStateException("Harness scene is not deletable: " + index);
                }
                FlashbackChromeHost.INSTANCE.deleteScene(index);
            }));
            STEPS.add(new Step("verify deleted scene", 5, () -> true, () -> {
                int index = FlashbackChromeHost.INSTANCE.sceneIndex();
                int count = FlashbackChromeHost.INSTANCE.scenes().size();
                requireValidScene("after delete", index, count);
                log("scene deletion test passed: index=" + index + ", count=" + count);
            }));
        }
        if (!Boolean.getBoolean("flashbackuistudio.harness.sceneOnly")) {
            for (String theme : themes) {
            String name = theme.substring(theme.indexOf(':') + 1);
            STEPS.add(new Step("theme " + theme, 0, () -> true, () -> applyTheme(theme)));
            STEPS.add(new Step("shot " + name, 40, () -> true, () -> pendingScreenshot = name + "_1_editor"));
            STEPS.add(new Step("find keyframe", 5, () -> true, () -> wantTarget = true));
            STEPS.add(new Step("hover keyframe", 5, () -> !Float.isNaN(targetX), () -> {
                log("target " + targetX + "," + targetY);
                mouseX = targetX;
                mouseY = targetY;
                mouseOverride = true;
            }));
            STEPS.add(new Step("right press (glfw callback)", 3, () -> true, () -> {
                logFrames = 60;
                long handle = Minecraft.getInstance().getWindow().getWindow();
                ReplayUI.imguiGlfw.mouseButtonCallback(handle, 1, 1, 0);
            }));
            STEPS.add(new Step("right release (glfw callback)", 1, () -> true, () -> {
                long handle = Minecraft.getInstance().getWindow().getWindow();
                ReplayUI.imguiGlfw.mouseButtonCallback(handle, 1, 0, 0);
            }));
            STEPS.add(new Step("move onto popup", 2, () -> true, () -> {
                mouseX = targetX + 40;
                mouseY = targetY + 30;
            }));
            STEPS.add(new Step("shot popup", 4, () -> true, () -> pendingScreenshot = name + "_2_popup"));
            STEPS.add(new Step("shot popup later", 30, () -> true, () -> pendingScreenshot = name + "_3_popup_later"));
            STEPS.add(new Step("release mouse", 10, () -> true, () -> {
                mouseOverride = false;
                targetX = Float.NaN;
            }));
            if (Boolean.getBoolean("flashbackuistudio.harness.extras")) {
                for (int scene = 0; scene < 6; scene++) {
                    STEPS.add(new Step("add scene", 3, () -> true, () -> FlashbackChromeHost.INSTANCE.addScene()));
                }
                STEPS.add(new Step("shot scenes", 10, () -> true, () -> pendingScreenshot = name + "_4_scenes"));
                STEPS.add(new Step("hover scene tab", 2, () -> !Float.isNaN(EditorChrome.debugTabX), () -> {
                    mouseX = EditorChrome.debugTabX;
                    mouseY = EditorChrome.debugTabY;
                    mouseOverride = true;
                }));
                STEPS.add(new Step("right press tab", 3, () -> true, () -> ReplayUI.imguiGlfw.mouseButtonCallback(
                        Minecraft.getInstance().getWindow().getWindow(), 1, 1, 0)));
                STEPS.add(new Step("right release tab", 1, () -> true, () -> ReplayUI.imguiGlfw.mouseButtonCallback(
                        Minecraft.getInstance().getWindow().getWindow(), 1, 0, 0)));
                STEPS.add(new Step("shot scene menu", 6, () -> true, () -> pendingScreenshot = name + "_5_scene_menu"));
                STEPS.add(new Step("player list", 4, () -> true, () -> {
                    mouseOverride = false;
                    if (!FlashbackChromeHost.INSTANCE.isOn("player_list")) {
                        FlashbackChromeHost.INSTANCE.toggle("player_list");
                    }
                }));
                STEPS.add(new Step("shot player list", 10, () -> true, () -> pendingScreenshot = name + "_6_player_list"));
                STEPS.add(new Step("export window", 4, () -> true, () -> FlashbackChromeHost.INSTANCE.run("export")));
                STEPS.add(new Step("shot windows", 20, () -> true, () -> pendingScreenshot = name + "_7_export"));
            }
            }
        }
        if (Boolean.getBoolean("flashbackuistudio.harness.sceneOnly")) {
            STEPS.add(new Step("select first scene", 0, () -> true,
                    () -> FlashbackChromeHost.INSTANCE.selectScene(0)));
            STEPS.add(new Step("shot timeline", 10, () -> true,
                    () -> pendingScreenshot = "timeline_clipping"));
        }
        STEPS.add(new Step("done", 5, () -> true, () -> log("done")));
        // Quit, so finished runs do not leave game windows behind.
        STEPS.add(new Step("quit", 10, () -> true, () -> Minecraft.getInstance().stop()));
        ClientTickEvents.END_CLIENT_TICK.register(client -> tick());
        log("enabled, themes " + String.join(",", themes));
    }

    private static void tick() {
        ticks++;
        if (stepIndex >= STEPS.size()) {
            return;
        }
        Step step = STEPS.get(stepIndex);
        stepTicks++;
        if (stepTicks >= step.delayTicks && step.ready.getAsBoolean()) {
            log("step: " + step.name);
            step.action.run();
            stepIndex++;
            stepTicks = 0;
        }
    }

    private static void openReplay() {
        Path folder = FabricLoader.getInstance().getGameDir().resolve("flashback").resolve("replays");
        try (Stream<Path> files = Files.list(folder)) {
            Path replay = files.filter(path -> path.toString().endsWith(".zip")).findFirst().orElseThrow();
            if (Boolean.getBoolean("flashbackuistudio.harness.sceneRepair")) {
                corruptSavedSceneIndex();
            }
            log("opening " + replay);
            com.moulberry.flashback.Flashback.openReplayWorld(replay);
        } catch (IOException exception) {
            log("cannot list replays: " + exception);
        }
    }

    private static void applyTheme(String id) {
        TemplateLibrary.reload();
        ThemeTemplate template = TemplateLibrary.builtIns().stream().filter(t -> t.id().equals(id)).findFirst()
                .orElse(null);
        if (template == null) {
            log("unknown theme " + id);
            return;
        }
        try {
            ThemeManager.save(template.source());
        } catch (IOException exception) {
            log("cannot apply theme: " + exception);
        }
    }

    private static void requireValidScene(String step, int index, int count) {
        if (count < 1 || index < 0 || index >= count) {
            throw new IllegalStateException("Invalid scene state " + step + ": index=" + index + ", count=" + count);
        }
    }

    private static void corruptSavedSceneIndex() throws IOException {
        Path folder = FabricLoader.getInstance().getGameDir().resolve("flashback").resolve("editor_states");
        try (Stream<Path> files = Files.list(folder)) {
            corruptedStatePath = files.filter(path -> path.toString().endsWith(".json")).findFirst().orElseThrow();
        }
        originalStateSource = Files.readString(corruptedStatePath);
        String corrupted = originalStateSource.replaceFirst("\\\"sceneIndex\\\":-?\\d+", "\\\"sceneIndex\\\":-1");
        if (corrupted.equals(originalStateSource)) {
            throw new IOException("Could not find sceneIndex in " + corruptedStatePath);
        }
        Files.writeString(corruptedStatePath, corrupted);
        log("wrote invalid sceneIndex to harness state " + corruptedStatePath);
    }

    private static void restoreCorruptedStateFile() {
        if (corruptedStatePath == null || originalStateSource == null) {
            return;
        }
        try {
            Files.writeString(corruptedStatePath, originalStateSource);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not restore harness editor state", exception);
        } finally {
            corruptedStatePath = null;
            originalStateSource = null;
        }
    }

    public static void log(String message) {
        FlashbackUiStudioClient.LOGGER.info("[harness] {}", message);
    }

    public static void log(String message, Throwable throwable) {
        FlashbackUiStudioClient.LOGGER.info("[harness] {}", message, throwable);
    }

    private record Step(String name, int delayTicks, java.util.function.BooleanSupplier ready, Runnable action) {
    }

    private DevHarness() {
    }
}
