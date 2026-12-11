package id.rzfan.heroes.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Client-side HUD preferences. Kept out of the server config because they only
 * affect what this player sees.
 */
public final class ClientConfig {

    public enum PanelPosition {
        LEFT_CENTER,
        TOP_LEFT,
        BOTTOM_LEFT
    }

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue SHOW_BAR = BUILDER
            .comment("Show the Daya bar and Gundala emblem above the hotbar.")
            .define("hud.showBar", true);

    public static final ModConfigSpec.BooleanValue SHOW_SKILL_PANEL = BUILDER
            .define("hud.showSkillPanel", true);

    public static final ModConfigSpec.BooleanValue SHOW_PASSIVES = BUILDER
            .define("hud.showPassives", true);

    public static final ModConfigSpec.EnumValue<PanelPosition> PANEL_POSITION = BUILDER
            .defineEnum("hud.panelPosition", PanelPosition.LEFT_CENTER);

    public static final ModConfigSpec.DoubleValue HUD_SCALE = BUILDER
            .comment("Scale of the Daya cluster and skill panel.")
            .defineInRange("hud.scale", 1.0D, 0.5D, 2.0D);

    public static final ModConfigSpec SPEC = BUILDER.build();

    public static boolean showBar() {
        return SHOW_BAR.get();
    }

    public static boolean showSkillPanel() {
        return SHOW_SKILL_PANEL.get();
    }

    public static boolean showPassives() {
        return SHOW_PASSIVES.get();
    }

    public static PanelPosition panelPosition() {
        return PANEL_POSITION.get();
    }

    public static float hudScale() {
        return HUD_SCALE.get().floatValue();
    }

    private ClientConfig() {
    }
}
