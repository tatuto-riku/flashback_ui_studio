package dev.tatutoriku.flashbackuistudio.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.moulberry.flashback.editor.ui.ReplayUI;
import com.moulberry.flashback.playback.ReplayServer;
import com.moulberry.flashback.record.FlashbackMeta;
import dev.tatutoriku.flashbackuistudio.chrome.EditorChrome;
import dev.tatutoriku.flashbackuistudio.chrome.FlashbackChromeHost;
import org.objectweb.asm.Opcodes;
import com.moulberry.flashback.editor.ui.windows.TimelineWindow;
import com.moulberry.flashback.state.EditorScene;
import com.moulberry.flashback.state.KeyframeTrack;
import dev.tatutoriku.flashbackuistudio.theme.DockLayout;
import dev.tatutoriku.flashbackuistudio.theme.TimelineSkin;
import dev.tatutoriku.flashbackuistudio.theme.UiTheme;
import imgui.moulberry90.ImDrawList;
import imgui.moulberry90.ImGui;
import imgui.moulberry90.flag.ImGuiCol;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Re-colours Flashback's timeline and adds the optional extras of the theme's
 * {@code timeline} block (backgrounds, row stripes, clip bars, playhead label).
 */
@Mixin(value = TimelineWindow.class, remap = false)
public abstract class TimelineWindowSkinMixin {
    @Shadow private static float x;
    @Shadow private static float y;
    @Shadow private static float width;
    @Shadow private static float height;
    @Shadow private static int middleX;
    @Shadow private static int middleY;
    @Shadow private static int keyframeSize;
    @Shadow private static EditorScene editorScene;
    @Shadow private static int zoomBarHeight;
    @Shadow private static int cursorTicks;
    @Shadow private static long editorSceneStamp;
    @Shadow private static boolean hoveredControls;
    @Shadow private static boolean hoveredSkipBackwards;
    @Shadow private static boolean hoveredSlowDown;
    @Shadow private static boolean hoveredPause;
    @Shadow private static boolean hoveredFastForwards;
    @Shadow private static boolean hoveredSkipForwards;

    @Shadow
    private static int replayTickToTimelineX(int tick) {
        throw new AssertionError();
    }

    // ------------------------------------------------------------ window & layout

    @Inject(method = "render", at = @At(value = "INVOKE",
            target = "Limgui/moulberry90/ImGui;begin(Ljava/lang/String;I)Z", shift = At.Shift.AFTER))
    private static void flashbackUiStudio$layout(CallbackInfo ci) {
        DockLayout.afterBegin(true);
    }

    @ModifyConstant(method = "renderInner", constant = @Constant(intValue = 240))
    private static int flashbackUiStudio$headerWidth(int original) {
        Float width = TimelineSkin.active().number("timeline.header_width");
        return width == null ? original : Math.round(width);
    }

    // ------------------------------------------------------------ transport bar & scene tabs

    /**
     * Right after Flashback measures the window: queued scene changes are applied (the
     * scene lock is held here) and the transport bar takes the top strip, pushing the
     * whole timeline down.
     */
    @Inject(method = "renderInner", at = @At(value = "FIELD",
            target = "Lcom/moulberry/flashback/editor/ui/windows/TimelineWindow;height:F",
            opcode = Opcodes.PUTSTATIC, ordinal = 0, shift = At.Shift.AFTER))
    private static void flashbackUiStudio$transport(ReplayServer replayServer, FlashbackMeta metadata,
                                                    CallbackInfo ci) {
        FlashbackChromeHost host = FlashbackChromeHost.INSTANCE;
        host.applyPending();
        UiTheme theme = TimelineSkin.active();
        float k = ReplayUI.getUiScale();
        float bar = EditorChrome.transportHeight(theme, k);
        if (bar <= 0.0f || height < bar + 60.0f * k) {
            return;
        }
        float startX = ImGui.getCursorScreenPosX();
        float startY = ImGui.getCursorScreenPosY();
        host.borrowStamp(editorSceneStamp);
        try {
            EditorChrome.transport(theme, host, x, y, width, bar, k);
        } finally {
            host.releaseStamp();
        }
        ImGui.setCursorScreenPos(startX, startY + bar);
        y += bar;
        height -= bar;
    }

    /** Flashback's corner controls give way to the transport bar / scene tabs. */
    @Inject(method = "renderInner", at = @At(value = "FIELD",
            target = "Lcom/moulberry/flashback/editor/ui/windows/TimelineWindow;hoveredSkipForwards:Z",
            opcode = Opcodes.PUTSTATIC, ordinal = 0, shift = At.Shift.AFTER))
    private static void flashbackUiStudio$cornerControls(CallbackInfo ci) {
        UiTheme theme = TimelineSkin.active();
        if (!EditorChrome.hidesStockControls(theme)) {
            return;
        }
        hoveredControls = false;
        hoveredSkipBackwards = false;
        hoveredSlowDown = false;
        hoveredPause = false;
        hoveredFastForwards = false;
        hoveredSkipForwards = false;
        if (theme.flag("timeline.scene_tabs") && editorSceneStamp != 0L) {
            FlashbackChromeHost host = FlashbackChromeHost.INSTANCE;
            host.borrowStamp(editorSceneStamp);
            try {
                EditorChrome.sceneTabs(theme, host, x, y, middleX, middleY, ReplayUI.getUiScale());
            } finally {
                host.releaseStamp();
            }
        }
    }

    // ------------------------------------------------------------ playhead on top

    /**
     * Flashback draws the playhead on the timeline window before the track child window
     * is composited over it, so separators and keyframes cover the line. Draw the line
     * again on the child's own draw list, last.
     */
    @Inject(method = "renderInner", at = @At(value = "INVOKE",
            target = "Limgui/moulberry90/ImGui;endChild()V", ordinal = 0))
    private static void flashbackUiStudio$playheadOnTop(ReplayServer replayServer, FlashbackMeta metadata,
                                                        CallbackInfo ci) {
        UiTheme theme = TimelineSkin.active();
        Object onTop = theme.values().get("timeline.playhead_on_top");
        if (onTop instanceof Boolean flag && !flag) {
            return;
        }
        int cursorX = replayTickToTimelineX(cursorTicks);
        if (cursorX <= middleX - 10 || cursorX >= width + 10.0f) {
            return;
        }
        int colour = TimelineSkin.playhead(theme, cursorTicks < replayServer.getReplayTick()
                ? TimelineSkin.HALF_WHITE : TimelineSkin.WHITE);
        ImDrawList drawList = ImGui.getWindowDrawList();
        drawList.pushClipRect(x + middleX, y + middleY, x + width, y + height - zoomBarHeight, true);
        drawList.addRectFilled(x + cursorX - 1.0f, y + middleY - 2.0f, x + cursorX + 1.0f,
                y + height - zoomBarHeight, colour);
        drawList.popClipRect();
    }

    // ------------------------------------------------------------ row height

    /** Extra height per track row so a row is {@code timeline.row_height} tall. */
    @Unique
    private static float flashbackUiStudio$rowExtra(float textLineHeightWithSpacing) {
        Float rowHeight = TimelineSkin.active().number("timeline.row_height");
        if (rowHeight == null) {
            return 0.0f;
        }
        float stock = textLineHeightWithSpacing + ImGui.getStyle().getItemSpacingY();
        return Math.max(0.0f, Math.round(rowHeight * ReplayUI.getUiScale()) - stock);
    }

    @ModifyExpressionValue(method = {"renderInner", "renderKeyframes", "renderKeyframeElements", "handleClick",
            "releaseGrabbed"}, at = @At(value = "INVOKE",
            target = "Limgui/moulberry90/ImGui;getTextLineHeightWithSpacing()F"))
    private static float flashbackUiStudio$rowHeight(float original) {
        return original + flashbackUiStudio$rowExtra(original);
    }

    /** Track names start 6px into the row; centre them in a taller row. */
    @ModifyConstant(method = "renderKeyframeElements", constant = @Constant(floatValue = 6.0f))
    private static float flashbackUiStudio$rowTextOffset(float original) {
        return original + Math.round(flashbackUiStudio$rowExtra(ImGui.getTextLineHeightWithSpacing()) * 0.5f);
    }

    /** Half the extra height below the name, half after the separator: the separator ends the row. */
    @Inject(method = "renderKeyframeElements", at = @At(value = "INVOKE",
            target = "Limgui/moulberry90/ImGui;separator()V", ordinal = 0))
    private static void flashbackUiStudio$beforeRowSeparator(float x, float y, int cursorTicks, int middleX,
                                                             CallbackInfo ci) {
        float extra = flashbackUiStudio$rowExtra(ImGui.getTextLineHeightWithSpacing());
        if (extra > 0.0f) {
            ImGui.setCursorPosY(ImGui.getCursorPosY() + Math.round(extra * 0.5f));
        }
    }

    @Inject(method = "renderKeyframeElements", at = @At(value = "INVOKE",
            target = "Limgui/moulberry90/ImGui;separator()V", ordinal = 0, shift = At.Shift.AFTER))
    private static void flashbackUiStudio$afterRowSeparator(float x, float y, int cursorTicks, int middleX,
                                                            CallbackInfo ci) {
        float extra = flashbackUiStudio$rowExtra(ImGui.getTextLineHeightWithSpacing());
        if (extra > 0.0f) {
            ImGui.setCursorPosY(ImGui.getCursorPosY() + (extra - Math.round(extra * 0.5f)));
        }
    }

    // ------------------------------------------------------------ backgrounds

    @Inject(method = "renderInner", at = @At(value = "INVOKE",
            target = "Limgui/moulberry90/ImDrawList;addLine(FFFFI)V", ordinal = 0))
    private static void flashbackUiStudio$backgrounds(CallbackInfo ci) {
        TimelineSkin.drawBackgrounds(TimelineSkin.active(), ImGui.getWindowDrawList(), x, y, width, height,
                middleX, middleY);
    }

    @Unique
    private static boolean flashbackUiStudio$separatorPushed;

    @Inject(method = "renderKeyframeElements", at = @At("HEAD"))
    private static void flashbackUiStudio$rows(float x, float y, int cursorTicks, int middleX, CallbackInfo ci) {
        // The lines between tracks are Flashback's own ImGui.separator() calls.
        Integer separator = TimelineSkin.active().color("timeline.row_separator");
        flashbackUiStudio$separatorPushed = separator != null;
        if (separator != null) {
            ImGui.pushStyleColor(ImGuiCol.Separator, UiTheme.toAbgr(separator));
        }
        if (editorScene == null) {
            return;
        }
        float base = ImGui.getTextLineHeightWithSpacing();
        float lineHeight = base + flashbackUiStudio$rowExtra(base) + ImGui.getStyle().getItemSpacingY();
        TimelineSkin.drawRows(TimelineSkin.active(), ImGui.getWindowDrawList(), x, y, width, middleX, lineHeight,
                editorScene.keyframeTracks.size());
    }

    @Inject(method = "renderKeyframeElements", at = @At("RETURN"))
    private static void flashbackUiStudio$rowsEnd(float x, float y, int cursorTicks, int middleX, CallbackInfo ci) {
        if (flashbackUiStudio$separatorPushed) {
            ImGui.popStyleColor();
            flashbackUiStudio$separatorPushed = false;
        }
    }

    @Inject(method = "renderKeyframes", at = @At("HEAD"))
    private static void flashbackUiStudio$trackBars(float x, float y, float mouseX, int minTicks,
                                                    float availableTicks, int totalTicks, CallbackInfo ci) {
        UiTheme theme = TimelineSkin.active();
        Float size = theme.number("timeline.keyframe_size");
        if (size != null) {
            keyframeSize = ReplayUI.scaleUi(Math.round(size));
        }
        if (editorScene == null || theme.color("timeline.track_bar") == null) {
            return;
        }
        float base = ImGui.getTextLineHeightWithSpacing();
        float lineHeight = base + flashbackUiStudio$rowExtra(base) + ImGui.getStyle().getItemSpacingY();
        ImDrawList drawList = ImGui.getWindowDrawList();
        for (int index = 0; index < editorScene.keyframeTracks.size(); index++) {
            KeyframeTrack track = editorScene.keyframeTracks.get(index);
            if (track.keyframesByTick.isEmpty()) {
                continue;
            }
            float fromX = x + replayTickToTimelineX(track.keyframesByTick.firstKey());
            float toX = x + replayTickToTimelineX(track.keyframesByTick.lastKey());
            float midY = y + 2.0f + (index + 0.5f) * lineHeight;
            int custom = track.customColour == 0 ? 0 : UiTheme.toAbgr(track.customColour) & 0xFFFFFF;
            TimelineSkin.drawTrackBar(theme, drawList, fromX, toX, midY, lineHeight, keyframeSize, custom);
        }
    }

    /** Keeps keyframes and clip bars inside the track area, behind the bottom zoom bar. */
    @ModifyArg(method = "renderInner", at = @At(value = "INVOKE",
            target = "Limgui/moulberry90/ImDrawList;pushClipRect(FFFF)V", ordinal = 0), index = 3)
    private static float flashbackUiStudio$clipTracksAboveZoomBar(float bottom) {
        return bottom - zoomBarHeight;
    }

    // ------------------------------------------------------------ colours

    @ModifyArg(method = "renderInner", at = @At(value = "INVOKE",
            target = "Limgui/moulberry90/ImDrawList;addLine(FFFFI)V"), index = 4)
    private static int flashbackUiStudio$lines(int colour) {
        return TimelineSkin.line(TimelineSkin.active(), colour);
    }

    @ModifyArg(method = "renderInner", at = @At(value = "INVOKE",
            target = "Limgui/moulberry90/ImDrawList;addTriangleFilled(FFFFFFI)V"), index = 6)
    private static int flashbackUiStudio$controlTriangles(int colour) {
        UiTheme theme = TimelineSkin.active();
        return EditorChrome.hidesStockControls(theme) ? 0 : TimelineSkin.controls(theme, colour);
    }

    @ModifyArg(method = "renderInner", at = @At(value = "INVOKE",
            target = "Limgui/moulberry90/ImDrawList;addRectFilled(FFFFI)V"), index = 4)
    private static int flashbackUiStudio$controlRects(int colour) {
        UiTheme theme = TimelineSkin.active();
        if (colour != TimelineSkin.SELECTION_FILL && EditorChrome.hidesStockControls(theme)) {
            return 0;
        }
        return TimelineSkin.controls(theme, colour);
    }

    @ModifyArg(method = "renderInner", at = @At(value = "INVOKE",
            target = "Limgui/moulberry90/ImDrawList;addRect(FFFFI)V"), index = 4)
    private static int flashbackUiStudio$selectionBorder(int colour) {
        return TimelineSkin.selectionBorder(TimelineSkin.active(), colour);
    }

    @ModifyArg(method = "renderInner", at = @At(value = "INVOKE",
            target = "Limgui/moulberry90/ImDrawList;addRectFilled(FFFFII)V"), index = 4)
    private static int flashbackUiStudio$zoomBar(int colour) {
        return TimelineSkin.zoomBar(TimelineSkin.active(), colour);
    }

    @ModifyArg(method = "renderInner", at = @At(value = "INVOKE",
            target = "Limgui/moulberry90/ImDrawList;addCircleFilled(FFFI)V"), index = 3)
    private static int flashbackUiStudio$zoomHandles(int colour) {
        return TimelineSkin.zoomBar(TimelineSkin.active(), colour);
    }

    @ModifyArg(method = "renderExportBar", at = @At(value = "INVOKE",
            target = "Limgui/moulberry90/ImDrawList;addRectFilled(FFFFI)V"), index = 4)
    private static int flashbackUiStudio$exportFill(int colour) {
        return TimelineSkin.exportBar(TimelineSkin.active(), colour);
    }

    @ModifyArg(method = "renderExportBar", at = @At(value = "INVOKE",
            target = "Limgui/moulberry90/ImDrawList;addLine(FFFFIF)V"), index = 4)
    private static int flashbackUiStudio$exportEdge(int colour) {
        return TimelineSkin.exportBar(TimelineSkin.active(), colour);
    }

    @ModifyArg(method = "renderSeparators", at = @At(value = "INVOKE",
            target = "Limgui/moulberry90/ImDrawList;addLine(FFFFI)V"), index = 4)
    private static int flashbackUiStudio$ticks(int colour) {
        return TimelineSkin.tick(TimelineSkin.active(), colour);
    }

    @ModifyArg(method = "renderSeparators", at = @At(value = "INVOKE",
            target = "Limgui/moulberry90/ImDrawList;addText(FFILjava/lang/String;)V"), index = 2)
    private static int flashbackUiStudio$rulerText(int colour) {
        return TimelineSkin.rulerText(TimelineSkin.active(), colour);
    }

    @ModifyArg(method = "renderPlaybackHead", at = @At(value = "INVOKE",
            target = "Limgui/moulberry90/ImDrawList;addTriangleFilled(FFFFFFI)V"), index = 6)
    private static int flashbackUiStudio$playheadHead(int colour) {
        return TimelineSkin.playhead(TimelineSkin.active(), colour);
    }

    @ModifyArg(method = "renderPlaybackHead", at = @At(value = "INVOKE",
            target = "Limgui/moulberry90/ImDrawList;addRectFilled(FFFFI)V"), index = 4)
    private static int flashbackUiStudio$playheadLine(int colour) {
        return TimelineSkin.playhead(TimelineSkin.active(), colour);
    }

    @Inject(method = "renderPlaybackHead", at = @At("TAIL"))
    private static void flashbackUiStudio$playheadLabel(int cursorX, float x, int middleX, float width,
                                                        int cursorTicks, int currentReplayTick, ImDrawList drawList,
                                                        float y, int middleY, int timestampHeight, float height,
                                                        int zoomBarHeight, CallbackInfo ci) {
        if (cursorX > middleX - 10 && cursorX < width + 10.0f) {
            String text = TimelineSkin.labelText(cursorTicks);
            TimelineSkin.drawPlayheadLabel(TimelineSkin.active(), drawList, x + cursorX, y, timestampHeight,
                    cursorTicks, ImGui.calcTextSizeX(text), ImGui.getFontSize(), x + middleX, x + width);
        }
    }

    @ModifyArg(method = "renderKeyframes", at = @At(value = "INVOKE",
            target = "Lcom/moulberry/flashback/keyframe/Keyframe;drawOnTimeline(Limgui/moulberry90/ImDrawList;IFFIFFFILjava/util/TreeMap;)V"),
            index = 4)
    private static int flashbackUiStudio$keyframeColour(int colour) {
        return TimelineSkin.keyframe(TimelineSkin.active(), colour);
    }

    @ModifyArg(method = "renderKeyframeElements", at = @At(value = "INVOKE",
            target = "Limgui/moulberry90/ImDrawList;addText(FFILjava/lang/String;)V"), index = 2)
    private static int flashbackUiStudio$icons(int colour) {
        return TimelineSkin.icon(TimelineSkin.active(), colour);
    }
}
