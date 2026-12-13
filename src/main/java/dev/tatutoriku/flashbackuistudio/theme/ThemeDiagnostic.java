package dev.tatutoriku.flashbackuistudio.theme;

public record ThemeDiagnostic(Severity severity, int line, int column, String message) {
    public enum Severity {
        ERROR,
        WARNING
    }
}

