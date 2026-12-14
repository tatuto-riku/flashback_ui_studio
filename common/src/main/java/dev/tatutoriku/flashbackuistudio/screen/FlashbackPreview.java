package dev.tatutoriku.flashbackuistudio.screen;

import com.moulberry.flashback.editor.ui.ImGuiHelper;
import com.moulberry.flashback.editor.ui.ReplayUI;
import dev.tatutoriku.flashbackuistudio.chrome.ChromeHost;
import dev.tatutoriku.flashbackuistudio.chrome.EditorChrome;
import dev.tatutoriku.flashbackuistudio.theme.FlashbackDefaults;
import dev.tatutoriku.flashbackuistudio.theme.FlashbackStyleBridge;
import dev.tatutoriku.flashbackuistudio.theme.TimelineSkin;
import dev.tatutoriku.flashbackuistudio.theme.UiTheme;
import imgui.moulberry90.ImDrawList;
import imgui.moulberry90.ImGui;
import imgui.moulberry90.flag.ImGuiCol;
import imgui.moulberry90.flag.ImGuiStyleVar;
import imgui.moulberry90.flag.ImGuiWindowFlags;
import imgui.moulberry90.type.ImBoolean;
import net.minecraft.client.resources.language.I18n;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Renders a miniature of Flashback's replay editor (main menu bar, letterboxed game
 * frame, docked Visuals window and the timeline) with real Dear ImGui widgets, using
 * the theme that is currently being edited. Region sizes follow Flashback's default
 * dock layout and the theme's {@code layout} block.
 */
final class FlashbackPreview {
    private static final int PANEL_FLAGS = ImGuiWindowFlags.NoScrollbar | ImGuiWindowFlags.NoScrollWithMouse
            | ImGuiWindowFlags.NoSavedSettings;
    private static final int ROUND_TOP = 0x30;
    private static final int WHITE = 0xFFFFFFFF;

    private static final ImBoolean SHOW_CHAT = new ImBoolean(true);
    private static final ImBoolean SHOW_BOSS_BAR = new ImBoolean(true);
    private static final ImBoolean SHOW_TITLE = new ImBoolean(true);
    private static final ImBoolean SHOW_SCOREBOARD = new ImBoolean(true);
    private static final ImBoolean SHOW_ACTION_BAR = new ImBoolean(true);
    private static final ImBoolean RENDER_BLOCKS = new ImBoolean(true);
    private static final ImBoolean RENDER_ENTITIES = new ImBoolean(true);
    private static final ImBoolean RENDER_PLAYERS = new ImBoolean(true);
    private static final ImBoolean RENDER_PARTICLES = new ImBoolean(true);
    private static final ImBoolean RENDER_SKY = new ImBoolean(true);
    private static final ImBoolean RENDER_NAMETAGS = new ImBoolean(true);
    private static final ImBoolean OVERRIDE_FOG = new ImBoolean(false);
    private static final ImBoolean OVERRIDE_FOV = new ImBoolean(true);
    private static final ImBoolean RULE_OF_THIRDS = new ImBoolean(false);
    private static final ImBoolean CENTER_GUIDE = new ImBoolean(false);
    private static final float[] FOV = {70.0f};

    private static final int TOTAL_TICKS = 2400;
    private static float playheadTicks = 260.0f;
    private static boolean playing;
    private static float tickRate = 20.0f;
    private static final PreviewHost HOST = new PreviewHost();
    private static final float[] ASPECT_RATIOS = {16.0f / 9.0f, 9.0f / 16.0f, 2.4f, 1.0f, 4.0f / 3.0f, 1.5f};
    private static final int SKY = 0xFF78A7FF;

    /** UI scale of the miniature (1.0 = the size Flashback really uses). */
    private static float uiScale = 0.9f;
    /** Size of the preview frame relative to the space available, adjusted by dragging. */
    private static float frameWidthFraction = 1.0f;
    private static float frameHeightFraction = 1.0f;

    static float uiScale() {
        return uiScale;
    }

    static void setUiScale(float scale) {
        uiScale = Math.round(Math.max(0.6f, Math.min(1.3f, scale)) * 20.0f) / 20.0f;
    }

    static void resetFrame() {
        frameWidthFraction = 1.0f;
        frameHeightFraction = 1.0f;
    }

    static void render(UiTheme theme, float availableWidth, float availableHeight) {
        float handle = 10.0f;
        float maxWidth = availableWidth - handle;
        float maxHeight = availableHeight - handle;
        if (maxWidth < 120.0f || maxHeight < 90.0f) {
            return;
        }
        float screenWidth = Math.max(Math.min(240.0f, maxWidth), maxWidth * frameWidthFraction);
        float screenHeight = Math.max(Math.min(160.0f, maxHeight), maxHeight * frameHeightFraction);
        float scale = uiScale;

        float originX = ImGui.getCursorScreenPosX();
        float originY = ImGui.getCursorScreenPosY();

        ImDrawList outer = ImGui.getWindowDrawList();
        outer.addRect(originX - 1.0f, originY - 1.0f, originX + screenWidth + 1.0f, originY + screenHeight + 1.0f,
                StudioStyle.abgr(StudioStyle.BORDER_STRONG), 2.0f);

        FlashbackDefaults.Metrics metrics = FlashbackStyleBridge.metrics(theme);
        float baseFont = ImGui.getFontSize();
        float menuFramePadY = metrics.framePaddingY * scale;
        Float menuBarHeight = theme.number("layout.menu_bar_height");
        if (menuBarHeight != null) {
            menuFramePadY = Math.max(0.0f, (menuBarHeight * ReplayUI.getUiScale() - baseFont) * 0.5f * scale);
        }

        ImGui.setCursorScreenPos(originX, originY);
        try (FlashbackStyleBridge.StyleScope ignored = FlashbackStyleBridge.push(theme, scale)) {
            ImGui.pushStyleVar(ImGuiStyleVar.ChildRounding, 0.0f);
            ImGui.pushStyleVar(ImGuiStyleVar.ChildBorderSize, 0.0f);
            ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, 0.0f, 0.0f);
            ImGui.pushStyleVar(ImGuiStyleVar.FramePadding, metrics.framePaddingX * scale, menuFramePadY);
            ImGui.pushStyleColor(ImGuiCol.ChildBg, theme.abgr("viewport.background", 0xFF000000));
            boolean open = ImGui.beginChild("##FlashbackScreen", screenWidth, screenHeight, false,
                    PANEL_FLAGS | ImGuiWindowFlags.MenuBar);
            ImGui.popStyleColor();
            ImGui.popStyleVar(2);
            if (open) {
                ImGui.setWindowFontScale(scale);
                renderMenuBar();
                renderDockArea(theme, scale);
            }
            ImGui.endChild();
            ImGui.popStyleVar(2);
        }

        renderResizeHandles(originX, originY, screenWidth, screenHeight, maxWidth, maxHeight, handle);
    }

    /**
     * Drag handles just outside the frame's right edge, bottom edge and corner. They
     * live in the parent window because the frame itself is a child window and would
     * otherwise swallow the hover.
     */
    private static void renderResizeHandles(float x, float y, float width, float height,
                                            float maxWidth, float maxHeight, float size) {
        ImDrawList drawList = ImGui.getWindowDrawList();
        float right = x + width + 1.0f;
        float bottom = y + height + 1.0f;

        ImGui.setCursorScreenPos(right, y);
        ImGui.invisibleButton("##ResizeRight", size, Math.max(1.0f, height));
        boolean rightHot = ImGui.isItemHovered() || ImGui.isItemActive();
        if (ImGui.isItemActive()) {
            frameWidthFraction = clampFraction(frameWidthFraction + ImGui.getIO().getMouseDeltaX() / maxWidth);
        }

        ImGui.setCursorScreenPos(x, bottom);
        ImGui.invisibleButton("##ResizeBottom", Math.max(1.0f, width), size);
        boolean bottomHot = ImGui.isItemHovered() || ImGui.isItemActive();
        if (ImGui.isItemActive()) {
            frameHeightFraction = clampFraction(frameHeightFraction + ImGui.getIO().getMouseDeltaY() / maxHeight);
        }

        ImGui.setCursorScreenPos(right, bottom);
        ImGui.invisibleButton("##ResizeCorner", size, size);
        boolean cornerHot = ImGui.isItemHovered() || ImGui.isItemActive();
        if (ImGui.isItemActive()) {
            frameWidthFraction = clampFraction(frameWidthFraction + ImGui.getIO().getMouseDeltaX() / maxWidth);
            frameHeightFraction = clampFraction(frameHeightFraction + ImGui.getIO().getMouseDeltaY() / maxHeight);
        }
        if (ImGui.isItemHovered() && ImGui.isMouseDoubleClicked(0)) {
            resetFrame();
        }

        int idle = StudioStyle.abgr(StudioStyle.BORDER_STRONG);
        int hot = StudioStyle.abgr(StudioStyle.ACCENT_HOVER);
        float midY = y + height * 0.5f;
        float midX = x + width * 0.5f;
        drawList.addRectFilled(right + 3.0f, midY - 14.0f, right + 6.0f, midY + 14.0f,
                rightHot || cornerHot ? hot : idle, 1.5f);
        drawList.addRectFilled(midX - 14.0f, bottom + 3.0f, midX + 14.0f, bottom + 6.0f,
                bottomHot || cornerHot ? hot : idle, 1.5f);
        if (rightHot) {
            drawList.addLine(right + 1.0f, y, right + 1.0f, bottom, hot, 2.0f);
        }
        if (bottomHot) {
            drawList.addLine(x, bottom + 1.0f, right, bottom + 1.0f, hot, 2.0f);
        }
        int corner = cornerHot ? hot : idle;
        for (int line = 0; line < 3; line++) {
            float offset = 3.0f + line * 3.0f;
            drawList.addLine(right + size - 1.0f, bottom + offset, right + offset, bottom + size - 1.0f, corner, 1.2f);
        }
    }

    private static float clampFraction(float value) {
        return Math.max(0.3f, Math.min(1.0f, value));
    }

    private static void renderMenuBar() {
        if (!ImGui.beginMenuBar()) {
            return;
        }
        if (ImGui.beginMenu(I18n.get("flashback.menu.file") + "##PreviewFile")) {
            ImGui.menuItem(I18n.get("flashback.menu.file.export_video"));
            ImGui.menuItem(I18n.get("flashback.menu.file.export_queue", 0));
            ImGui.menuItem(I18n.get("flashback.export_screenshot"));
            ImGui.separator();
            ImGui.menuItem(I18n.get("flashback.select_replay.open"));
            ImGui.menuItem(I18n.get("flashback.exit_replay"));
            ImGui.endMenu();
        }
        ImGui.menuItem(I18n.get("flashback.preferences") + "##PreviewPreferences");
        ImGui.separator();
        ImGui.menuItem(I18n.get("flashback.player_list") + "##PreviewPlayers");
        ImGui.menuItem(I18n.get("flashback.movement") + "##PreviewMovement");
        ImGui.menuItem(I18n.get("flashback.render_filter") + "##PreviewFilter");
        ImGui.separator();
        ImGui.menuItem(I18n.get("flashback.hide_replay_ui") + "##PreviewHide");
        ImGui.endMenuBar();
    }

    private static void renderDockArea(UiTheme theme, float scale) {
        float x = ImGui.getCursorScreenPosX();
        float y = ImGui.getCursorScreenPosY();
        float width = ImGui.getContentRegionAvailX();
        float height = ImGui.getContentRegionAvailY();
        float separator = Math.max(1.0f, 2.0f * scale);
        float screenX = x;
        float screenY = y;
        float screenWidth = width;
        float screenHeight = height;

        // The chrome this mod adds: toolbar, status bar and icon strip take the edges first.
        float k = scale * ReplayUI.getUiScale();
        float top = EditorChrome.toolbarHeight(theme, k);
        float bottom = EditorChrome.statusbarHeight(theme, k);
        float side = EditorChrome.sideIconsWidth(theme, k);
        if (height > top + bottom + 60.0f && width > side + 120.0f) {
            if (top > 0.0f) {
                EditorChrome.toolbar(theme, HOST, x, y, width, top, k);
            }
            if (bottom > 0.0f) {
                EditorChrome.statusbar(theme, HOST, x, y + height - bottom, width, bottom, k);
            }
            if (side > 0.0f) {
                boolean left = EditorChrome.sideIconsLeft(theme);
                EditorChrome.sideIcons(theme, HOST, left ? x : x + width - side, y + top, side,
                        height - top - bottom, k);
                if (left) {
                    x += side;
                }
                width -= side;
            }
            y += top;
            height -= top + bottom;
        }

        // Flashback's default dock layout: a 250px timeline and a 250px Visuals sidebar.
        // Theme sizes are multiplied by Flashback's UI scale, like DockLayout does.
        Float themeTimeline = theme.number("layout.timeline_height");
        Float themeSidebar = theme.number("layout.sidebar_width");
        float timelineHeight = Math.min((themeTimeline == null ? 250.0f : themeTimeline * ReplayUI.getUiScale()) * scale,
                height * 0.55f);
        float sidebarWidth = Math.min((themeSidebar == null ? 250.0f : themeSidebar * ReplayUI.getUiScale()) * scale,
                width * 0.45f);
        boolean visualsShown = HOST.isOn("visuals") || !theme.list("side_icons.items").contains("visuals");
        if (!visualsShown) {
            sidebarWidth = -separator;
        }
        float topHeight = height - timelineHeight - separator;
        float mainWidth = width - sidebarWidth - separator;

        ImDrawList drawList = ImGui.getWindowDrawList();
        int separatorColor = FlashbackStyleBridge.color(theme, ImGuiCol.Border);
        drawList.addRectFilled(x, y + topHeight, x + width, y + topHeight + separator, separatorColor);
        if (visualsShown) {
            drawList.addRectFilled(x + mainWidth, y, x + mainWidth + separator, y + topHeight, separatorColor);
        }

        renderGameFrame(theme, x, y, mainWidth, topHeight, screenX, screenY, screenWidth, screenHeight, scale);

        if (visualsShown) {
            if (beginDocked("##PreviewVisuals", I18n.get("flashback.visuals"), theme,
                    x + mainWidth + separator, y, sidebarWidth, topHeight, scale, true)) {
                renderVisualsContents();
            }
            endDocked();
        }

        String timestamp = ticksToTimestamp((int) playheadTicks);
        String title = I18n.get("flashback.timeline_window", timestamp, (int) playheadTicks);
        if (beginDocked("##PreviewTimeline", title, theme, x, y + topHeight + separator, width,
                timelineHeight, scale, false)) {
            renderTimelineContents(theme, scale);
        }
        endDocked();
    }

    // ---------------------------------------------------------------- game frame

    /**
     * Flashback keeps the game's aspect ratio (that of the whole window) inside the
     * central dock node, letterboxing the rest. The game view itself is shown as plain
     * Minecraft sky.
     */
    private static void renderGameFrame(UiTheme theme, float x, float y, float width, float height,
                                        float screenX, float screenY, float screenWidth, float screenHeight,
                                        float scale) {
        int aspectIndex = HOST.aspectIndex();
        float aspect = aspectIndex > 0 ? ASPECT_RATIOS[aspectIndex - 1] : screenWidth / Math.max(1.0f, screenHeight);
        float frameWidth = width;
        float frameHeight = width / aspect;
        if (frameHeight > height) {
            frameHeight = height;
            frameWidth = height * aspect;
        }
        float frameX = x + (width - frameWidth) * 0.5f;
        float frameY = y + (height - frameHeight) * 0.5f;

        ImDrawList drawList = ImGui.getWindowDrawList();
        drawList.addRectFilled(frameX, frameY, frameX + frameWidth, frameY + frameHeight, StudioStyle.abgr(SKY));
        if (RULE_OF_THIRDS.get()) {
            int guide = TimelineSkin.guide(theme, TimelineSkin.GUIDE);
            for (int index = 1; index <= 2; index++) {
                drawList.addLine(frameX + frameWidth * index / 3.0f, frameY,
                        frameX + frameWidth * index / 3.0f, frameY + frameHeight, guide);
                drawList.addLine(frameX, frameY + frameHeight * index / 3.0f,
                        frameX + frameWidth, frameY + frameHeight * index / 3.0f, guide);
            }
        }
        if (CENTER_GUIDE.get()) {
            int guide = TimelineSkin.guide(theme, TimelineSkin.GUIDE);
            float cx = frameX + frameWidth * 0.5f;
            float cy = frameY + frameHeight * 0.5f;
            drawList.addLine(cx - 8.0f * scale, cy, cx + 8.0f * scale, cy, guide);
            drawList.addLine(cx, cy - 8.0f * scale, cx, cy + 8.0f * scale, guide);
        }
        if (ImGui.isMouseHoveringRect(frameX, frameY, frameX + frameWidth, frameY + frameHeight)) {
            // Flashback outlines the game frame while the main window is focused.
            drawList.addRect(frameX + 1, frameY + 1, frameX + frameWidth - 1, frameY + frameHeight - 1,
                    TimelineSkin.frameBorder(theme, TimelineSkin.FRAME_BORDER));
        }
    }

    // ---------------------------------------------------------------- docked windows

    private static boolean beginDocked(String id, String title, UiTheme theme, float x, float y,
                                       float width, float height, float scale, boolean padded) {
        FlashbackDefaults.Metrics metrics = FlashbackStyleBridge.metrics(theme);
        float tabHeight = 0.0f;
        if (!theme.flag("layout.hide_tab_bars")) {
            ImDrawList drawList = ImGui.getWindowDrawList();
            float padX = metrics.framePaddingX * scale;
            float padY = metrics.framePaddingY * scale;
            tabHeight = ImGui.getFontSize() + padY * 2.0f;
            drawList.addRectFilled(x, y, x + width, y + tabHeight, FlashbackStyleBridge.color(theme, ImGuiCol.TitleBgActive));
            float textWidth = ImGui.calcTextSizeX(title);
            float tabWidth = Math.min(width - 2.0f, textWidth + padX * 2.0f);
            int tabColor = FlashbackStyleBridge.color(theme, ImGuiCol.TabSelected);
            drawList.addRectFilled(x + 1.0f, y + 1.0f, x + 1.0f + tabWidth, y + tabHeight, tabColor,
                    metrics.tabRounding * scale, ROUND_TOP);
            int overline = FlashbackStyleBridge.color(theme, ImGuiCol.TabSelectedOverline);
            if ((overline >>> 24) != 0) {
                drawList.addLine(x + 1.0f, y + 1.0f, x + 1.0f + tabWidth, y + 1.0f, overline, Math.max(1.0f, scale));
            }
            drawList.addLine(x, y + tabHeight - 0.5f, x + width, y + tabHeight - 0.5f, tabColor, Math.max(1.0f, scale));
            drawList.pushClipRect(x, y, x + 1.0f + tabWidth, y + tabHeight, true);
            drawList.addText(x + 1.0f + padX, y + padY, FlashbackStyleBridge.color(theme, ImGuiCol.Text), title);
            drawList.popClipRect();
        }

        ImGui.setCursorScreenPos(x, y + tabHeight);
        if (!padded) {
            ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, 0.0f, 0.0f);
        } else {
            ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, metrics.windowPaddingX * scale, metrics.windowPaddingY * scale);
        }
        ImGui.pushStyleColor(ImGuiCol.ChildBg, opaque(FlashbackStyleBridge.color(theme, ImGuiCol.WindowBg)));
        int flags = ImGuiWindowFlags.NoSavedSettings | (padded ? 0 : PANEL_FLAGS);
        boolean open = ImGui.beginChild(id, width, Math.max(1.0f, height - tabHeight), padded ? 2 : 0, flags);
        ImGui.popStyleColor();
        ImGui.popStyleVar();
        if (open) {
            ImGui.setWindowFontScale(scale);
        }
        return open;
    }

    /**
     * Flashback's stock window background is translucent over the game; in the preview
     * it sits on black, which is what it looks like over a dark scene.
     */
    private static int opaque(int abgr) {
        int alpha = abgr >>> 24;
        if (alpha == 0xFF) {
            return abgr;
        }
        float amount = alpha / 255.0f;
        int red = Math.round((abgr & 0xFF) * amount);
        int green = Math.round(((abgr >>> 8) & 0xFF) * amount);
        int blue = Math.round(((abgr >>> 16) & 0xFF) * amount);
        return 0xFF000000 | (blue << 16) | (green << 8) | red;
    }

    private static void endDocked() {
        ImGui.endChild();
    }

    private static void renderVisualsContents() {
        ImGuiHelper.separatorWithText(I18n.get("flashback.visuals.gui"));
        ImGui.checkbox(I18n.get("flashback.visuals.gui.chat"), SHOW_CHAT);
        ImGui.checkbox(I18n.get("flashback.visuals.gui.boss_bar"), SHOW_BOSS_BAR);
        ImGui.checkbox(I18n.get("flashback.visuals.gui.title_text"), SHOW_TITLE);
        ImGui.checkbox(I18n.get("flashback.visuals.gui.scoreboard"), SHOW_SCOREBOARD);
        ImGui.checkbox(I18n.get("flashback.visuals.gui.action_bar"), SHOW_ACTION_BAR);
        ImGuiHelper.separatorWithText(I18n.get("flashback.visuals.world"));
        ImGui.checkbox(I18n.get("flashback.visuals.world.render_blocks"), RENDER_BLOCKS);
        ImGui.checkbox(I18n.get("flashback.visuals.world.render_entities"), RENDER_ENTITIES);
        ImGui.checkbox(I18n.get("flashback.visuals.world.render_players"), RENDER_PLAYERS);
        ImGui.checkbox(I18n.get("flashback.visuals.world.render_particles"), RENDER_PARTICLES);
        ImGui.checkbox(I18n.get("flashback.visuals.world.render_sky"), RENDER_SKY);
        ImGui.checkbox(I18n.get("flashback.visuals.world.render_nametags"), RENDER_NAMETAGS);
        ImGuiHelper.separatorWithText(I18n.get("flashback.visuals.overrides"));
        ImGui.checkbox(I18n.get("flashback.visuals.overrides.override_fog"), OVERRIDE_FOG);
        ImGui.checkbox(I18n.get("flashback.visuals.overrides.override_fov"), OVERRIDE_FOV);
        if (OVERRIDE_FOV.get()) {
            ImGui.smallButton("+");
            ImGui.sameLine();
            ImGui.setNextItemWidth(Math.max(40.0f, ImGui.getContentRegionAvailX() * 0.6f));
            ImGui.sliderFloat(I18n.get("flashback.fov"), FOV, 1.0f, 110.0f, "%.1f");
        }
        ImGuiHelper.separatorWithText(I18n.get("flashback.other"));
        ImGui.checkbox(I18n.get("flashback.rule_of_thirds_guide"), RULE_OF_THIRDS);
        ImGui.checkbox(I18n.get("flashback.center_guide"), CENTER_GUIDE);
    }

    // ---------------------------------------------------------------- timeline

    private static void renderTimelineContents(UiTheme theme, float scale) {
        if (playing) {
            playheadTicks += ImGui.getIO().getDeltaTime() * tickRate;
            if (playheadTicks >= TOTAL_TICKS / 3.0f) {
                playheadTicks = 0.0f;
            }
        }

        ImDrawList drawList = ImGui.getWindowDrawList();
        float x = ImGui.getWindowPosX();
        float y = ImGui.getWindowPosY();
        float width = ImGui.getWindowWidth();
        float height = ImGui.getWindowHeight();

        float transport = EditorChrome.transportHeight(theme, scale * ReplayUI.getUiScale());
        if (transport > 0.0f && height > transport + 60.0f * scale) {
            EditorChrome.transport(theme, HOST, x, y, width, transport, scale * ReplayUI.getUiScale());
            y += transport;
            height -= transport;
        }

        // Flashback sizes these with ReplayUI.scaleUi, i.e. its UI scale, on top of the preview zoom.
        float ui = scale * ReplayUI.getUiScale();
        float timestampHeight = (int) (20.0f * ReplayUI.getUiScale()) * scale;
        float minorSeparatorHeight = (int) (10.0f * ReplayUI.getUiScale()) * scale;
        float majorSeparatorHeight = minorSeparatorHeight * 2.0f;
        float middleY = timestampHeight + majorSeparatorHeight;
        float middleX = Math.min(theme.number("timeline.header_width", 240.0f) * ui, width * 0.45f);
        float zoomBarHeight = 6.0f * scale;
        float timelineWidth = width - middleX;

        TimelineSkin.drawBackgrounds(theme, drawList, x, y, width, height, middleX, middleY);
        int line = TimelineSkin.line(theme, WHITE);
        drawList.addLine(x + middleX, y + timestampHeight, x + middleX, y + height, line);
        drawList.addLine(x, y + middleY, x + width - 2.0f, y + middleY, line);

        // Ruler: majors every 5 seconds with four minors in between.
        int ticksPerMajor = 100;
        float majorWidth = timelineWidth * ticksPerMajor / TOTAL_TICKS * 3.0f;
        int tick = TimelineSkin.tick(theme, WHITE);
        int rulerText = TimelineSkin.rulerText(theme, WHITE);
        drawList.pushClipRect(x + middleX, y, x + width, y + middleY, true);
        for (int minor = 0; ; minor++) {
            float lineX = x + middleX + majorWidth / 4.0f * minor;
            if (lineX > x + width) {
                break;
            }
            if (minor % 4 == 0) {
                drawList.addLine(lineX, y + timestampHeight, lineX, y + middleY, tick);
                drawList.addText(lineX, y, rulerText, ticksToTimestamp(minor / 4 * ticksPerMajor));
            } else {
                drawList.addLine(lineX, y + timestampHeight + (majorSeparatorHeight - minorSeparatorHeight),
                        lineX, y + middleY, tick);
            }
        }
        drawList.popClipRect();

        if (!EditorChrome.hidesStockControls(theme)) {
            renderPlaybackControls(theme, drawList, x, y, middleX, middleY, ui);
        }
        if (theme.flag("timeline.scene_tabs")) {
            EditorChrome.sceneTabs(theme, HOST, x, y, middleX, middleY, ui);
        }

        // Keyframe tracks, laid out like Flashback's renderKeyframeElements: rows start 6px
        // below the ruler, each followed by an ImGui.separator() spanning the whole width.
        FlashbackDefaults.Metrics metrics = FlashbackStyleBridge.metrics(theme);
        float spacingY = metrics.itemSpacingY * scale;
        float fontSize = ImGui.getFontSize();
        float stockLineHeight = fontSize + spacingY * 2.0f;
        Float rowHeight = theme.number("timeline.row_height");
        float rowExtra = rowHeight == null ? 0.0f
                : Math.max(0.0f, Math.round(rowHeight * ReplayUI.getUiScale()) * scale - stockLineHeight);
        float lineHeight = stockLineHeight + rowExtra;
        String[] names = {"Camera", "FOV", "Time of day"};
        int[][] keyframes = {{40, 260, 520, 900}, {120, 640}, {0, 400, 760}};
        String[][] interpolations = {{"smooth", "smooth", "smooth", "smooth"}, {"linear", "linear"},
                {"hold", "ease_in_out", "hermite"}};
        int[] trackColors = {0, 0x30F59E0B, 0};
        float tickToX = timelineWidth / (TOTAL_TICKS / 3.0f);
        int keyframeSize = (int) (theme.number("timeline.keyframe_size", 10.0f) * ReplayUI.getUiScale() * scale);
        float buttonSize = ImGui.getTextLineHeight();
        float spacingX = metrics.itemSpacingX * scale;
        int text = FlashbackStyleBridge.color(theme, ImGuiCol.Text);
        int textDisabled = FlashbackStyleBridge.color(theme, ImGuiCol.TextDisabled);
        int separator = theme.abgr("timeline.row_separator", FlashbackStyleBridge.color(theme, ImGuiCol.Separator));
        int icon = TimelineSkin.icon(theme, WHITE);
        float contentY = y + middleY;
        drawList.pushClipRect(x, y + middleY, x + width, y + height - zoomBarHeight, true);
        TimelineSkin.drawRows(theme, drawList, x, contentY, width, middleX, lineHeight, names.length);
        for (int track = 0; track < names.length; track++) {
            float rowTop = contentY + 2.0f + track * lineHeight;
            float midY = rowTop + lineHeight * 0.5f;
            float textY = contentY + 6.0f + rowExtra * 0.5f + track * lineHeight;
            if (trackColors[track] != 0) {
                drawList.addRectFilled(x + middleX + 1.0f, rowTop + 1.0f, x + width, rowTop + lineHeight,
                        StudioStyle.abgr(trackColors[track]));
            }
            drawList.addText(x + 2.0f, textY, textDisabled, "\ue945");
            drawList.addText(x + 2.0f + ImGui.calcTextSizeX("\ue945"), textY, text, names[track]);
            float buttonX = x + middleX - (buttonSize + spacingX) * 3.0f;
            drawList.addText(buttonX - 2.0f, textY, icon, "\ue5d2");
            drawList.addText(buttonX + buttonSize + spacingX - 2.0f, textY, icon, "\ue8f4");
            drawList.addText(buttonX + (buttonSize + spacingX) * 2.0f - 2.0f, textY, icon, "\ue148");
            float separatorY = textY + fontSize + spacingY + rowExtra * 0.5f;
            drawList.addRectFilled(x, separatorY, x + width, separatorY + 1.0f, separator);

            drawList.pushClipRect(x + middleX + 1.0f, y + middleY, x + width, y + height - zoomBarHeight, true);
            int[] ticks = keyframes[track];
            TimelineSkin.drawTrackBar(theme, drawList, x + middleX + ticks[0] * tickToX,
                    x + middleX + ticks[ticks.length - 1] * tickToX, midY, lineHeight, keyframeSize,
                    trackColors[track] & 0xFFFFFF);
            for (int index = 0; index < ticks.length; index++) {
                float keyX = x + middleX + ticks[index] * tickToX;
                boolean selected = track == 0 && index == 1;
                int colour = TimelineSkin.keyframe(theme, selected ? TimelineSkin.KEYFRAME_SELECTED : WHITE);
                String interpolation = interpolations[track][index];
                if (!TimelineSkin.drawKeyframe(theme, drawList, interpolation, keyX, midY, keyframeSize, colour)) {
                    TimelineSkin.drawShape(drawList, TimelineSkin.stockShape(interpolation), keyX, midY,
                            keyframeSize, colour);
                }
            }
            drawList.popClipRect();
        }
        drawList.popClipRect();

        // "Add Element" and scene switcher, as Flashback draws them under the tracks.
        float controlsY = contentY + 6.0f + names.length * lineHeight;
        ImGui.pushID("PreviewSceneCombo");
        if (controlsY + ImGui.getFrameHeight() < y + height - zoomBarHeight) {
            ImGui.setCursorScreenPos(x + 8.0f * scale, controlsY);
            ImGui.smallButton(I18n.get("flashback.add_element") + "##PreviewAddElement");
            ImGui.sameLine();
            float comboWidth = x + middleX - ImGui.getCursorScreenPosX() - spacingX;
            if (comboWidth > 30.0f) {
                ImGui.setNextItemWidth(comboWidth);
                ImGui.pushStyleVar(ImGuiStyleVar.FramePadding, 4.0f * scale, 0.0f);
                List<String> scenes = HOST.scenes();
                if (ImGui.beginCombo("##PreviewScene", scenes.get(HOST.sceneIndex()), 16)) {
                    for (int index = 0; index < scenes.size(); index++) {
                        if (ImGui.selectable(scenes.get(index) + "##" + index, index == HOST.sceneIndex())) {
                            HOST.selectScene(index);
                        }
                    }
                    ImGui.endCombo();
                }
                ImGui.popStyleVar();
            }
        }
        ImGui.popID();

        // Playback head.
        int cursorTicks = (int) (playheadTicks % (TOTAL_TICKS / 3.0f));
        float cursorX = x + middleX + cursorTicks * tickToX;
        float headSize = (int) (5.0f * ReplayUI.getUiScale()) * scale;
        int playhead = TimelineSkin.playhead(theme, WHITE);
        drawList.pushClipRect(x + middleX, y, x + width, y + height, true);
        drawList.addTriangleFilled(cursorX, y + middleY, cursorX - headSize * 2.0f, y + timestampHeight + headSize,
                cursorX + headSize * 2.0f, y + timestampHeight + headSize, playhead);
        drawList.addRectFilled(cursorX - 1.0f, y + middleY - 2.0f, cursorX + 1.0f, y + height - zoomBarHeight, playhead);
        String label = TimelineSkin.labelText(cursorTicks);
        TimelineSkin.drawPlayheadLabel(theme, drawList, cursorX, y, timestampHeight, cursorTicks,
                ImGui.calcTextSizeX(label), ImGui.getFontSize(), x + middleX, x + width);
        drawList.popClipRect();

        // Zoom bar (showing one third of the replay).
        float zoomWidth = width - (middleX + 1.0f);
        drawList.addRectFilled(x + middleX + 1.0f, y + height - zoomBarHeight,
                x + middleX + 1.0f + zoomWidth / 3.0f, y + height, TimelineSkin.zoomBar(theme, WHITE), zoomBarHeight);

        // Clicking the ruler scrubs the playhead; the space below is otherwise inert.
        ImGui.setCursorScreenPos(x + middleX, y);
        if (timelineWidth > 1.0f && ImGui.invisibleButton("##PreviewScrub", timelineWidth, middleY)) {
            playheadTicks = (ImGui.getMousePosX() - x - middleX) / tickToX;
        }
        if (ImGui.isItemActive()) {
            playheadTicks = Math.max(0.0f, Math.min(TOTAL_TICKS / 3.0f, (ImGui.getMousePosX() - x - middleX) / tickToX));
        }
    }

    private static void renderPlaybackControls(UiTheme theme, ImDrawList drawList, float x, float y, float middleX,
                                               float middleY, float scale) {
        int colour = TimelineSkin.controls(theme, WHITE);
        float size = 24.0f * scale;
        float controlsY = y + middleY / 2.0f - size / 2.0f;

        float skipBackwardsX = x + middleX / 6.0f - size / 2.0f;
        drawList.addTriangleFilled(skipBackwardsX + size / 3.0f, controlsY + size / 2.0f,
                skipBackwardsX + size, controlsY, skipBackwardsX + size, controlsY + size, colour);
        drawList.addRectFilled(skipBackwardsX, controlsY, skipBackwardsX + size / 3.0f, controlsY + size, colour);

        float slowDownX = x + middleX * 2.0f / 6.0f - size / 2.0f;
        drawList.addTriangleFilled(slowDownX, controlsY + size / 2.0f, slowDownX + size / 2.0f, controlsY,
                slowDownX + size / 2.0f, controlsY + size, colour);
        drawList.addTriangleFilled(slowDownX + size / 2.0f, controlsY + size / 2.0f, slowDownX + size, controlsY,
                slowDownX + size, controlsY + size, colour);

        float pauseX = x + middleX / 2.0f - size / 2.0f;
        if (!playing) {
            drawList.addTriangleFilled(pauseX + size / 12.0f, controlsY, pauseX + size, controlsY + size / 2.0f,
                    pauseX + size / 12.0f, controlsY + size, colour);
        } else {
            drawList.addRectFilled(pauseX, controlsY, pauseX + size / 3.0f, controlsY + size, colour);
            drawList.addRectFilled(pauseX + size * 2.0f / 3.0f, controlsY, pauseX + size, controlsY + size, colour);
        }
        ImGui.setCursorScreenPos(pauseX, controlsY);
        if (ImGui.invisibleButton("##PreviewPlay", Math.max(1.0f, size), Math.max(1.0f, size))) {
            playing = !playing;
        }

        float fastForwardsX = x + middleX * 4.0f / 6.0f - size / 2.0f;
        drawList.addTriangleFilled(fastForwardsX, controlsY, fastForwardsX + size / 2.0f, controlsY + size / 2.0f,
                fastForwardsX, controlsY + size, colour);
        drawList.addTriangleFilled(fastForwardsX + size / 2.0f, controlsY, fastForwardsX + size,
                controlsY + size / 2.0f, fastForwardsX + size / 2.0f, controlsY + size, colour);

        float skipForwardsX = x + middleX * 5.0f / 6.0f - size / 2.0f;
        drawList.addTriangleFilled(skipForwardsX, controlsY, skipForwardsX + size * 2.0f / 3.0f,
                controlsY + size / 2.0f, skipForwardsX, controlsY + size, colour);
        drawList.addRectFilled(skipForwardsX + size * 2.0f / 3.0f, controlsY, skipForwardsX + size,
                controlsY + size, colour);
    }

    private static String ticksToTimestamp(int ticks) {
        int seconds = Math.max(0, ticks) / 20;
        return String.format("%02d:%02d", seconds / 60, seconds % 60);
    }

    /** A small fake replay for the chrome in the preview; buttons work but change nothing real. */
    private static final class PreviewHost implements ChromeHost {
        private final List<String> scenes = new ArrayList<>(List.of("Scene 1", "Scene 2"));
        private final Set<String> on = new HashSet<>(Set.of("visuals", "camera_path"));
        private int scene;
        private int aspect;
        private int sizing;

        @Override public List<String> scenes() { return scenes; }
        @Override public int sceneIndex() { return scene; }
        @Override public void selectScene(int index) { scene = Math.max(0, Math.min(scenes.size() - 1, index)); }

        @Override
        public void addScene() {
            if (scenes.size() < 6) {
                scenes.add("Scene " + (scenes.size() + 1));
                scene = scenes.size() - 1;
            }
        }

        @Override public void renameScene(int index, String name) { scenes.set(index, name); }
        @Override public boolean canDeleteScene(int index) { return scenes.size() > 1 && index > 0; }

        @Override
        public void deleteScene(int index) {
            scenes.remove(index);
            if (scene >= index && scene > 0) {
                scene--;
            }
        }

        @Override public int tick() { return (int) playheadTicks; }
        @Override public int totalTicks() { return (int) (TOTAL_TICKS / 3.0f); }
        @Override public boolean paused() { return !playing; }
        @Override public float tickRate() { return tickRate; }
        @Override public void setTickRate(float rate) { tickRate = rate; }
        @Override public void togglePaused() { playing = !playing; }
        @Override public void skipBackward() { playheadTicks = 0.0f; }
        @Override public void skipForward() { playheadTicks = TOTAL_TICKS / 3.0f - 1.0f; }
        @Override public String replayName() { return "2026-12-13_11.07.24"; }
        @Override public int aspectIndex() { return aspect; }
        @Override public void setAspectIndex(int index) { aspect = index; }
        @Override public int sizingIndex() { return sizing; }
        @Override public void setSizingIndex(int index) { sizing = index; }

        @Override
        public boolean isOn(String item) {
            return switch (item) {
                case "rule_of_thirds" -> RULE_OF_THIRDS.get();
                case "center_guide" -> CENTER_GUIDE.get();
                default -> on.contains(item);
            };
        }

        @Override
        public void toggle(String item) {
            switch (item) {
                case "rule_of_thirds" -> RULE_OF_THIRDS.set(!RULE_OF_THIRDS.get());
                case "center_guide" -> CENTER_GUIDE.set(!CENTER_GUIDE.get());
                default -> {
                    if (!on.remove(item)) {
                        on.add(item);
                    }
                }
            }
        }

        @Override
        public void run(String item) {
        }
    }

    private FlashbackPreview() {
    }
}
