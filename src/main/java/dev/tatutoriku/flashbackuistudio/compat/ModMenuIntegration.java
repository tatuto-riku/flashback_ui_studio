package dev.tatutoriku.flashbackuistudio.compat;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.tatutoriku.flashbackuistudio.screen.ThemeStudioScreen;

public final class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return ThemeStudioScreen::new;
    }
}

