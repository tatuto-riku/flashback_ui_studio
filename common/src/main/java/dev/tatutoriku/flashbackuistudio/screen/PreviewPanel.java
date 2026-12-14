package dev.tatutoriku.flashbackuistudio.screen;

import dev.tatutoriku.flashbackuistudio.theme.ThemeParseResult;
import dev.tatutoriku.flashbackuistudio.theme.UiTheme;
import imgui.moulberry90.ImGui;

/** Renders the live Flashback preview and owns its panel-specific controls. */
final class PreviewPanel {
    static void render(float width, float height, ThemeParseResult parseResult, UiTheme previewTheme) {
        if (ThemeStudioImGui.beginPanel("##PreviewPanel", ThemeStudioImGui.tr("preview.title"),
                ThemeStudioImGui.tr("preview.subtitle"), width, height)) {
            String scale = Math.round(FlashbackPreview.uiScale() * 100.0f) + "%";
            String fit = ThemeStudioImGui.tr("preview.fit");
            float scaleWidth = ImGui.calcTextSizeX("130%") + 8.0f;
            float small = ImGui.getFrameHeight();
            float actions = small * 2.0f + scaleWidth + ThemeStudioImGui.buttonWidth(fit) + 4.0f * 2 + 12.0f;
            String stale = parseResult.successful() ? null : ThemeStudioImGui.tr("preview.stale");
            if (stale != null) {
                actions += ImGui.calcTextSizeX(stale) + 16.0f;
            }
            ThemeStudioImGui.headerActions(actions);
            if (stale != null) {
                ImGui.alignTextToFramePadding();
                ImGui.textColored(StudioStyle.abgr(StudioStyle.WARNING), stale);
                ImGui.sameLine(0.0f, 16.0f);
            }
            if (ImGui.button("-##ScaleDown", small, small)) {
                FlashbackPreview.setUiScale(FlashbackPreview.uiScale() - 0.1f);
            }
            ThemeStudioImGui.tooltip(ThemeStudioImGui.tr("preview.scale_tooltip"));
            ImGui.sameLine(0.0f, 4.0f);
            float textX = ImGui.getCursorPosX();
            ImGui.alignTextToFramePadding();
            ImGui.setCursorPosX(textX + (scaleWidth - ImGui.calcTextSizeX(scale)) * 0.5f);
            ImGui.textUnformatted(scale);
            ImGui.sameLine(0.0f, 0.0f);
            ImGui.setCursorPosX(textX + scaleWidth + 4.0f);
            if (ImGui.button("+##ScaleUp", small, small)) {
                FlashbackPreview.setUiScale(FlashbackPreview.uiScale() + 0.1f);
            }
            ThemeStudioImGui.tooltip(ThemeStudioImGui.tr("preview.scale_tooltip"));
            ImGui.sameLine(0.0f, 12.0f);
            if (ImGui.button(fit + "##Fit")) {
                FlashbackPreview.resetFrame();
            }
            ThemeStudioImGui.tooltip(ThemeStudioImGui.tr("preview.fit_tooltip"));

            float pad = 12.0f;
            ImGui.setCursorPos(pad, ThemeStudioImGui.PANEL_HEADER_HEIGHT + pad);
            FlashbackPreview.render(previewTheme, width - pad * 2.0f,
                    height - ThemeStudioImGui.PANEL_HEADER_HEIGHT - pad * 2.0f);
        }
        ImGui.endChild();
    }

    private PreviewPanel() {
    }
}
