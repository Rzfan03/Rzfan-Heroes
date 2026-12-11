package id.rzfan.heroes.client.screen;

import id.rzfan.heroes.client.style.StormUi;
import io.wispforest.owo.ui.base.BaseComponent;
import io.wispforest.owo.ui.core.OwoUIDrawContext;
import io.wispforest.owo.ui.core.Sizing;
import net.minecraft.network.chat.Component;

/**
 * Large Stormforge power bar used by the hero detail screen. Same geometry as the HUD
 * bar: dark segmented track, cyan-to-lightning fill, label on the right.
 */
public class PowerBarComponent extends BaseComponent {

    private final float target;
    private float display;

    public PowerBarComponent(float daya) {
        this.target = Math.min(1.0F, Math.max(0.0F, daya / 100.0F));
        this.horizontalSizing(Sizing.fill(100));
        this.verticalSizing(Sizing.fixed(16));
    }

    @Override
    public void update(float delta, int mouseX, int mouseY) {
        super.update(delta, mouseX, mouseY);
        this.display += (this.target - this.display) * 0.25F;
        if (Math.abs(this.target - this.display) < 0.002F) {
            this.display = this.target;
        }
    }

    @Override
    public void draw(OwoUIDrawContext context, int mouseX, int mouseY, float partialX, float partialY) {
        int x = this.x;
        int y = this.y;
        int w = this.width;
        int h = this.height;

        context.fill(x, y, x + w, y + h, StormUi.BORDER);
        context.fill(x + 1, y + 1, x + w - 1, y + h - 1, StormUi.TRACK);

        int fillW = Math.round((w - 2) * this.display);
        if (fillW > 0) {
            context.fillGradient(x + 1, y + 1, x + 1 + fillW, y + h - 1,
                    0xFF63D8FF, 0xFFFFE45C);
        }
        for (int i = 1; i < 10; i++) {
            int sx = x + 1 + (w - 2) * i / 10;
            context.fill(sx, y + 1, sx + 1, y + h - 1, 0xFF0A0F18);
        }

        Component label = Component.translatable("hud.rzfanheroes.daya")
                .append(" " + Math.round(this.display * 100.0F) + "%");
        int labelWidth = net.minecraft.client.Minecraft.getInstance().font.width(label);
        context.fill(x + w - 2 - labelWidth - 6, y + 2, x + w - 2, y + h - 2, 0xC0070B14);
        context.drawString(net.minecraft.client.Minecraft.getInstance().font, label,
                x + w - 2 - labelWidth - 3, y + 3, StormUi.BOLT, false);
    }
}
