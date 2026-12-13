package dev.tatutoriku.flashbackuistudio.screen;

import dev.tatutoriku.flashbackuistudio.theme.TemplateLibrary;
import dev.tatutoriku.flashbackuistudio.theme.ThemeManager;
import dev.tatutoriku.flashbackuistudio.theme.ThemeTemplate;
import imgui.moulberry90.ImGui;
import imgui.moulberry90.flag.ImGuiCol;
import imgui.moulberry90.flag.ImGuiSelectableFlags;
import imgui.moulberry90.flag.ImGuiStyleVar;
import imgui.moulberry90.flag.ImGuiTableColumnFlags;
import imgui.moulberry90.flag.ImGuiTableFlags;

import java.util.ArrayList;
import java.util.List;

/** Template browser state and rendering, kept separate from the editor workspace. */
final class TemplatePanel {
    private static String selectedId = "";
    private static int filter;

    static void select(String id) {
        selectedId = id == null ? "" : id;
    }

    static void clearIfSelected(String id) {
        if (id != null && id.equals(selectedId)) {
            selectedId = "";
        }
    }

    static void render(float width, float height) {
        List<ThemeTemplate> builtIns = TemplateLibrary.builtIns();
        List<ThemeTemplate> custom = TemplateLibrary.userTemplates();
        String count = Integer.toString(builtIns.size() + custom.size());
        if (ThemeStudioImGui.beginPanel("##TemplatesPanel", ThemeStudioImGui.tr("templates.title"),
                count, width, height)) {
            String saveAs = ThemeStudioImGui.tr("templates.save_as");
            String folder = ThemeStudioImGui.tr("templates.open_folder");
            ThemeStudioImGui.headerActions(ThemeStudioImGui.buttonWidth(saveAs) + 6.0f
                    + ThemeStudioImGui.buttonWidth(folder));
            if (ImGui.button(saveAs + "##SaveAs")) {
                ThemeStudioImGui.requestSaveAs(false);
            }
            ThemeStudioImGui.tooltip(ThemeStudioImGui.tr("tooltip.save_template"));
            ImGui.sameLine(0.0f, 6.0f);
            if (ImGui.button(folder + "##Folder")) {
                ThemeStudioImGui.openTemplateFolder();
            }

            ImGui.setCursorPos(12.0f, ThemeStudioImGui.PANEL_HEADER_HEIGHT + 10.0f);
            renderFilterTabs(new String[]{ThemeStudioImGui.tr("templates.all"),
                    ThemeStudioImGui.tr("templates.builtin"), ThemeStudioImGui.tr("templates.custom")});

            ThemeTemplate selected = findById(selectedId);
            String edit = ThemeStudioImGui.tr("templates.edit");
            String apply = ThemeStudioImGui.tr("templates.apply");
            String delete = ThemeStudioImGui.tr("templates.delete");
            float actionWidth = Math.max(72.0f, Math.max(ThemeStudioImGui.buttonWidth(edit),
                    Math.max(ThemeStudioImGui.buttonWidth(apply), ThemeStudioImGui.buttonWidth(delete))));
            float actionsWidth = actionWidth * 3.0f + 6.0f * 2;
            ImGui.sameLine();
            ImGui.setCursorPosX(Math.max(ImGui.getCursorPosX() + 8.0f, width - 12.0f - actionsWidth));
            ImGui.beginDisabled(selected == null);
            if (ImGui.button(edit + "##EditSelected", actionWidth, 0.0f)) {
                ThemeStudioImGui.requestOpen(selected);
            }
            ThemeStudioImGui.tooltip(ThemeStudioImGui.tr("tooltip.edit"));
            ImGui.sameLine(0.0f, 6.0f);
            boolean canApply = selected != null && selected.valid() && !ThemeStudioImGui.isApplied(selected);
            ImGui.beginDisabled(!canApply);
            StudioStyle.pushPrimaryButton();
            if (ImGui.button(apply + "##ApplySelected", actionWidth, 0.0f)) {
                ThemeStudioImGui.applyTemplate(selected);
            }
            ImGui.popStyleColor(4);
            ImGui.endDisabled();
            ThemeStudioImGui.tooltip(ThemeStudioImGui.tr("tooltip.apply_template"));
            ImGui.sameLine(0.0f, 6.0f);
            ImGui.beginDisabled(selected == null || selected.builtIn());
            if (ImGui.button(delete + "##DeleteSelected", actionWidth, 0.0f)) {
                ThemeStudioImGui.requestDelete(selected);
            }
            ImGui.endDisabled();
            ImGui.endDisabled();

            List<ThemeTemplate> visible = new ArrayList<>();
            if (filter != 2) {
                visible.addAll(builtIns);
            }
            if (filter != 1) {
                visible.addAll(custom);
            }
            float tableTop = ImGui.getCursorPosY() + 6.0f;
            ImGui.setCursorPos(10.0f, tableTop);
            renderTable(visible, width - 20.0f, height - tableTop - 10.0f);
        }
        ImGui.endChild();
    }

    private static void renderFilterTabs(String[] labels) {
        float x = ImGui.getCursorScreenPosX();
        float y = ImGui.getCursorScreenPosY();
        float total = 0.0f;
        for (String label : labels) {
            total += ThemeStudioImGui.buttonWidth(label) + 2.0f;
        }
        ImGui.getWindowDrawList().addRectFilled(x - 2.0f, y - 2.0f, x + total,
                y + ImGui.getFrameHeight() + 2.0f, StudioStyle.abgr(StudioStyle.BASE), 8.0f);
        for (int index = 0; index < labels.length; index++) {
            if (index > 0) {
                ImGui.sameLine(0.0f, 2.0f);
            }
            boolean selected = filter == index;
            if (selected) {
                StudioStyle.color(ImGuiCol.Button, StudioStyle.ELEVATED_HOVER);
                StudioStyle.color(ImGuiCol.ButtonHovered, StudioStyle.ELEVATED_HOVER);
                StudioStyle.color(ImGuiCol.ButtonActive, StudioStyle.BORDER_STRONG);
            } else {
                StudioStyle.pushGhostButton();
            }
            StudioStyle.color(ImGuiCol.Text, selected ? StudioStyle.TEXT : StudioStyle.TEXT_MUTED);
            if (ImGui.button(labels[index] + "##Filter" + index)) {
                filter = index;
            }
            ImGui.popStyleColor(4);
        }
    }

    private static void renderTable(List<ThemeTemplate> templates, float width, float height) {
        if (templates.isEmpty()) {
            ImGui.setCursorPosX(14.0f);
            ImGui.textDisabled(ThemeStudioImGui.tr("templates.empty"));
            return;
        }
        int flags = ImGuiTableFlags.RowBg | ImGuiTableFlags.ScrollY | ImGuiTableFlags.Resizable
                | ImGuiTableFlags.BordersOuterH | ImGuiTableFlags.SizingStretchProp | ImGuiTableFlags.PadOuterX;
        StudioStyle.color(ImGuiCol.TableHeaderBg, StudioStyle.PANEL_HEADER);
        StudioStyle.color(ImGuiCol.TableRowBg, 0x00000000);
        StudioStyle.color(ImGuiCol.TableRowBgAlt, 0x08FFFFFF);
        StudioStyle.color(ImGuiCol.TableBorderLight, StudioStyle.BORDER);
        StudioStyle.color(ImGuiCol.TableBorderStrong, StudioStyle.BORDER);
        StudioStyle.color(ImGuiCol.Header, 0x406E8BFF);
        StudioStyle.color(ImGuiCol.HeaderHovered, 0x18FFFFFF);
        StudioStyle.color(ImGuiCol.HeaderActive, 0x556E8BFF);
        ImGui.pushStyleVar(ImGuiStyleVar.CellPadding, 8.0f, 4.0f);
        if (ImGui.beginTable("##TemplateTable", 3, flags, width, Math.max(60.0f, height))) {
            ImGui.tableSetupScrollFreeze(0, 1);
            ImGui.tableSetupColumn(ThemeStudioImGui.tr("column.name"), ImGuiTableColumnFlags.WidthStretch, 1.8f);
            ImGui.tableSetupColumn(ThemeStudioImGui.tr("column.type"), ImGuiTableColumnFlags.WidthStretch, 0.55f);
            ImGui.tableSetupColumn(ThemeStudioImGui.tr("column.state"), ImGuiTableColumnFlags.WidthStretch, 1.2f);
            ImGui.tableHeadersRow();

            float rowHeight = ImGui.getTextLineHeight() + 10.0f;
            float textOffset = (rowHeight - ImGui.getTextLineHeight()) * 0.5f;
            String activeSource = ThemeStudioImGui.normalize(ThemeManager.source());
            String editingId = ThemeStudioImGui.editingDocumentId();
            ThemeTemplate openRequest = null;
            for (ThemeTemplate template : templates) {
                ImGui.tableNextRow(0, rowHeight);
                ImGui.tableNextColumn();
                ImGui.pushID(template.id());
                float rowY = ImGui.getCursorPosY();
                boolean isSelected = template.id().equals(selectedId);
                if (ImGui.selectable("##Row", isSelected,
                        ImGuiSelectableFlags.SpanAllColumns | ImGuiSelectableFlags.AllowDoubleClick,
                        0.0f, rowHeight)) {
                    selectedId = template.id();
                    if (ImGui.isMouseDoubleClicked(0)) {
                        openRequest = template;
                    }
                }
                ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, 10.0f, 8.0f);
                ImGui.pushStyleVar(ImGuiStyleVar.ItemSpacing, 8.0f, 6.0f);
                ImGui.pushStyleVar(ImGuiStyleVar.PopupRounding, 8.0f);
                ImGui.setNextWindowSizeConstraints(180.0f, 0.0f, 420.0f, 600.0f);
                if (ImGui.beginPopupContextItem("##RowMenu")) {
                    selectedId = template.id();
                    renderRowMenu(template, activeSource);
                    ImGui.endPopup();
                }
                ImGui.popStyleVar(3);

                ImGui.sameLine(0.0f, 0.0f);
                ImGui.setCursorPosY(rowY + textOffset);
                ImGui.textUnformatted(template.name());
                ImGui.tableNextColumn();
                ImGui.setCursorPosY(rowY + textOffset);
                ImGui.textColored(StudioStyle.abgr(StudioStyle.TEXT_MUTED), template.builtIn()
                        ? ThemeStudioImGui.tr("templates.type_builtin") : ThemeStudioImGui.tr("templates.type_custom"));
                ImGui.tableNextColumn();
                ImGui.setCursorPosY(rowY + textOffset);
                boolean hasState = false;
                if (!template.valid()) {
                    stateTag(ThemeStudioImGui.tr("templates.invalid"), StudioStyle.ERROR);
                    hasState = true;
                }
                boolean applied = ThemeStudioImGui.normalize(template.source()).equals(activeSource);
                boolean editing = template.id().equals(editingId);
                if (applied) {
                    if (hasState) {
                        ImGui.sameLine(0.0f, 10.0f);
                    }
                    stateTag(ThemeStudioImGui.tr("templates.applied"), StudioStyle.SUCCESS);
                    hasState = true;
                }
                if (editing) {
                    if (hasState) {
                        ImGui.sameLine(0.0f, 10.0f);
                    }
                    stateTag(ThemeStudioImGui.tr("templates.editing")
                            + (ThemeStudioImGui.isDirty() ? " *" : ""), StudioStyle.ACCENT_HOVER);
                    hasState = true;
                }
                if (!hasState) {
                    ImGui.dummy(0.0f, 0.0f);
                }
                ImGui.popID();
            }
            ImGui.endTable();
            if (openRequest != null) {
                ThemeStudioImGui.requestOpen(openRequest);
            }
        }
        ImGui.popStyleVar();
        ImGui.popStyleColor(8);
    }

    private static void stateTag(String label, int color) {
        float x = ImGui.getCursorScreenPosX();
        float y = ImGui.getCursorScreenPosY();
        ImGui.getWindowDrawList().addCircleFilled(x + 4.0f, y + ImGui.getTextLineHeight() * 0.5f,
                3.0f, StudioStyle.abgr(color));
        ImGui.setCursorScreenPos(x + 12.0f, y);
        ImGui.textColored(StudioStyle.abgr(color), label);
    }

    private static void renderRowMenu(ThemeTemplate template, String activeSource) {
        ImGui.textDisabled(template.name());
        ImGui.separator();
        if (ImGui.menuItem(ThemeStudioImGui.tr("templates.edit"))) {
            ThemeStudioImGui.requestOpen(template);
        }
        boolean applied = ThemeStudioImGui.normalize(template.source()).equals(activeSource);
        if (ImGui.menuItem(ThemeStudioImGui.tr("templates.apply"), "", false,
                template.valid() && !applied)) {
            ThemeStudioImGui.applyTemplate(template);
        }
        if (!template.builtIn()) {
            ImGui.separator();
            if (ImGui.menuItem(ThemeStudioImGui.tr("templates.delete"))) {
                ThemeStudioImGui.requestDelete(template);
            }
        }
    }

    private static ThemeTemplate findById(String id) {
        if (id == null || id.isEmpty()) {
            return null;
        }
        for (ThemeTemplate template : TemplateLibrary.builtIns()) {
            if (template.id().equals(id)) {
                return template;
            }
        }
        for (ThemeTemplate template : TemplateLibrary.userTemplates()) {
            if (template.id().equals(id)) {
                return template;
            }
        }
        return null;
    }

    private TemplatePanel() {
    }
}
