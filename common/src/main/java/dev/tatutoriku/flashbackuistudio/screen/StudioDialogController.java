package dev.tatutoriku.flashbackuistudio.screen;

import dev.tatutoriku.flashbackuistudio.theme.TemplateLibrary;
import dev.tatutoriku.flashbackuistudio.theme.ThemeTemplate;
import imgui.moulberry90.ImDrawList;
import imgui.moulberry90.ImGui;
import imgui.moulberry90.ImGuiViewport;
import imgui.moulberry90.flag.ImGuiCol;
import imgui.moulberry90.flag.ImGuiCond;
import imgui.moulberry90.flag.ImGuiInputTextFlags;
import imgui.moulberry90.flag.ImGuiStyleVar;
import imgui.moulberry90.flag.ImGuiWindowFlags;
import imgui.moulberry90.type.ImString;

/** Owns modal state and rendering for discard, delete and save-as workflows. */
final class StudioDialogController {
    private static final int FLAGS = ImGuiWindowFlags.NoTitleBar | ImGuiWindowFlags.AlwaysAutoResize
            | ImGuiWindowFlags.NoSavedSettings | ImGuiWindowFlags.NoMove;
    private static final float WIDTH = 420.0f;

    private final ImString templateName = new ImString(64);
    private ThemeTemplate pendingOpen;
    private ThemeTemplate deleteTarget;
    private boolean saveAsApplies;
    private String openDialog;
    private boolean visible;
    private boolean escapeRequested;

    void reset() {
        pendingOpen = null;
        deleteTarget = null;
        openDialog = null;
        visible = false;
        escapeRequested = false;
    }

    boolean consumeEscape() {
        if (visible || openDialog != null) {
            escapeRequested = true;
            return true;
        }
        return false;
    }

    boolean visible() {
        return visible;
    }

    boolean saveAsApplies() {
        return saveAsApplies;
    }

    void requestDiscard(ThemeTemplate template) {
        pendingOpen = template;
        openDialog = "DiscardDialog";
    }

    void requestDelete(ThemeTemplate template) {
        deleteTarget = template;
        openDialog = "DeleteDialog";
    }

    void requestSaveAs(String suggestedName, boolean appliesWhenSaved) {
        saveAsApplies = appliesWhenSaved;
        templateName.set(suggestedName);
        openDialog = "SaveAsDialog";
    }

    void render(String editingLabel) {
        if (openDialog != null) {
            ImGui.openPopup("###" + openDialog);
            openDialog = null;
        }
        visible = false;

        if (begin("DiscardDialog")) {
            String name = pendingOpen == null ? "" : pendingOpen.name();
            header(ThemeStudioImGui.tr("dialog.discard_title"), StudioStyle.WARNING);
            body(ThemeStudioImGui.tr("dialog.discard_body", editingLabel, name));
            int choice = buttons(ThemeStudioImGui.tr("dialog.cancel"),
                    ThemeStudioImGui.tr("dialog.discard"), true);
            if (choice == 1 && pendingOpen != null) {
                ThemeStudioImGui.openDocument(pendingOpen);
            }
            if (choice >= 0) {
                pendingOpen = null;
                ImGui.closeCurrentPopup();
            }
            ImGui.endPopup();
        }

        if (begin("DeleteDialog")) {
            String name = deleteTarget == null ? "" : deleteTarget.name();
            header(ThemeStudioImGui.tr("dialog.delete_title"), StudioStyle.ERROR);
            body(ThemeStudioImGui.tr("dialog.delete_body", name));
            int choice = buttons(ThemeStudioImGui.tr("dialog.cancel"),
                    ThemeStudioImGui.tr("templates.delete"), true);
            if (choice == 1 && deleteTarget != null) {
                ThemeStudioImGui.deleteTemplate(deleteTarget);
            }
            if (choice >= 0) {
                deleteTarget = null;
                ImGui.closeCurrentPopup();
            }
            ImGui.endPopup();
        }

        if (begin("SaveAsDialog")) {
            header(ThemeStudioImGui.tr("dialog.save_title"), StudioStyle.ACCENT);
            body(ThemeStudioImGui.tr("dialog.save_body"));
            if (ImGui.isWindowAppearing()) {
                ImGui.setKeyboardFocusHere();
            }
            ImGui.setNextItemWidth(WIDTH);
            ImGui.pushStyleVar(ImGuiStyleVar.FramePadding, 10.0f, 8.0f);
            boolean submitted = ImGui.inputTextWithHint("##TemplateName",
                    ThemeStudioImGui.tr("dialog.name"), templateName,
                    ImGuiInputTextFlags.EnterReturnsTrue | ImGuiInputTextFlags.AutoSelectAll);
            ImGui.popStyleVar();
            String name = TemplateLibrary.sanitize(templateName.get());
            if (!name.isEmpty() && TemplateLibrary.exists(name)) {
                note(ThemeStudioImGui.tr("dialog.overwrite"), StudioStyle.WARNING);
            }
            if (saveAsApplies) {
                note(ThemeStudioImGui.tr("dialog.save_applies"), StudioStyle.TEXT_MUTED);
            }
            int choice = buttons(ThemeStudioImGui.tr("dialog.cancel"),
                    ThemeStudioImGui.tr("dialog.save"), false);
            if ((choice == 1 || submitted) && !name.isEmpty()) {
                ThemeStudioImGui.saveAs(name);
                ImGui.closeCurrentPopup();
            } else if (choice == 0) {
                ImGui.closeCurrentPopup();
            }
            ImGui.endPopup();
        }
    }

    void endFrame() {
        escapeRequested = false;
    }

    private boolean begin(String id) {
        ImGuiViewport viewport = ImGui.getMainViewport();
        ImGui.setNextWindowPos(viewport.getPosX() + viewport.getSizeX() * 0.5f,
                viewport.getPosY() + viewport.getSizeY() * 0.42f, ImGuiCond.Appearing, 0.5f, 0.5f);
        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, 24.0f, 22.0f);
        ImGui.pushStyleVar(ImGuiStyleVar.WindowRounding, 12.0f);
        ImGui.pushStyleVar(ImGuiStyleVar.WindowBorderSize, 1.0f);
        ImGui.pushStyleVar(ImGuiStyleVar.ItemSpacing, 8.0f, 10.0f);
        StudioStyle.color(ImGuiCol.PopupBg, StudioStyle.PANEL_HEADER);
        StudioStyle.color(ImGuiCol.Border, StudioStyle.BORDER_STRONG);
        boolean open = ImGui.beginPopupModal("###" + id, FLAGS);
        ImGui.popStyleColor(2);
        ImGui.popStyleVar(4);
        if (open) {
            visible = true;
        }
        return open;
    }

    private static void header(String title, int accent) {
        float x = ImGui.getCursorScreenPosX();
        float y = ImGui.getCursorScreenPosY();
        float lineHeight = ImGui.getTextLineHeight();
        ImDrawList drawList = ImGui.getWindowDrawList();
        float cy = y + lineHeight * 0.6f;
        drawList.addCircleFilled(x + 9.0f, cy, 10.0f,
                StudioStyle.abgr(StudioStyle.withAlpha(accent, 0x30)));
        drawList.addCircleFilled(x + 9.0f, cy, 3.5f, StudioStyle.abgr(accent));
        ImGui.setCursorScreenPos(x + 30.0f, y);
        ImGui.setWindowFontScale(1.15f);
        ImGui.textUnformatted(title);
        ImGui.setWindowFontScale(1.0f);
        ImGui.dummy(WIDTH, 0.0f);
    }

    private static void body(String text) {
        note(text, StudioStyle.TEXT_MUTED);
    }

    private static void note(String text, int color) {
        ImGui.pushTextWrapPos(ImGui.getCursorPosX() + WIDTH);
        ImGui.textColored(StudioStyle.abgr(color), text);
        ImGui.popTextWrapPos();
    }

    private int buttons(String secondary, String primary, boolean danger) {
        ImGui.dummy(0.0f, 6.0f);
        ImGui.pushStyleVar(ImGuiStyleVar.FramePadding, 16.0f, 7.0f);
        float secondaryWidth = Math.max(96.0f, ThemeStudioImGui.buttonWidth(secondary));
        float primaryWidth = Math.max(96.0f, ThemeStudioImGui.buttonWidth(primary));
        ImGui.setCursorPosX(ImGui.getCursorPosX() + WIDTH - secondaryWidth - primaryWidth - 8.0f);
        int result = -1;
        if (ImGui.button(secondary + "##DialogSecondary", secondaryWidth, 0.0f) || escapeRequested) {
            result = 0;
        }
        ImGui.sameLine(0.0f, 8.0f);
        if (danger) {
            StudioStyle.color(ImGuiCol.Button, 0xFFDC2626);
            StudioStyle.color(ImGuiCol.ButtonHovered, 0xFFEF4444);
            StudioStyle.color(ImGuiCol.ButtonActive, 0xFFB91C1C);
            StudioStyle.color(ImGuiCol.Text, 0xFFFFFFFF);
        } else {
            StudioStyle.pushPrimaryButton();
        }
        if (ImGui.button(primary + "##DialogPrimary", primaryWidth, 0.0f)) {
            result = 1;
        }
        ImGui.popStyleColor(4);
        ImGui.popStyleVar();
        return result;
    }
}
