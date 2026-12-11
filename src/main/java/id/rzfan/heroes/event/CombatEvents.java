package id.rzfan.heroes.event;

import id.rzfan.heroes.RzfanHeroes;
import id.rzfan.heroes.config.HeroesConfig;
import id.rzfan.heroes.hero.HeroData;
import id.rzfan.heroes.hero.HeroUtil;
import id.rzfan.heroes.init.ModAttachments;
import id.rzfan.heroes.network.HeroSync;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * Damage-time passives. Hero powers only ever work while the full suit is worn.
 */
@EventBusSubscriber(modid = RzfanHeroes.MODID)
public final class CombatEvents {

    /** Same reach vanilla lightning uses when it picks the entities to strike. */
    private static final double STRIKE_REACH = 3.0D;
    private static final double STRIKE_UP = 6.0D;

    /**
     * Bolts this mod spawns for visuals. LightningBolt exposes
     * {@code setVisualOnly} but no getter, so spawn sites register the bolt's
     * UUID here before adding it; the join handler consumes the entry.
     */
    private static final Set<UUID> VISUAL_BOLT_UUIDS = ConcurrentHashMap.newKeySet();

    /** Call before {@code addFreshEntity} on a visual-only bolt this mod spawns. */
    public static void markVisualOnly(LightningBolt bolt) {
        VISUAL_BOLT_UUIDS.add(bolt.getUUID());
    }

    /**
     * Serapan Petir: charge every suited player inside a real lightning strike.
     *
     * <p>Charging is driven by the bolt entity, not by the damage event, so
     * {@code /summon lightning_bolt} and creative-mode strikes charge too. Our
     * own visual-only bolts are skipped, so casting the storm never pays for
     * itself.</p>
     */
    @SubscribeEvent
    public static void onBoltSpawn(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (!(event.getEntity() instanceof LightningBolt bolt)) {
            return;
        }
        if (event.loadedFromDisk() || VISUAL_BOLT_UUIDS.remove(bolt.getUUID())) {
            return;
        }
        AABB reach = new AABB(
                bolt.getX() - STRIKE_REACH, bolt.getY() - STRIKE_REACH, bolt.getZ() - STRIKE_REACH,
                bolt.getX() + STRIKE_REACH, bolt.getY() + STRIKE_UP, bolt.getZ() + STRIKE_REACH);
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, reach)) {
            absorbStrike(player);
        }
    }

    private static void absorbStrike(ServerPlayer player) {
        if (!HeroUtil.isFullSet(player)) {
            return;
        }
        HeroData data = player.getData(ModAttachments.HERO);
        data.addDaya(HeroesConfig.dayaPerStrike());
        data.markStruck(player.level().getGameTime());
        player.heal(HeroesConfig.STRIKE_HEAL.get().floatValue());
        player.clearFire();
        HeroSync.send(player);
    }

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!HeroUtil.isFullSet(player)) {
            return;
        }

        HeroData data = player.getData(ModAttachments.HERO);
        long now = player.level().getGameTime();
        DamageSource source = event.getSource();

        // ---- Serapan Petir: a lightning strike never hurts the suited hero
        if (source.is(DamageTypes.LIGHTNING_BOLT)) {
            event.setNewDamage(0.0F);
            player.clearFire();
            return;
        }

        float damage = event.getNewDamage();
        if (damage <= 0.0F) {
            return;
        }

        // ---- Fall Recovery: spend Daya to soften the landing
        if (source.is(DamageTypeTags.IS_FALL) && data.daya() > 0.0F) {
            float maxPrevented = damage * HeroesConfig.FALL_REDUCTION.get().floatValue();
            float perDamage = HeroesConfig.FALL_DAYA_PER_DAMAGE.get().floatValue();
            float preventable = perDamage <= 0.0F ? maxPrevented : data.daya() / perDamage;
            float prevented = Math.min(maxPrevented, preventable);
            if (prevented > 0.0F) {
                data.drainDaya(prevented * perDamage);
                damage -= prevented;
                event.setNewDamage(damage);
                HeroSync.send(player);
            }
        }

        // ---- Fatal Save: survive a lethal hit for 50 Daya
        float cost = HeroesConfig.FATAL_SAVE_COST.get().floatValue();
        if (damage >= player.getHealth()
                && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && data.daya() >= cost
                && now >= data.fatalReadyAt()) {
            data.spendDaya(cost);
            data.setFatalReadyAt(now + HeroesConfig.FATAL_SAVE_COOLDOWN_TICKS.get());
            HeroSync.send(player);
            event.setNewDamage(Math.max(0.0F, player.getHealth() - 4.0F));
            burst(player);
        }
    }

    /** Visual-only lightning burst at the player, so Fatal Save reads on screen. */
    private static void burst(ServerPlayer player) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(player.serverLevel());
        if (bolt != null) {
            bolt.moveTo(player.position());
            bolt.setVisualOnly(true);
            markVisualOnly(bolt);
            player.serverLevel().addFreshEntity(bolt);
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT,
                SoundSource.PLAYERS, 0.9F, 1.5F);
    }

    private CombatEvents() {
    }
}
