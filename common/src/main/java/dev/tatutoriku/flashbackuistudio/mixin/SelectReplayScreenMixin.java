package dev.tatutoriku.flashbackuistudio.mixin;

import com.moulberry.flashback.screen.select_replay.SelectReplayScreen;
import dev.tatutoriku.flashbackuistudio.screen.ReplayFooter;
import dev.tatutoriku.flashbackuistudio.screen.ThemeStudioScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SelectReplayScreen.class)
public abstract class SelectReplayScreenMixin extends Screen {
    protected SelectReplayScreenMixin(Component title) {
        super(title);
    }

    @Unique
    private Button flashbackUiStudio$studio;

    // Wait for Fabric's AFTER_INIT listeners, including POV, to finish rebuilding the row.
    @Inject(method = "render", at = @At("HEAD"))
    private void flashbackUiStudio$ensureStudioButton(CallbackInfo ci) {
        if (flashbackUiStudio$studio != null && children().contains(flashbackUiStudio$studio)) return;

        Button studio = Button.builder(Component.translatable("flashback_ui_studio.open"),
                button -> Minecraft.getInstance().setScreen(new ThemeStudioScreen(this)))
                .bounds(width - 82, 3, 76, 17).build();
        ReplayFooter.arrange(children(), studio, width, height);
        flashbackUiStudio$studio = addRenderableWidget(studio);
    }
}
