package dev.tatutoriku.flashbackuistudio;

import dev.tatutoriku.flashbackuistudio.dev.DevHarness;
import dev.tatutoriku.flashbackuistudio.screen.ThemeStudioScreen;
import dev.tatutoriku.flashbackuistudio.theme.ThemeManager;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

public final class FlashbackUiStudioClient implements ClientModInitializer {
    public static final String MOD_ID = "flashback_ui_studio";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitializeClient() {
        ThemeManager.initialize();
        DevHarness.init();
    }

    public static Path configDir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    public static void openStudio(Minecraft client) {
        if (!(client.screen instanceof ThemeStudioScreen)) {
            client.setScreen(new ThemeStudioScreen(client.screen));
        }
    }

    public FlashbackUiStudioClient() {
    }
}
