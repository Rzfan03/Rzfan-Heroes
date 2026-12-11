package id.rzfan.heroes.event;

import id.rzfan.heroes.RzfanHeroes;
import id.rzfan.heroes.hero.HeroUtil;
import id.rzfan.heroes.init.ModAttachments;
import id.rzfan.heroes.network.HeroSync;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Pushes a hero snapshot whenever it may have changed: join, respawn, suit change,
 * and when another player starts tracking a hero.
 */
@EventBusSubscriber(modid = RzfanHeroes.MODID)
public final class SyncEvents {

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            HeroSync.send(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            HeroSync.send(player);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer hero) {
            HeroSync.send(hero);
        }
    }

    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && HeroUtil.isSuitSlot(event.getSlot())) {
            HeroSync.send(player);
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            HeroSync.send(player);
        }
    }

    private SyncEvents() {
    }
}
