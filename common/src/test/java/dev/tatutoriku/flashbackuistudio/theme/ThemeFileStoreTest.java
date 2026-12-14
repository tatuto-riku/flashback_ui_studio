package dev.tatutoriku.flashbackuistudio.theme;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ThemeFileStoreTest {
    @TempDir
    Path directory;

    @Test
    void missingThemeStartsWithProEditor() throws Exception {
        Path theme = directory.resolve("config/theme.fuis");

        ThemeFileStore.LoadedTheme loaded = ThemeFileStore.loadOrCreate(theme);

        assertTrue(loaded.valid());
        assertEquals(TemplateLibrary.defaultTemplate().source(), loaded.source());
        assertEquals("builtin:pro_editor", TemplateLibrary.defaultTemplate().id());
        assertEquals(loaded.source(), Files.readString(theme, StandardCharsets.UTF_8));
    }

    @Test
    void existingCustomThemeIsPreserved() throws Exception {
        Path theme = directory.resolve("theme.fuis");
        String custom = """
                palette {
                  accent = #123456;
                }
                """;
        Files.writeString(theme, custom, StandardCharsets.UTF_8);

        ThemeFileStore.LoadedTheme loaded = ThemeFileStore.loadOrCreate(theme);

        assertTrue(loaded.valid());
        assertEquals(custom, loaded.source());
        assertEquals(custom, Files.readString(theme, StandardCharsets.UTF_8));
    }

    @Test
    void saveBacksUpLastValidThemeAndRejectsInvalidSource() throws Exception {
        Path theme = directory.resolve("theme.fuis");
        Path backup = directory.resolve("theme.fuis.bak");
        String previous = """
                palette {
                  accent = #123456;
                }
                """;
        Files.writeString(theme, previous, StandardCharsets.UTF_8);

        ThemeFileStore.save(theme, backup, """
                palette {
                  accent = #abcdef;
                }
                """);

        assertEquals(previous, Files.readString(backup, StandardCharsets.UTF_8));
        assertFalse(Files.readString(theme, StandardCharsets.UTF_8).equals(previous));
        String saved = Files.readString(theme, StandardCharsets.UTF_8);
        assertThrows(IOException.class, () -> ThemeFileStore.save(theme, backup, "palette {"));
        assertEquals(saved, Files.readString(theme, StandardCharsets.UTF_8));
    }
}
