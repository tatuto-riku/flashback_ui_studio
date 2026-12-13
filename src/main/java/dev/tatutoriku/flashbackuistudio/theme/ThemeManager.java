package dev.tatutoriku.flashbackuistudio.theme;

import dev.tatutoriku.flashbackuistudio.FlashbackUiStudioClient;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Path;

public final class ThemeManager {
    private static final Path THEME_PATH = FabricLoader.getInstance().getConfigDir()
            .resolve("flashback-ui-studio")
            .resolve("theme.fuis");
    private static final Path BACKUP_PATH = THEME_PATH.resolveSibling("theme.fuis.bak");

    private static volatile UiTheme activeTheme = TemplateLibrary.defaultTemplate().theme();
    private static volatile String source = TemplateLibrary.defaultTemplate().source();
    private static volatile int layoutGeneration;

    public static void initialize() {
        try {
            ThemeFileStore.LoadedTheme loaded = ThemeFileStore.loadOrCreate(THEME_PATH);
            source = loaded.source();
            activeTheme = loaded.theme();
            if (!loaded.valid()) {
                FlashbackUiStudioClient.LOGGER.warn(
                        "Theme file contains errors; using Pro Editor until it is corrected");
            }
        } catch (IOException exception) {
            FlashbackUiStudioClient.LOGGER.error("Unable to load UI Studio theme", exception);
        }
    }

    public static synchronized void save(String newSource) throws IOException {
        UiTheme newTheme = ThemeFileStore.save(THEME_PATH, BACKUP_PATH, newSource);
        source = newSource;
        activeTheme = newTheme;
        layoutGeneration++;
    }

    /** Increases whenever a theme is applied, so its layout sizes are applied once more. */
    public static int layoutGeneration() {
        return layoutGeneration;
    }

    public static UiTheme activeTheme() {
        return activeTheme;
    }

    public static String source() {
        return source;
    }

    public static Path themePath() {
        return THEME_PATH;
    }

    private ThemeManager() {
    }
}

