package dev.tatutoriku.flashbackuistudio;

import dev.tatutoriku.flashbackuistudio.screen.ThemeStudioScreen;
import dev.tatutoriku.flashbackuistudio.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(value = FlashbackUiStudioClient.MOD_ID, dist = Dist.CLIENT)
public final class FlashbackUiStudioClient {
    public static final String MOD_ID = "flashback_ui_studio";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public FlashbackUiStudioClient(ModContainer modContainer) {
        ThemeManager.initialize();
        modContainer.registerExtensionPoint(
                IConfigScreenFactory.class,
                (IConfigScreenFactory) (container, parent) -> new ThemeStudioScreen(parent));
    }

    public static void openStudio(Minecraft client) {
        if (!(client.screen instanceof ThemeStudioScreen)) {
            client.setScreen(new ThemeStudioScreen(client.screen));
        }
    }
}

