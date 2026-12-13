package dev.tatutoriku.flashbackuistudio.chrome;

import com.moulberry.flashback.editor.ui.ReplayUI;
import dev.tatutoriku.flashbackuistudio.theme.ThemeManager;
import dev.tatutoriku.flashbackuistudio.theme.UiTheme;
import imgui.moulberry90.ImGui;
import imgui.moulberry90.ImGuiViewport;
import imgui.moulberry90.flag.ImGuiCol;
import imgui.moulberry90.flag.ImGuiStyleVar;
import imgui.moulberry90.flag.ImGuiWindowFlags;

/**
 * The toolbar, status bar and icon strip around Flashback's dock space. Dear ImGui's
 * viewport side bars are not exposed by the binding, so this draws plain undecorated
 * windows along the edges of the main viewport's work area and then shrinks that area
 * before Flashback lays out its dock space in it. ImGui recomputes the work area every
 * frame, so nothing accumulates.
 */
public final class ChromeLayer {
    private static final int BAR_FLAGS = ImGuiWindowFlags.NoDecoration | ImGuiWindowFlags.NoMove
            | ImGuiWindowFlags.NoSavedSettings | ImGuiWindowFlags.NoDocking | ImGuiWindowFlags.NoBringToFrontOnFocus
            | ImGuiWindowFlags.NoNav | ImGuiWindowFlags.NoFocusOnAppearing | ImGuiWindowFlags.NoScrollWithMouse;

    private interface Painter {
        void paint(float x, float y, float width, float height);
    }

    /** Called just before Flashback sets up its dock space ({@code setNextWindowBgAlpha} + {@code dockSpaceOverViewport}). */
    public static void beforeDockSpace() {
        UiTheme theme = ThemeManager.activeTheme();
        float k = ReplayUI.getUiScale();
        float top = EditorChrome.toolbarHeight(theme, k);
        float bottom = EditorChrome.statusbarHeight(theme, k);
        float side = EditorChrome.sideIconsWidth(theme, k);
        if (top <= 0.0f && bottom <= 0.0f && side <= 0.0f) {
            return;
        }
        ImGuiViewport viewport = ImGui.getMainViewport();
        float x = viewport.getWorkPosX();
        float y = viewport.getWorkPosY();
        float width = viewport.getWorkSizeX();
        float height = viewport.getWorkSizeY();
        if (width < 200.0f || height < top + bottom + 100.0f) {
            return;
        }
        FlashbackChromeHost host = FlashbackChromeHost.INSTANCE;
        boolean left = EditorChrome.sideIconsLeft(theme);
        int viewportId = viewport.getID();

        if (top > 0.0f) {
            bar("###FlashbackUiStudioToolbar", viewportId, x, y, width, top,
                    (bx, by, bw, bh) -> EditorChrome.toolbar(theme, host, bx, by, bw, bh, k));
        }
        if (bottom > 0.0f) {
            bar("###FlashbackUiStudioStatusbar", viewportId, x, y + height - bottom, width, bottom,
                    (bx, by, bw, bh) -> EditorChrome.statusbar(theme, host, bx, by, bw, bh, k));
        }
        if (side > 0.0f) {
            bar("###FlashbackUiStudioSideIcons", viewportId, left ? x : x + width - side, y + top, side,
                    height - top - bottom, (bx, by, bw, bh) -> EditorChrome.sideIcons(theme, host, bx, by, bw, bh, k));
        }

        viewport.setWorkPos(x + (left ? side : 0.0f), y + top);
        viewport.setWorkSize(width - side, height - top - bottom);
    }

    private static void bar(String name, int viewportId, float x, float y, float width, float height, Painter painter) {
        ImGui.setNextWindowPos(x, y);
        ImGui.setNextWindowSize(width, height);
        ImGui.setNextWindowViewport(viewportId);
        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, 0.0f, 0.0f);
        ImGui.pushStyleVar(ImGuiStyleVar.WindowBorderSize, 0.0f);
        ImGui.pushStyleVar(ImGuiStyleVar.WindowRounding, 0.0f);
        ImGui.pushStyleVar(ImGuiStyleVar.WindowMinSize, 1.0f, 1.0f);
        ImGui.pushStyleColor(ImGuiCol.WindowBg, 0);
        boolean open = ImGui.begin(name, BAR_FLAGS);
        ImGui.popStyleColor();
        ImGui.popStyleVar(4);
        if (open) {
            painter.paint(x, y, width, height);
        }
        ImGui.end();
    }

    private ChromeLayer() {
    }
}
