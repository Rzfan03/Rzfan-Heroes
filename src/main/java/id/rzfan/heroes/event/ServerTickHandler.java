package id.rzfan.heroes.event;

import id.rzfan.heroes.RzfanHeroes;
import id.rzfan.heroes.config.HeroesConfig;
import id.rzfan.heroes.hero.GundalaPowers;
import id.rzfan.heroes.hero.HeroData;
import id.rzfan.heroes.init.ModAttachments;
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

        if (server.getTickCount() % 20 != 0) {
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
                player.syncData(ModAttachments.HERO.get());
            }
        }
    }

    private ServerTickHandler() {
    }
}
