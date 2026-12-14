package dev.tatutoriku.flashbackuistudio.theme;

import imgui.moulberry90.ImDrawList;

import java.util.Locale;

/**
 * Colours and extra drawing for the parts of Flashback that Dear ImGui's style does not
 * reach: the timeline, keyframes and the game frame. Flashback draws them with
 * hard-coded ABGR constants; each method maps one of those constants to the theme's
 * value and returns the original when the theme does not set it. The preview calls the
 * same methods so it matches the real editor.
 */
public final class TimelineSkin {
    public static final int WHITE = -1;
    public static final int HALF_WHITE = -2130706433;
    public static final int ZOOM_HANDLE = -5592576;
    public static final int ZOOM_TRACK = -12566464;
    public static final int SELECTION_FILL = -2132975616;
    public static final int SELECTION_BORDER = -2269184;
    public static final int CONTROLS_SLOW = -8355585;
    public static final int CONTROLS_FAST = -8323200;
    public static final int EXPORT_FILL = 1627367936;
    public static final int EXPORT_EDGE = -22016;
    public static final int RULER_SUBTEXT = -8355712;
    public static final int KEYFRAME_SELECTED = -16776961;
    public static final int KEYFRAME_SELECTED_DISABLED = -2147483393;
    public static final int WARNING = -15376385;
    public static final int FRAME_BORDER = -4040669;
    public static final int GUIDE = -1426063361;

    private static final int ROUND_ALL = 0xF0;

    public static UiTheme active() {
        return ThemeManager.activeTheme();
    }

    public static int line(UiTheme theme, int original) {
        return original == WHITE ? theme.abgr("timeline.line", original) : original;
    }

    public static int tick(UiTheme theme, int original) {
        return original == WHITE ? theme.abgr("timeline.tick", original) : original;
    }

    public static int rulerText(UiTheme theme, int original) {
        return switch (original) {
            case WHITE -> theme.abgr("timeline.ruler_text", original);
            case RULER_SUBTEXT -> theme.abgr("timeline.ruler_subtext", original);
            default -> original;
        };
    }

    public static int controls(UiTheme theme, int original) {
        return switch (original) {
            case WHITE -> theme.abgr("timeline.controls", original);
            case CONTROLS_SLOW -> theme.abgr("timeline.controls_slow", original);
            case CONTROLS_FAST -> theme.abgr("timeline.controls_fast", original);
            case SELECTION_FILL -> theme.abgr("timeline.selection_fill", original);
            default -> original;
        };
    }

    public static int zoomBar(UiTheme theme, int original) {
        return switch (original) {
            case WHITE -> theme.abgr("timeline.zoom_bar", original);
            case ZOOM_TRACK -> theme.abgr("timeline.zoom_track", original);
            case ZOOM_HANDLE -> theme.abgr("timeline.zoom_handle", original);
            default -> original;
        };
    }

    public static int selectionBorder(UiTheme theme, int original) {
        return original == SELECTION_BORDER ? theme.abgr("timeline.selection_border", original) : original;
    }

    public static int exportBar(UiTheme theme, int original) {
        return switch (original) {
            case EXPORT_FILL -> theme.abgr("timeline.export_fill", original);
            case EXPORT_EDGE -> theme.abgr("timeline.export_edge", original);
            default -> original;
        };
    }

    public static int playhead(UiTheme theme, int original) {
        return switch (original) {
            case WHITE -> theme.abgr("timeline.playhead", original);
            case HALF_WHITE -> halfAlpha(theme.abgr("timeline.playhead", WHITE));
            default -> original;
        };
    }

    public static int keyframe(UiTheme theme, int original) {
        return switch (original) {
            case WHITE -> theme.abgr("timeline.keyframe", original);
            case HALF_WHITE -> halfAlpha(theme.abgr("timeline.keyframe", WHITE));
            case KEYFRAME_SELECTED -> theme.abgr("timeline.keyframe_selected", original);
            case KEYFRAME_SELECTED_DISABLED -> halfAlpha(theme.abgr("timeline.keyframe_selected", KEYFRAME_SELECTED));
            case WARNING -> theme.abgr("palette.danger", original);
            default -> original;
        };
    }

    public static int icon(UiTheme theme, int original) {
        return original == WHITE ? theme.abgr("timeline.icon", original) : original;
    }

    public static int frameBorder(UiTheme theme, int original) {
        return original == FRAME_BORDER ? theme.abgr("viewport.frame_border", original) : original;
    }

    public static int guide(UiTheme theme, int original) {
        return original == GUIDE ? theme.abgr("viewport.guide", original) : original;
    }

    // ---------------------------------------------------------------- extra drawing

    /** Background of the ruler, of the track-name column and of the whole timeline. */
    public static void drawBackgrounds(UiTheme theme, ImDrawList drawList, float x, float y, float width,
                                       float height, float middleX, float middleY) {
        Integer background = theme.color("timeline.background");
        if (background != null) {
            drawList.addRectFilled(x, y, x + width, y + height, UiTheme.toAbgr(background));
        }
        Integer ruler = theme.color("timeline.ruler_background");
        if (ruler != null) {
            drawList.addRectFilled(x + middleX, y, x + width, y + middleY, UiTheme.toAbgr(ruler));
        }
        Integer header = theme.color("timeline.header_background");
        if (header != null) {
            drawList.addRectFilled(x, y, x + middleX, y + height, UiTheme.toAbgr(header));
        }
    }

    /**
     * Alternating row tint behind the keyframe tracks. The lines between tracks are
     * Flashback's own {@code ImGui.separator()} calls, re-coloured by {@code row_separator}.
     */
    public static void drawRows(UiTheme theme, ImDrawList drawList, float x, float contentY, float width,
                                float middleX, float lineHeight, int tracks) {
        Integer alt = theme.color("timeline.row_alt");
        if (alt == null) {
            return;
        }
        for (int track = 1; track < tracks; track += 2) {
            float top = contentY + 2.0f + track * lineHeight;
            drawList.addRectFilled(x + middleX + 1.0f, top, x + width, top + lineHeight, UiTheme.toAbgr(alt));
        }
    }

    /** A clip-like bar from a track's first to its last keyframe. */
    public static void drawTrackBar(UiTheme theme, ImDrawList drawList, float fromX, float toX, float midY,
                                    float lineHeight, float keyframeSize, int customColourArgb) {
        Integer bar = theme.color("timeline.track_bar");
        if (bar == null) {
            return;
        }
        int fill = bar;
        if (customColourArgb != 0) {
            fill = FlashbackStyleBridge.blend(bar, 0xFF000000 | customColourArgb, 0.35f);
        }
        float half = Math.max(keyframeSize + 2.0f, lineHeight * 0.36f);
        float rounding = theme.number("timeline.track_bar_rounding", 4.0f);
        float left = fromX - keyframeSize - 3.0f;
        float right = toX + keyframeSize + 3.0f;
        drawList.addRectFilled(left, midY - half, right, midY + half, UiTheme.toAbgr(fill), rounding, ROUND_ALL);
        Integer border = theme.color("timeline.track_bar_border");
        if (border != null) {
            drawList.addRect(left, midY - half, right, midY + half, UiTheme.toAbgr(border), rounding, ROUND_ALL, 1.0f);
        }
    }

    /** Flashback's own glyph for each interpolation type. */
    public static String stockShape(String interpolation) {
        return switch (interpolation) {
            case "smooth" -> "circle";
            case "linear" -> "diamond";
            case "hold" -> "square";
            case "hermite" -> "triangle";
            case "ease_in", "ease_out", "ease_in_out" -> interpolation;
            default -> "circle";
        };
    }

    /**
     * Draws a keyframe of the given interpolation type ({@code smooth}, {@code linear},
     * {@code ease_in}, ...) in the shape the theme chooses for it. Returns false when the
     * theme changes nothing about keyframe shapes, so Flashback draws as usual.
     */
    public static boolean drawKeyframe(UiTheme theme, ImDrawList drawList, String interpolation,
                                       float x, float y, int size, int colour) {
        String shape = theme.choice("timeline.keyframe_shape_" + interpolation,
                theme.choice("timeline.keyframe_shape", "default"));
        Integer outline = theme.color("timeline.keyframe_outline");
        if (shape.equals("default")) {
            if (outline == null) {
                return false;
            }
            shape = stockShape(interpolation);
        }
        drawShape(drawList, shape, x, y, size, colour);
        if (outline != null) {
            drawOutline(drawList, shape, x, y, size, UiTheme.toAbgr(outline));
        }
        return true;
    }

    /** Same geometry as Flashback's {@code Keyframe.drawOnTimeline}. */
    public static void drawShape(ImDrawList drawList, String shape, float x, float y, int size, int colour) {
        int ease = size / 5;
        switch (shape) {
            case "diamond" -> {
                drawList.addTriangleFilled(x - size, y, x, y - size, x, y + size, colour);
                drawList.addTriangleFilled(x + size, y, x, y + size, x, y - size, colour);
            }
            case "square" -> drawList.addRectFilled(x - size, y - size, x + size, y + size, colour);
            case "triangle" -> drawList.addTriangleFilled(x, y - size, x + size, y + size, x - size, y + size, colour);
            case "ease_in" -> {
                drawList.addTriangleFilled(x - size, y - size, x - ease, y - size, x - ease, y, colour);
                drawList.addTriangleFilled(x - size, y + size, x - ease, y, x - ease, y + size, colour);
                drawList.addTriangleFilled(x + size, y, x + ease, y + size, x + ease, y - size, colour);
                drawList.addRectFilled(x - ease, y - size, x + ease, y + size, colour);
            }
            case "ease_out" -> {
                drawList.addTriangleFilled(x - size, y, x - ease, y - size, x - ease, y + size, colour);
                drawList.addTriangleFilled(x + size, y - size, x + ease, y, x + ease, y - size, colour);
                drawList.addTriangleFilled(x + size, y + size, x + ease, y + size, x + ease, y, colour);
                drawList.addRectFilled(x - ease, y - size, x + ease, y + size, colour);
            }
            case "ease_in_out" -> {
                drawList.addTriangleFilled(x - size, y - size, x - ease, y - size, x - ease, y, colour);
                drawList.addTriangleFilled(x - size, y + size, x - ease, y, x - ease, y + size, colour);
                drawList.addTriangleFilled(x + size, y - size, x + ease, y, x + ease, y - size, colour);
                drawList.addTriangleFilled(x + size, y + size, x + ease, y + size, x + ease, y, colour);
                drawList.addRectFilled(x - ease, y - size, x + ease, y + size, colour);
            }
            default -> drawList.addCircleFilled(x, y, size, colour);
        }
    }

    private static void drawOutline(ImDrawList drawList, String shape, float x, float y, int size, int colour) {
        switch (shape) {
            case "diamond" -> drawList.addQuad(x, y - size, x + size, y, x, y + size, x - size, y, colour, 1.5f);
            case "triangle" -> drawList.addTriangle(x, y - size, x + size, y + size, x - size, y + size, colour, 1.5f);
            case "circle" -> drawList.addCircle(x, y, size, colour, 0, 1.5f);
            default -> drawList.addRect(x - size, y - size, x + size, y + size, colour, 0.0f, 0, 1.5f);
        }
    }

    /** A rounded time label on top of the playhead, like desktop video editors. */
    public static void drawPlayheadLabel(UiTheme theme, ImDrawList drawList, float centerX, float y,
                                         float timestampHeight, int ticks, float textWidth, float fontSize,
                                         float minX, float maxX) {
        Integer label = theme.color("timeline.playhead_label");
        if (label == null) {
            return;
        }
        String text = labelText(ticks);
        float padX = Math.max(3.0f, fontSize * 0.35f);
        float halfWidth = textWidth * 0.5f + padX;
        // Keep the whole pill inside the ruler instead of clipping it at either end.
        if (maxX - minX > halfWidth * 2.0f) {
            centerX = Math.max(minX + halfWidth, Math.min(maxX - halfWidth, centerX));
        }
        float top = y + 1.0f;
        float bottom = y + Math.max(fontSize + 2.0f, timestampHeight - 1.0f);
        drawList.addRectFilled(centerX - halfWidth, top, centerX + halfWidth, bottom, UiTheme.toAbgr(label),
                3.0f, ROUND_ALL);
        int textColour = theme.abgr("timeline.playhead_label_text", 0xFF000000);
        drawList.addText(centerX - textWidth * 0.5f, top + (bottom - top - fontSize) * 0.5f, textColour, text);
    }

    public static String labelText(int ticks) {
        int safe = Math.max(0, ticks);
        int seconds = safe / 20;
        int hundredths = (safe % 20) * 5;
        return String.format(Locale.ROOT, "%02d:%02d.%02d", seconds / 60, seconds % 60, hundredths);
    }

    private static int halfAlpha(int abgr) {
        int alpha = (abgr >>> 24) / 2;
        return (alpha << 24) | (abgr & 0x00FFFFFF);
    }

    private TimelineSkin() {
    }
}
