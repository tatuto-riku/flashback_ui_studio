package dev.tatutoriku.flashbackuistudio.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * A deliberately thin Minecraft screen. Flashback's Dear ImGui renderer draws
 * every visible control; this class only owns navigation and an opaque backdrop.
 */
public final class ThemeStudioScreen extends Screen {
    private final Screen parent;

    public ThemeStudioScreen(Screen parent) {
        super(Component.translatable("flashback_ui_studio.title"));
        this.parent = parent;
        ThemeStudioImGui.open();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0xFF080B11);
    }

    public void closeToParent() {
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public void removed() {
        StudioKeyState.releaseAll();
    }

    @Override
    public void onClose() {
        closeToParent();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
