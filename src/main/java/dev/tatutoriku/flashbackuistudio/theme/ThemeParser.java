package dev.tatutoriku.flashbackuistudio.theme;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ThemeParser {
    private static final Pattern BLOCK = Pattern.compile("([a-z_][a-z0-9_]*)\\s*\\{");
    private static final Pattern ASSIGNMENT = Pattern.compile("([a-z_][a-z0-9_]*)\\s*=\\s*(.+?)\\s*;?");
    private static final Pattern VECTOR = Pattern.compile("\\[\\s*(-?[0-9]+(?:\\.[0-9]+)?)\\s*,\\s*(-?[0-9]+(?:\\.[0-9]+)?)\\s*]");
    private static final Pattern NUMBER = Pattern.compile("-?[0-9]+(?:\\.[0-9]+)?");

    public static ThemeParseResult parse(String source) {
        Map<String, Object> values = new LinkedHashMap<>();
        List<ThemeDiagnostic> diagnostics = new ArrayList<>();
        String currentBlock = null;

        String[] lines = source.replace("\r", "").split("\n", -1);
        for (int index = 0; index < lines.length; index++) {
            int lineNumber = index + 1;
            String raw = lines[index];
            String line = stripComment(raw).trim();
            if (line.isEmpty()) {
                continue;
            }

            if (line.equals("}") || line.equals("};")) {
                if (currentBlock == null) {
                    error(diagnostics, lineNumber, firstContentColumn(raw), "Unexpected closing brace");
                }
                currentBlock = null;
                continue;
            }

            Matcher blockMatcher = BLOCK.matcher(line);
            if (blockMatcher.matches()) {
                if (currentBlock != null) {
                    error(diagnostics, lineNumber, firstContentColumn(raw), "Nested blocks are not supported");
                    continue;
                }
                String candidate = blockMatcher.group(1);
                if (!ThemeSchema.isBlock(candidate)) {
                    error(diagnostics, lineNumber, firstContentColumn(raw), "Unknown block '" + candidate
                            + "' (expected " + String.join(", ", ThemeSchema.BLOCKS) + ")");
                } else {
                    currentBlock = candidate;
                }
                continue;
            }

            if (currentBlock == null) {
                error(diagnostics, lineNumber, firstContentColumn(raw),
                        "Expected a block: " + String.join(", ", ThemeSchema.BLOCKS));
                continue;
            }

            Matcher assignmentMatcher = ASSIGNMENT.matcher(line);
            if (!assignmentMatcher.matches()) {
                error(diagnostics, lineNumber, firstContentColumn(raw), "Expected: property = value;");
                continue;
            }

            String name = assignmentMatcher.group(1);
            String value = assignmentMatcher.group(2).trim();
            int column = Math.max(1, raw.indexOf(name) + 1);
            ThemeSchema.Property property = ThemeSchema.find(currentBlock, name);
            if (property == null) {
                warning(diagnostics, lineNumber, column, "Unknown " + currentBlock + " property '" + name + "'");
                continue;
            }
            try {
                values.put(property.key(), parseValue(property, value));
            } catch (IllegalArgumentException exception) {
                error(diagnostics, lineNumber, column, exception.getMessage());
            }
        }

        if (currentBlock != null) {
            error(diagnostics, lines.length, 1, "Missing closing brace for '" + currentBlock + "'");
        }

        return new ThemeParseResult(new UiTheme(values), List.copyOf(diagnostics));
    }

    private static Object parseValue(ThemeSchema.Property property, String value) {
        return switch (property.type()) {
            case COLOR -> parseColor(value);
            case NUMBER -> parseRange(value, property.name(), property.min(), property.max());
            case VECTOR -> parseVector(value, property.name(), property.min(), property.max());
            case BOOLEAN -> parseBoolean(value, property.name());
            case CHOICE -> parseChoice(value, property);
            case LIST -> parseList(value, property);
            case STRING -> parseString(value, property.name());
        };
    }

    private static List<String> parseList(String value, ThemeSchema.Property property) {
        if (!value.startsWith("[") || !value.endsWith("]")) {
            throw new IllegalArgumentException("'" + property.name() + "' expects a list such as [a, b]");
        }
        String inner = value.substring(1, value.length() - 1).trim();
        List<String> items = new ArrayList<>();
        if (inner.isEmpty()) {
            return List.of();
        }
        for (String part : inner.split(",")) {
            String item = part.trim();
            if (!property.choices().contains(item)) {
                throw new IllegalArgumentException("Unknown item '" + item + "' in '" + property.name()
                        + "' (expected " + String.join(", ", property.choices()) + ")");
            }
            items.add(item);
        }
        return List.copyOf(items);
    }

    private static String parseString(String value, String name) {
        if (value.length() < 2 || !value.startsWith("\"") || !value.endsWith("\"")) {
            throw new IllegalArgumentException("'" + name + "' expects text in quotes, such as \"{time}\"");
        }
        String body = value.substring(1, value.length() - 1);
        if (body.length() > 200) {
            throw new IllegalArgumentException("'" + name + "' is too long (200 characters at most)");
        }
        return body.replace("\\\"", "\"");
    }

    private static int parseColor(String value) {
        if (!value.matches("#[0-9a-fA-F]{6}([0-9a-fA-F]{2})?")) {
            throw new IllegalArgumentException("Expected a color such as #7c6cff or #7c6cffff");
        }
        String hex = value.substring(1);
        int red = Integer.parseInt(hex.substring(0, 2), 16);
        int green = Integer.parseInt(hex.substring(2, 4), 16);
        int blue = Integer.parseInt(hex.substring(4, 6), 16);
        int alpha = hex.length() == 8 ? Integer.parseInt(hex.substring(6, 8), 16) : 255;
        return (alpha << 24) | (red << 16) | (green << 8) | blue;
    }

    private static float parseRange(String value, String name, float minimum, float maximum) {
        if (!NUMBER.matcher(value).matches()) {
            throw new IllegalArgumentException("'" + name + "' expects a number");
        }
        float parsed = Float.parseFloat(value);
        if (!Float.isFinite(parsed) || parsed < minimum || parsed > maximum) {
            throw new IllegalArgumentException(String.format(Locale.ROOT,
                    "'%s' must be between %.0f and %.0f", name, minimum, maximum));
        }
        return parsed;
    }

    private static UiTheme.Vec2 parseVector(String value, String name, float minimum, float maximum) {
        Matcher matcher = VECTOR.matcher(value);
        if (!matcher.matches()) {
            throw new IllegalArgumentException("'" + name + "' expects [x, y]");
        }
        float x = Float.parseFloat(matcher.group(1));
        float y = Float.parseFloat(matcher.group(2));
        if (x < minimum || x > maximum || y < minimum || y > maximum) {
            throw new IllegalArgumentException(String.format(Locale.ROOT,
                    "'%s' values must be between %.0f and %.0f", name, minimum, maximum));
        }
        return new UiTheme.Vec2(x, y);
    }

    private static boolean parseBoolean(String value, String name) {
        return switch (value) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new IllegalArgumentException("'" + name + "' expects true or false");
        };
    }

    private static String parseChoice(String value, ThemeSchema.Property property) {
        if (!property.choices().contains(value)) {
            throw new IllegalArgumentException("'" + property.name() + "' expects one of: "
                    + String.join(", ", property.choices()));
        }
        return value;
    }

    private static String stripComment(String line) {
        boolean quoted = false;
        for (int index = 0; index < line.length(); index++) {
            char character = line.charAt(index);
            if (character == '"' && (index == 0 || line.charAt(index - 1) != '\\')) {
                quoted = !quoted;
            } else if (!quoted && character == '/' && index + 1 < line.length() && line.charAt(index + 1) == '/') {
                return line.substring(0, index);
            }
        }
        return line;
    }

    private static int firstContentColumn(String line) {
        for (int index = 0; index < line.length(); index++) {
            if (!Character.isWhitespace(line.charAt(index))) {
                return index + 1;
            }
        }
        return 1;
    }

    private static void error(List<ThemeDiagnostic> diagnostics, int line, int column, String message) {
        diagnostics.add(new ThemeDiagnostic(ThemeDiagnostic.Severity.ERROR, line, column, message));
    }

    private static void warning(List<ThemeDiagnostic> diagnostics, int line, int column, String message) {
        diagnostics.add(new ThemeDiagnostic(ThemeDiagnostic.Severity.WARNING, line, column, message));
    }

    private ThemeParser() {
    }
}
