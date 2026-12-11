package id.rzfan.heroes.event;

import id.rzfan.heroes.RzfanHeroes;
import id.rzfan.heroes.config.HeroesConfig;
import id.rzfan.heroes.hero.GundalaPowers;
import id.rzfan.heroes.hero.HeroData;
import id.rzfan.heroes.hero.HeroUtil;
import id.rzfan.heroes.init.ModAttachments;
import id.rzfan.heroes.network.HeroSync;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = RzfanHeroes.MODID)
public final class ServerTickHandler {

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();

        for (ServerLevel level : server.getAllLevels()) {
            GundalaPowers.tickPending(level);
        }

        int ticks = server.getTickCount();
        if (ticks % 10 == 0) {
            resync(server);
        }

        if (ticks % 20 != 0) {
            return;
        }
        float decay = HeroesConfig.dayaDecayPerSecond();
        if (decay <= 0.0F) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            HeroData data = player.getData(ModAttachments.HERO);
            if (data.daya() > 0.0F) {
                data.drainDaya(decay);
                HeroSync.send(player);
            }
        }
    }

    /** Re-broadcast slowly so players who start tracking a hero also get the snapshot. */
    private static void resync(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            HeroData data = player.getData(ModAttachments.HERO);
            if (data.daya() > 0.0F || HeroUtil.isFullSet(player)) {
                HeroSync.send(player);
            }
        }
    }

    private ServerTickHandler() {
    }
}
