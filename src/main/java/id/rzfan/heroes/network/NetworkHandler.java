package id.rzfan.heroes.network;

import id.rzfan.heroes.RzfanHeroes;
import id.rzfan.heroes.hero.GundalaPowers;
import net.minecraft.server.level.ServerPlayer;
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
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        GundalaPowers.handleCast(player, payload.ability());
                    }
                }));
        registrar.playToClient(HeroSyncPayload.TYPE, HeroSyncPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> HeroClientState.accept(payload, context.level())));
    }

    private NetworkHandler() {
    }
}
