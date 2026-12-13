package dev.tatutoriku.flashbackuistudio.theme;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Persistence boundary for the active theme, independent of Fabric and UI state. */
final class ThemeFileStore {
    static LoadedTheme loadOrCreate(Path path) throws IOException {
        if (Files.notExists(path)) {
            AtomicFileStorage.writeUtf8(path, TemplateLibrary.defaultTemplate().source());
        }
        String source = Files.readString(path, StandardCharsets.UTF_8);
        ThemeParseResult parsed = ThemeParser.parse(source);
        UiTheme theme = parsed.successful() ? parsed.theme() : TemplateLibrary.defaultTemplate().theme();
        return new LoadedTheme(source, theme, parsed.successful());
    }

    static UiTheme save(Path path, Path backupPath, String source) throws IOException {
        ThemeParseResult parsed = ThemeParser.parse(source);
        if (!parsed.successful()) {
            throw new IOException("Refusing to save a theme with parse errors");
        }
        backupIfValid(path, backupPath);
        AtomicFileStorage.writeUtf8(path, source);
        return parsed.theme();
    }

    static void backupIfValid(Path path, Path backupPath) throws IOException {
        if (!Files.isRegularFile(path)) {
            return;
        }
        String previous = Files.readString(path, StandardCharsets.UTF_8);
        if (ThemeParser.parse(previous).successful()) {
            AtomicFileStorage.writeUtf8(backupPath, previous);
        }
    }

    record LoadedTheme(String source, UiTheme theme, boolean valid) {
    }

    private ThemeFileStore() {
    }
}
