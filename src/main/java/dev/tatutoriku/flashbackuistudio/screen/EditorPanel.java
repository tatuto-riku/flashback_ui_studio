package dev.tatutoriku.flashbackuistudio.screen;

import dev.tatutoriku.flashbackuistudio.theme.ThemeDiagnostic;
import dev.tatutoriku.flashbackuistudio.theme.ThemeParseResult;
import imgui.moulberry90.ImDrawList;
import imgui.moulberry90.ImGui;
import imgui.moulberry90.ImGuiInputTextCallbackData;
import imgui.moulberry90.callback.ImGuiInputTextCallback;
import imgui.moulberry90.flag.ImGuiChildFlags;
import imgui.moulberry90.flag.ImGuiCol;
import imgui.moulberry90.flag.ImGuiInputTextFlags;
import imgui.moulberry90.flag.ImGuiKey;
import imgui.moulberry90.flag.ImGuiStyleVar;
import imgui.moulberry90.type.ImString;

import java.util.List;

/** Theme source editor, caret state, syntax highlighting and diagnostics list. */
final class EditorPanel {
    private final ImString source = new ImString(64 * 1024);
    private final ImGuiInputTextCallback callback = new ImGuiInputTextCallback() {
        @Override
        public void accept(ImGuiInputTextCallbackData data) {
            onCallback(data);
        }
    };

    private int cursor;
    private int selectionStart;
    private int selectionEnd;
    private boolean active;
    private int lastCursorLine = -1;
    private int lastAutoIndentFrame = -1;
    private Runnable sourceChanged = () -> { };

    String source() {
        return source.get();
    }

    void setSource(String value) {
        source.set(value);
    }

    int cursor() {
        return cursor;
    }

    boolean active() {
        return active;
    }

    void resetCursor() {
        cursor = 0;
        selectionStart = 0;
        selectionEnd = 0;
        active = false;
        lastCursorLine = -1;
    }

    boolean delete(Runnable onSourceChanged) {
        if (!active) {
            return false;
        }
        String text = source.get();
        int start = Math.max(0, Math.min(Math.min(selectionStart, selectionEnd), text.length()));
        int end = Math.max(0, Math.min(Math.max(selectionStart, selectionEnd), text.length()));
        if (start == end) {
            start = Math.max(0, Math.min(cursor, text.length()));
            end = Math.min(text.length(), start + 1);
        }
        if (start != end) {
            source.set(text.substring(0, start) + text.substring(end));
            cursor = start;
            selectionStart = start;
            selectionEnd = start;
            onSourceChanged.run();
        }
        return true;
    }

    void render(float width, float height, String editingLabel, boolean dirty,
                ThemeParseResult parseResult, Runnable onSourceChanged) {
        this.sourceChanged = onSourceChanged;
        String subtitle = editingLabel + (dirty ? " *" : "");
        if (ThemeStudioImGui.beginPanel("##EditorPanel", ThemeStudioImGui.tr("editor.title"),
                subtitle, width, height)) {
            List<ThemeDiagnostic> diagnostics = parseResult.diagnostics();
            float problemsHeight = diagnostics.isEmpty() ? ImGui.getFrameHeight()
                    : Math.min(5, diagnostics.size()) * ImGui.getTextLineHeightWithSpacing()
                    + ImGui.getTextLineHeightWithSpacing() + 14.0f;
            float codeHeight = height - ThemeStudioImGui.PANEL_HEADER_HEIGHT - problemsHeight - 32.0f;
            ImGui.setCursorPos(10.0f, ThemeStudioImGui.PANEL_HEADER_HEIGHT + 10.0f);
            renderCode(width - 20.0f, Math.max(80.0f, codeHeight), parseResult);
            renderProblems(width - 20.0f, diagnostics);
        }
        ImGui.endChild();
    }

    private void onCallback(ImGuiInputTextCallbackData data) {
        String buffer = data.getBuf();
        boolean enter = ImGui.isKeyPressed(ImGuiKey.Enter) || ImGui.isKeyPressed(ImGuiKey.KeypadEnter);
        if (enter && !data.hasSelection() && lastAutoIndentFrame != ImGui.getFrameCount()) {
            int charCursor = EditorText.byteToCharIndex(buffer, data.getCursorPos());
            if (charCursor > 0 && buffer.charAt(charCursor - 1) == '\n') {
                lastAutoIndentFrame = ImGui.getFrameCount();
                String indent = EditorText.indentAfterNewline(buffer, charCursor);
                if (!indent.isEmpty()) {
                    data.insertChars(data.getCursorPos(), indent);
                    buffer = data.getBuf();
                }
            }
        }
        cursor = EditorText.byteToCharIndex(buffer, data.getCursorPos());
        selectionStart = EditorText.byteToCharIndex(buffer, data.getSelectionStart());
        selectionEnd = EditorText.byteToCharIndex(buffer, data.getSelectionEnd());
    }

    private void renderCode(float width, float height, ThemeParseResult parseResult) {
        ImGui.pushStyleColor(ImGuiCol.ChildBg, StudioStyle.abgr(StudioStyle.CODE_BG));
        ImGui.pushStyleVar(ImGuiStyleVar.ChildRounding, 6.0f);
        boolean open = ImGui.beginChild("##CodeScroll", width, height, ImGuiChildFlags.Border, 0);
        ImGui.popStyleVar();
        ImGui.popStyleColor();
        if (open) {
            String text = source.get();
            String[] lines = text.split("\n", -1);
            float lineHeight = ImGui.getTextLineHeight();
            float gutterWidth = ImGui.calcTextSizeX("0000") + 18.0f;
            float padX = 8.0f;
            float padY = 6.0f;
            float inputHeight = Math.max(ImGui.getContentRegionAvailY() - 2.0f,
                    lines.length * lineHeight + padY * 2.0f + lineHeight * 4.0f);

            ImDrawList drawList = ImGui.getWindowDrawList();
            float windowX = ImGui.getWindowPosX();
            float windowY = ImGui.getWindowPosY();
            float windowHeight = ImGui.getWindowHeight();
            drawList.addRectFilled(windowX + 1.0f, windowY + 1.0f, windowX + gutterWidth,
                    windowY + windowHeight - 1.0f, StudioStyle.abgr(StudioStyle.GUTTER), 6.0f, 0x50);
            drawList.addLine(windowX + gutterWidth, windowY + 1.0f, windowX + gutterWidth,
                    windowY + windowHeight - 1.0f, StudioStyle.abgr(StudioStyle.BORDER));

            ImGui.setCursorPos(gutterWidth, 0.0f);
            ImGui.pushStyleColor(ImGuiCol.Text, 0x00000000);
            ImGui.pushStyleColor(ImGuiCol.FrameBg, 0x00000000);
            ImGui.pushStyleColor(ImGuiCol.FrameBgHovered, 0x00000000);
            ImGui.pushStyleColor(ImGuiCol.FrameBgActive, 0x00000000);
            ImGui.pushStyleVar(ImGuiStyleVar.FramePadding, padX, padY);
            ImGui.pushStyleVar(ImGuiStyleVar.FrameBorderSize, 0.0f);
            int flags = ImGuiInputTextFlags.AllowTabInput | ImGuiInputTextFlags.NoHorizontalScroll
                    | ImGuiInputTextFlags.CallbackAlways;
            boolean changed = ImGui.inputTextMultiline("##ThemeSource", source, -1.0f,
                    inputHeight, flags, callback);
            active = ImGui.isItemActive();
            float itemMinX = ImGui.getItemRectMinX();
            float itemMinY = ImGui.getItemRectMinY();
            float itemMaxX = ImGui.getItemRectMaxX();
            ImGui.popStyleVar(2);
            ImGui.popStyleColor(4);

            if (changed) {
                sourceChanged.run();
                text = source.get();
                lines = text.split("\n", -1);
            }

            int safeCursor = Math.max(0, Math.min(cursor, text.length()));
            int cursorLine = 0;
            int lineStart = 0;
            for (int index = 0; index < safeCursor; index++) {
                if (text.charAt(index) == '\n') {
                    cursorLine++;
                    lineStart = index + 1;
                }
            }
            float textX = itemMinX + padX;
            float textY = itemMinY + padY;
            float clipTop = windowY + 1.0f;
            float clipBottom = windowY + windowHeight - 1.0f;
            int[] lineSeverity = new int[lines.length + 1];
            for (ThemeDiagnostic diagnostic : parseResult.diagnostics()) {
                int line = diagnostic.line() - 1;
                if (line >= 0 && line < lines.length) {
                    int severity = diagnostic.severity() == ThemeDiagnostic.Severity.ERROR ? 2 : 1;
                    lineSeverity[line] = Math.max(lineSeverity[line], severity);
                }
            }

            drawList.pushClipRect(windowX + 1.0f, clipTop,
                    windowX + ImGui.getWindowWidth() - 1.0f, clipBottom, true);
            if (active) {
                float y = textY + cursorLine * lineHeight;
                drawList.addRectFilled(itemMinX, y, itemMaxX, y + lineHeight,
                        StudioStyle.abgr(0x0FFFFFFF));
            }
            for (int lineIndex = 0; lineIndex < lines.length; lineIndex++) {
                float y = textY + lineIndex * lineHeight;
                if (y + lineHeight < clipTop || y > clipBottom) {
                    continue;
                }
                if (lineSeverity[lineIndex] > 0) {
                    int tint = lineSeverity[lineIndex] == 2 ? StudioStyle.ERROR : StudioStyle.WARNING;
                    drawList.addRectFilled(itemMinX, y, itemMaxX, y + lineHeight,
                            StudioStyle.abgr(StudioStyle.withAlpha(tint, 0x1C)));
                    drawList.addRectFilled(windowX + 3.0f, y + 2.0f, windowX + 5.0f,
                            y + lineHeight - 2.0f, StudioStyle.abgr(tint));
                }
                String number = Integer.toString(lineIndex + 1);
                int numberColor = lineSeverity[lineIndex] == 2 ? StudioStyle.ERROR
                        : (active && lineIndex == cursorLine) ? StudioStyle.TEXT : StudioStyle.TEXT_FAINT;
                drawList.addText(windowX + gutterWidth - 8.0f - ImGui.calcTextSizeX(number), y,
                        StudioStyle.abgr(numberColor), number);
                String line = lines[lineIndex];
                for (SyntaxHighlighter.Span span : SyntaxHighlighter.highlight(line)) {
                    float spanX = textX + (span.start() == 0 ? 0.0f
                            : ImGui.calcTextSizeX(line.substring(0, span.start())));
                    drawList.addText(spanX, y, StudioStyle.abgr(span.color()),
                            line.substring(span.start(), span.end()));
                }
            }
            if (active && selectionStart == selectionEnd && (ImGui.getTime() % 1.0) < 0.62) {
                String onLine = text.substring(lineStart, safeCursor);
                float cursorX = textX + (onLine.isEmpty() ? 0.0f : ImGui.calcTextSizeX(onLine));
                float cursorY = textY + cursorLine * lineHeight;
                drawList.addLine(cursorX, cursorY, cursorX, cursorY + lineHeight,
                        StudioStyle.abgr(StudioStyle.ACCENT_HOVER), 1.5f);
            }
            drawList.popClipRect();
            if (active && cursorLine != lastCursorLine) {
                float localY = padY + cursorLine * lineHeight;
                float scrollY = ImGui.getScrollY();
                if (localY < scrollY) {
                    ImGui.setScrollY(Math.max(0.0f, localY - padY));
                } else if (localY + lineHeight > scrollY + windowHeight - padY) {
                    ImGui.setScrollY(localY + lineHeight - windowHeight + padY * 2.0f);
                }
            }
            lastCursorLine = active ? cursorLine : -1;
        }
        ImGui.endChild();
    }

    private static void renderProblems(float width, List<ThemeDiagnostic> diagnostics) {
        ImGui.dummy(0.0f, 2.0f);
        ImGui.setCursorPosX(10.0f);
        if (diagnostics.isEmpty()) {
            float x = ImGui.getCursorScreenPosX();
            float y = ImGui.getCursorScreenPosY();
            float h = ImGui.getFrameHeight();
            ImDrawList drawList = ImGui.getWindowDrawList();
            drawList.addRectFilled(x, y, x + width, y + h,
                    StudioStyle.abgr(StudioStyle.withAlpha(StudioStyle.SUCCESS, 0x14)), 6.0f);
            drawList.addCircleFilled(x + 12.0f, y + h * 0.5f, 3.5f,
                    StudioStyle.abgr(StudioStyle.SUCCESS));
            drawList.addText(x + 22.0f, y + (h - ImGui.getTextLineHeight()) * 0.5f,
                    StudioStyle.abgr(StudioStyle.SUCCESS), ThemeStudioImGui.tr("editor.no_problems"));
            ImGui.dummy(width, h);
            return;
        }
        ImGui.textDisabled(ThemeStudioImGui.tr("editor.problems", diagnostics.size()));
        float listHeight = Math.min(5, diagnostics.size()) * ImGui.getTextLineHeightWithSpacing() + 8.0f;
        ImGui.setCursorPosX(10.0f);
        ImGui.pushStyleColor(ImGuiCol.ChildBg,
                StudioStyle.abgr(StudioStyle.withAlpha(StudioStyle.ERROR, 0x10)));
        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, 8.0f, 4.0f);
        if (ImGui.beginChild("##Problems", width, listHeight,
                ImGuiChildFlags.AlwaysUseWindowPadding, 0)) {
            for (ThemeDiagnostic diagnostic : diagnostics) {
                boolean error = diagnostic.severity() == ThemeDiagnostic.Severity.ERROR;
                float dotX = ImGui.getCursorScreenPosX();
                float dotY = ImGui.getCursorScreenPosY() + ImGui.getTextLineHeight() * 0.5f;
                ImGui.getWindowDrawList().addCircleFilled(dotX + 4.0f, dotY, 3.5f,
                        StudioStyle.abgr(error ? StudioStyle.ERROR : StudioStyle.WARNING));
                ImGui.dummy(8.0f, ImGui.getTextLineHeight());
                ImGui.sameLine();
                ImGui.textColored(StudioStyle.abgr(StudioStyle.TEXT_MUTED),
                        ThemeStudioImGui.tr("editor.line_short", diagnostic.line(), diagnostic.column()));
                ImGui.sameLine();
                ImGui.textUnformatted(diagnostic.message());
            }
        }
        ImGui.endChild();
        ImGui.popStyleVar();
        ImGui.popStyleColor();
    }
}
