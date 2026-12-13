package dev.tatutoriku.flashbackuistudio.screen;

import imgui.moulberry90.ImGui;
import imgui.moulberry90.flag.ImGuiCol;
import imgui.moulberry90.flag.ImGuiStyleVar;

/**
 * The studio's own chrome. It is deliberately independent of the theme being edited so
 * the editor stays readable even while a broken or extreme theme is being previewed.
 * Colours are ARGB; {@link #abgr(int)} converts them for Dear ImGui.
 */
final class StudioStyle {
    static final int BASE = 0xFF0A0D13;
    static final int PANEL = 0xFF11151E;
    static final int PANEL_HEADER = 0xFF161B26;
    static final int ELEVATED = 0xFF1B2130;
    static final int ELEVATED_HOVER = 0xFF232B3D;
    static final int CODE_BG = 0xFF0D1017;
    static final int GUTTER = 0xFF0B0E14;
    static final int BORDER = 0xFF252D3F;
    static final int BORDER_STRONG = 0xFF323C53;
    static final int TEXT = 0xFFE6EAF2;
    static final int TEXT_MUTED = 0xFF8A93A8;
    static final int TEXT_FAINT = 0xFF576075;
    static final int ACCENT = 0xFF6E8BFF;
    static final int ACCENT_HOVER = 0xFF8AA1FF;
    static final int ACCENT_ACTIVE = 0xFF5A74E0;
    static final int SUCCESS = 0xFF4ADE80;
    static final int WARNING = 0xFFFBBF24;
    static final int ERROR = 0xFFF87171;

    private static final int VAR_COUNT = 14;
    private static final int COLOR_COUNT = 33;

    static void push() {
        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, 0.0f, 0.0f);
        ImGui.pushStyleVar(ImGuiStyleVar.WindowRounding, 0.0f);
        ImGui.pushStyleVar(ImGuiStyleVar.WindowBorderSize, 0.0f);
        ImGui.pushStyleVar(ImGuiStyleVar.ChildRounding, 8.0f);
        ImGui.pushStyleVar(ImGuiStyleVar.ChildBorderSize, 1.0f);
        ImGui.pushStyleVar(ImGuiStyleVar.PopupRounding, 8.0f);
        ImGui.pushStyleVar(ImGuiStyleVar.PopupBorderSize, 1.0f);
        ImGui.pushStyleVar(ImGuiStyleVar.FramePadding, 10.0f, 6.0f);
        ImGui.pushStyleVar(ImGuiStyleVar.FrameRounding, 6.0f);
        ImGui.pushStyleVar(ImGuiStyleVar.FrameBorderSize, 0.0f);
        ImGui.pushStyleVar(ImGuiStyleVar.ItemSpacing, 8.0f, 6.0f);
        ImGui.pushStyleVar(ImGuiStyleVar.ScrollbarSize, 10.0f);
        ImGui.pushStyleVar(ImGuiStyleVar.ScrollbarRounding, 6.0f);
        ImGui.pushStyleVar(ImGuiStyleVar.GrabRounding, 6.0f);

        color(ImGuiCol.Text, TEXT);
        color(ImGuiCol.TextDisabled, TEXT_MUTED);
        color(ImGuiCol.WindowBg, BASE);
        color(ImGuiCol.ChildBg, PANEL);
        color(ImGuiCol.PopupBg, PANEL_HEADER);
        color(ImGuiCol.Border, BORDER);
        color(ImGuiCol.BorderShadow, 0x00000000);
        color(ImGuiCol.FrameBg, ELEVATED);
        color(ImGuiCol.FrameBgHovered, ELEVATED_HOVER);
        color(ImGuiCol.FrameBgActive, ELEVATED_HOVER);
        color(ImGuiCol.ScrollbarBg, 0x00000000);
        color(ImGuiCol.ScrollbarGrab, BORDER_STRONG);
        color(ImGuiCol.ScrollbarGrabHovered, 0xFF46516B);
        color(ImGuiCol.ScrollbarGrabActive, ACCENT);
        color(ImGuiCol.CheckMark, ACCENT);
        color(ImGuiCol.SliderGrab, ACCENT);
        color(ImGuiCol.SliderGrabActive, ACCENT_HOVER);
        color(ImGuiCol.Button, ELEVATED);
        color(ImGuiCol.ButtonHovered, ELEVATED_HOVER);
        color(ImGuiCol.ButtonActive, BORDER_STRONG);
        color(ImGuiCol.Header, ELEVATED);
        color(ImGuiCol.HeaderHovered, ELEVATED_HOVER);
        color(ImGuiCol.HeaderActive, BORDER_STRONG);
        color(ImGuiCol.Separator, BORDER);
        color(ImGuiCol.SeparatorHovered, ACCENT);
        color(ImGuiCol.SeparatorActive, ACCENT);
        color(ImGuiCol.TextSelectedBg, 0x666E8BFF);
        color(ImGuiCol.NavHighlight, ACCENT);
        color(ImGuiCol.ModalWindowDimBg, 0xB005070B);
        color(ImGuiCol.TitleBg, PANEL_HEADER);
        color(ImGuiCol.TitleBgActive, PANEL_HEADER);
        color(ImGuiCol.MenuBarBg, PANEL_HEADER);
        color(ImGuiCol.TableRowBg, 0x00000000);
    }

    static void pop() {
        ImGui.popStyleColor(COLOR_COUNT);
        ImGui.popStyleVar(VAR_COUNT);
    }

    /** Pushes the colours of a filled "primary" button. Pop with {@code popStyleColor(4)}. */
    static void pushPrimaryButton() {
        color(ImGuiCol.Button, ACCENT);
        color(ImGuiCol.ButtonHovered, ACCENT_HOVER);
        color(ImGuiCol.ButtonActive, ACCENT_ACTIVE);
        color(ImGuiCol.Text, 0xFFFFFFFF);
    }

    /** Pushes the colours of a borderless "ghost" button. Pop with {@code popStyleColor(3)}. */
    static void pushGhostButton() {
        color(ImGuiCol.Button, 0x00000000);
        color(ImGuiCol.ButtonHovered, ELEVATED_HOVER);
        color(ImGuiCol.ButtonActive, BORDER_STRONG);
    }

    static void color(int slot, int argb) {
        ImGui.pushStyleColor(slot, abgr(argb));
    }

    static int abgr(int argb) {
        int alpha = (argb >>> 24) & 0xFF;
        int red = (argb >>> 16) & 0xFF;
        int green = (argb >>> 8) & 0xFF;
        int blue = argb & 0xFF;
        return (alpha << 24) | (blue << 16) | (green << 8) | red;
    }

    static int withAlpha(int argb, int alpha) {
        return (alpha << 24) | (argb & 0x00FFFFFF);
    }

    static int blend(int first, int second, float amount) {
        float inverse = 1.0f - amount;
        int alpha = Math.round(((first >>> 24) & 0xFF) * inverse + ((second >>> 24) & 0xFF) * amount);
        int red = Math.round(((first >>> 16) & 0xFF) * inverse + ((second >>> 16) & 0xFF) * amount);
        int green = Math.round(((first >>> 8) & 0xFF) * inverse + ((second >>> 8) & 0xFF) * amount);
        int blue = Math.round((first & 0xFF) * inverse + (second & 0xFF) * amount);
        return (alpha << 24) | (red << 16) | (green << 8) | blue;
    }

    /** Relative luminance-ish brightness 0..1 used to choose readable foregrounds. */
    static float brightness(int argb) {
        int red = (argb >>> 16) & 0xFF;
        int green = (argb >>> 8) & 0xFF;
        int blue = argb & 0xFF;
        return (0.299f * red + 0.587f * green + 0.114f * blue) / 255.0f;
    }

    private StudioStyle() {
    }
}
