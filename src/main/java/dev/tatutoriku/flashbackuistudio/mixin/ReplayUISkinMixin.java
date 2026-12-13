package dev.tatutoriku.flashbackuistudio.mixin;

import com.moulberry.flashback.combo_options.Sizing;
import com.moulberry.flashback.editor.ui.ReplayUI;
import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.EditorStateManager;
import dev.tatutoriku.flashbackuistudio.theme.TimelineSkin;
import dev.tatutoriku.flashbackuistudio.theme.UiTheme;
import imgui.moulberry90.ImDrawList;
import imgui.moulberry90.ImFontConfig;
import imgui.moulberry90.ImGui;
import imgui.moulberry90.flag.ImGuiStyleVar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.llamalad7.mixinextras.sugar.Local;
import dev.tatutoriku.flashbackuistudio.chrome.ChromeLayer;
import dev.tatutoriku.flashbackuistudio.chrome.EditorChrome;
import imgui.moulberry90.ImFontGlyphRangesBuilder;

/** Menu bar height, letterbox background and game-frame colours from the theme. */
@Mixin(value = ReplayUI.class, remap = false)
public abstract class ReplayUISkinMixin {
    @Shadow
    private static byte[] loadFont(String name) {
        throw new AssertionError();
    }

    @Unique
    private static boolean flashbackUiStudio$menuPadding;

    @Inject(method = "drawOverlayInternal", at = @At(value = "INVOKE",
            target = "Lcom/moulberry/flashback/editor/ui/windows/MainMenuBar;render()V"))
    private static void flashbackUiStudio$beforeMenuBar(CallbackInfo ci) {
        Float height = TimelineSkin.active().number("layout.menu_bar_height");
        flashbackUiStudio$menuPadding = height != null;
        if (height != null) {
            float padY = Math.max(0.0f, (height * ReplayUI.getUiScale() - ImGui.getFontSize()) * 0.5f);
            ImGui.pushStyleVar(ImGuiStyleVar.FramePadding, ImGui.getStyle().getFramePaddingX(), padY);
        }
    }

    @Inject(method = "drawOverlayInternal", at = @At(value = "INVOKE",
            target = "Lcom/moulberry/flashback/editor/ui/windows/MainMenuBar;render()V", shift = At.Shift.AFTER))
    private static void flashbackUiStudio$afterMenuBar(CallbackInfo ci) {
        if (flashbackUiStudio$menuPadding) {
            ImGui.popStyleVar();
            flashbackUiStudio$menuPadding = false;
        }
    }

    /**
     * Toolbar, status bar and icon strip take their space before Flashback lays out its
     * dock space; before its setNextWindowBgAlpha(0), which belongs to the dock space host.
     */
    @Inject(method = "drawOverlayInternal", at = @At(value = "INVOKE",
            target = "Limgui/moulberry90/ImGui;setNextWindowBgAlpha(F)V", ordinal = 0))
    private static void flashbackUiStudio$chrome(CallbackInfo ci) {
        ChromeLayer.beforeDockSpace();
    }

    /** Adds the material icons the chrome uses to the glyphs Flashback bakes into its font. */
    @Inject(method = "buildMaterialIconRanges", at = @At(value = "INVOKE",
            target = "Limgui/moulberry90/ImFontGlyphRangesBuilder;buildRanges()[S"))
    private static void flashbackUiStudio$icons(CallbackInfoReturnable<short[]> cir,
                                                @Local ImFontGlyphRangesBuilder builder) {
        for (char icon : EditorChrome.EXTRA_ICONS) {
            builder.addChar(icon);
        }
    }

    /** Keeps Japanese user-entered names readable even when Minecraft is using another language. */
    @Inject(method = "initFonts", at = @At(value = "INVOKE",
            target = "Limgui/moulberry90/ImFontConfig;setMergeMode(Z)V", ordinal = 1))
    private static void flashbackUiStudio$japaneseNameFallback(String languageCode, CallbackInfo ci,
                                                               @Local ImFontConfig fontConfig) {
        if (languageCode != null && languageCode.startsWith("ja")) {
            return;
        }
        int baseSize = (int) (16.0f * ReplayUI.getUiScale());
        ReplayUI.getIO().getFonts().addFontFromMemoryTTF(
                loadFont("notosansjp-medium.ttf"), baseSize * 5 / 4.0f, fontConfig,
                ReplayUI.getIO().getFonts().getGlyphRangesJapanese());
    }

    /** Fills the letterbox around the game frame, inside the central "Main" window. */
    @Inject(method = "drawOverlayInternal", at = @At(value = "INVOKE",
            target = "Limgui/moulberry90/ImGui;isWindowFocused()Z", ordinal = 0))
    private static void flashbackUiStudio$letterbox(CallbackInfo ci) {
        Integer background = TimelineSkin.active().color("viewport.background");
        if (background == null) {
            return;
        }
        EditorState editorState = EditorStateManager.getCurrent();
        if (editorState != null && editorState.replayVisuals.sizing == Sizing.UNDERLAY) {
            return;
        }
        float left = ImGui.getWindowPosX() + ImGui.getWindowContentRegionMinX();
        float top = ImGui.getWindowPosY() + ImGui.getWindowContentRegionMinY();
        float right = ImGui.getWindowPosX() + ImGui.getWindowContentRegionMaxX();
        float bottom = ImGui.getWindowPosY() + ImGui.getWindowContentRegionMaxY();
        float offsetX = 0.0f;
        float offsetY = 0.0f;
        if (ReplayUI.getIO().hasConfigFlags(1024)) {
            offsetX = ImGui.getWindowViewport().getPosX();
            offsetY = ImGui.getWindowViewport().getPosY();
        }
        float frameLeft = ReplayUI.frameX + offsetX;
        float frameTop = ReplayUI.frameY + offsetY;
        float frameRight = frameLeft + ReplayUI.frameWidth;
        float frameBottom = frameTop + ReplayUI.frameHeight;
        int colour = UiTheme.toAbgr(background);
        ImDrawList drawList = ImGui.getWindowDrawList();
        if (frameTop > top) {
            drawList.addRectFilled(left, top, right, frameTop, colour);
        }
        if (frameBottom < bottom) {
            drawList.addRectFilled(left, frameBottom, right, bottom, colour);
        }
        if (frameLeft > left) {
            drawList.addRectFilled(left, frameTop, frameLeft, frameBottom, colour);
        }
        if (frameRight < right) {
            drawList.addRectFilled(frameRight, frameTop, right, frameBottom, colour);
        }
    }

    @ModifyArg(method = "drawOverlayInternal", at = @At(value = "INVOKE",
            target = "Limgui/moulberry90/ImDrawList;addRect(FFFFI)V"), index = 4)
    private static int flashbackUiStudio$frameBorder(int colour) {
        return TimelineSkin.frameBorder(TimelineSkin.active(), colour);
    }

    @ModifyArg(method = "drawOverlayInternal", at = @At(value = "INVOKE",
            target = "Limgui/moulberry90/ImDrawList;addLine(FFFFIF)V"), index = 4)
    private static int flashbackUiStudio$guides(int colour) {
        return TimelineSkin.guide(TimelineSkin.active(), colour);
    }
}
