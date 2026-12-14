package dev.tatutoriku.flashbackuistudio.theme;

import java.util.Map;

/**
 * A parsed theme: only the properties the source names, keyed {@code block.property}.
 * Values are {@link Integer} (ARGB colour), {@link Float}, {@link Vec2}, {@link Boolean}
 * or {@link String} (choice). Missing properties mean "keep Flashback's value".
 */
public final class UiTheme {
    private static final UiTheme EMPTY = new UiTheme(Map.of());

    private final Map<String, Object> values;

    public UiTheme(Map<String, Object> values) {
        this.values = Map.copyOf(values);
    }

    /** The empty theme, which leaves Flashback exactly as it ships. */
    public static UiTheme defaults() {
        return EMPTY;
    }

    public boolean isEmpty() {
        return values.isEmpty();
    }

    public boolean has(String key) {
        return values.containsKey(key);
    }

    public Integer color(String key) {
        return values.get(key) instanceof Integer color ? color : null;
    }

    /** The colour as Dear ImGui ABGR, or {@code fallbackAbgr} when the theme does not set it. */
    public int abgr(String key, int fallbackAbgr) {
        Integer color = color(key);
        return color == null ? fallbackAbgr : toAbgr(color);
    }

    public Float number(String key) {
        return values.get(key) instanceof Float number ? number : null;
    }

    public float number(String key, float fallback) {
        Float number = number(key);
        return number == null ? fallback : number;
    }

    public Vec2 vector(String key) {
        return values.get(key) instanceof Vec2 vector ? vector : null;
    }

    public boolean flag(String key) {
        return values.get(key) instanceof Boolean flag && flag;
    }

    public String choice(String key, String fallback) {
        return values.get(key) instanceof String choice ? choice : fallback;
    }

    /** A {@code [a, b]} list property, or an empty list when unset. */
    @SuppressWarnings("unchecked")
    public java.util.List<String> list(String key) {
        return values.get(key) instanceof java.util.List<?> list ? (java.util.List<String>) list : java.util.List.of();
    }

    public String text(String key) {
        return values.get(key) instanceof String text ? text : null;
    }

    /**
     * Whether an optional chrome block (toolbar, statusbar, …) is shown: it is as soon as the
     * theme names any of its properties, unless it says {@code enabled = false}.
     */
    public boolean blockEnabled(String block) {
        Object enabled = values.get(block + ".enabled");
        if (enabled instanceof Boolean flag) {
            return flag;
        }
        String prefix = block + ".";
        for (String key : values.keySet()) {
            if (key.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    public Map<String, Object> values() {
        return values;
    }

    public static int toAbgr(int argb) {
        int alpha = (argb >>> 24) & 0xFF;
        int red = (argb >>> 16) & 0xFF;
        int green = (argb >>> 8) & 0xFF;
        int blue = argb & 0xFF;
        return (alpha << 24) | (blue << 16) | (green << 8) | red;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof UiTheme theme && theme.values.equals(values);
    }

    @Override
    public int hashCode() {
        return values.hashCode();
    }

    public record Vec2(float x, float y) {
        public Vec2 scaled(float factor) {
            return new Vec2(x * factor, y * factor);
        }
    }
}
