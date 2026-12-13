package dev.tatutoriku.flashbackuistudio.theme;

import dev.tatutoriku.flashbackuistudio.FlashbackUiStudioClient;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Built-in theme presets plus user templates stored as {@code .fuis} files in
 * {@code config/flashback-ui-studio/templates}.
 */
public final class TemplateLibrary {
    private static final String EXTENSION = ".fuis";
    public static final String DEFAULT_TEMPLATE_ID = "builtin:pro_editor";

    /** Flashback's stock look: an empty theme intentionally overrides nothing. */
    private static final String FLASHBACK_DEFAULT = "";

    /** Charcoal desktop video editor: grey panels, blue selection, orange playhead, clip bars. */
    private static final String PRO_EDITOR = """
            // Pro Editor - a desktop video editor look
            palette {
              background = #1e1e1e;
              surface = #252526;
              surface_alt = #2d2d2d;
              accent = #3b82f6;
              accent_hover = #4c8df6;
              text = #d8d8d8;
              text_muted = #8a8a8a;
              border = #333333;
              danger = #e5534b;
            }

            // Floating windows (Player List, Export, ...) and every popup get soft
            // rounded corners; docked panels stay square like a desktop editor.
            style {
              window_rounding = 10;
              child_rounding = 6;
              popup_rounding = 10;
              frame_rounding = 6;
              grab_rounding = 6;
              tab_rounding = 4;
              scrollbar_rounding = 8;
              window_border_size = 1;
              popup_border_size = 1;
              child_border_size = 1;
              frame_border_size = 0;
              tab_border_size = 0;
              window_padding = [12, 10];
              frame_padding = [10, 5];
              item_spacing = [8, 7];
              item_inner_spacing = [7, 5];
              cell_padding = [6, 4];
              indent_spacing = 16;
              scrollbar_size = 10;
              grab_min_size = 12;
              window_title_align = [0.5, 0.5];
              selectable_text_align = [0, 0.5];
            }

            colors {
              menu_bar_bg = #1b1b1b;
              title_bg = #1f1f21;
              title_bg_active = #26272b;
              title_bg_collapsed = #1b1b1b;
              popup_bg = #242528f8;
              border = #3a3b40;
              frame_bg = #2c2c2f;
              frame_bg_hovered = #35363a;
              frame_bg_active = #2f3a4c;
              button = #303136;
              button_hovered = #3b3d44;
              button_active = #3b82f6;
              header = #2c3a52;
              header_hovered = #33507e;
              header_active = #3b82f6;
              check_mark = #6aa1f8;
              slider_grab = #4c8df6;
              slider_grab_active = #6aa1f8;
              separator = #34353a;
              tab = #1b1b1b;
              tab_hovered = #2d2d2d;
              tab_selected = #1e1e1e;
              tab_selected_overline = #3b82f6;
              tab_dimmed = #1b1b1b;
              tab_dimmed_selected = #1e1e1e;
              scrollbar_bg = #00000000;
              scrollbar_grab = #3a3a3e;
              scrollbar_grab_hovered = #4a4a50;
              scrollbar_grab_active = #5a5a62;
              table_header_bg = #2a2b30;
              table_row_bg_alt = #ffffff06;
              docking_empty_bg = #141414;
              text_selected_bg = #3b82f660;
              nav_highlight = #3b82f6;
              modal_window_dim_bg = #000000a0;
            }

            layout {
              timeline_height = 280;
              sidebar_width = 300;
              menu_bar_height = 24;
              hide_tab_bars = true;
            }

            timeline {
              background = #1e1e1e;
              header_background = #1a1a1a;
              ruler_background = #1a1a1a;
              header_width = 220;
              row_height = 28;          // taller track rows (Flashback: about 24)
              scene_tabs = true;        // Scene 1 | Scene 2 | + above the track list
              scene_tab = #1a1a1a;
              scene_tab_hovered = #262626;
              scene_tab_active = #252526;
              scene_tab_text = #8a8a8a;
              scene_tab_text_active = #e6e6e6;
              scene_tab_accent = #3b82f6;
              row_alt = #ffffff05;
              row_separator = #2a2a2a;  // the line Flashback draws under each track
              line = #2f2f2f;
              tick = #4a4a4a;
              ruler_text = #9a9a9a;
              ruler_subtext = #6a6a6a;
              playhead = #f5a524;
              playhead_label = #f5a524;
              playhead_label_text = #1a1a1a;
              controls = #d0d0d0;
              controls_slow = #6aa1f8;
              controls_fast = #f5a524;
              keyframe = #4cc38a;
              keyframe_selected = #f5a524;
              keyframe_outline = #10161c;
              // Like stock Flashback, the glyph follows the interpolation type
              // (smooth = circle, linear = diamond, hold = square, ...). Override per type:
              // keyframe_shape_smooth = diamond;
              keyframe_size = 8;
              track_bar = #284a78;
              track_bar_border = #3d6db0;
              track_bar_rounding = 4;
              icon = #9a9a9a;
              zoom_bar = #bdbdbd;
              zoom_track = #2a2a2a;
              zoom_handle = #ffffff;
              selection_fill = #3b82f633;
              selection_border = #3b82f6;
              export_fill = #3b82f630;
              export_edge = #3b82f6;
            }

            viewport {
              background = #141414;
              frame_border = #3b82f6;
              guide = #ffffff55;
            }

            // Chrome added by UI Studio around Flashback's editor
            toolbar {
              height = 34;
              left = [scene, aspect_ratio, separator, rule_of_thirds, center_guide, camera_path];
              right = [screenshot, export, preferences];
              background = #1b1b1b;
              border = #2a2a2a;
            }

            side_icons {
              side = right;
              width = 38;
              items = [visuals, player_list, movement, render_filter, separator, hide_ui];
              background = #1b1b1b;
              border = #2a2a2a;
              icon = #8a8a8a;
              icon_active = #ffffff;
              active_background = #2f4f7f;
            }

            transport {
              height = 36;
              background = #1e1e1e;
              border = #2a2a2a;
              time = #f5a524;
              time_total = #8a8a8a;
              button = #d0d0d0;
              button_hovered = #333333;
              play_button = #3b82f6;
              play_icon = #ffffff;
            }

            statusbar {
              height = 22;
              left = "{replay}  ·  {scene}";
              right = "{state}  {speed}   {time} / {duration}";
              background = #1b1b1b;
              border = #2a2a2a;
              text = #8a8a8a;
            }
            """;

    private static final List<ThemeTemplate> BUILT_INS = List.of(
            builtIn("flashback_default", "Flashback Default", FLASHBACK_DEFAULT),
            builtIn("pro_editor", "Pro Editor", PRO_EDITOR)
    );

    private static List<ThemeTemplate> userTemplates = List.of();

    public static List<ThemeTemplate> builtIns() {
        return BUILT_INS;
    }

    public static ThemeTemplate defaultTemplate() {
        return BUILT_INS.stream()
                .filter(template -> DEFAULT_TEMPLATE_ID.equals(template.id()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Missing default template " + DEFAULT_TEMPLATE_ID));
    }

    public static List<ThemeTemplate> userTemplates() {
        return userTemplates;
    }

    public static Path directory() {
        return ThemeManager.themePath().getParent().resolve("templates");
    }

    public static void reload() {
        List<ThemeTemplate> loaded = new ArrayList<>();
        Path directory = directory();
        if (Files.isDirectory(directory)) {
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(directory, "*" + EXTENSION)) {
                for (Path file : stream) {
                    try {
                        String source = Files.readString(file, StandardCharsets.UTF_8);
                        String fileName = file.getFileName().toString();
                        String name = fileName.substring(0, fileName.length() - EXTENSION.length());
                        loaded.add(ThemeTemplate.of("user:" + fileName, name, "", source, file));
                    } catch (IOException exception) {
                        FlashbackUiStudioClient.LOGGER.warn("Unable to read template {}", file, exception);
                    }
                }
            } catch (IOException exception) {
                FlashbackUiStudioClient.LOGGER.warn("Unable to list templates", exception);
            }
        }
        loaded.sort(Comparator.comparing(template -> template.name().toLowerCase(Locale.ROOT)));
        userTemplates = List.copyOf(loaded);
    }

    /** Writes a user template, replacing a template with the same name. */
    public static ThemeTemplate save(String name, String source) throws IOException {
        String cleaned = sanitize(name);
        if (cleaned.isEmpty()) {
            throw new IOException("Template name is empty");
        }
        Files.createDirectories(directory());
        Path file = directory().resolve(cleaned + EXTENSION);
        backupValidFile(file);
        AtomicFileStorage.writeUtf8(file, source);
        reload();
        return userTemplates.stream()
                .filter(template -> file.equals(template.path()))
                .findFirst()
                .orElseThrow(() -> new IOException("Saved template could not be read back"));
    }

    private static void backupValidFile(Path file) throws IOException {
        ThemeFileStore.backupIfValid(file, file.resolveSibling(file.getFileName() + ".bak"));
    }

    public static void delete(ThemeTemplate template) throws IOException {
        if (template.builtIn()) {
            return;
        }
        Files.deleteIfExists(template.path());
        Files.deleteIfExists(template.path().resolveSibling(template.path().getFileName() + ".bak"));
        reload();
    }

    public static boolean exists(String name) {
        String cleaned = sanitize(name);
        return userTemplates.stream().anyMatch(template -> template.name().equalsIgnoreCase(cleaned));
    }

    public static String sanitize(String name) {
        String cleaned = name.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "").trim();
        while (cleaned.endsWith(".")) {
            cleaned = cleaned.substring(0, cleaned.length() - 1).trim();
        }
        return cleaned.length() > 48 ? cleaned.substring(0, 48).trim() : cleaned;
    }

    private static ThemeTemplate builtIn(String key, String name, String source) {
        return ThemeTemplate.of("builtin:" + key, name, "flashback_ui_studio.template." + key, source, null);
    }

    private TemplateLibrary() {
    }
}
