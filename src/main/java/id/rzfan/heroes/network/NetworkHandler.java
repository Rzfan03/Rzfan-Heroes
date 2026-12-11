package id.rzfan.heroes.network;

import id.rzfan.heroes.RzfanHeroes;
import id.rzfan.heroes.hero.GundalaPowers;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = RzfanHeroes.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class NetworkHandler {

    @SubscribeEvent
    public static void register(final RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(AbilityPayload.TYPE, AbilityPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> GundalaPowers.handleCast(context.player(), payload.ability())));
    }

    private NetworkHandler() {
    }
}
