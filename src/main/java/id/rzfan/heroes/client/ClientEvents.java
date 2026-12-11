package id.rzfan.heroes.client;

import id.rzfan.heroes.RzfanHeroes;
import id.rzfan.heroes.client.hud.HeroHud;
import id.rzfan.heroes.network.HeroClientState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = RzfanHeroes.MODID, value = Dist.CLIENT)
public final class ClientEvents {

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        HeroHud.tick();
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        HeroClientState.clear();
    }

    private ClientEvents() {
    }
}
