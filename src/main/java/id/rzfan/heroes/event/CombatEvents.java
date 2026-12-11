package id.rzfan.heroes.event;

import id.rzfan.heroes.RzfanHeroes;
import id.rzfan.heroes.config.HeroesConfig;
import id.rzfan.heroes.hero.HeroData;
import id.rzfan.heroes.hero.HeroUtil;
import id.rzfan.heroes.init.ModAttachments;
import id.rzfan.heroes.network.HeroSync;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * Damage-time passives. Hero powers only ever work while the full suit is worn.
 */
@EventBusSubscriber(modid = RzfanHeroes.MODID)
public final class CombatEvents {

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

        // ---- Serapan Petir: a lightning strike is absorbed and becomes Daya
        if (source.is(DamageTypes.LIGHTNING_BOLT)) {
            event.setNewDamage(0.0F);
            data.addDaya(HeroesConfig.dayaPerStrike());
            data.markStruck(now);
            player.heal(HeroesConfig.STRIKE_HEAL.get().floatValue());
            player.clearFire();
            HeroSync.send(player);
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
            player.serverLevel().addFreshEntity(bolt);
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT,
                SoundSource.PLAYERS, 0.9F, 1.5F);
    }

    private CombatEvents() {
    }
}
