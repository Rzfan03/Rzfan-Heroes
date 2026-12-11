package id.rzfan.heroes.client.key;

import id.rzfan.heroes.RzfanHeroes;
import id.rzfan.heroes.hero.GundalaPowers;
import id.rzfan.heroes.network.AbilityPayload;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = RzfanHeroes.MODID, value = Dist.CLIENT)
public final class KeyInputHandler {

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.screen != null) {
            drain();
            return;
        }
        if (ModKeyMappings.FIST.consumeClick()) {
            PacketDistributor.sendToServer(new AbilityPayload(GundalaPowers.FIST));
        }
        if (ModKeyMappings.HANDS.consumeClick()) {
            PacketDistributor.sendToServer(new AbilityPayload(GundalaPowers.HANDS));
        }
        if (ModKeyMappings.STORM.consumeClick()) {
            PacketDistributor.sendToServer(new AbilityPayload(GundalaPowers.STORM));
        }
    }

    private static void drain() {
        while (ModKeyMappings.FIST.consumeClick()) {
            // discard presses while a screen is open
        }
        while (ModKeyMappings.HANDS.consumeClick()) {
        }
        while (ModKeyMappings.STORM.consumeClick()) {
        }
    }

    private KeyInputHandler() {
    }
}
