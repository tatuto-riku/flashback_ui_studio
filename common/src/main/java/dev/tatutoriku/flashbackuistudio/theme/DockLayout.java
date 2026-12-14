package dev.tatutoriku.flashbackuistudio.theme;

import com.moulberry.flashback.editor.ui.ReplayUI;
import imgui.moulberry90.ImGui;
import imgui.moulberry90.internal.ImGuiDockNode;

/**
 * Applies the theme's {@code layout} block to Flashback's dock layout: the timeline's
 * height, the sidebar's width (once, whenever a theme is applied, so the user can still
 * drag the splitters afterwards) and hiding the tab bars of docked windows.
 */
public final class DockLayout {
    private static final int NO_TAB_BAR = 1 << 12;
    private static final int AXIS_X = 0;
    private static final int AXIS_Y = 1;

    private static int timelineGeneration = -1;
    private static int sidebarGeneration = -1;
    private static boolean timelineTabBarHidden;
    private static boolean sidebarTabBarHidden;

    /** Called right after Flashback's {@code ImGui.begin} of the Timeline or Visuals window. */
    public static void afterBegin(boolean timeline) {
        if (!ImGui.isWindowDocked()) {
            return;
        }
        ImGuiDockNode node = imgui.moulberry90.internal.ImGui.dockBuilderGetNode(ImGui.getWindowDockID());
        if (!valid(node)) {
            return;
        }
        UiTheme theme = ThemeManager.activeTheme();

        boolean hide = theme.flag("layout.hide_tab_bars");
        boolean hiddenByUs = timeline ? timelineTabBarHidden : sidebarTabBarHidden;
        if (hide) {
            node.addLocalFlags(NO_TAB_BAR);
        } else if (hiddenByUs) {
            node.removeLocalFlags(NO_TAB_BAR);
        }
        if (timeline) {
            timelineTabBarHidden = hide;
        } else {
            sidebarTabBarHidden = hide;
        }

        int generation = ThemeManager.layoutGeneration();
        if ((timeline ? timelineGeneration : sidebarGeneration) == generation) {
            return;
        }
        if (timeline) {
            timelineGeneration = generation;
        } else {
            sidebarGeneration = generation;
        }
        Float size = theme.number(timeline ? "layout.timeline_height" : "layout.sidebar_width");
        if (size != null) {
            resize(node, timeline ? AXIS_Y : AXIS_X, size * ReplayUI.getUiScale());
        }
    }

    private static void resize(ImGuiDockNode node, int axis, float size) {
        ImGuiDockNode child = node;
        ImGuiDockNode parent = child.getParentNode();
        while (valid(parent) && parent.getSplitAxis() != axis) {
            child = parent;
            parent = parent.getParentNode();
        }
        if (!valid(parent)) {
            return;
        }
        ImGuiDockNode first = parent.getChildNodeFirst();
        ImGuiDockNode second = parent.getChildNodeSecond();
        if (!valid(first) || !valid(second)) {
            return;
        }
        ImGuiDockNode sibling = first.ptr == child.ptr ? second : first;
        float total = axis == AXIS_X ? parent.getSizeX() : parent.getSizeY();
        if (total < 120.0f) {
            return;
        }
        float clamped = Math.max(60.0f, Math.min(total - 60.0f, size));
        if (axis == AXIS_X) {
            child.setSize(clamped, child.getSizeY());
            child.setSizeRef(clamped, child.getSizeRefY());
            sibling.setSize(total - clamped, sibling.getSizeY());
            sibling.setSizeRef(total - clamped, sibling.getSizeRefY());
        } else {
            child.setSize(child.getSizeX(), clamped);
            child.setSizeRef(child.getSizeRefX(), clamped);
            sibling.setSize(sibling.getSizeX(), total - clamped);
            sibling.setSizeRef(sibling.getSizeRefX(), total - clamped);
        }
        sibling.setWantLockSizeOnce(false);
        child.setWantLockSizeOnce(true);
    }

    private static boolean valid(ImGuiDockNode node) {
        return node != null && node.ptr != 0;
    }

    private DockLayout() {
    }
}
