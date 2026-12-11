package id.rzfan.heroes.hero;

import id.rzfan.heroes.config.HeroesConfig;
import id.rzfan.heroes.event.CombatEvents;
import id.rzfan.heroes.init.ModAttachments;
import id.rzfan.heroes.network.HeroSync;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-authoritative Gundala abilities. Three active skills, no passive power:
 * a skill only fires when the player wears the full suit AND has enough Daya.
 */
public final class GundalaPowers {

    public static final int FIST = 0;
    public static final int HANDS = 1;
    public static final int STORM = 2;

    /** Lang-key suffix per ability, also used by the HUD and hero sheet. */
    public static final String[] KEYS = {"fist", "hands", "storm"};

    private static final List<PendingStrike> PENDING = new ArrayList<>();

    /** Anti-spam: rejection feedback at most once per second per player. */
    private static final Map<UUID, Long> LAST_REJECT_TICK = new ConcurrentHashMap<>();
    private static final long REJECT_THROTTLE_TICKS = 20L;

    public static void handleCast(ServerPlayer player, int ability) {
        if (ability < 0 || ability > STORM) {
            return;
        }
        if (!HeroUtil.isFullSet(player)) {
            tell(player, "message.rzfanheroes.no_suit");
            return;
        }

        HeroData data = player.getData(ModAttachments.HERO);
        long now = player.level().getGameTime();

        float minDaya = minDaya(ability);
        float cost = cost(ability);
        long readyAt = readyAt(data, ability);

        if (now < readyAt) {
            tell(player, "message.rzfanheroes.cooldown");
            return;
        }
        if (data.daya() + 1.0E-4F < minDaya) {
            tell(player, "message.rzfanheroes.no_daya");
            return;
        }

        boolean cast = switch (ability) {
            case FIST -> castFist(player, data);
            case HANDS -> castHands(player, data);
            case STORM -> castStorm(player, data);
            default -> false;
        };

        if (!cast) {
            return;
        }

        data.spendDaya(cost);
        setReadyAt(data, ability, now + cooldownTicks(ability));
        data.markCast(ability, now, castDuration(ability));
        HeroSync.send(player);
    }

    private static boolean castFist(ServerPlayer player, HeroData data) {
        double range = HeroesConfig.FIST_RANGE.get();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();

        LivingEntity target = null;
        double best = Double.MAX_VALUE;
        for (LivingEntity candidate : player.level().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(range), HeroUtil::isValidTarget)) {
            Vec3 delta = candidate.getEyePosition().subtract(eye);
            double distance = delta.length();
            if (distance > range || distance < 1.0E-3) {
                continue;
            }
            if (delta.normalize().dot(look) < 0.55) {
                continue;
            }
            if (distance < best) {
                best = distance;
                target = candidate;
            }
        }
        // A whiffed punch still fires: the cast arc plays and Daya is spent,
        // the damage simply has nothing to land on.
        if (target != null) {
            float damage = (float) (HeroesConfig.FIST_DAMAGE.get() + 6.0D * data.charge());
            if (player.getMainHandItem().isEmpty()) {
                damage *= 1.25F;
            }
            target.hurt(player.damageSources().lightningBolt(), damage);
            Vec3 push = target.position().subtract(player.position()).normalize().scale(0.45);
            target.push(push.x, 0.28, push.z);
            target.hurtMarked = true;
            if (target instanceof Mob mob) {
                mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1), player);
            }
        }
        return true;
    }

    private static boolean castHands(ServerPlayer player, HeroData data) {
        if (!player.getMainHandItem().isEmpty()) {
            tell(player, "message.rzfanheroes.hands_need_empty");
            return false;
        }

        double range = HeroesConfig.HANDS_RANGE.get();
        double cone = Math.cos(Math.toRadians(HeroesConfig.HANDS_CONE_DEGREES.get()));
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();

        List<LivingEntity> targets = new ArrayList<>();
        for (LivingEntity candidate : player.level().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(range), HeroUtil::isValidTarget)) {
            Vec3 delta = candidate.getEyePosition().subtract(eye);
            double distance = delta.length();
            if (distance > range || distance < 1.0E-3 || delta.normalize().dot(look) < cone) {
                continue;
            }
            if (!player.hasLineOfSight(candidate)) {
                continue;
            }
            targets.add(candidate);
        }
        targets.sort(Comparator.comparingDouble(t -> t.distanceToSqr(player)));
        int max = HeroesConfig.HANDS_MAX_TARGETS.get();
        float base = (float) (HeroesConfig.HANDS_DAMAGE.get() + 7.0D * data.charge());

        for (int i = 0; i < Math.min(max, targets.size()); i++) {
            LivingEntity target = targets.get(i);
            double distance = target.distanceTo(player);
            float falloff = (float) (1.0D - 0.5D * (distance / Math.max(1.0D, range)));
            target.hurt(player.damageSources().lightningBolt(), base * falloff);
            if (target instanceof Mob mob) {
                mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), player);
            }
        }
        return true;
    }

    private static boolean castStorm(ServerPlayer player, HeroData data) {
        double radius = HeroesConfig.STORM_RADIUS.get();
        List<LivingEntity> targets = new ArrayList<>(player.level().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(radius), HeroUtil::isValidTarget));
        if (targets.isEmpty()) {
            tell(player, "message.rzfanheroes.no_target");
            return false;
        }
        targets.sort(Comparator.comparingDouble(t -> t.distanceToSqr(player)));
        int max = HeroesConfig.STORM_MAX_TARGETS.get();
        int stagger = HeroesConfig.STORM_STAGGER_TICKS.get();
        float damage = (float) (8.0D + 8.0D * data.charge());
        long now = player.level().getGameTime();

        for (int i = 0; i < Math.min(max, targets.size()); i++) {
            LivingEntity target = targets.get(i);
            PENDING.add(new PendingStrike((ServerLevel) player.level(), target.getUUID(),
                    target.getX(), target.getY(), target.getZ(), damage, now + (long) i * stagger));
        }
        return true;
    }

    /** Called every server tick to release the staggered storm bolts. */
    public static void tickPending(ServerLevel level) {
        if (PENDING.isEmpty()) {
            return;
        }
        long now = level.getGameTime();
        PENDING.removeIf(strike -> {
            if (strike.level != level || strike.atTick > now) {
                return false;
            }
            Entity entity = level.getEntity(strike.target);
            double x = entity != null ? entity.getX() : strike.x;
            double y = entity != null ? entity.getY() : strike.y;
            double z = entity != null ? entity.getZ() : strike.z;

            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
            if (bolt != null) {
                bolt.moveTo(x, y, z);
                // Visual bolt only: our own damage keeps targeting exact and stops the
                // caster from charging Daya with their own area skill.
                bolt.setVisualOnly(true);
                CombatEvents.markVisualOnly(bolt);
                level.addFreshEntity(bolt);
            }
            if (entity instanceof LivingEntity living && living.isAlive()) {
                living.hurt(level.damageSources().lightningBolt(), strike.damage);
                if (living instanceof Mob mob) {
                    mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
                }
            }
            return true;
        });
    }

    public static float minDaya(int ability) {
        return switch (ability) {
            case FIST -> HeroesConfig.FIST_MIN_DAYA.get().floatValue();
            case HANDS -> HeroesConfig.HANDS_MIN_DAYA.get().floatValue();
            default -> HeroesConfig.STORM_MIN_DAYA.get().floatValue();
        };
    }

    public static float cost(int ability) {
        return switch (ability) {
            case FIST -> HeroesConfig.FIST_COST.get().floatValue();
            case HANDS -> HeroesConfig.HANDS_COST.get().floatValue();
            default -> HeroesConfig.STORM_COST.get().floatValue();
        };
    }

    public static int cooldownTicks(int ability) {
        return switch (ability) {
            case FIST -> HeroesConfig.FIST_COOLDOWN_TICKS.get();
            case HANDS -> HeroesConfig.HANDS_COOLDOWN_TICKS.get();
            default -> HeroesConfig.STORM_COOLDOWN_TICKS.get();
        };
    }

    public static long readyAt(HeroData data, int ability) {
        return switch (ability) {
            case FIST -> data.fistReadyAt();
            case HANDS -> data.handsReadyAt();
            default -> data.stormReadyAt();
        };
    }

    private static void setReadyAt(HeroData data, int ability, long value) {
        switch (ability) {
            case FIST -> data.setFistReadyAt(value);
            case HANDS -> data.setHandsReadyAt(value);
            default -> data.setStormReadyAt(value);
        }
    }

    private static int castDuration(int ability) {
        return ability == HANDS ? 14 : 8;
    }

    private static void tell(ServerPlayer player, String key) {
        long now = player.level().getGameTime();
        Long last = LAST_REJECT_TICK.get(player.getUUID());
        if (last != null && now - last < REJECT_THROTTLE_TICKS) {
            return;
        }
        LAST_REJECT_TICK.put(player.getUUID(), now);
        Component message = Component.translatable(key);
        // Actionbar for the moment, chat so the reason stays readable afterwards.
        player.displayClientMessage(message, true);
        player.displayClientMessage(message, false);
    }

    private record PendingStrike(ServerLevel level, UUID target, double x, double y, double z,
                                 float damage, long atTick) {
    }

    private GundalaPowers() {
    }
}
