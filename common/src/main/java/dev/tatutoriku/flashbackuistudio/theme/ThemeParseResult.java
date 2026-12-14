package dev.tatutoriku.flashbackuistudio.theme;

import java.util.List;

public record ThemeParseResult(UiTheme theme, List<ThemeDiagnostic> diagnostics) {
    public boolean successful() {
        return diagnostics.stream().noneMatch(diagnostic ->
                diagnostic.severity() == ThemeDiagnostic.Severity.ERROR);
    }
}

