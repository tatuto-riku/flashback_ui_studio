package dev.tatutoriku.flashbackuistudio.mixin;

import com.moulberry.flashback.screen.select_replay.SelectReplayScreen;
import dev.tatutoriku.flashbackuistudio.screen.ThemeStudioScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SelectReplayScreen.class)
public abstract class SelectReplayScreenMixin extends Screen {
    protected SelectReplayScreenMixin(Component title) {
        super(title);
    }

    /**
     * Flashback's footer has two rows: "Open" + "Flashback Options" (150 px each) above
     * "Edit" + "Delete" + "Back" (98 px each). The top row is narrowed to the same
     * three-column grid and UI Studio takes the third slot, directly above "Back".
     */
    @Inject(method = "init", at = @At("TAIL"))
    private void flashbackUiStudio$addStudioButton(CallbackInfo ci) {
        int center = width / 2;
        int topRowY = height - 52;
        Button open = null;
        Button options = null;
        for (GuiEventListener child : children()) {
            if (child instanceof Button button && button.getY() == topRowY && button.getWidth() == 150) {
                if (button.getX() == center - 151) {
                    open = button;
                } else if (button.getX() == center + 1) {
                    options = button;
                }
            }
        }

        Component label = Component.translatable("flashback_ui_studio.open");
        Button.Builder studio = Button.builder(label,
                button -> Minecraft.getInstance().setScreen(new ThemeStudioScreen(this)));

        if (open != null && options != null) {
            open.setWidth(98);
            options.setX(center - 49);
            options.setWidth(98);
            addRenderableWidget(studio.bounds(center + 53, topRowY, 98, 20).build());
        } else {
            // Unknown footer layout (a different Flashback version): stay out of its way.
            int buttonWidth = Math.max(72, font.width(label) + 20);
            addRenderableWidget(studio.bounds(width - buttonWidth - 6, 3, buttonWidth, 17).build());
        }
    }
}
