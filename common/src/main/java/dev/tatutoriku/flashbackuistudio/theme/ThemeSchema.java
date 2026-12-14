package dev.tatutoriku.flashbackuistudio.theme;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Every property the theme language understands. A theme only overrides the properties
 * it names: anything left out keeps Flashback's own value, so an empty file is exactly
 * Flashback's stock look.
 */
public final class ThemeSchema {
    public enum Type { COLOR, NUMBER, VECTOR, BOOLEAN, CHOICE, LIST, STRING }

    public record Property(String block, String name, Type type, float min, float max, List<String> choices) {
        public String key() {
            return block + "." + name;
        }
    }

    /** Dear ImGui colour slots in index order, as snake_case names for the {@code colors} block. */
    public static final List<String> IMGUI_COLORS = List.of(
            "text", "text_disabled", "window_bg", "child_bg", "popup_bg", "border", "border_shadow",
            "frame_bg", "frame_bg_hovered", "frame_bg_active", "title_bg", "title_bg_active",
            "title_bg_collapsed", "menu_bar_bg", "scrollbar_bg", "scrollbar_grab", "scrollbar_grab_hovered",
            "scrollbar_grab_active", "check_mark", "slider_grab", "slider_grab_active", "button",
            "button_hovered", "button_active", "header", "header_hovered", "header_active", "separator",
            "separator_hovered", "separator_active", "resize_grip", "resize_grip_hovered",
            "resize_grip_active", "tab_hovered", "tab", "tab_selected", "tab_selected_overline",
            "tab_dimmed", "tab_dimmed_selected", "tab_dimmed_selected_overline", "docking_preview",
            "docking_empty_bg", "plot_lines", "plot_lines_hovered", "plot_histogram",
            "plot_histogram_hovered", "table_header_bg", "table_border_strong", "table_border_light",
            "table_row_bg", "table_row_bg_alt", "text_selected_bg", "drag_drop_target", "nav_highlight",
            "nav_windowing_highlight", "nav_windowing_dim_bg", "modal_window_dim_bg");

    /** Flashback's keyframe interpolation types, as used in {@code keyframe_shape_<type>}. */
    public static final List<String> INTERPOLATIONS = List.of("smooth", "linear", "ease_in", "ease_out",
            "ease_in_out", "hold", "hermite");

    /** Widgets the {@code toolbar} block can place, in its {@code left} / {@code center} / {@code right} lists. */
    public static final List<String> TOOLBAR_ITEMS = List.of("scene", "aspect_ratio", "sizing", "rule_of_thirds",
            "center_guide", "camera_path", "export", "screenshot", "preferences", "player_list", "movement",
            "render_filter", "hide_ui", "separator");

    /** Buttons the {@code side_icons} block can show. */
    public static final List<String> SIDE_ITEMS = List.of("visuals", "player_list", "movement", "render_filter",
            "export", "screenshot", "preferences", "hide_ui", "separator");

    public static final List<String> BLOCKS = List.of("palette", "style", "colors", "layout", "timeline", "viewport",
            "toolbar", "statusbar", "side_icons", "transport");

    private static final Map<String, Property> PROPERTIES = new LinkedHashMap<>();
    private static final Map<String, String> ALIASES = Map.of("layout.toolbar_height", "layout.menu_bar_height");

    static {
        for (String name : List.of("background", "surface", "surface_alt", "accent", "accent_hover",
                "text", "text_muted", "border", "danger")) {
            color("palette", name);
        }

        for (String name : List.of("window_rounding", "child_rounding", "popup_rounding", "frame_rounding",
                "grab_rounding", "tab_rounding", "scrollbar_rounding")) {
            number("style", name, 0, 24);
        }
        for (String name : List.of("border_size", "window_border_size", "child_border_size",
                "popup_border_size", "frame_border_size", "tab_border_size")) {
            number("style", name, 0, 4);
        }
        vector("style", "window_padding", 0, 40);
        vector("style", "frame_padding", 0, 30);
        vector("style", "item_spacing", 0, 30);
        vector("style", "item_inner_spacing", 0, 30);
        vector("style", "cell_padding", 0, 30);
        vector("style", "window_title_align", 0, 1);
        vector("style", "button_text_align", 0, 1);
        vector("style", "selectable_text_align", 0, 1);
        number("style", "indent_spacing", 0, 60);
        number("style", "scrollbar_size", 2, 30);
        number("style", "grab_min_size", 2, 30);

        for (String name : IMGUI_COLORS) {
            color("colors", name);
        }

        number("layout", "timeline_height", 80, 900);
        number("layout", "sidebar_width", 120, 900);
        number("layout", "menu_bar_height", 16, 64);
        bool("layout", "hide_tab_bars");

        for (String name : List.of("background", "header_background", "ruler_background", "row_alt",
                "row_separator", "line", "tick", "ruler_text", "ruler_subtext", "playhead", "playhead_label",
                "playhead_label_text", "controls", "controls_slow", "controls_fast", "keyframe",
                "keyframe_selected", "keyframe_outline", "track_bar", "track_bar_border", "icon",
                "zoom_bar", "zoom_track", "zoom_handle", "selection_fill", "selection_border",
                "export_fill", "export_edge")) {
            color("timeline", name);
        }
        number("timeline", "header_width", 120, 480);
        number("timeline", "keyframe_size", 3, 16);
        number("timeline", "track_bar_rounding", 0, 12);
        number("timeline", "row_height", 16, 80);
        bool("timeline", "scene_tabs");
        bool("timeline", "playhead_on_top");
        for (String name : List.of("scene_tab", "scene_tab_hovered", "scene_tab_active", "scene_tab_text",
                "scene_tab_text_active", "scene_tab_accent")) {
            color("timeline", name);
        }
        List<String> shapes = List.of("default", "circle", "diamond", "square", "triangle",
                "ease_in", "ease_out", "ease_in_out");
        choice("timeline", "keyframe_shape", shapes);
        for (String interpolation : INTERPOLATIONS) {
            choice("timeline", "keyframe_shape_" + interpolation, shapes);
        }

        color("viewport", "background");
        color("viewport", "frame_border");
        color("viewport", "guide");

        // Extra chrome this mod adds around Flashback. A block is shown as soon as it names
        // any property; "enabled = false" hides it again.
        bool("toolbar", "enabled");
        number("toolbar", "height", 20, 64);
        list("toolbar", "left", TOOLBAR_ITEMS);
        list("toolbar", "center", TOOLBAR_ITEMS);
        list("toolbar", "right", TOOLBAR_ITEMS);
        color("toolbar", "background");
        color("toolbar", "border");

        bool("statusbar", "enabled");
        number("statusbar", "height", 16, 48);
        string("statusbar", "left");
        string("statusbar", "center");
        string("statusbar", "right");
        color("statusbar", "background");
        color("statusbar", "text");
        color("statusbar", "border");

        bool("side_icons", "enabled");
        choice("side_icons", "side", List.of("right", "left"));
        number("side_icons", "width", 24, 72);
        list("side_icons", "items", SIDE_ITEMS);
        color("side_icons", "background");
        color("side_icons", "icon");
        color("side_icons", "icon_active");
        color("side_icons", "active_background");
        color("side_icons", "border");

        bool("transport", "enabled");
        number("transport", "height", 24, 64);
        bool("transport", "speed_combo");
        color("transport", "background");
        color("transport", "time");
        color("transport", "time_total");
        color("transport", "button");
        color("transport", "button_hovered");
        color("transport", "play_button");
        color("transport", "play_icon");
        color("transport", "border");
    }

    public static Property find(String block, String name) {
        String key = block + "." + name;
        return PROPERTIES.get(ALIASES.getOrDefault(key, key));
    }

    public static boolean isBlock(String name) {
        return BLOCKS.contains(name);
    }

    public static Iterable<Property> all() {
        return PROPERTIES.values();
    }

    private static void color(String block, String name) {
        put(new Property(block, name, Type.COLOR, 0, 0, List.of()));
    }

    private static void number(String block, String name, float min, float max) {
        put(new Property(block, name, Type.NUMBER, min, max, List.of()));
    }

    private static void vector(String block, String name, float min, float max) {
        put(new Property(block, name, Type.VECTOR, min, max, List.of()));
    }

    private static void bool(String block, String name) {
        put(new Property(block, name, Type.BOOLEAN, 0, 0, List.of()));
    }

    private static void choice(String block, String name, List<String> choices) {
        put(new Property(block, name, Type.CHOICE, 0, 0, choices));
    }

    private static void list(String block, String name, List<String> choices) {
        put(new Property(block, name, Type.LIST, 0, 0, choices));
    }

    private static void string(String block, String name) {
        put(new Property(block, name, Type.STRING, 0, 0, List.of()));
    }

    private static void put(Property property) {
        PROPERTIES.put(property.key(), property);
    }

    private ThemeSchema() {
    }
}
