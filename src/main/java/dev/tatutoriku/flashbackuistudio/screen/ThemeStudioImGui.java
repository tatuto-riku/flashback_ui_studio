package dev.tatutoriku.flashbackuistudio.screen;

import dev.tatutoriku.flashbackuistudio.FlashbackUiStudioClient;
import dev.tatutoriku.flashbackuistudio.theme.ThemeDiagnostic;
import dev.tatutoriku.flashbackuistudio.theme.ThemeManager;
import dev.tatutoriku.flashbackuistudio.theme.ThemeParseResult;
import dev.tatutoriku.flashbackuistudio.theme.ThemeParser;
import dev.tatutoriku.flashbackuistudio.theme.ThemeTemplate;
import dev.tatutoriku.flashbackuistudio.theme.TemplateLibrary;
import dev.tatutoriku.flashbackuistudio.theme.UiTheme;
import imgui.moulberry90.ImDrawList;
import imgui.moulberry90.ImGui;
import imgui.moulberry90.ImGuiViewport;
import imgui.moulberry90.flag.ImGuiChildFlags;
import imgui.moulberry90.flag.ImGuiCol;
import imgui.moulberry90.flag.ImGuiHoveredFlags;
import imgui.moulberry90.flag.ImGuiKey;
import imgui.moulberry90.flag.ImGuiStyleVar;
import imgui.moulberry90.flag.ImGuiWindowFlags;
import net.minecraft.Util;
import net.minecraft.client.resources.language.I18n;

import java.io.IOException;
import java.nio.file.Files;

/**
 * The studio workspace: theme code on the left, a live Flashback preview on the top
 * right and the template list on the bottom right.
 *
 * <p>Three things are kept apart on purpose:
 * <ul>
 *   <li><b>editing</b> - the document open in the code editor (a template, or the
 *       active theme when it matches no template). "Unsaved" compares against it.</li>
 *   <li><b>applied</b> - what Flashback currently uses ({@code theme.fuis}).</li>
 *   <li><b>selected</b> - the highlighted row of the template list.</li>
 * </ul>
 */
public final class ThemeStudioImGui {
    private static final int ROOT_FLAGS = ImGuiWindowFlags.NoDecoration
            | ImGuiWindowFlags.NoMove
            | ImGuiWindowFlags.NoResize
            | ImGuiWindowFlags.NoSavedSettings
            | ImGuiWindowFlags.NoDocking
            | ImGuiWindowFlags.NoScrollbar
            | ImGuiWindowFlags.NoScrollWithMouse
            | ImGuiWindowFlags.NoBringToFrontOnFocus;
    private static final int STATIC_FLAGS = ImGuiWindowFlags.NoScrollbar | ImGuiWindowFlags.NoScrollWithMouse;

    private static final float HEADER_HEIGHT = 50.0f;
    private static final float FOOTER_HEIGHT = 26.0f;
    static final float PANEL_HEADER_HEIGHT = 38.0f;
    private static final float GAP = 10.0f;
    private static final float SPLITTER = 10.0f;
    private static final int ROUND_TOP = 0x30;

    private static final EditorPanel EDITOR = new EditorPanel();
    private static final StudioDialogController DIALOGS = new StudioDialogController();

    private static ThemeParseResult parseResult = ThemeParser.parse(TemplateLibrary.defaultTemplate().source());
    private static UiTheme previewTheme = TemplateLibrary.defaultTemplate().theme();

    // Editing document.
    private static ThemeTemplate editingDoc;
    private static String editingLabel = "";
    private static String baseline;

    private static String status = "";
    private static int statusColor = StudioStyle.TEXT_MUTED;
    private static double statusTime = -100.0;

    private static float leftFraction = 0.42f;
    private static float previewFraction = 0.6f;

    public static void open() {
        TemplateLibrary.reload();
        String active = ThemeManager.source();
        ThemeTemplate match = findTemplate(active);
        EDITOR.setSource(active);
        EDITOR.resetCursor();
        if (match != null) {
            editingDoc = match;
            editingLabel = match.name();
        } else {
            editingDoc = null;
            editingLabel = tr("doc.active");
        }
        baseline = active;
        TemplatePanel.select(match != null ? match.id() : "");
        parseSource();
        // No ImGui calls here: the studio may be constructed outside of a frame.
        status = "";
        statusTime = -100.0;
        DIALOGS.reset();
    }

    // ------------------------------------------------------------------ input hooks

    public static boolean deleteFromEditor() {
        return EDITOR.delete(ThemeStudioImGui::sourceChanged);
    }

    public static boolean isEditorActive() {
        return EDITOR.active();
    }

    /** Escape outside text input: returns true when an open dialog consumes it. */
    public static boolean consumeEscape() {
        return DIALOGS.consumeEscape();
    }

    // ------------------------------------------------------------------ frame

    public static void render(ThemeStudioScreen screen) {
        ImGuiViewport viewport = ImGui.getMainViewport();
        ImGui.setNextWindowPos(viewport.getPosX(), viewport.getPosY());
        ImGui.setNextWindowSize(viewport.getSizeX(), viewport.getSizeY());
        // The dim colour is read when ImGui renders, after our pushes are popped.
        // Flashback re-applies its own style on its next frame.
        ImGui.getStyle().setColor(ImGuiCol.ModalWindowDimBg, StudioStyle.abgr(0xA8030508));

        StudioStyle.push();
        if (ImGui.begin("Flashback UI Studio###FlashbackUiStudio", ROOT_FLAGS)) {
            handleShortcuts();
            float width = ImGui.getWindowWidth();
            float height = ImGui.getWindowHeight();
            if (!renderHeader(screen, width)) {
                renderWorkspace(GAP, HEADER_HEIGHT + GAP, width - GAP * 2.0f,
                        height - HEADER_HEIGHT - FOOTER_HEIGHT - GAP * 2.0f);
                renderFooter(width, height);
                DIALOGS.render(editingLabel);
            }
        }
        ImGui.end();
        StudioStyle.pop();
        DIALOGS.endFrame();
    }

    private static void handleShortcuts() {
        if (!DIALOGS.visible() && ImGui.getIO().getKeyCtrl() && ImGui.isKeyPressed(ImGuiKey.S, false)) {
            saveDocument();
        }
    }

    // ------------------------------------------------------------------ header

    /** Returns true when the studio was closed. */
    private static boolean renderHeader(ThemeStudioScreen screen, float width) {
        ImDrawList drawList = ImGui.getWindowDrawList();
        float x = ImGui.getWindowPosX();
        float y = ImGui.getWindowPosY();
        drawList.addRectFilled(x, y, x + width, y + HEADER_HEIGHT, StudioStyle.abgr(StudioStyle.PANEL_HEADER));
        drawList.addLine(x, y + HEADER_HEIGHT - 0.5f, x + width, y + HEADER_HEIGHT - 0.5f,
                StudioStyle.abgr(StudioStyle.BORDER));

        float lineHeight = ImGui.getTextLineHeight();
        float textX = x + 18.0f;
        String title = "Flashback UI Studio";
        String subtitle = tr("studio.subtitle");
        drawList.addText(textX, y + HEADER_HEIGHT * 0.5f - lineHeight, StudioStyle.abgr(StudioStyle.TEXT), title);
        drawList.addText(textX, y + HEADER_HEIGHT * 0.5f, StudioStyle.abgr(StudioStyle.TEXT_MUTED), subtitle);
        float titleWidth = Math.max(ImGui.calcTextSizeX(title), ImGui.calcTextSizeX(subtitle));

        // State pill for the editing document.
        String pill;
        int pillColor;
        long errors = errorCount();
        if (errors > 0) {
            pill = tr("status.errors", errors);
            pillColor = StudioStyle.ERROR;
        } else if (isDirty()) {
            pill = tr("status.unsaved");
            pillColor = StudioStyle.WARNING;
        } else {
            pill = tr("status.saved");
            pillColor = StudioStyle.SUCCESS;
        }
        float pillX = textX + titleWidth + 20.0f;
        float pillWidth = ImGui.calcTextSizeX(pill) + 28.0f;
        float pillHeight = lineHeight + 8.0f;
        float pillY = y + (HEADER_HEIGHT - pillHeight) * 0.5f;
        drawList.addRectFilled(pillX, pillY, pillX + pillWidth, pillY + pillHeight,
                StudioStyle.abgr(StudioStyle.withAlpha(pillColor, 0x22)), pillHeight * 0.5f);
        drawList.addRect(pillX, pillY, pillX + pillWidth, pillY + pillHeight,
                StudioStyle.abgr(StudioStyle.withAlpha(pillColor, 0x66)), pillHeight * 0.5f);
        drawList.addCircleFilled(pillX + 11.0f, pillY + pillHeight * 0.5f, 3.5f, StudioStyle.abgr(pillColor));
        drawList.addText(pillX + 20.0f, pillY + 4.0f, StudioStyle.abgr(pillColor), pill);

        // Actions, right aligned: Revert, Save, Apply to Flashback, Close.
        String revert = tr("button.revert");
        String saveLabel = tr("button.save");
        String applyLabel = tr("button.apply");
        String close = tr("button.close");
        float buttonHeight = ImGui.getFrameHeight();
        float total = buttonWidth(revert) + buttonWidth(saveLabel) + buttonWidth(applyLabel)
                + buttonWidth(close) + 8.0f * 2 + 22.0f;
        ImGui.setCursorPos(width - 16.0f - total, (HEADER_HEIGHT - buttonHeight) * 0.5f);

        ImGui.beginDisabled(baseline == null || !isDirty());
        if (ImGui.button(revert + "##Revert")) {
            revert();
        }
        ImGui.endDisabled();
        tooltip(tr("tooltip.revert"));

        ImGui.sameLine(0.0f, 8.0f);
        ImGui.beginDisabled(!parseResult.successful() || !isDirty());
        if (ImGui.button(saveLabel + "##Save")) {
            saveDocument();
        }
        ImGui.endDisabled();
        tooltip(editingDoc != null && !editingDoc.builtIn() ? tr("tooltip.save") : tr("tooltip.save_as"));

        ImGui.sameLine(0.0f, 8.0f);
        boolean applied = normalize(EDITOR.source()).equals(normalize(ThemeManager.source()));
        ImGui.beginDisabled(!parseResult.successful() || applied);
        StudioStyle.pushPrimaryButton();
        if (ImGui.button(applyLabel + "##Apply")) {
            applyEditor();
        }
        ImGui.popStyleColor(4);
        ImGui.endDisabled();
        tooltip(applied ? tr("tooltip.applied") : tr("tooltip.apply"));

        ImGui.sameLine(0.0f, 22.0f);
        StudioStyle.pushGhostButton();
        boolean closeClicked = ImGui.button(close + "##Close");
        ImGui.popStyleColor(3);
        if (closeClicked) {
            screen.closeToParent();
            return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ workspace

    private static void renderWorkspace(float x, float y, float width, float height) {
        float leftWidth = Math.round(Math.max(260.0f, Math.min(width - 360.0f, width * leftFraction)));
        float rightX = x + leftWidth + SPLITTER;
        float rightWidth = width - leftWidth - SPLITTER;
        float previewHeight = Math.round(Math.max(200.0f, Math.min(height - 170.0f, height * previewFraction)));
        float templatesY = y + previewHeight + SPLITTER;
        float templatesHeight = height - previewHeight - SPLITTER;

        ImGui.setCursorPos(x, y);
        EDITOR.render(leftWidth, height, editingLabel, isDirty(), parseResult, ThemeStudioImGui::sourceChanged);

        ImGui.setCursorPos(x + leftWidth, y);
        float delta = splitter("##SplitVertical", SPLITTER, height, true);
        if (delta != 0.0f) {
            leftFraction = clamp(leftFraction + delta / width, 0.22f, 0.7f);
        }

        ImGui.setCursorPos(rightX, y);
        PreviewPanel.render(rightWidth, previewHeight, parseResult, previewTheme);

        ImGui.setCursorPos(rightX, y + previewHeight);
        delta = splitter("##SplitHorizontal", rightWidth, SPLITTER, false);
        if (delta != 0.0f) {
            previewFraction = clamp(previewFraction + delta / height, 0.3f, 0.82f);
        }

        ImGui.setCursorPos(rightX, templatesY);
        TemplatePanel.render(rightWidth, templatesHeight);
    }

    /** Draws a draggable splitter and returns the mouse delta along its axis. */
    private static float splitter(String id, float width, float height, boolean vertical) {
        float x = ImGui.getCursorScreenPosX();
        float y = ImGui.getCursorScreenPosY();
        ImGui.invisibleButton(id, width, height);
        boolean hovered = ImGui.isItemHovered();
        boolean active = ImGui.isItemActive();
        ImDrawList drawList = ImGui.getWindowDrawList();
        int color = StudioStyle.abgr(active ? StudioStyle.ACCENT
                : hovered ? StudioStyle.ACCENT_HOVER : StudioStyle.BORDER_STRONG);
        float cx = x + width * 0.5f;
        float cy = y + height * 0.5f;
        if (vertical) {
            if (hovered || active) {
                drawList.addLine(cx, y + 4.0f, cx, y + height - 4.0f, color, 2.0f);
            }
            for (int dot = -1; dot <= 1; dot++) {
                drawList.addCircleFilled(cx, cy + dot * 6.0f, 1.6f, color);
            }
        } else {
            if (hovered || active) {
                drawList.addLine(x + 4.0f, cy, x + width - 4.0f, cy, color, 2.0f);
            }
            for (int dot = -1; dot <= 1; dot++) {
                drawList.addCircleFilled(cx + dot * 6.0f, cy, 1.6f, color);
            }
        }
        if (!active) {
            return 0.0f;
        }
        return vertical ? ImGui.getIO().getMouseDeltaX() : ImGui.getIO().getMouseDeltaY();
    }

    /** Begins a bordered panel with a header strip. Always pair with {@code endChild()}. */
    static boolean beginPanel(String id, String title, String subtitle, float width, float height) {
        ImGui.pushStyleColor(ImGuiCol.ChildBg, StudioStyle.abgr(StudioStyle.PANEL));
        boolean open = ImGui.beginChild(id, width, height, ImGuiChildFlags.Border, STATIC_FLAGS);
        ImGui.popStyleColor();
        if (!open) {
            return false;
        }
        ImDrawList drawList = ImGui.getWindowDrawList();
        float x = ImGui.getWindowPosX();
        float y = ImGui.getWindowPosY();
        drawList.addRectFilled(x + 1.0f, y + 1.0f, x + width - 1.0f, y + PANEL_HEADER_HEIGHT,
                StudioStyle.abgr(StudioStyle.PANEL_HEADER), 8.0f, ROUND_TOP);
        drawList.addLine(x + 1.0f, y + PANEL_HEADER_HEIGHT, x + width - 1.0f, y + PANEL_HEADER_HEIGHT,
                StudioStyle.abgr(StudioStyle.BORDER));
        float textY = y + (PANEL_HEADER_HEIGHT - ImGui.getTextLineHeight()) * 0.5f;
        drawList.addRectFilled(x + 12.0f, textY + 2.0f, x + 15.0f, textY + ImGui.getTextLineHeight() - 2.0f,
                StudioStyle.abgr(StudioStyle.ACCENT), 1.5f);
        drawList.addText(x + 22.0f, textY, StudioStyle.abgr(StudioStyle.TEXT), title);
        if (subtitle != null && !subtitle.isEmpty()) {
            drawList.addText(x + 32.0f + ImGui.calcTextSizeX(title), textY,
                    StudioStyle.abgr(StudioStyle.TEXT_MUTED), subtitle);
        }
        return true;
    }

    /** Places the cursor for right-aligned header widgets of the given total width. */
    static void headerActions(float totalWidth) {
        ImGui.setCursorPos(ImGui.getWindowWidth() - totalWidth - 10.0f,
                (PANEL_HEADER_HEIGHT - ImGui.getFrameHeight()) * 0.5f);
    }

    static float buttonWidth(String label) {
        return ImGui.calcTextSizeX(label) + ImGui.getStyle().getFramePaddingX() * 2.0f;
    }

    // ------------------------------------------------------------------ footer

    private static void renderFooter(float width, float height) {
        ImDrawList drawList = ImGui.getWindowDrawList();
        float x = ImGui.getWindowPosX();
        float y = ImGui.getWindowPosY() + height - FOOTER_HEIGHT;
        drawList.addRectFilled(x, y, x + width, y + FOOTER_HEIGHT, StudioStyle.abgr(StudioStyle.PANEL_HEADER));
        drawList.addLine(x, y, x + width, y, StudioStyle.abgr(StudioStyle.BORDER));
        float textY = y + (FOOTER_HEIGHT - ImGui.getTextLineHeight()) * 0.5f;

        String source = EDITOR.source();
        int cursor = Math.max(0, Math.min(EDITOR.cursor(), source.length()));
        int line = 1;
        int column = 1;
        for (int index = 0; index < cursor; index++) {
            if (source.charAt(index) == '\n') {
                line++;
                column = 1;
            } else {
                column++;
            }
        }
        float cursorX = x + 14.0f;
        String position = tr("editor.line", line, column);
        drawList.addText(cursorX, textY, StudioStyle.abgr(StudioStyle.TEXT_MUTED), position);
        cursorX += ImGui.calcTextSizeX(position) + 18.0f;

        if (!status.isEmpty() && ImGui.getTime() - statusTime < 6.0) {
            drawList.addCircleFilled(cursorX + 3.0f, y + FOOTER_HEIGHT * 0.5f, 3.0f, StudioStyle.abgr(statusColor));
            drawList.addText(cursorX + 12.0f, textY, StudioStyle.abgr(statusColor), status);
        }

        String hint = tr("footer.hint");
        drawList.addText(x + width - ImGui.calcTextSizeX(hint) - 14.0f, textY,
                StudioStyle.abgr(StudioStyle.TEXT_FAINT), hint);
    }

    // ------------------------------------------------------------------ actions

    static void requestOpen(ThemeTemplate template) {
        if (template == null) {
            return;
        }
        if (editingDoc != null && editingDoc.id().equals(template.id()) && !isDirty()) {
            return;
        }
        if (isDirty()) {
            DIALOGS.requestDiscard(template);
            return;
        }
        openDocument(template);
    }

    static void openDocument(ThemeTemplate template) {
        EDITOR.setSource(template.source());
        editingDoc = template;
        editingLabel = template.name();
        baseline = template.source();
        EDITOR.resetCursor();
        parseSource();
        setStatus(tr("msg.opened", template.name()), StudioStyle.ACCENT_HOVER);
    }

    static void requestDelete(ThemeTemplate template) {
        if (template == null || template.builtIn()) {
            return;
        }
        DIALOGS.requestDelete(template);
    }

    static void requestSaveAs(boolean appliesWhenSaved) {
        String base = editingDoc != null && !editingDoc.builtIn() ? editingDoc.name() : defaultTemplateName();
        DIALOGS.requestSaveAs(base, appliesWhenSaved);
    }

    /** Saves the editing document; built-ins and the unregistered active theme become a new template. */
    private static void saveDocument() {
        if (!parseResult.successful()) {
            setStatus(tr("msg.has_errors"), StudioStyle.ERROR);
            return;
        }
        boolean wasApplied = baseline != null && normalize(baseline).equals(normalize(ThemeManager.source()));
        if (editingDoc == null || editingDoc.builtIn()) {
            requestSaveAs(wasApplied);
            return;
        }
        if (!isDirty()) {
            return;
        }
        try {
            ThemeTemplate saved = TemplateLibrary.save(editingDoc.name(), EDITOR.source());
            editingDoc = saved;
            baseline = EDITOR.source();
            if (wasApplied) {
                ThemeManager.save(EDITOR.source());
                setStatus(tr("msg.saved_applied", saved.name()), StudioStyle.SUCCESS);
            } else {
                setStatus(tr("msg.saved", saved.name()), StudioStyle.SUCCESS);
            }
        } catch (IOException exception) {
            fail(exception);
        }
    }

    static void saveAs(String name) {
        try {
            ThemeTemplate saved = TemplateLibrary.save(name, EDITOR.source());
            editingDoc = saved;
            editingLabel = saved.name();
            baseline = EDITOR.source();
            if (DIALOGS.saveAsApplies() && parseResult.successful()) {
                ThemeManager.save(EDITOR.source());
                setStatus(tr("msg.saved_applied", saved.name()), StudioStyle.SUCCESS);
            } else {
                setStatus(tr("msg.saved", saved.name()), StudioStyle.SUCCESS);
            }
        } catch (IOException exception) {
            fail(exception);
        }
    }

    /** Applies the code in the editor to Flashback without touching the document. */
    private static void applyEditor() {
        if (!parseResult.successful()) {
            setStatus(tr("msg.has_errors"), StudioStyle.ERROR);
            return;
        }
        try {
            ThemeManager.save(EDITOR.source());
            setStatus(tr("msg.applied", editingLabel), StudioStyle.SUCCESS);
        } catch (IOException exception) {
            fail(exception);
        }
    }

    /** Applies a template to Flashback; the editor is left as it is. */
    static void applyTemplate(ThemeTemplate template) {
        if (template == null || !template.valid()) {
            setStatus(tr("templates.invalid"), StudioStyle.ERROR);
            return;
        }
        try {
            ThemeManager.save(template.source());
            setStatus(tr("msg.applied", template.name()), StudioStyle.SUCCESS);
        } catch (IOException exception) {
            fail(exception);
        }
    }

    static void deleteTemplate(ThemeTemplate template) {
        try {
            TemplateLibrary.delete(template);
            if (editingDoc != null && editingDoc.id().equals(template.id())) {
                editingDoc = null;
                editingLabel = tr("doc.untitled");
                baseline = null;
            }
            TemplatePanel.clearIfSelected(template.id());
            setStatus(tr("msg.template_deleted", template.name()), StudioStyle.TEXT_MUTED);
        } catch (IOException exception) {
            fail(exception);
        }
    }

    static void openTemplateFolder() {
        try {
            Files.createDirectories(TemplateLibrary.directory());
            Util.getPlatform().openFile(TemplateLibrary.directory().toFile());
        } catch (IOException exception) {
            fail(exception);
        }
    }

    private static void revert() {
        if (baseline == null) {
            return;
        }
        EDITOR.setSource(baseline);
        parseSource();
        setStatus(tr("msg.reverted"), StudioStyle.TEXT_MUTED);
    }

    private static void sourceChanged() {
        parseSource();
        if (!parseResult.successful()) {
            setStatus(tr("msg.has_errors_live"), StudioStyle.ERROR);
        } else if (!parseResult.diagnostics().isEmpty()) {
            setStatus(tr("msg.warnings"), StudioStyle.WARNING);
        } else {
            setStatus(tr("msg.live"), StudioStyle.TEXT_MUTED);
        }
    }

    private static void parseSource() {
        parseResult = ThemeParser.parse(EDITOR.source());
        if (parseResult.successful()) {
            previewTheme = parseResult.theme();
        }
    }

    private static void fail(IOException exception) {
        setStatus(tr("msg.save_failed", exception.getMessage()), StudioStyle.ERROR);
        FlashbackUiStudioClient.LOGGER.error("UI Studio file operation failed", exception);
    }

    // ------------------------------------------------------------------ helpers

    static boolean isDirty() {
        return baseline == null || !EDITOR.source().equals(baseline);
    }

    static boolean isApplied(ThemeTemplate template) {
        return normalize(template.source()).equals(normalize(ThemeManager.source()));
    }

    static String normalize(String source) {
        return source.replace("\r", "").strip();
    }

    private static ThemeTemplate findTemplate(String source) {
        String normalized = normalize(source);
        for (ThemeTemplate template : TemplateLibrary.userTemplates()) {
            if (normalize(template.source()).equals(normalized)) {
                return template;
            }
        }
        for (ThemeTemplate template : TemplateLibrary.builtIns()) {
            if (normalize(template.source()).equals(normalized)) {
                return template;
            }
        }
        return null;
    }

    static String editingDocumentId() {
        return editingDoc == null ? "" : editingDoc.id();
    }

    private static String defaultTemplateName() {
        String base = tr("templates.default_name");
        String name = base;
        int suffix = 2;
        while (TemplateLibrary.exists(name)) {
            name = base + " " + suffix++;
        }
        return name;
    }

    private static long errorCount() {
        return parseResult.diagnostics().stream()
                .filter(diagnostic -> diagnostic.severity() == ThemeDiagnostic.Severity.ERROR)
                .count();
    }

    private static void setStatus(String message, int color) {
        status = message;
        statusColor = color;
        statusTime = ImGui.getTime();
    }

    static void tooltip(String text) {
        if (ImGui.isItemHovered(ImGuiHoveredFlags.AllowWhenDisabled)) {
            ImGui.setTooltip(text);
        }
    }

    static String tr(String key, Object... args) {
        return I18n.get("flashback_ui_studio." + key, args);
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private ThemeStudioImGui() {
    }
}
