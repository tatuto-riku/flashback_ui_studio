package dev.tatutoriku.flashbackuistudio.screen;

import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReplayFooterTest {
    private Button button(int x, int width) {
        return Button.builder(Component.literal("test"), b -> {}).bounds(x, 188, width, 20).build();
    }

    @Test void studioFollowsPovAndKeepsLowerRowUntouched() {
        Button open = button(9, 98), options = button(111, 98), pov = button(213, 98);
        open.active = false;
        Button lower = button(9, 98), studio = button(238, 76);
        lower.setY(212);
        studio.setY(3);
        ReplayFooter.arrange(List.of(pov, lower, open, options), studio, 320, 240);
        int x = 9;
        for (Button b : List.of(open, options, pov, studio)) {
            assertEquals(x, b.getX());
            assertEquals(188, b.getY());
            assertEquals(74, b.getWidth());
            assertTrue(b.visible);
            x += 76;
        }
        assertEquals(98, lower.getWidth());
        assertTrue(studio.active);
    }

    @Test void studioAloneGetsThirdSlot() {
        Button studio = button(238, 76);
        ReplayFooter.arrange(List.of(button(9, 150), button(161, 150)), studio, 320, 240);
        assertEquals(213, studio.getX());
        assertEquals(98, studio.getWidth());
    }
}
