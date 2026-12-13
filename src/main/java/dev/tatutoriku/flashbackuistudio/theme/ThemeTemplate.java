package dev.tatutoriku.flashbackuistudio.theme;

import java.nio.file.Path;

/**
 * A theme that can be loaded into the studio editor from the template gallery.
 *
 * @param id          stable identifier ("builtin:&lt;key&gt;" or "user:&lt;file name&gt;")
 * @param name        display name
 * @param description short description, may be empty
 * @param source      complete theme source
 * @param theme       parsed theme (defaults when the source has errors)
 * @param valid       whether the source parsed without errors
 * @param path        file backing a user template, {@code null} for built-ins
 */
public record ThemeTemplate(
        String id,
        String name,
        String description,
        String source,
        UiTheme theme,
        boolean valid,
        Path path
) {
    public boolean builtIn() {
        return path == null;
    }

    static ThemeTemplate of(String id, String name, String description, String source, Path path) {
        ThemeParseResult result = ThemeParser.parse(source);
        return new ThemeTemplate(id, name, description, source,
                result.successful() ? result.theme() : UiTheme.defaults(), result.successful(), path);
    }
}
