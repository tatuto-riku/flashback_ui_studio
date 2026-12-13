package dev.tatutoriku.flashbackuistudio.chrome;

import com.moulberry.flashback.combo_options.AspectRatio;
import com.moulberry.flashback.combo_options.Sizing;
import dev.tatutoriku.flashbackuistudio.theme.FlashbackStyleBridge;
import dev.tatutoriku.flashbackuistudio.theme.TimelineSkin;
import dev.tatutoriku.flashbackuistudio.theme.UiTheme;
import imgui.moulberry90.ImDrawList;
import imgui.moulberry90.ImGui;
import imgui.moulberry90.flag.ImGuiCol;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;

import imgui.moulberry90.flag.ImGuiKey;
import imgui.moulberry90.flag.ImGuiWindowFlags;
import imgui.moulberry90.type.ImString;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;

/**
 * Draws the chrome this mod can add around Flashback's editor: a toolbar under the menu
 * bar, a status bar, a vertical icon strip, a transport bar above the timeline and scene
 * tabs. Every method draws into a rectangle of the current ImGui window, so the real
 * editor and the studio preview share it. Lengths from the theme are multiplied by
 * {@code k} (Flashback's UI scale, times the preview zoom in the preview).
 */
public final class EditorChrome {
    /** Material icon glyphs. Those Flashback does not load itself are added by FontRangesMixin. */
    public static final char[] EXTRA_ICONS = {'', '', '', '', ''};

    private static final float[] SPEEDS = {1.0f, 2.0f, 4.0f, 10.0f, 20.0f, 40.0f, 100.0f, 200.0f, 400.0f};
    private static final int ROUND_ALL = 0xF0;
    private static final int ROUND_TOP = 0x30;

    // ---------------------------------------------------------------- sizes

    public static float toolbarHeight(UiTheme theme, float k) {
        return theme.blockEnabled("toolbar") ? Math.round(theme.number("toolbar.height", 30.0f) * k) : 0.0f;
    }

    public static float statusbarHeight(UiTheme theme, float k) {
        return theme.blockEnabled("statusbar") ? Math.round(theme.number("statusbar.height", 22.0f) * k) : 0.0f;
    }

    public static float sideIconsWidth(UiTheme theme, float k) {
        return theme.blockEnabled("side_icons") ? Math.round(theme.number("side_icons.width", 36.0f) * k) : 0.0f;
    }

    public static boolean sideIconsLeft(UiTheme theme) {
        return "left".equals(theme.choice("side_icons.side", "right"));
    }

    public static float transportHeight(UiTheme theme, float k) {
        return theme.blockEnabled("transport") ? Math.round(theme.number("transport.height", 34.0f) * k) : 0.0f;
    }

    /** Flashback's own play controls in the timeline corner give way to the transport bar or scene tabs. */
    public static boolean hidesStockControls(UiTheme theme) {
        return theme.blockEnabled("transport") || theme.flag("timeline.scene_tabs");
    }

    // ---------------------------------------------------------------- toolbar

    public static void toolbar(UiTheme theme, ChromeHost host, float x, float y, float width, float height, float k) {
        ImDrawList drawList = ImGui.getWindowDrawList();
        drawList.addRectFilled(x, y, x + width, y + height,
                theme.abgr("toolbar.background", style(theme, ImGuiCol.MenuBarBg)));
        drawList.addLine(x, y + height - 0.5f, x + width, y + height - 0.5f,
                theme.abgr("toolbar.border", style(theme, ImGuiCol.Border)));

        float pad = 8.0f * k;
        float gap = 6.0f * k;
        List<String> left = theme.list("toolbar.left");
        List<String> center = theme.list("toolbar.center");
        List<String> right = theme.list("toolbar.right");

        float cursor = x + pad;
        for (int index = 0; index < left.size(); index++) {
            cursor += toolbarItem(theme, host, left.get(index), "L" + index, cursor, y, height, k) + gap;
        }
        float centerWidth = groupWidth(host, center, height, k, gap);
        cursor = Math.max(cursor, x + (width - centerWidth) * 0.5f);
        for (int index = 0; index < center.size(); index++) {
            cursor += toolbarItem(theme, host, center.get(index), "C" + index, cursor, y, height, k) + gap;
        }
        cursor = x + width - pad - groupWidth(host, right, height, k, gap);
        for (int index = 0; index < right.size(); index++) {
            cursor += toolbarItem(theme, host, right.get(index), "R" + index, cursor, y, height, k) + gap;
        }
    }

    private static float groupWidth(ChromeHost host, List<String> items, float height, float k, float gap) {
        float total = 0.0f;
        for (String item : items) {
            total += itemWidth(host, item, height, k) + gap;
        }
        return Math.max(0.0f, total - gap);
    }

    private static float itemWidth(ChromeHost host, String item, float height, float k) {
        float frame = ImGui.getFrameHeight();
        float padX = ImGui.getStyle().getFramePaddingX();
        return switch (item) {
            case "scene" -> {
                float widest = 0.0f;
                for (String scene : host.scenes()) {
                    widest = Math.max(widest, ImGui.calcTextSizeX(scene));
                }
                yield Math.max(90.0f * k, widest + padX * 2.0f + frame);
            }
            case "aspect_ratio" -> {
                float widest = 0.0f;
                for (int index = 0; index <= AspectRatio.values().length; index++) {
                    widest = Math.max(widest, ImGui.calcTextSizeX(aspectLabel(index, true)));
                }
                yield widest + padX * 2.0f + frame;
            }
            case "sizing" -> {
                float widest = 0.0f;
                for (Sizing sizing : Sizing.values()) {
                    widest = Math.max(widest, ImGui.calcTextSizeX(sizing.text()));
                }
                yield widest + padX * 2.0f + frame;
            }
            case "rule_of_thirds", "center_guide", "camera_path" ->
                    frame + ImGui.getStyle().getItemInnerSpacingX() + ImGui.calcTextSizeX(label(item));
            case "separator" -> 1.0f;
            default -> Math.min(height, frame + 6.0f * k);
        };
    }

    private static float toolbarItem(UiTheme theme, ChromeHost host, String item, String id, float x, float y,
                                     float height, float k) {
        float width = itemWidth(host, item, height, k);
        float frame = ImGui.getFrameHeight();
        float itemY = y + (height - frame) * 0.5f;
        ImDrawList drawList = ImGui.getWindowDrawList();
        switch (item) {
            case "scene" -> {
                List<String> scenes = host.scenes();
                int current = host.sceneIndex();
                ImGui.setCursorScreenPos(x, itemY);
                ImGui.setNextItemWidth(width);
                String preview = current >= 0 && current < scenes.size() ? scenes.get(current) : "";
                if (ImGui.beginCombo("##ChromeScene" + id, preview)) {
                    for (int index = 0; index < scenes.size(); index++) {
                        if (ImGui.selectable(scenes.get(index) + "##Scene" + index, index == current) && index != current) {
                            host.selectScene(index);
                        }
                    }
                    ImGui.separator();
                    if (ImGui.selectable(" " + I18n.get("flashback.new_scene") + "##NewScene", false)) {
                        host.addScene();
                    }
                    ImGui.endCombo();
                }
            }
            case "aspect_ratio" -> {
                int current = host.aspectIndex();
                ImGui.setCursorScreenPos(x, itemY);
                ImGui.setNextItemWidth(width);
                if (ImGui.beginCombo("##ChromeAspect" + id, aspectLabel(current, true))) {
                    for (int index = 0; index <= AspectRatio.values().length; index++) {
                        if (ImGui.selectable(aspectLabel(index, false) + "##Aspect" + index, index == current)) {
                            host.setAspectIndex(index);
                        }
                    }
                    ImGui.endCombo();
                }
            }
            case "sizing" -> {
                int current = host.sizingIndex();
                Sizing[] values = Sizing.values();
                ImGui.setCursorScreenPos(x, itemY);
                ImGui.setNextItemWidth(width);
                if (ImGui.beginCombo("##ChromeSizing" + id, values[Math.max(0, Math.min(values.length - 1, current))].text())) {
                    for (int index = 0; index < values.length; index++) {
                        if (ImGui.selectable(values[index].text() + "##Sizing" + index, index == current)) {
                            host.setSizingIndex(index);
                        }
                    }
                    ImGui.endCombo();
                }
            }
            case "rule_of_thirds", "center_guide", "camera_path" -> {
                ImGui.setCursorScreenPos(x, itemY);
                if (ImGui.checkbox(label(item) + "##Chrome" + id, host.isOn(item))) {
                    host.toggle(item);
                }
            }
            case "separator" -> drawList.addLine(x + 0.5f, y + height * 0.25f, x + 0.5f, y + height * 0.75f,
                    style(theme, ImGuiCol.Separator));
            default -> {
                boolean toggle = isWindowToggle(item);
                if (iconButton(theme, "##ChromeTool" + id, icon(item), x, y + (height - width) * 0.5f, width, width,
                        toggle && host.isOn(item), "toolbar", k)) {
                    activate(host, item);
                }
                tooltip(label(item));
            }
        }
        return width;
    }

    // ---------------------------------------------------------------- status bar

    public static void statusbar(UiTheme theme, ChromeHost host, float x, float y, float width, float height, float k) {
        ImDrawList drawList = ImGui.getWindowDrawList();
        drawList.addRectFilled(x, y, x + width, y + height,
                theme.abgr("statusbar.background", style(theme, ImGuiCol.MenuBarBg)));
        drawList.addLine(x, y + 0.5f, x + width, y + 0.5f, theme.abgr("statusbar.border", style(theme, ImGuiCol.Border)));
        int colour = theme.abgr("statusbar.text", style(theme, ImGuiCol.TextDisabled));
        float textY = y + (height - ImGui.getFontSize()) * 0.5f;
        float pad = 10.0f * k;
        drawList.pushClipRect(x, y, x + width, y + height, true);
        String left = expand(theme.text("statusbar.left"), host);
        String center = expand(theme.text("statusbar.center"), host);
        String right = expand(theme.text("statusbar.right"), host);
        if (!left.isEmpty()) {
            drawList.addText(x + pad, textY, colour, left);
        }
        if (!center.isEmpty()) {
            drawList.addText(x + (width - ImGui.calcTextSizeX(center)) * 0.5f, textY, colour, center);
        }
        if (!right.isEmpty()) {
            drawList.addText(x + width - pad - ImGui.calcTextSizeX(right), textY, colour, right);
        }
        drawList.popClipRect();
    }

    /** Replaces {placeholders} in status bar text. Unknown names are left as written. */
    public static String expand(String template, ChromeHost host) {
        if (template == null || template.isEmpty()) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        int index = 0;
        while (index < template.length()) {
            int open = template.indexOf('{', index);
            int close = open < 0 ? -1 : template.indexOf('}', open);
            if (open < 0 || close < 0) {
                out.append(template, index, template.length());
                break;
            }
            out.append(template, index, open);
            String name = template.substring(open + 1, close);
            String value = placeholder(name, host);
            out.append(value == null ? template.substring(open, close + 1) : value);
            index = close + 1;
        }
        return out.toString();
    }

    private static String placeholder(String name, ChromeHost host) {
        List<String> scenes = host.scenes();
        int scene = host.sceneIndex();
        return switch (name) {
            case "replay" -> host.replayName();
            case "time" -> TimelineSkin.labelText(host.tick());
            case "duration" -> TimelineSkin.labelText(host.totalTicks());
            case "tick" -> Integer.toString(host.tick());
            case "total_ticks" -> Integer.toString(host.totalTicks());
            case "speed" -> speedLabel(host.tickRate());
            case "state" -> I18n.get(host.paused() ? "flashback_ui_studio.chrome.paused" : "flashback_ui_studio.chrome.playing");
            case "scene" -> scene >= 0 && scene < scenes.size() ? scenes.get(scene) : "";
            case "fps" -> Integer.toString(Minecraft.getInstance().getFps());
            default -> null;
        };
    }

    // ---------------------------------------------------------------- side icons

    public static void sideIcons(UiTheme theme, ChromeHost host, float x, float y, float width, float height, float k) {
        ImDrawList drawList = ImGui.getWindowDrawList();
        drawList.addRectFilled(x, y, x + width, y + height,
                theme.abgr("side_icons.background", style(theme, ImGuiCol.MenuBarBg)));
        float edge = sideIconsLeft(theme) ? x + width - 0.5f : x + 0.5f;
        drawList.addLine(edge, y, edge, y + height, theme.abgr("side_icons.border", style(theme, ImGuiCol.Border)));

        float pad = 4.0f * k;
        float size = width - pad * 2.0f;
        float cursor = y + pad * 1.5f;
        List<String> items = theme.list("side_icons.items");
        for (int index = 0; index < items.size(); index++) {
            String item = items.get(index);
            if (item.equals("separator")) {
                drawList.addLine(x + pad * 2.0f, cursor + pad, x + width - pad * 2.0f, cursor + pad,
                        style(theme, ImGuiCol.Separator));
                cursor += pad * 2.0f + 1.0f;
                continue;
            }
            if (cursor + size > y + height) {
                break;
            }
            boolean toggle = isWindowToggle(item);
            if (iconButton(theme, "##ChromeSide" + index, icon(item), x + pad, cursor, size, size,
                    toggle && host.isOn(item), "side_icons", k)) {
                activate(host, item);
            }
            tooltip(label(item));
            cursor += size + pad;
        }
    }

    // ---------------------------------------------------------------- transport bar

    public static void transport(UiTheme theme, ChromeHost host, float x, float y, float width, float height, float k) {
        ImDrawList drawList = ImGui.getWindowDrawList();
        drawList.addRectFilled(x, y, x + width, y + height,
                theme.abgr("transport.background", style(theme, ImGuiCol.WindowBg)));
        drawList.addLine(x, y + height - 0.5f, x + width, y + height - 0.5f,
                theme.abgr("transport.border", style(theme, ImGuiCol.Border)));

        float font = ImGui.getFontSize();
        float textY = y + (height - font) * 0.5f;
        String now = TimelineSkin.labelText(host.tick());
        String total = " / " + TimelineSkin.labelText(host.totalTicks());
        float pad = 10.0f * k;
        int timeColour = theme.abgr("transport.time", theme.abgr("timeline.playhead", style(theme, ImGuiCol.CheckMark)));
        drawList.addText(x + pad, textY, timeColour, now);
        drawList.addText(x + pad + ImGui.calcTextSizeX(now), textY,
                theme.abgr("transport.time_total", style(theme, ImGuiCol.TextDisabled)), total);

        float button = Math.max(8.0f, height - 10.0f * k);
        float gap = 4.0f * k;
        float play = Math.max(8.0f, height - 6.0f * k);
        float groupWidth = button * 4.0f + play + gap * 4.0f;
        float left = x + (width - groupWidth) * 0.5f;
        float midY = y + height * 0.5f;
        int idle = theme.abgr("transport.button", style(theme, ImGuiCol.Text));

        float cursor = left;
        if (transportButton(theme, "##SkipBack", cursor, midY, button, idle, k, 0, host)) {
            host.skipBackward();
        }
        tooltip(I18n.get("flashback.skip_backwards"));
        cursor += button + gap;
        if (transportButton(theme, "##Slower", cursor, midY, button,
                host.tickRate() < 20.0f ? TimelineSkin.controls(theme, TimelineSkin.CONTROLS_SLOW) : idle, k, 1, host)) {
            slower(host);
        }
        tooltip(I18n.get("flashback.slow_down_with_current_speed", host.tickRate() / 20.0f));
        cursor += button + gap;

        ImGui.setCursorScreenPos(cursor, midY - play * 0.5f);
        boolean clicked = ImGui.invisibleButton("##ChromePlay", play, play);
        boolean hovered = ImGui.isItemHovered();
        int playBackground = theme.abgr("transport.play_button", style(theme, ImGuiCol.Button));
        if (hovered) {
            playBackground = theme.abgr("transport.button_hovered", style(theme, ImGuiCol.ButtonHovered));
        }
        drawList.addCircleFilled(cursor + play * 0.5f, midY, play * 0.5f, playBackground, 24);
        int playIcon = theme.abgr("transport.play_icon", idle);
        float s = play * 0.36f;
        float cx = cursor + play * 0.5f;
        if (host.paused()) {
            drawList.addTriangleFilled(cx - s * 0.45f, midY - s * 0.6f, cx + s * 0.65f, midY, cx - s * 0.45f, midY + s * 0.6f,
                    playIcon);
        } else {
            drawList.addRectFilled(cx - s * 0.55f, midY - s * 0.55f, cx - s * 0.15f, midY + s * 0.55f, playIcon);
            drawList.addRectFilled(cx + s * 0.15f, midY - s * 0.55f, cx + s * 0.55f, midY + s * 0.55f, playIcon);
        }
        if (clicked) {
            host.togglePaused();
        }
        tooltip(I18n.get(host.paused() ? "flashback.start_replay" : "flashback.pause_replay"));
        cursor += play + gap;

        if (transportButton(theme, "##Faster", cursor, midY, button,
                host.tickRate() > 20.0f ? TimelineSkin.controls(theme, TimelineSkin.CONTROLS_FAST) : idle, k, 2, host)) {
            faster(host);
        }
        tooltip(I18n.get("flashback.fast_forwards_with_current_speed", host.tickRate() / 20.0f));
        cursor += button + gap;
        if (transportButton(theme, "##SkipForward", cursor, midY, button, idle, k, 3, host)) {
            host.skipForward();
        }
        tooltip(I18n.get("flashback.skip_forwards"));
        cursor += button + gap * 3.0f;

        Object speedCombo = theme.values().get("transport.speed_combo");
        if (!(speedCombo instanceof Boolean enabled) || enabled) {
            float frame = ImGui.getFrameHeight();
            float comboWidth = ImGui.calcTextSizeX("0.05x") + ImGui.getStyle().getFramePaddingX() * 2.0f + frame;
            if (cursor + comboWidth < x + width - pad) {
                ImGui.setCursorScreenPos(cursor, midY - frame * 0.5f);
                ImGui.setNextItemWidth(comboWidth);
                if (ImGui.beginCombo("##ChromeSpeed", speedLabel(host.tickRate()))) {
                    for (float speed : SPEEDS) {
                        if (ImGui.selectable(speedLabel(speed), Math.abs(speed - host.tickRate()) < 0.001f)) {
                            host.setTickRate(speed);
                        }
                    }
                    ImGui.endCombo();
                }
            }
        }
    }

    private static boolean transportButton(UiTheme theme, String id, float x, float midY, float size, int colour,
                                           float k, int glyph, ChromeHost host) {
        ImGui.setCursorScreenPos(x, midY - size * 0.5f);
        boolean clicked = ImGui.invisibleButton("##Chrome" + id, size, size);
        ImDrawList drawList = ImGui.getWindowDrawList();
        if (ImGui.isItemHovered()) {
            drawList.addRectFilled(x, midY - size * 0.5f, x + size, midY + size * 0.5f,
                    theme.abgr("transport.button_hovered", style(theme, ImGuiCol.ButtonHovered)), 4.0f * k, ROUND_ALL);
        }
        float s = size * 0.42f;
        float cx = x + size * 0.5f;
        float top = midY - s * 0.5f;
        float bottom = midY + s * 0.5f;
        switch (glyph) {
            case 0 -> { // skip back: bar + triangle
                drawList.addRectFilled(cx - s * 0.5f, top, cx - s * 0.3f, bottom, colour);
                drawList.addTriangleFilled(cx - s * 0.3f, midY, cx + s * 0.5f, top, cx + s * 0.5f, bottom, colour);
            }
            case 1 -> { // slower: two left triangles
                drawList.addTriangleFilled(cx - s * 0.6f, midY, cx, top, cx, bottom, colour);
                drawList.addTriangleFilled(cx, midY, cx + s * 0.6f, top, cx + s * 0.6f, bottom, colour);
            }
            case 2 -> { // faster: two right triangles
                drawList.addTriangleFilled(cx - s * 0.6f, top, cx, midY, cx - s * 0.6f, bottom, colour);
                drawList.addTriangleFilled(cx, top, cx + s * 0.6f, midY, cx, bottom, colour);
            }
            default -> { // skip forward: triangle + bar
                drawList.addTriangleFilled(cx - s * 0.5f, top, cx + s * 0.3f, midY, cx - s * 0.5f, bottom, colour);
                drawList.addRectFilled(cx + s * 0.3f, top, cx + s * 0.5f, bottom, colour);
            }
        }
        return clicked;
    }

    public static void slower(ChromeHost host) {
        float current = host.tickRate();
        float target = SPEEDS[0];
        for (float speed : SPEEDS) {
            if (speed >= current) {
                break;
            }
            target = speed;
        }
        host.setTickRate(target);
    }

    public static void faster(ChromeHost host) {
        float current = host.tickRate();
        float target = SPEEDS[SPEEDS.length - 1];
        for (int index = SPEEDS.length - 1; index >= 0; index--) {
            if (SPEEDS[index] <= current) {
                break;
            }
            target = SPEEDS[index];
        }
        host.setTickRate(target);
    }

    public static String speedLabel(float tickRate) {
        return String.format(Locale.ROOT, "%.2fx", tickRate / 20.0f);
    }

    // ---------------------------------------------------------------- scene tabs

    /** Scroll position and popup state of a host's scene tabs. */
    private static final class TabState {
        float scroll;
        int lastActive = -1;
        int target = -1;
        boolean openRename;
        boolean focusRename;
        boolean openDelete;
        ImString name = new ImString(64);
    }

    private static final Map<ChromeHost, TabState> TAB_STATES = new IdentityHashMap<>();

    /** Centre of the first fully visible scene tab, for the dev harness. */
    public static volatile float debugTabX = Float.NaN;
    public static volatile float debugTabY = Float.NaN;

    /**
     * Tabs for the scenes, sitting on the bottom edge of the given rectangle (the
     * timeline's top-left corner), plus a "+" tab that creates a scene. When they do not
     * fit, the strip scrolls with the mouse wheel or the arrow buttons. Right-clicking a
     * tab (or double-clicking it) opens Flashback's scene actions for it.
     */
    public static void sceneTabs(UiTheme theme, ChromeHost host, float x, float y, float width, float height, float k) {
        TabState state = TAB_STATES.computeIfAbsent(host, ignored -> new TabState());
        ImDrawList drawList = ImGui.getWindowDrawList();
        float font = ImGui.getFontSize();
        float tabHeight = Math.min(height - 2.0f * k, font + 10.0f * k);
        float top = y + height - tabHeight;
        float padX = 10.0f * k;
        float gap = 2.0f * k;
        float rounding = 4.0f * k;
        int tab = theme.abgr("timeline.scene_tab", style(theme, ImGuiCol.Tab));
        int hoveredColour = theme.abgr("timeline.scene_tab_hovered", style(theme, ImGuiCol.TabHovered));
        int active = theme.abgr("timeline.scene_tab_active", style(theme, ImGuiCol.TabSelected));
        int text = theme.abgr("timeline.scene_tab_text", style(theme, ImGuiCol.TextDisabled));
        int activeText = theme.abgr("timeline.scene_tab_text_active", style(theme, ImGuiCol.Text));
        int accent = theme.abgr("timeline.scene_tab_accent", style(theme, ImGuiCol.CheckMark));
        int backdrop = theme.abgr("timeline.header_background", style(theme, ImGuiCol.WindowBg)) | 0xFF000000;

        List<String> scenes = host.scenes();
        int current = host.sceneIndex();
        float[] widths = new float[scenes.size()];
        float total = 0.0f;
        for (int index = 0; index < scenes.size(); index++) {
            widths[index] = ImGui.calcTextSizeX(scenes.get(index)) + padX * 2.0f;
            total += widths[index] + (index > 0 ? gap : 0.0f);
        }

        float left = x + 6.0f * k;
        float right = x + width - 4.0f * k;
        float plusWidth = tabHeight;
        float arrowWidth = Math.max(6.0f, tabHeight * 0.7f);
        float regionRight = right - plusWidth - gap;
        boolean overflow = total > regionRight - left;
        if (overflow) {
            regionRight -= arrowWidth * 2.0f + gap;
        }
        float regionWidth = Math.max(1.0f, regionRight - left);
        float maxScroll = Math.max(0.0f, total - regionWidth);

        // Bring a newly selected scene into view.
        if (current != state.lastActive && current >= 0 && current < widths.length) {
            float start = 0.0f;
            for (int index = 0; index < current; index++) {
                start += widths[index] + gap;
            }
            if (start < state.scroll) {
                state.scroll = start;
            } else if (start + widths[current] > state.scroll + regionWidth) {
                state.scroll = start + widths[current] - regionWidth;
            }
            state.lastActive = current;
        }
        if (overflow && ImGui.isMouseHoveringRect(left, top, regionRight + arrowWidth * 2.0f + gap, top + tabHeight)) {
            float wheel = ImGui.getIO().getMouseWheel() + ImGui.getIO().getMouseWheelH();
            state.scroll -= wheel * 48.0f * k;
        }

        // Arrows: click to step, hold to slide.
        if (overflow) {
            float arrowX = regionRight + gap;
            int arrowIdle = style(theme, ImGuiCol.TextDisabled);
            int arrowHot = style(theme, ImGuiCol.Text);
            for (int direction = -1; direction <= 1; direction += 2) {
                float ax = direction < 0 ? arrowX : arrowX + arrowWidth;
                ImGui.setCursorScreenPos(ax, top);
                boolean clicked = ImGui.invisibleButton("##ChromeSceneScroll" + direction, arrowWidth, tabHeight);
                boolean hot = ImGui.isItemHovered() || ImGui.isItemActive();
                if (ImGui.isItemActive()) {
                    state.scroll += direction * 360.0f * k * ImGui.getIO().getDeltaTime();
                }
                if (clicked) {
                    state.scroll += direction * 24.0f * k;
                }
                boolean enabled = direction < 0 ? state.scroll > 0.5f : state.scroll < maxScroll - 0.5f;
                int colour = !enabled ? (arrowIdle & 0x00FFFFFF) | 0x60000000 : hot ? arrowHot : arrowIdle;
                float cx = ax + arrowWidth * 0.5f;
                float cy = top + tabHeight * 0.5f;
                float size = Math.min(arrowWidth, tabHeight) * 0.22f;
                drawList.addTriangleFilled(cx - direction * size, cy - size * 1.4f, cx + direction * size, cy,
                        cx - direction * size, cy + size * 1.4f, colour);
            }
        }
        state.scroll = Math.max(0.0f, Math.min(maxScroll, state.scroll));

        drawList.pushClipRect(left, y, regionRight, y + height, true);
        float cursor = left - state.scroll;
        for (int index = 0; index < scenes.size(); index++) {
            float tabLeft = cursor;
            float tabRight = cursor + widths[index];
            cursor = tabRight + gap;
            float visibleLeft = Math.max(tabLeft, left);
            float visibleRight = Math.min(tabRight, regionRight);
            if (visibleRight - visibleLeft < 1.0f) {
                continue;
            }
            if (index == 0 || Float.isNaN(debugTabX)) {
                debugTabX = (visibleLeft + visibleRight) * 0.5f;
                debugTabY = top + tabHeight * 0.5f;
            }
            ImGui.setCursorScreenPos(visibleLeft, top);
            boolean clicked = ImGui.invisibleButton("##ChromeSceneTab" + index, visibleRight - visibleLeft, tabHeight);
            boolean hovered = ImGui.isItemHovered();
            // On release: Dear ImGui closes popups at the end of a right-click frame.
            if (hovered && ImGui.isMouseReleased(1)) {
                state.target = index;
                ImGui.openPopup("##ChromeSceneMenu");
            } else if (hovered && ImGui.isMouseDoubleClicked(0)) {
                state.target = index;
                state.openRename = true;
            }
            boolean selected = index == current;
            int background = selected ? active : hovered ? hoveredColour : tab;
            drawList.addRectFilled(tabLeft, top, tabRight, top + tabHeight, background, rounding, ROUND_TOP);
            if (selected) {
                drawList.addLine(tabLeft + rounding * 0.5f, top + 1.0f, tabRight - rounding * 0.5f, top + 1.0f,
                        accent, Math.max(1.0f, 2.0f * k));
            }
            drawList.addText(tabLeft + padX, top + (tabHeight - font) * 0.5f,
                    selected || hovered ? activeText : text, scenes.get(index));
            if (clicked && !selected) {
                host.selectScene(index);
            }
        }
        drawList.popClipRect();

        // Fade the edges that hide more tabs.
        float fade = Math.min(18.0f * k, regionWidth * 0.25f);
        int clear = backdrop & 0x00FFFFFF;
        if (state.scroll > 0.5f) {
            drawList.addRectFilledMultiColor(left, top, left + fade, top + tabHeight, backdrop, clear, clear, backdrop);
        }
        if (state.scroll < maxScroll - 0.5f) {
            drawList.addRectFilledMultiColor(regionRight - fade, top, regionRight, top + tabHeight,
                    clear, backdrop, backdrop, clear);
        }

        // "+" right after the last tab, or pinned at the end when scrolling.
        float plusLeft = overflow ? right - plusWidth : Math.min(left + total + gap, right - plusWidth);
        ImGui.setCursorScreenPos(plusLeft, top);
        boolean plusClicked = ImGui.invisibleButton("##ChromeSceneAdd", plusWidth, tabHeight);
        boolean plusHovered = ImGui.isItemHovered();
        drawList.addRectFilled(plusLeft, top, plusLeft + plusWidth, top + tabHeight, plusHovered ? hoveredColour : tab,
                rounding, ROUND_TOP);
        drawList.addText(plusLeft + (plusWidth - ImGui.calcTextSizeX("+")) * 0.5f, top + (tabHeight - font) * 0.5f,
                plusHovered ? activeText : text, "+");
        if (plusClicked) {
            host.addScene();
        }
        tooltip(I18n.get("flashback.new_scene"));

        sceneMenus(host, state, scenes);
    }

    /** Flashback's scene actions (rename, new, delete forever) for the tab that was right-clicked. */
    private static void sceneMenus(ChromeHost host, TabState state, List<String> scenes) {
        int popupFlags = ImGuiWindowFlags.NoMove | ImGuiWindowFlags.NoSavedSettings;
        boolean valid = state.target >= 0 && state.target < scenes.size();
        if (ImGui.beginPopup("##ChromeSceneMenu", popupFlags)) {
            if (!valid) {
                ImGui.closeCurrentPopup();
            } else {
                ImGui.textDisabled(scenes.get(state.target));
                ImGui.separator();
                if (ImGui.menuItem("\ue3c9 " + I18n.get("flashback.rename"))) {
                    state.openRename = true;
                }
                if (ImGui.menuItem("\ue148 " + I18n.get("flashback.new_scene"))) {
                    host.addScene();
                }
                boolean deletable = host.canDeleteScene(state.target);
                ImGui.beginDisabled(!deletable);
                if (ImGui.menuItem("\ue92b " + I18n.get("flashback.delete_forever"))) {
                    state.openDelete = true;
                }
                ImGui.endDisabled();
            }
            ImGui.endPopup();
        }

        if (state.openRename && valid) {
            state.name = new ImString(scenes.get(state.target), 256);
            ImGui.openPopup("##ChromeSceneRename");
            state.focusRename = true;
        }
        state.openRename = false;
        if (ImGui.beginPopup("##ChromeSceneRename", popupFlags)) {
            if (!valid) {
                ImGui.closeCurrentPopup();
            } else {
                if (state.focusRename) {
                    ImGui.setKeyboardFocusHere();
                    state.focusRename = false;
                }
                ImGui.inputText(I18n.get("flashback.name"), state.name);
                boolean confirm = ImGui.button(I18n.get("flashback.rename")) || ImGui.isKeyPressed(ImGuiKey.Enter, false)
                        || ImGui.isKeyPressed(ImGuiKey.KeypadEnter, false);
                if (confirm) {
                    String name = state.name.get().trim();
                    if (!name.isEmpty()) {
                        host.renameScene(state.target, name);
                        ImGui.closeCurrentPopup();
                    }
                }
                ImGui.sameLine();
                if (ImGui.button(I18n.get("gui.cancel"))) {
                    ImGui.closeCurrentPopup();
                }
            }
            ImGui.endPopup();
        }

        if (state.openDelete && valid) {
            ImGui.openPopup("##ChromeSceneDelete");
        }
        state.openDelete = false;
        if (ImGui.beginPopup("##ChromeSceneDelete", popupFlags)) {
            if (!valid || !host.canDeleteScene(state.target)) {
                ImGui.closeCurrentPopup();
            } else {
                ImGui.textUnformatted(I18n.get("flashback.delete_scene_confirm1"));
                ImGui.textUnformatted(I18n.get("flashback.delete_scene_confirm2"));
                ImGui.textUnformatted(I18n.get("flashback.delete_scene_confirm3"));
                if (ImGui.button(I18n.get("flashback.delete_forever"))) {
                    host.deleteScene(state.target);
                    ImGui.closeCurrentPopup();
                }
                ImGui.sameLine();
                if (ImGui.button(I18n.get("gui.cancel"))) {
                    ImGui.closeCurrentPopup();
                }
            }
            ImGui.endPopup();
        }
    }

    // ---------------------------------------------------------------- shared bits

    private static boolean iconButton(UiTheme theme, String id, String icon, float x, float y, float width, float height,
                                      boolean on, String block, float k) {
        ImGui.setCursorScreenPos(x, y);
        boolean clicked = ImGui.invisibleButton(id, Math.max(1.0f, width), Math.max(1.0f, height));
        boolean hovered = ImGui.isItemHovered();
        ImDrawList drawList = ImGui.getWindowDrawList();
        if (on) {
            drawList.addRectFilled(x, y, x + width, y + height,
                    theme.abgr(block + ".active_background", style(theme, ImGuiCol.ButtonActive)), 4.0f * k, ROUND_ALL);
        } else if (hovered) {
            drawList.addRectFilled(x, y, x + width, y + height, style(theme, ImGuiCol.ButtonHovered), 4.0f * k, ROUND_ALL);
        }
        int colour = on || hovered
                ? theme.abgr(block + ".icon_active", style(theme, ImGuiCol.Text))
                : theme.abgr(block + ".icon", style(theme, ImGuiCol.TextDisabled));
        // Flashback merges its icon font with a downward glyph offset; centre on the visible glyph.
        float iconWidth = ImGui.calcTextSizeX(icon);
        float iconHeight = ImGui.getFontSize();
        drawList.addText(x + (width - iconWidth) * 0.5f, y + (height - iconHeight) * 0.5f - iconHeight * 0.12f, colour, icon);
        return clicked;
    }

    private static void activate(ChromeHost host, String item) {
        if (isWindowToggle(item)) {
            host.toggle(item);
        } else {
            host.run(item);
        }
    }

    private static boolean isWindowToggle(String item) {
        return switch (item) {
            case "visuals", "player_list", "movement", "render_filter" -> true;
            default -> false;
        };
    }

    private static String icon(String item) {
        return switch (item) {
            case "visuals" -> "";
            case "player_list" -> "";
            case "movement" -> "";
            case "render_filter" -> "";
            case "export" -> "";
            case "screenshot" -> "";
            case "preferences" -> "";
            case "hide_ui" -> "";
            default -> "";
        };
    }

    /** Flashback's own translation for every item that has one. */
    private static String label(String item) {
        String key = switch (item) {
            case "rule_of_thirds" -> "flashback.rule_of_thirds_guide";
            case "center_guide" -> "flashback.center_guide";
            case "camera_path" -> "flashback.camera_path";
            case "visuals" -> "flashback.visuals";
            case "player_list" -> "flashback.player_list";
            case "movement" -> "flashback.movement";
            case "render_filter" -> "flashback.render_filter";
            case "export" -> "flashback.menu.file.export_video";
            case "screenshot" -> "flashback.export_screenshot";
            case "preferences" -> "flashback.preferences";
            case "hide_ui" -> "flashback.hide_replay_ui";
            case "sizing" -> "flashback.sizing";
            case "aspect_ratio" -> "flashback.aspect";
            default -> "flashback_ui_studio.chrome." + item;
        };
        return I18n.get(key);
    }

    /**
     * Index 0 is Flashback's "Keep Aspect Ratio", then its fixed ratios. {@code compact}
     * drops the description, "16:9 (HDTV)" becoming "16:9", for the closed combo.
     */
    private static String aspectLabel(int index, boolean compact) {
        AspectRatio[] ratios = AspectRatio.values();
        if (index <= 0 || index > ratios.length) {
            return Sizing.KEEP_ASPECT_RATIO.text();
        }
        String text = ratios[index - 1].text();
        int bracket = text.indexOf(" (");
        return compact && bracket > 0 ? text.substring(0, bracket) : text;
    }

    private static void tooltip(String text) {
        if (ImGui.isItemHovered()) {
            ImGui.setTooltip(text);
        }
    }

    private static int style(UiTheme theme, int slot) {
        return FlashbackStyleBridge.color(theme, slot);
    }

    private EditorChrome() {
    }
}
