package id.rzfan.heroes.client.style;

import io.wispforest.owo.ui.container.Containers;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.core.Color;
import io.wispforest.owo.ui.core.CursorStyle;
import io.wispforest.owo.ui.core.HorizontalAlignment;
import io.wispforest.owo.ui.core.Insets;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.Surface;
import io.wispforest.owo.ui.core.VerticalAlignment;
import net.minecraft.network.chat.Component;

/** Stormforge surfaces and widgets shared by every owo screen of the mod. */
public final class StormWidgets {

    public static Surface panel() {
        return panel(true);
    }

    public static Surface panel(boolean accent) {
        return (context, parent) -> {
            int x = parent.x();
            int y = parent.y();
            int w = parent.width();
            int h = parent.height();
            context.fill(x, y, x + w, y + h, StormUi.PANEL);
            context.fill(x, y, x + w, y + 1, StormUi.BORDER);
            context.fill(x, y + h - 1, x + w, y + h, StormUi.BORDER);
            context.fill(x, y, x + 1, y + h, StormUi.BORDER);
            context.fill(x + w - 1, y, x + w, y + h, StormUi.BORDER);
            if (accent) {
                context.fill(x, y, x + 3, y + h, StormUi.CYAN);
            }
            StormUi.cornerStrokes(context, x, y, w, h, StormUi.BOLT);
        };
    }

    public static Surface card() {
        return (context, parent) -> {
            int x = parent.x();
            int y = parent.y();
            int w = parent.width();
            int h = parent.height();
            context.fill(x, y, x + w, y + h, 0xFF0B1220);
            context.fill(x, y, x + w, y + 1, 0xFF1B2A40);
            context.fill(x, y + h - 1, x + w, y + h, 0xFF1B2A40);
            context.fill(x, y, x + 1, y + h, 0xFF1B2A40);
            context.fill(x + w - 1, y, x + w, y + h, 0xFF1B2A40);
            context.fill(x + 1, y + 1, x + 4, y + h - 1, StormUi.CYAN);
        };
    }

    /** Clickable, fully custom button: no vanilla stone texture anywhere. */
    public static FlowLayout button(Component label, Runnable action, int width) {
        boolean[] hovered = {false};
        var text = io.wispforest.owo.ui.component.Components.label(label)
                .shadow(false)
                .color(Color.ofArgb(StormUi.TEXT));

        FlowLayout button = Containers.horizontalFlow(Sizing.fixed(width), Sizing.fixed(18));
        button.alignment(HorizontalAlignment.CENTER, VerticalAlignment.CENTER);
        button.cursorStyle(CursorStyle.HAND);
        button.surface((context, parent) -> {
            int x = parent.x();
            int y = parent.y();
            int w = parent.width();
            int h = parent.height();
            int border = hovered[0] ? StormUi.BOLT : StormUi.BORDER;
            context.fill(x, y, x + w, y + h, hovered[0] ? 0xFF16233A : 0xFF101A2A);
            context.fill(x, y, x + w, y + 1, border);
            context.fill(x, y + h - 1, x + w, y + h, border);
            context.fill(x, y, x + 1, y + h, border);
            context.fill(x + w - 1, y, x + w, y + h, border);
            context.fill(x, y, x + w, y + 1, border);
        });
        button.mouseEnter().subscribe(() -> {
            hovered[0] = true;
            text.color(Color.ofArgb(StormUi.BOLT));
        });
        button.mouseLeave().subscribe(() -> {
            hovered[0] = false;
            text.color(Color.ofArgb(StormUi.TEXT));
        });
        button.mouseDown().subscribe((mouseX, mouseY, mouseButton) -> {
            if (mouseButton == 0) {
                action.run();
                return true;
            }
            return false;
        });
        button.child(text);
        return button;
    }

    private StormWidgets() {
    }
}
