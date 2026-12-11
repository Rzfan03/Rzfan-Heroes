package id.rzfan.heroes.client.hud;

import id.rzfan.heroes.RzfanHeroes;
import id.rzfan.heroes.client.key.ModKeyMappings;
import id.rzfan.heroes.client.style.StormUi;
import id.rzfan.heroes.config.ClientConfig;
import id.rzfan.heroes.config.HeroesConfig;
import id.rzfan.heroes.hero.GundalaPowers;
import id.rzfan.heroes.network.HeroClientState;
import java.util.Locale;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

/**
 * The in-game HUD: a Daya bar with the winged emblem directly beneath it, and the
 * Stormforge skill panel on the left edge. Both are drawn with the same tokens as
 * the owo screens. Non-interactive: never takes mouse or keyboard.
 */
@EventBusSubscriber(modid = RzfanHeroes.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class HeroHud {

    private static final ResourceLocation EMBLEM = RzfanHeroes.id("textures/gui/gundala_emblem.png");
    private static final int BAR_WIDTH = 182;
    private static final int BAR_HEIGHT = 12;

    private static float displayDaya;
    private static long shakeUntil;
    private static long deniedUntil;
    private static long lastStrikeSeen = Long.MIN_VALUE;
    private static long strikeTextAt;

    @SubscribeEvent
    public static void register(RegisterGuiLayersEvent event) {
        event.registerAboveAll(RzfanHeroes.id("hero_hud"), HeroHud::render);
    }

    /** Client tick: smooth the bar toward the last server value. */
    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            displayDaya = 0.0F;
            return;
        }
        HeroClientState.Snapshot snapshot = HeroClientState.get(minecraft.player.getId());
        float target = snapshot == null ? 0.0F : snapshot.daya();
        displayDaya += (target - displayDaya) * 0.28F;
        if (Math.abs(target - displayDaya) < 0.05F) {
            displayDaya = target;
        }
        if (snapshot != null && snapshot.strikeAt() != lastStrikeSeen) {
            if (lastStrikeSeen != Long.MIN_VALUE) {
                strikeTextAt = minecraft.level == null ? 0L : minecraft.level.getGameTime();
            }
            lastStrikeSeen = snapshot.strikeAt();
        }
    }

    /** Called when the player presses a skill key that cannot fire. */
    public static void deny() {
        shakeUntil = System.currentTimeMillis() + 260L;
        deniedUntil = System.currentTimeMillis() + 420L;
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null || minecraft.options.hideGui) {
            return;
        }
        if (minecraft.player.isSpectator() || minecraft.player.isDeadOrDying()) {
            return;
        }
        HeroClientState.Snapshot snapshot = HeroClientState.get(minecraft.player.getId());
        if (snapshot == null || !snapshot.fullSet()) {
            return;
        }

        long now = System.currentTimeMillis();
        float charge = Mth.clamp(displayDaya / 100.0F, 0.0F, 1.0F);
        if (ClientConfig.showBar()) {
            renderBar(graphics, minecraft, snapshot, charge, now);
        }
        renderFlash(graphics, minecraft, snapshot);
        if (ClientConfig.showSkillPanel()) {
            renderPanel(graphics, minecraft, snapshot, charge);
        }
    }

    /** Brief screen-edge electric frame right after a strike is absorbed (FPS-side). */
    private static void renderFlash(GuiGraphics graphics, Minecraft minecraft,
                                    HeroClientState.Snapshot snapshot) {
        if (minecraft.level == null) {
            return;
        }
        long age = minecraft.level.getGameTime() - snapshot.strikeAt();
        if (age < 0L || age >= 12L) {
            return;
        }
        int alpha = (int) (120.0F * (12.0F - age) / 12.0F);
        int color = (alpha << 24) | (StormUi.CYAN & 0x00FFFFFF);
        int fade = StormUi.CYAN & 0x00FFFFFF;
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        int depth = 22;
        graphics.fillGradient(0, 0, width, depth, color, fade);
        graphics.fillGradient(0, height - depth, width, height, fade, color);
        graphics.fill(0, 0, 3, height, (alpha / 2) << 24 | fade);
        graphics.fill(width - 3, 0, width, height, (alpha / 2) << 24 | fade);
    }

    // ------------------------------------------------------------------ bar

    private static void renderBar(GuiGraphics graphics, Minecraft minecraft,
                                  HeroClientState.Snapshot snapshot, float charge, long now) {
        float scale = ClientConfig.hudScale();
        int screenWidth = graphics.guiWidth();
        int screenHeight = graphics.guiHeight();

        int shake = 0;
        if (now < shakeUntil) {
            shake = (int) Math.round(Math.sin(now * 0.075D) * 2.0D);
        }

        float originX = (screenWidth - BAR_WIDTH * scale) / 2.0F + shake;
        float originY = screenHeight - 76.0F * scale;

        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(originX, originY, 0.0F);
        pose.scale(scale, scale, 1.0F);

        boolean full = charge >= 1.0F;
        boolean denied = now < deniedUntil;
        int border = denied ? StormUi.DANGER : (full ? pulseColor(now) : StormUi.BORDER);

        StormUi.panel(graphics, 0, 0, BAR_WIDTH, BAR_HEIGHT, border, 0, false);

        int innerX = 2;
        int innerY = 2;
        int innerW = BAR_WIDTH - 4;
        int innerH = BAR_HEIGHT - 4;
        graphics.fill(innerX, innerY, innerX + innerW, innerY + innerH, StormUi.TRACK);

        int fillW = Math.round(innerW * charge);
        if (fillW > 0) {
            graphics.fillGradient(innerX, innerY, innerX + fillW, innerY + innerH,
                    0xFF63D8FF, 0xFFFFE45C);
            // flowing energy band, clipped to the filled part
            int band = (int) ((now / 12L) % (innerW + 24)) - 12;
            int bandStart = Math.max(0, band);
            int bandEnd = Math.min(fillW, band + 9);
            if (bandEnd > bandStart) {
                graphics.fill(innerX + bandStart, innerY, innerX + bandEnd, innerY + innerH,
                        0x66FFFFFF);
            }
        }
        // segment ticks every 10 Daya
        for (int i = 1; i < 10; i++) {
            int x = innerX + innerW * i / 10;
            graphics.fill(x, innerY, x + 1, innerY + innerH, 0xFF0A0F18);
        }

        // lightning glyph on the left
        drawBolt(graphics, 4, 3, charge > 0.0F ? StormUi.BOLT : StormUi.MUTED);

        // right-hand label chip
        Component label = Component.translatable("hud.rzfanheroes.daya")
                .append(" " + Math.round(charge * 100.0F) + "%");
        int labelWidth = minecraft.font.width(label);
        int chipW = labelWidth + 6;
        graphics.fill(BAR_WIDTH - 2 - chipW, innerY, BAR_WIDTH - 2, innerY + innerH, 0xC0070B14);
        graphics.drawString(minecraft.font, label, BAR_WIDTH - 2 - chipW + 3, innerY + 1,
                full ? StormUi.BOLT : StormUi.TEXT, false);

        if (full) {
            Component fullLabel = Component.translatable("hud.rzfanheroes.full");
            graphics.drawString(minecraft.font, fullLabel,
                    BAR_WIDTH / 2 - minecraft.font.width(fullLabel) / 2, -11,
                    pulseColor(now), true);
        } else if (charge <= 0.0F) {
            Component hint = Component.translatable("hud.rzfanheroes.strike_hint");
            int w = minecraft.font.width(hint);
            graphics.drawString(minecraft.font, hint, BAR_WIDTH / 2 - w / 2, -11,
                    StormUi.MUTED, false);
        }

        // emblem directly below the bar, dimmed while Daya is low
        int emblemW = 32;
        int emblemH = 24;
        int emblemX = (BAR_WIDTH - emblemW) / 2;
        int emblemY = BAR_HEIGHT + 3;
        if (full) {
            graphics.fill(emblemX - 3, emblemY - 2, emblemX + emblemW + 3, emblemY + emblemH + 2,
                    pulseGlow(now));
        }
        StormUi.blit(graphics, EMBLEM, emblemX, emblemY, emblemW, emblemH, 64, 48);
        int dim = (int) ((1.0F - charge) * 150.0F);
        if (dim > 0) {
            graphics.fill(emblemX, emblemY, emblemX + emblemW, emblemY + emblemH,
                    dim << 24 | 0x00070B14);
        }

        // floating +N DAYA
        if (minecraft.level != null && strikeTextAt > 0L) {
            long age = minecraft.level.getGameTime() - strikeTextAt;
            if (age >= 0L && age < 30L) {
                Component gain = Component.literal("+" + Math.round(HeroesConfig.dayaPerStrike()) + " DAYA");
                int w = minecraft.font.width(gain);
                int alpha = age > 20L ? (int) (255.0F * (30.0F - age) / 10.0F) : 255;
                int color = (alpha << 24) | (StormUi.BOLT & 0x00FFFFFF);
                int rise = (int) (age / 2L);
                graphics.drawString(minecraft.font, gain, BAR_WIDTH / 2 - w / 2,
                        emblemY + emblemH + 2 - rise, color, true);
            }
        }

        pose.popPose();
    }

    private static void drawBolt(GuiGraphics graphics, int x, int y, int color) {
        graphics.fill(x + 3, y, x + 5, y + 3, color);
        graphics.fill(x + 2, y + 3, x + 5, y + 4, color);
        graphics.fill(x + 1, y + 3, x + 4, y + 7, color);
        graphics.fill(x + 2, y + 7, x + 4, y + 9, color);
    }

    private static int pulseColor(long now) {
        double pulse = 0.5D + 0.5D * Math.sin(now * 0.006D);
        int r = 255;
        int g = (int) (200 + 55 * pulse);
        int b = (int) (60 + 80 * pulse);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static int pulseGlow(long now) {
        double pulse = 0.5D + 0.5D * Math.sin(now * 0.006D);
        return ((int) (20 + 45 * pulse) << 24) | 0x00FFE45C;
    }

    // ---------------------------------------------------------------- panel

    private static void renderPanel(GuiGraphics graphics, Minecraft minecraft,
                                    HeroClientState.Snapshot snapshot, float charge) {
        float scale = ClientConfig.hudScale();
        boolean passive = ClientConfig.showPassives();
        int height = passive ? 160 : 118;

        int screenHeight = graphics.guiHeight();
        int y;
        switch (ClientConfig.panelPosition()) {
            case TOP_LEFT -> y = 20;
            case BOTTOM_LEFT -> y = screenHeight - Math.round(height * scale) - 20;
            default -> y = (screenHeight - Math.round(height * scale)) / 2;
        }
        y = Math.max(4, y);

        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(8.0F, y, 0.0F);
        pose.scale(scale, scale, 1.0F);

        StormUi.panel(graphics, 0, 0, 122, height);

        graphics.drawString(minecraft.font, Component.translatable("hud.rzfanheroes.hero"),
                9, 5, StormUi.BOLT, true);
        graphics.fill(10, 15, 112, 16, 0x3324344D);

        long gameTime = minecraft.level == null ? 0L : minecraft.level.getGameTime();
        drawSkillRow(graphics, minecraft, 0, 18, GundalaPowers.FIST, ModKeyMappings.FIST,
                snapshot.daya(), snapshot.fistReadyAt(), gameTime, charge);
        drawSkillRow(graphics, minecraft, 1, 48, GundalaPowers.HANDS, ModKeyMappings.HANDS,
                snapshot.daya(), snapshot.handsReadyAt(), gameTime, charge);
        drawSkillRow(graphics, minecraft, 2, 78, GundalaPowers.STORM, ModKeyMappings.STORM,
                snapshot.daya(), snapshot.stormReadyAt(), gameTime, charge);

        if (passive) {
            graphics.fill(9, 111, 113, 112, 0x6624344D);
            StormUi.text(graphics, Component.translatable("hud.rzfanheroes.passive"),
                    9, 116, StormUi.MUTED, 0.8F, false);
            StormUi.text(graphics, Component.translatable("hud.rzfanheroes.passive.absorb"),
                    9, 127, 0xFFA9BBD4, 0.8F, false);
            StormUi.text(graphics, Component.translatable("hud.rzfanheroes.passive.fall"),
                    9, 137, 0xFFA9BBD4, 0.8F, false);
            StormUi.text(graphics, Component.translatable("hud.rzfanheroes.passive.fatal"),
                    9, 147, 0xFFA9BBD4, 0.8F, false);
        }

        pose.popPose();
    }

    private static void drawSkillRow(GuiGraphics graphics, Minecraft minecraft, int index, int y,
                                     int ability, KeyMapping mapping, float daya, long readyAt,
                                     long gameTime, float charge) {
        float cost = GundalaPowers.cost(ability);
        boolean enough = daya + 1.0E-4F >= GundalaPowers.minDaya(ability);
        boolean ready = gameTime >= readyAt;
        boolean usable = enough && ready;

        // icon slot: the same winged emblem for every skill (final decision)
        graphics.fill(5, y + 3, 31, y + 23, 0xFF111A2A);
        graphics.fill(5, y + 3, 31, y + 4, usable ? StormUi.CYAN : StormUi.BORDER);
        graphics.fill(5, y + 22, 31, y + 23, usable ? StormUi.CYAN : StormUi.BORDER);
        graphics.fill(5, y + 3, 6, y + 23, usable ? StormUi.CYAN : StormUi.BORDER);
        graphics.fill(30, y + 3, 31, y + 23, usable ? StormUi.CYAN : StormUi.BORDER);
        StormUi.blit(graphics, EMBLEM, 8, y + 5, 20, 15, 64, 48);

        Component name = Component.translatable("hud.rzfanheroes.skill." + GundalaPowers.KEYS[ability]);
        Component key = mapping.getTranslatedKeyMessage();
        int keyWidth = minecraft.font.width(key) + 6;
        String shown = minecraft.font.plainSubstrByWidth(name.getString(),
                Math.max(24, 114 - 35 - keyWidth));
        graphics.drawString(minecraft.font, shown, 35, y + 4,
                usable ? StormUi.TEXT : 0xFF9FB0C6, false);

        StormUi.keycap(graphics, key, 117, y + 4, usable);

        Component costText = Component.translatable("hud.rzfanheroes.cost", (int) cost);
        graphics.drawString(minecraft.font, costText, 35, y + 15,
                enough ? StormUi.MUTED : StormUi.DANGER, false);

        Component status;
        int statusColor;
        if (!ready) {
            long remaining = readyAt - gameTime;
            status = Component.literal(String.format(Locale.ROOT, "%.1fs", remaining / 20.0D));
            statusColor = StormUi.CYAN;
        } else if (!enough) {
            status = Component.translatable("hud.rzfanheroes.low");
            statusColor = StormUi.DANGER;
        } else {
            status = Component.translatable("hud.rzfanheroes.ready");
            statusColor = 0xFF8CF0B0;
        }
        graphics.drawString(minecraft.font, status, 117 - minecraft.font.width(status), y + 15,
                statusColor, false);

        // cooldown veil grows from the left, proportional to remaining time
        if (!ready) {
            int total = Math.max(1, GundalaPowers.cooldownTicks(ability));
            float fraction = Mth.clamp((readyAt - gameTime) / (float) total, 0.0F, 1.0F);
            int veil = Math.round(112 * fraction);
            graphics.fill(5, y + 2, 5 + veil, y + 23, 0x77070B14);
        } else if (!enough) {
            graphics.fill(5, y + 2, 117, y + 23, 0x33070B14);
        }

        if (index == 0 && charge >= 1.0F) {
            graphics.fill(3, y + 4, 5, y + 22, StormUi.BOLT);
        }
    }

    private HeroHud() {
    }
}
