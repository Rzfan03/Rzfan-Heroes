package id.rzfan.heroes.hero;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Mth;

/**
 * Per-player hero state, persisted and synced to the owner plus all tracking players.
 *
 * <p>Daya lives on the player, not on the armor: taking the suit off keeps the charge,
 * it simply cannot be used until the full suit is worn again.</p>
 */
public final class HeroData {

    public static final float MAX_DAYA = 100.0F;

    public static final Codec<HeroData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.FLOAT.fieldOf("daya").orElse(0.0F).forGetter(HeroData::daya),
            Codec.LONG.fieldOf("fist").orElse(0L).forGetter(d -> d.fistReadyAt),
            Codec.LONG.fieldOf("hands").orElse(0L).forGetter(d -> d.handsReadyAt),
            Codec.LONG.fieldOf("storm").orElse(0L).forGetter(d -> d.stormReadyAt),
            Codec.LONG.fieldOf("fatal").orElse(0L).forGetter(d -> d.fatalReadyAt),
            Codec.LONG.fieldOf("strike").orElse(-1000L).forGetter(d -> d.lastStrikeAt),
            Codec.INT.fieldOf("cast").orElse(-1).forGetter(d -> d.castAbility),
            Codec.LONG.fieldOf("castUntil").orElse(0L).forGetter(d -> d.castUntil)
    ).apply(instance, HeroData::new));

    private float daya;
    private long fistReadyAt;
    private long handsReadyAt;
    private long stormReadyAt;
    private long fatalReadyAt;
    private long lastStrikeAt = -1000L;
    private int castAbility = -1;
    private long castUntil;

    public HeroData() {
    }

    private HeroData(float daya, long fistReadyAt, long handsReadyAt, long stormReadyAt,
                     long fatalReadyAt, long lastStrikeAt, int castAbility, long castUntil) {
        this.daya = daya;
        this.fistReadyAt = fistReadyAt;
        this.handsReadyAt = handsReadyAt;
        this.stormReadyAt = stormReadyAt;
        this.fatalReadyAt = fatalReadyAt;
        this.lastStrikeAt = lastStrikeAt;
        this.castAbility = castAbility;
        this.castUntil = castUntil;
    }

    public float daya() {
        return this.daya;
    }

    public void addDaya(float amount) {
        this.daya = Mth.clamp(this.daya + amount, 0.0F, MAX_DAYA);
    }

    public boolean spendDaya(float amount) {
        if (this.daya + 1.0E-4F < amount) {
            return false;
        }
        this.daya = Math.max(0.0F, this.daya - amount);
        return true;
    }

    public void drainDaya(float amount) {
        this.daya = Math.max(0.0F, this.daya - amount);
    }

    /** 0..1 charge fraction, used by HUD and VFX intensity. */
    public float charge() {
        return Mth.clamp(this.daya / MAX_DAYA, 0.0F, 1.0F);
    }

    public long fistReadyAt() {
        return this.fistReadyAt;
    }

    public long handsReadyAt() {
        return this.handsReadyAt;
    }

    public long stormReadyAt() {
        return this.stormReadyAt;
    }

    public long fatalReadyAt() {
        return this.fatalReadyAt;
    }

    public long lastStrikeAt() {
        return this.lastStrikeAt;
    }

    public int castAbility() {
        return this.castAbility;
    }

    public long castUntil() {
        return this.castUntil;
    }

    public void markStruck(long gameTime) {
        this.lastStrikeAt = gameTime;
    }

    public void markCast(int ability, long gameTime, int durationTicks) {
        this.castAbility = ability;
        this.castUntil = gameTime + durationTicks;
    }

    public void setFistReadyAt(long value) {
        this.fistReadyAt = value;
    }

    public void setHandsReadyAt(long value) {
        this.handsReadyAt = value;
    }

    public void setStormReadyAt(long value) {
        this.stormReadyAt = value;
    }

    public void setFatalReadyAt(long value) {
        this.fatalReadyAt = value;
    }
}
