package id.rzfan.heroes.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Server-side balance. Every gameplay number that a world owner may reasonably want to
 * change lives here; nothing is hard-coded in the ability code.
 */
public final class HeroesConfig {

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.DoubleValue DAYA_PER_STRIKE = BUILDER
            .comment("Daya gained per lightning strike while wearing the full Gundala suit.")
            .defineInRange("dayaPerStrike", 50.0D, 1.0D, 100.0D);

    public static final ModConfigSpec.DoubleValue DAYA_DECAY_PER_SECOND = BUILDER
            .comment("Daya lost per second. 0 disables decay.")
            .defineInRange("dayaDecayPerSecond", 0.5D, 0.0D, 100.0D);

    public static final ModConfigSpec.DoubleValue STRIKE_HEAL = BUILDER
            .comment("Hearts (health points / 2) healed when a strike is absorbed.")
            .defineInRange("strikeHeal", 2.0D, 0.0D, 20.0D);

    public static final ModConfigSpec.DoubleValue FIST_MIN_DAYA = BUILDER
            .defineInRange("fist.minDaya", 15.0D, 0.0D, 100.0D);
    public static final ModConfigSpec.DoubleValue FIST_COST = BUILDER
            .defineInRange("fist.cost", 15.0D, 0.0D, 100.0D);
    public static final ModConfigSpec.IntValue FIST_COOLDOWN_TICKS = BUILDER
            .defineInRange("fist.cooldownTicks", 20, 0, 1200);
    public static final ModConfigSpec.DoubleValue FIST_DAMAGE = BUILDER
            .defineInRange("fist.baseDamage", 7.0D, 0.0D, 100.0D);
    public static final ModConfigSpec.DoubleValue FIST_RANGE = BUILDER
            .defineInRange("fist.range", 3.5D, 1.0D, 12.0D);

    public static final ModConfigSpec.DoubleValue HANDS_MIN_DAYA = BUILDER
            .defineInRange("hands.minDaya", 30.0D, 0.0D, 100.0D);
    public static final ModConfigSpec.DoubleValue HANDS_COST = BUILDER
            .defineInRange("hands.cost", 30.0D, 0.0D, 100.0D);
    public static final ModConfigSpec.IntValue HANDS_COOLDOWN_TICKS = BUILDER
            .defineInRange("hands.cooldownTicks", 160, 0, 2400);
    public static final ModConfigSpec.DoubleValue HANDS_DAMAGE = BUILDER
            .defineInRange("hands.baseDamage", 9.0D, 0.0D, 100.0D);
    public static final ModConfigSpec.DoubleValue HANDS_RANGE = BUILDER
            .defineInRange("hands.range", 12.0D, 3.0D, 32.0D);
    public static final ModConfigSpec.IntValue HANDS_MAX_TARGETS = BUILDER
            .defineInRange("hands.maxTargets", 8, 1, 32);
    public static final ModConfigSpec.DoubleValue HANDS_CONE_DEGREES = BUILDER
            .defineInRange("hands.coneDegrees", 32.0D, 5.0D, 90.0D);

    public static final ModConfigSpec.DoubleValue STORM_MIN_DAYA = BUILDER
            .defineInRange("storm.minDaya", 40.0D, 0.0D, 100.0D);
    public static final ModConfigSpec.DoubleValue STORM_COST = BUILDER
            .defineInRange("storm.cost", 40.0D, 0.0D, 100.0D);
    public static final ModConfigSpec.IntValue STORM_COOLDOWN_TICKS = BUILDER
            .defineInRange("storm.cooldownTicks", 200, 0, 2400);
    public static final ModConfigSpec.DoubleValue STORM_RADIUS = BUILDER
            .defineInRange("storm.radius", 7.0D, 2.0D, 32.0D);
    public static final ModConfigSpec.IntValue STORM_MAX_TARGETS = BUILDER
            .defineInRange("storm.maxTargets", 16, 1, 64);
    public static final ModConfigSpec.IntValue STORM_STAGGER_TICKS = BUILDER
            .comment("Delay between consecutive lightning bolts of one storm cast.")
            .defineInRange("storm.staggerTicks", 2, 1, 40);

    public static final ModConfigSpec.DoubleValue FALL_REDUCTION = BUILDER
            .comment("Maximum fraction of fall damage that can be absorbed.")
            .defineInRange("passive.fallReduction", 0.75D, 0.0D, 1.0D);
    public static final ModConfigSpec.DoubleValue FALL_DAYA_PER_DAMAGE = BUILDER
            .defineInRange("passive.fallDayaPerDamage", 2.0D, 0.0D, 20.0D);
    public static final ModConfigSpec.DoubleValue FATAL_SAVE_COST = BUILDER
            .defineInRange("passive.fatalSaveCost", 50.0D, 0.0D, 100.0D);
    public static final ModConfigSpec.IntValue FATAL_SAVE_COOLDOWN_TICKS = BUILDER
            .defineInRange("passive.fatalSaveCooldownTicks", 1200, 0, 12000);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private HeroesConfig() {
    }

    public static float dayaPerStrike() {
        return DAYA_PER_STRIKE.get().floatValue();
    }

    public static float dayaDecayPerSecond() {
        return DAYA_DECAY_PER_SECOND.get().floatValue();
    }
}
