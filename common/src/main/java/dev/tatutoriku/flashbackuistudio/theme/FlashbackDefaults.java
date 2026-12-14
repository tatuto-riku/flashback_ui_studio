package dev.tatutoriku.flashbackuistudio.theme;

import imgui.moulberry90.ImGuiStyle;
import imgui.moulberry90.ImVec4;

/**
 * Flashback's stock style. It is captured from the live {@link ImGuiStyle} right after
 * Flashback's own {@code ReplayUIDefaults.applyStyle}, before any theme touches it; the
 * hard-coded values are only a fallback that mirrors Dear ImGui's dark style plus
 * Flashback's overrides.
 */
public final class FlashbackDefaults {
    public static final int COLOR_COUNT = 57;

    private static int[] colors = fallbackColors();
    private static Metrics metrics = Metrics.imguiDefaults();
    private static boolean captured;

    public static void capture(ImGuiStyle style) {
        int[] snapshot = new int[COLOR_COUNT];
        ImVec4 value = new ImVec4();
        for (int index = 0; index < COLOR_COUNT; index++) {
            style.getColor(index, value);
            snapshot[index] = abgr(value.x, value.y, value.z, value.w);
        }
        colors = snapshot;
        metrics = Metrics.of(style);
        captured = true;
    }

    public static boolean captured() {
        return captured;
    }

    /** Flashback's colours as ABGR, indexed by ImGuiCol. */
    public static int[] colors() {
        return colors.clone();
    }

    public static Metrics metrics() {
        return metrics;
    }

    private static int abgr(float red, float green, float blue, float alpha) {
        return (channel(alpha) << 24) | (channel(blue) << 16) | (channel(green) << 8) | channel(red);
    }

    private static int channel(float value) {
        return Math.max(0, Math.min(255, Math.round(value * 255.0f)));
    }

    private static int[] fallbackColors() {
        float[][] dark = {
                {1, 1, 1, 1}, {.5f, .5f, .5f, 1}, {.06f, .06f, .06f, .94f}, {0, 0, 0, 0},
                {.08f, .08f, .08f, .94f}, {.43f, .43f, .5f, .5f}, {0, 0, 0, 0}, {.16f, .29f, .48f, .54f},
                {.26f, .59f, .98f, .4f}, {.26f, .59f, .98f, .67f}, {.04f, .04f, .04f, 1},
                {.16f, .29f, .48f, 1}, {0, 0, 0, .51f}, {.14f, .14f, .14f, 1}, {.02f, .02f, .02f, .53f},
                {.31f, .31f, .31f, 1}, {.41f, .41f, .41f, 1}, {.51f, .51f, .51f, 1}, {.26f, .59f, .98f, 1},
                {.24f, .52f, .88f, 1}, {.26f, .59f, .98f, 1}, {.26f, .59f, .98f, .4f}, {.26f, .59f, .98f, 1},
                {.06f, .53f, .98f, 1}, {.26f, .59f, .98f, .31f}, {.26f, .59f, .98f, .8f},
                {.26f, .59f, .98f, 1}, {.43f, .43f, .5f, .5f}, {.1f, .4f, .75f, .78f}, {.1f, .4f, .75f, 1},
                {.26f, .59f, .98f, .2f}, {.26f, .59f, .98f, .67f}, {.26f, .59f, .98f, .95f},
                {.26f, .59f, .98f, .8f}, {.18f, .35f, .58f, .86f}, {.2f, .41f, .68f, 1},
                {.26f, .59f, .98f, 1}, {.07f, .1f, .15f, .97f}, {.14f, .26f, .42f, 1}, {.5f, .5f, .5f, 0},
                {.26f, .59f, .98f, .7f}, {.2f, .2f, .2f, 1}, {.61f, .61f, .61f, 1}, {1, .43f, .35f, 1},
                {.9f, .7f, 0, 1}, {1, .6f, 0, 1}, {.19f, .19f, .2f, 1}, {.31f, .31f, .35f, 1},
                {.23f, .23f, .25f, 1}, {0, 0, 0, 0}, {1, 1, 1, .06f}, {.26f, .59f, .98f, .35f},
                {1, 1, 0, .9f}, {.26f, .59f, .98f, 1}, {1, 1, 1, .7f}, {.8f, .8f, .8f, .2f},
                {.8f, .8f, .8f, .35f}};
        int[] result = new int[COLOR_COUNT];
        for (int index = 0; index < COLOR_COUNT; index++) {
            float[] c = dark[index];
            result[index] = abgr(c[0], c[1], c[2], c[3]);
        }
        // Flashback's ReplayUIDefaults.applyStyle, which works in ABGR.
        result[0] = -1;
        result[1] = -5592406;
        result[27] = -5592406;
        int windowBg = -869785568;
        result[2] = windowBg;
        result[5] = brighten(windowBg, 150);
        int titleBg = -15002347;
        result[10] = titleBg;
        result[11] = brighten(titleBg, 140);
        result[4] = -13096920;
        int frameBg = -1438697416;
        result[7] = frameBg;
        result[9] = darken(frameBg);
        result[8] = brighten(frameBg, 120);
        int button = -3446784;
        result[21] = button;
        result[23] = darken(button);
        result[22] = brighten(button, 120);
        result[18] = -292864;
        int header = -2135204096;
        result[24] = header;
        result[26] = darken(header);
        result[25] = brighten(header, 120);
        result[13] = windowBg;
        result[34] = -13621208;
        result[35] = -10993600;
        result[33] = -9940912;
        result[37] = -1439684568;
        result[38] = -1437056960;
        result[56] = 1489816780;
        result[36] = 0;
        result[39] = 0;
        return result;
    }

    private static int brighten(int abgr, int percentage) {
        int alpha = abgr >>> 24 & 0xFF;
        int blue = Math.min(255, (abgr >> 16 & 0xFF) * percentage / 100);
        int green = Math.min(255, (abgr >> 8 & 0xFF) * percentage / 100);
        int red = Math.min(255, (abgr & 0xFF) * percentage / 100);
        return alpha << 24 | blue << 16 | green << 8 | red;
    }

    private static int darken(int abgr) {
        int alpha = abgr >>> 24 & 0xFF;
        int blue = (abgr >> 16 & 0xFF) * 4 / 5;
        int green = (abgr >> 8 & 0xFF) * 4 / 5;
        int red = (abgr & 0xFF) * 4 / 5;
        return alpha << 24 | blue << 16 | green << 8 | red;
    }

    /** The style metrics the theme language can change. */
    public static final class Metrics implements Cloneable {
        public float windowPaddingX, windowPaddingY, windowRounding, windowBorderSize;
        public float childRounding, childBorderSize, popupRounding, popupBorderSize;
        public float framePaddingX, framePaddingY, frameRounding, frameBorderSize;
        public float itemSpacingX, itemSpacingY, itemInnerSpacingX, itemInnerSpacingY;
        public float cellPaddingX, cellPaddingY, indentSpacing, scrollbarSize, scrollbarRounding;
        public float grabMinSize, grabRounding, tabRounding, tabBorderSize;
        public float windowTitleAlignX, windowTitleAlignY = 0.5f, buttonTextAlignX = 0.5f, buttonTextAlignY = 0.5f;
        public float selectableTextAlignX, selectableTextAlignY;

        static Metrics imguiDefaults() {
            Metrics metrics = new Metrics();
            metrics.windowPaddingX = 8;
            metrics.windowPaddingY = 8;
            metrics.windowBorderSize = 1;
            metrics.childBorderSize = 1;
            metrics.popupBorderSize = 1;
            metrics.framePaddingX = 4;
            metrics.framePaddingY = 3;
            metrics.itemSpacingX = 8;
            metrics.itemSpacingY = 4;
            metrics.itemInnerSpacingX = 4;
            metrics.itemInnerSpacingY = 4;
            metrics.cellPaddingX = 4;
            metrics.cellPaddingY = 2;
            metrics.indentSpacing = 21;
            metrics.scrollbarSize = 14;
            metrics.scrollbarRounding = 9;
            metrics.grabMinSize = 12;
            metrics.tabRounding = 4;
            return metrics;
        }

        static Metrics of(ImGuiStyle style) {
            Metrics metrics = new Metrics();
            metrics.windowPaddingX = style.getWindowPaddingX();
            metrics.windowPaddingY = style.getWindowPaddingY();
            metrics.windowRounding = style.getWindowRounding();
            metrics.windowBorderSize = style.getWindowBorderSize();
            metrics.childRounding = style.getChildRounding();
            metrics.childBorderSize = style.getChildBorderSize();
            metrics.popupRounding = style.getPopupRounding();
            metrics.popupBorderSize = style.getPopupBorderSize();
            metrics.framePaddingX = style.getFramePaddingX();
            metrics.framePaddingY = style.getFramePaddingY();
            metrics.frameRounding = style.getFrameRounding();
            metrics.frameBorderSize = style.getFrameBorderSize();
            metrics.itemSpacingX = style.getItemSpacingX();
            metrics.itemSpacingY = style.getItemSpacingY();
            metrics.itemInnerSpacingX = style.getItemInnerSpacingX();
            metrics.itemInnerSpacingY = style.getItemInnerSpacingY();
            metrics.cellPaddingX = style.getCellPaddingX();
            metrics.cellPaddingY = style.getCellPaddingY();
            metrics.indentSpacing = style.getIndentSpacing();
            metrics.scrollbarSize = style.getScrollbarSize();
            metrics.scrollbarRounding = style.getScrollbarRounding();
            metrics.grabMinSize = style.getGrabMinSize();
            metrics.grabRounding = style.getGrabRounding();
            metrics.tabRounding = style.getTabRounding();
            metrics.tabBorderSize = style.getTabBorderSize();
            metrics.windowTitleAlignX = style.getWindowTitleAlignX();
            metrics.windowTitleAlignY = style.getWindowTitleAlignY();
            metrics.buttonTextAlignX = style.getButtonTextAlignX();
            metrics.buttonTextAlignY = style.getButtonTextAlignY();
            metrics.selectableTextAlignX = style.getSelectableTextAlignX();
            metrics.selectableTextAlignY = style.getSelectableTextAlignY();
            return metrics;
        }

        @Override
        public Metrics clone() {
            try {
                return (Metrics) super.clone();
            } catch (CloneNotSupportedException exception) {
                throw new AssertionError(exception);
            }
        }
    }

    private FlashbackDefaults() {
    }
}
