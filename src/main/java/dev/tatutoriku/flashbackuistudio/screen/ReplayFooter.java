package dev.tatutoriku.flashbackuistudio.screen;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class ReplayFooter {
    private ReplayFooter() {}

    public static void arrange(List<? extends GuiEventListener> children, Button studio, int width, int height) {
        int left = width / 2 - 151;
        int y = height - 52;
        List<Button> row = new ArrayList<>();
        for (var child : children) {
            if (child instanceof Button b && b.visible && b.getY() == y
                    && b.getX() >= left && b.getRight() <= left + 302) {
                row.add(b);
            }
        }
        if (row.size() < 2) return; // Keep the top-right fallback on unfamiliar screens.
        row.sort(Comparator.comparingInt(Button::getX));
        row.add(studio);
        studio.setY(y);
        studio.setHeight(20);
        int count = row.size();
        int gap = count == 3 ? 4 : 2;
        int available = 302 - gap * (count - 1);
        for (int i = 0; i < count; i++) {
            int offset = available * i / count;
            Button button = row.get(i);
            button.setX(left + offset + gap * i);
            button.setWidth(available * (i + 1) / count - offset);
        }
    }
}
