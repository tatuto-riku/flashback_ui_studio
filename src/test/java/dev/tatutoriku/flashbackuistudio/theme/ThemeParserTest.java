package dev.tatutoriku.flashbackuistudio.theme;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ThemeParserTest {
    @Test
    void emptySourceOverridesNothing() {
        ThemeParseResult result = ThemeParser.parse("");

        assertTrue(result.successful());
        assertTrue(result.diagnostics().isEmpty());
        assertTrue(result.theme().isEmpty());
    }

    @Test
    void defaultSourceIsValidProEditor() {
        ThemeParseResult result = ThemeParser.parse(TemplateLibrary.defaultTemplate().source());

        assertTrue(result.successful());
        assertTrue(result.diagnostics().isEmpty());
        assertFalse(result.theme().isEmpty());
    }

    @Test
    void parsesEveryValueKind() {
        ThemeParseResult result = ThemeParser.parse("""
                palette {
                  accent = #7c6cff;
                }
                style {
                  window_padding = [12, 10];
                }
                colors {
                  button_hovered = #11223344;
                }
                layout {
                  hide_tab_bars = true;
                  toolbar_height = 28;
                }
                timeline {
                  keyframe_shape = diamond;
                  keyframe_shape_hold = ease_in_out;
                }
                """);

        assertTrue(result.diagnostics().isEmpty(), () -> result.diagnostics().toString());
        UiTheme theme = result.theme();
        assertEquals(0xFF7C6CFF, theme.color("palette.accent"));
        assertEquals(new UiTheme.Vec2(12.0f, 10.0f), theme.vector("style.window_padding"));
        assertEquals(0x44112233, theme.color("colors.button_hovered"));
        assertTrue(theme.flag("layout.hide_tab_bars"));
        assertEquals(28.0f, theme.number("layout.menu_bar_height"));
        assertEquals("diamond", theme.choice("timeline.keyframe_shape", "default"));
        assertEquals("ease_in_out", theme.choice("timeline.keyframe_shape_hold", "default"));
        assertNull(theme.color("palette.background"));
    }

    @Test
    void reportsInvalidColorWithoutThrowing() {
        ThemeParseResult result = ThemeParser.parse("""
                palette {
                  accent = purple;
                }
                """);

        assertFalse(result.successful());
        assertEquals(2, result.diagnostics().getFirst().line());
    }

    @Test
    void rejectsUnknownChoice() {
        ThemeParseResult result = ThemeParser.parse("""
                timeline {
                  keyframe_shape = star;
                }
                """);

        assertFalse(result.successful());
    }

    @Test
    void warnsAboutUnknownPropertiesButKeepsPreviewValid() {
        ThemeParseResult result = ThemeParser.parse("""
                layout {
                  timeline_height = 300;
                  future_feature = 1;
                }
                """);

        assertTrue(result.successful());
        assertEquals(1, result.diagnostics().size());
        assertEquals(300.0f, result.theme().number("layout.timeline_height"));
    }

    @Test
    void parsesChromeListsAndText() {
        ThemeParseResult result = ThemeParser.parse("""
                toolbar {
                  left = [scene, aspect_ratio, separator];
                  right = [];
                }
                statusbar {
                  left = "{replay} // not a comment";  // but this is
                }
                """);

        assertTrue(result.successful(), result.diagnostics().toString());
        assertEquals(java.util.List.of("scene", "aspect_ratio", "separator"), result.theme().list("toolbar.left"));
        assertTrue(result.theme().list("toolbar.right").isEmpty());
        assertEquals("{replay} // not a comment", result.theme().text("statusbar.left"));
        assertTrue(result.theme().blockEnabled("toolbar"));
        assertTrue(result.theme().blockEnabled("statusbar"));
        assertFalse(result.theme().blockEnabled("transport"));
    }

    @Test
    void rejectsUnknownListItemsAndUnquotedText() {
        ThemeParseResult result = ThemeParser.parse("""
                side_icons {
                  items = [visuals, teleport];
                }
                statusbar {
                  left = {time};
                }
                """);

        assertFalse(result.successful());
        assertEquals(2, result.diagnostics().size());
    }
}
