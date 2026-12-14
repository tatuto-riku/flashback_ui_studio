package dev.tatutoriku.flashbackuistudio.dev.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import com.moulberry.flashback.editor.ui.ReplayUI;
import dev.tatutoriku.flashbackuistudio.dev.DevHarness;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;

/** Reads the finished frame (game plus ImGui) back from the default framebuffer. */
@Mixin(value = ReplayUI.class, remap = false)
public abstract class HarnessScreenshotMixin {
    @Inject(method = "drawOverlay", at = @At("RETURN"))
    private static void flashbackUiStudio$harnessScreenshot(CallbackInfo ci) {
        String name = DevHarness.pendingScreenshot;
        if (name == null) {
            return;
        }
        DevHarness.pendingScreenshot = null;
        // Flashback shrinks Minecraft's own window size to the game frame; ask GLFW.
        int[] w = new int[1];
        int[] h = new int[1];
        GLFW.glfwGetFramebufferSize(Minecraft.getInstance().getWindow().getWindow(), w, h);
        int width = w[0];
        int height = h[0];
        ByteBuffer pixels = MemoryUtil.memAlloc(width * height * 4);
        try {
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, 0);
            GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1);
            GL11.glReadPixels(0, 0, width, height, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
            try (NativeImage image = new NativeImage(width, height, false)) {
                for (int y = 0; y < height; y++) {
                    for (int x = 0; x < width; x++) {
                        int index = ((height - 1 - y) * width + x) * 4;
                        int red = pixels.get(index) & 0xFF;
                        int green = pixels.get(index + 1) & 0xFF;
                        int blue = pixels.get(index + 2) & 0xFF;
                        image.setPixelRGBA(x, y, 0xFF000000 | (blue << 16) | (green << 8) | red);
                    }
                }
                Path directory = FabricLoader.getInstance().getGameDir().resolve("harness");
                Files.createDirectories(directory);
                Path file = directory.resolve(name + ".png");
                image.writeToFile(file);
                DevHarness.log("screenshot " + file);
            }
        } catch (Exception exception) {
            DevHarness.log("screenshot failed: " + exception);
        } finally {
            MemoryUtil.memFree(pixels);
        }
    }
}
