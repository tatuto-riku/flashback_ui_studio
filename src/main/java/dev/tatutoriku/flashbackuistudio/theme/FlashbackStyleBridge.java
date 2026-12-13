package dev.tatutoriku.flashbackuistudio.theme;

import imgui.moulberry90.ImGui;
import imgui.moulberry90.ImGuiStyle;
import imgui.moulberry90.flag.ImGuiCol;
import imgui.moulberry90.flag.ImGuiStyleVar;

/**
 * Turns a theme into a complete Dear ImGui style: Flashback's stock style with the
 * theme's overrides on top. Properties the theme does not name keep Flashback's values.
 */
public final class FlashbackStyleBridge {
    private static final int PUSHED_VARS = 22;

    private static UiTheme cachedTheme;
    private static Resolved cachedResolved;

    public static void apply(ImGuiStyle style) {
        apply(style, ThemeManager.activeTheme());
    }

    public static void apply(ImGuiStyle style, UiTheme theme) {
        Resolved resolved = resolve(theme);
        for (int index = 0; index < resolved.colors.length; index++) {
            style.setColor(index, resolved.colors[index]);
        }
        FlashbackDefaults.Metrics m = resolved.metrics;
        style.setWindowPadding(m.windowPaddingX, m.windowPaddingY);
        style.setWindowRounding(m.windowRounding);
        style.setWindowBorderSize(m.windowBorderSize);
        style.setChildRounding(m.childRounding);
        style.setChildBorderSize(m.childBorderSize);
        style.setPopupRounding(m.popupRounding);
        style.setPopupBorderSize(m.popupBorderSize);
        style.setFramePadding(m.framePaddingX, m.framePaddingY);
        style.setFrameRounding(m.frameRounding);
        style.setFrameBorderSize(m.frameBorderSize);
        style.setItemSpacing(m.itemSpacingX, m.itemSpacingY);
        style.setItemInnerSpacing(m.itemInnerSpacingX, m.itemInnerSpacingY);
        style.setCellPadding(m.cellPaddingX, m.cellPaddingY);
        style.setIndentSpacing(m.indentSpacing);
        style.setScrollbarSize(m.scrollbarSize);
        style.setScrollbarRounding(m.scrollbarRounding);
        style.setGrabMinSize(m.grabMinSize);
        style.setGrabRounding(m.grabRounding);
        style.setTabRounding(m.tabRounding);
        style.setTabBorderSize(m.tabBorderSize);
        style.setWindowTitleAlign(m.windowTitleAlignX, m.windowTitleAlignY);
        style.setButtonTextAlign(m.buttonTextAlignX, m.buttonTextAlignY);
        style.setSelectableTextAlign(m.selectableTextAlignX, m.selectableTextAlignY);
    }

    /** Pushes the whole resolved style, with metrics multiplied by {@code scale}, for the preview. */
    public static StyleScope push(UiTheme theme, float scale) {
        Resolved resolved = resolve(theme);
        FlashbackDefaults.Metrics m = resolved.metrics;
        pushVar(ImGuiStyleVar.WindowPadding, m.windowPaddingX * scale, m.windowPaddingY * scale);
        pushVar(ImGuiStyleVar.WindowRounding, m.windowRounding * scale);
        pushVar(ImGuiStyleVar.WindowBorderSize, border(m.windowBorderSize, scale));
        pushVar(ImGuiStyleVar.ChildRounding, m.childRounding * scale);
        pushVar(ImGuiStyleVar.ChildBorderSize, border(m.childBorderSize, scale));
        pushVar(ImGuiStyleVar.PopupRounding, m.popupRounding * scale);
        pushVar(ImGuiStyleVar.PopupBorderSize, border(m.popupBorderSize, scale));
        pushVar(ImGuiStyleVar.FramePadding, m.framePaddingX * scale, m.framePaddingY * scale);
        pushVar(ImGuiStyleVar.FrameRounding, m.frameRounding * scale);
        pushVar(ImGuiStyleVar.FrameBorderSize, border(m.frameBorderSize, scale));
        pushVar(ImGuiStyleVar.ItemSpacing, m.itemSpacingX * scale, m.itemSpacingY * scale);
        pushVar(ImGuiStyleVar.ItemInnerSpacing, m.itemInnerSpacingX * scale, m.itemInnerSpacingY * scale);
        pushVar(ImGuiStyleVar.CellPadding, m.cellPaddingX * scale, m.cellPaddingY * scale);
        pushVar(ImGuiStyleVar.IndentSpacing, m.indentSpacing * scale);
        pushVar(ImGuiStyleVar.ScrollbarSize, m.scrollbarSize * scale);
        pushVar(ImGuiStyleVar.ScrollbarRounding, m.scrollbarRounding * scale);
        pushVar(ImGuiStyleVar.GrabMinSize, m.grabMinSize * scale);
        pushVar(ImGuiStyleVar.GrabRounding, m.grabRounding * scale);
        pushVar(ImGuiStyleVar.TabRounding, m.tabRounding * scale);
        pushVar(ImGuiStyleVar.WindowTitleAlign, m.windowTitleAlignX, m.windowTitleAlignY);
        pushVar(ImGuiStyleVar.ButtonTextAlign, m.buttonTextAlignX, m.buttonTextAlignY);
        pushVar(ImGuiStyleVar.SelectableTextAlign, m.selectableTextAlignX, m.selectableTextAlignY);
        for (int index = 0; index < resolved.colors.length; index++) {
            ImGui.pushStyleColor(index, resolved.colors[index]);
        }
        return new StyleScope(resolved.colors.length);
    }

    /** The resolved colour of an ImGuiCol slot (ABGR). */
    public static int color(UiTheme theme, int slot) {
        return resolve(theme).colors[slot];
    }

    public static FlashbackDefaults.Metrics metrics(UiTheme theme) {
        return resolve(theme).metrics;
    }

    private static float border(float size, float scale) {
        return size <= 0.0f ? 0.0f : Math.max(1.0f, size * scale);
    }

    private static void pushVar(int slot, float value) {
        ImGui.pushStyleVar(slot, value);
    }

    private static void pushVar(int slot, float x, float y) {
        ImGui.pushStyleVar(slot, x, y);
    }

    /** Drops the cached style, e.g. after Flashback's stock style was captured. */
    public static synchronized void invalidate() {
        cachedResolved = null;
    }

    private static synchronized Resolved resolve(UiTheme theme) {
        if (theme != cachedTheme || cachedResolved == null) {
            cachedResolved = new Resolved(theme);
            cachedTheme = theme;
        }
        return cachedResolved;
    }

    private static final class Resolved {
        private final int[] colors = FlashbackDefaults.colors();
        private final FlashbackDefaults.Metrics metrics = FlashbackDefaults.metrics().clone();

        private Resolved(UiTheme theme) {
            resolvePalette(theme);
            for (int index = 0; index < ThemeSchema.IMGUI_COLORS.size() && index < colors.length; index++) {
                Integer color = theme.color("colors." + ThemeSchema.IMGUI_COLORS.get(index));
                if (color != null) {
                    colors[index] = UiTheme.toAbgr(color);
                }
            }
            resolveMetrics(theme);
        }

        private void resolvePalette(UiTheme theme) {
            Integer background = theme.color("palette.background");
            if (background != null) {
                set(background, ImGuiCol.WindowBg, ImGuiCol.TitleBg, ImGuiCol.TitleBgCollapsed,
                        ImGuiCol.DockingEmptyBg, ImGuiCol.ScrollbarBg);
                colors[ImGuiCol.ModalWindowDimBg] = UiTheme.toAbgr(withAlpha(background, 170));
            }
            Integer surface = theme.color("palette.surface");
            if (surface != null) {
                set(surface, ImGuiCol.PopupBg, ImGuiCol.FrameBg, ImGuiCol.MenuBarBg, ImGuiCol.TitleBgActive,
                        ImGuiCol.Tab, ImGuiCol.TabDimmed, ImGuiCol.TableHeaderBg);
            }
            Integer surfaceAlt = theme.color("palette.surface_alt");
            if (surfaceAlt != null) {
                set(surfaceAlt, ImGuiCol.FrameBgHovered, ImGuiCol.Button, ImGuiCol.Header,
                        ImGuiCol.ScrollbarGrab, ImGuiCol.TabSelected, ImGuiCol.TabDimmedSelected);
            }
            Integer border = theme.color("palette.border");
            if (border != null) {
                set(border, ImGuiCol.Border, ImGuiCol.Separator, ImGuiCol.TableBorderStrong,
                        ImGuiCol.TableBorderLight);
                colors[ImGuiCol.ResizeGrip] = UiTheme.toAbgr(withAlpha(border, 0x60));
            }
            Integer accent = theme.color("palette.accent");
            if (accent != null) {
                set(accent, ImGuiCol.CheckMark, ImGuiCol.SliderGrabActive, ImGuiCol.ButtonActive,
                        ImGuiCol.HeaderActive, ImGuiCol.ScrollbarGrabActive, ImGuiCol.SeparatorActive,
                        ImGuiCol.ResizeGripActive, ImGuiCol.TabSelectedOverline, ImGuiCol.NavHighlight,
                        ImGuiCol.PlotHistogram);
                colors[ImGuiCol.FrameBgActive] = UiTheme.toAbgr(
                        blend(argb(colors[ImGuiCol.FrameBgHovered]), accent, 0.32f));
                colors[ImGuiCol.DockingPreview] = UiTheme.toAbgr(withAlpha(accent, 150));
                colors[ImGuiCol.TextSelectedBg] = UiTheme.toAbgr(withAlpha(accent, 120));
            }
            Integer accentHover = theme.color("palette.accent_hover");
            if (accentHover != null) {
                set(accentHover, ImGuiCol.ButtonHovered, ImGuiCol.SliderGrab, ImGuiCol.ScrollbarGrabHovered,
                        ImGuiCol.SeparatorHovered, ImGuiCol.TabHovered, ImGuiCol.ResizeGripHovered);
                colors[ImGuiCol.HeaderHovered] = UiTheme.toAbgr(
                        blend(argb(colors[ImGuiCol.Header]), accentHover, 0.45f));
            }
            Integer text = theme.color("palette.text");
            if (text != null) {
                set(text, ImGuiCol.Text);
            }
            Integer textMuted = theme.color("palette.text_muted");
            if (textMuted != null) {
                set(textMuted, ImGuiCol.TextDisabled);
            }
        }

        private void resolveMetrics(UiTheme theme) {
            FlashbackDefaults.Metrics m = metrics;
            Float windowRounding = theme.number("style.window_rounding");
            if (windowRounding != null) {
                m.windowRounding = windowRounding;
                m.childRounding = windowRounding;
                m.popupRounding = windowRounding;
            }
            Float frameRounding = theme.number("style.frame_rounding");
            if (frameRounding != null) {
                m.frameRounding = frameRounding;
                m.grabRounding = frameRounding;
            }
            Float borderSize = theme.number("style.border_size");
            if (borderSize != null) {
                m.windowBorderSize = borderSize;
                m.popupBorderSize = borderSize;
                m.frameBorderSize = borderSize;
            }
            m.childRounding = theme.number("style.child_rounding", m.childRounding);
            m.popupRounding = theme.number("style.popup_rounding", m.popupRounding);
            m.grabRounding = theme.number("style.grab_rounding", m.grabRounding);
            m.tabRounding = theme.number("style.tab_rounding", m.tabRounding);
            m.scrollbarRounding = theme.number("style.scrollbar_rounding", m.scrollbarRounding);
            m.windowBorderSize = theme.number("style.window_border_size", m.windowBorderSize);
            m.childBorderSize = theme.number("style.child_border_size", m.childBorderSize);
            m.popupBorderSize = theme.number("style.popup_border_size", m.popupBorderSize);
            m.frameBorderSize = theme.number("style.frame_border_size", m.frameBorderSize);
            m.tabBorderSize = theme.number("style.tab_border_size", m.tabBorderSize);
            m.indentSpacing = theme.number("style.indent_spacing", m.indentSpacing);
            m.scrollbarSize = theme.number("style.scrollbar_size", m.scrollbarSize);
            m.grabMinSize = theme.number("style.grab_min_size", m.grabMinSize);
            UiTheme.Vec2 vector = theme.vector("style.window_padding");
            if (vector != null) {
                m.windowPaddingX = vector.x();
                m.windowPaddingY = vector.y();
            }
            vector = theme.vector("style.frame_padding");
            if (vector != null) {
                m.framePaddingX = vector.x();
                m.framePaddingY = vector.y();
            }
            vector = theme.vector("style.item_spacing");
            if (vector != null) {
                m.itemSpacingX = vector.x();
                m.itemSpacingY = vector.y();
            }
            vector = theme.vector("style.item_inner_spacing");
            if (vector != null) {
                m.itemInnerSpacingX = vector.x();
                m.itemInnerSpacingY = vector.y();
            }
            vector = theme.vector("style.window_title_align");
            if (vector != null) {
                m.windowTitleAlignX = vector.x();
                m.windowTitleAlignY = vector.y();
            }
            vector = theme.vector("style.button_text_align");
            if (vector != null) {
                m.buttonTextAlignX = vector.x();
                m.buttonTextAlignY = vector.y();
            }
            vector = theme.vector("style.selectable_text_align");
            if (vector != null) {
                m.selectableTextAlignX = vector.x();
                m.selectableTextAlignY = vector.y();
            }
            vector = theme.vector("style.cell_padding");
            if (vector != null) {
                m.cellPaddingX = vector.x();
                m.cellPaddingY = vector.y();
            }
        }

        private void set(int argb, int... slots) {
            int abgr = UiTheme.toAbgr(argb);
            for (int slot : slots) {
                colors[slot] = abgr;
            }
        }
    }

    static int argb(int abgr) {
        return UiTheme.toAbgr(abgr);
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

    private FlashbackStyleBridge() {
    }

    public static final class StyleScope implements AutoCloseable {
        private final int colors;
        private boolean closed;

        private StyleScope(int colors) {
            this.colors = colors;
        }

        @Override
        public void close() {
            if (!closed) {
                ImGui.popStyleColor(colors);
                ImGui.popStyleVar(PUSHED_VARS);
                closed = true;
            }
        }
    }
}
