package id.rzfan.heroes.client.style;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * "Stormforge UI" tokens. The in-game HUD is drawn with these primitives because a
 * HUD cannot use owo's screen framework, but the palette and geometry are identical
 * to the owo screens.
 */
public final class StormUi {

    public static final int BACKDROP = 0xFF070B14;
    public static final int PANEL = 0xFF0D1422;
    public static final int PANEL_SOFT = 0xE60D1422;
    public static final int BORDER = 0xFF24344D;
    public static final int CYAN = 0xFF63D8FF;
    public static final int BOLT = 0xFFFFE45C;
    public static final int TEXT = 0xFFE8F1FF;
    public static final int MUTED = 0xFF8EA3BF;
    public static final int DANGER = 0xFFFF6970;
    public static final int TRACK = 0xFF111A2A;

    /** Flat panel with a 1px border, gold corner strokes and a cyan left accent. */
    public static void panel(GuiGraphics graphics, int x, int y, int w, int h) {
        panel(graphics, x, y, w, h, BORDER, CYAN, true);
    }

    public static void panel(GuiGraphics graphics, int x, int y, int w, int h,
                             int border, int accent, boolean corners) {
        graphics.fill(x, y, x + w, y + h, PANEL_SOFT);
        graphics.fill(x, y, x + w, y + 1, border);
        graphics.fill(x, y + h - 1, x + w, y + h, border);
        graphics.fill(x, y, x + 1, y + h, border);
        graphics.fill(x + w - 1, y, x + w, y + h, border);
        if (accent != 0) {
            graphics.fill(x, y, x + 3, y + h, accent);
        }
        if (corners) {
            cornerStrokes(graphics, x, y, w, h, BOLT);
        }
    }

    /** L-shaped gold strokes in the four corners: the Stormforge signature. */
    public static void cornerStrokes(GuiGraphics graphics, int x, int y, int w, int h, int color) {
        int len = 5;
        graphics.fill(x + 1, y + 1, x + 1 + len, y + 2, color);
        graphics.fill(x + 1, y + 1, x + 2, y + 1 + len, color);
        graphics.fill(x + w - 1 - len, y + 1, x + w - 1, y + 2, color);
        graphics.fill(x + w - 2, y + 1, x + w - 1, y + 1 + len, color);
        graphics.fill(x + 1, y + h - 2, x + 1 + len, y + h - 1, color);
        graphics.fill(x + 1, y + h - 1 - len, x + 2, y + h - 1, color);
        graphics.fill(x + w - 1 - len, y + h - 2, x + w - 1, y + h - 1, color);
        graphics.fill(x + w - 2, y + h - 1 - len, x + w - 1, y + h - 1, color);
    }

    /** Keycap: text width + padding, dark fill, cyan border when usable. */
    public static int keycap(GuiGraphics graphics, Component label, int right, int y, boolean lit) {
        Minecraft minecraft = Minecraft.getInstance();
        int textWidth = minecraft.font.width(label);
        int width = textWidth + 6;
        int x = right - width;
        graphics.fill(x, y, x + width, y + 9, lit ? 0xFF162238 : 0xFF111A2A);
        graphics.fill(x, y, x + width, y + 1, lit ? CYAN : BORDER);
        graphics.fill(x, y + 8, x + width, y + 9, lit ? CYAN : BORDER);
        graphics.fill(x, y, x + 1, y + 9, lit ? CYAN : BORDER);
        graphics.fill(x + width - 1, y, x + width, y + 9, lit ? CYAN : BORDER);
        graphics.drawString(minecraft.font, label, x + 3, y + 1, lit ? TEXT : MUTED, false);
        return width;
    }

    public static void text(GuiGraphics graphics, Component text, int x, int y, int color, float scale, boolean shadow) {
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(x, y, 0.0F);
        pose.scale(scale, scale, 1.0F);
        graphics.drawString(Minecraft.getInstance().font, text, 0, 0, color, shadow);
        pose.popPose();
    }

    public static int textWidth(Component text, float scale) {
        return (int) Math.ceil(Minecraft.getInstance().font.width(text) * scale);
    }

    public static void blit(GuiGraphics graphics, net.minecraft.resources.ResourceLocation texture,
                            int x, int y, int w, int h, int texW, int texH) {
        graphics.blit(texture, x, y, w, h, 0.0F, 0.0F, texW, texH, texW, texH);
    }

    private StormUi() {
    }
}
