package id.rzfan.heroes.client.key;

import id.rzfan.heroes.RzfanHeroes;
import id.rzfan.heroes.client.hud.HeroHud;
import id.rzfan.heroes.hero.GundalaPowers;
import id.rzfan.heroes.network.AbilityPayload;
import id.rzfan.heroes.network.HeroClientState;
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
            cast(GundalaPowers.FIST, ModKeyMappings.FIST);
        }
        if (ModKeyMappings.HANDS.consumeClick()) {
            cast(GundalaPowers.HANDS, ModKeyMappings.HANDS);
        }
        if (ModKeyMappings.STORM.consumeClick()) {
            cast(GundalaPowers.STORM, ModKeyMappings.STORM);
        }
    }

    /** Send the intent, and shake the bar immediately if the local snapshot says no. */
    private static void cast(int ability, net.minecraft.client.KeyMapping mapping) {
        PacketDistributor.sendToServer(new AbilityPayload(ability));
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            return;
        }
        HeroClientState.Snapshot snapshot = HeroClientState.get(minecraft.player.getId());
        if (snapshot == null || !snapshot.fullSet()) {
            return;
        }
        long readyAt = switch (ability) {
            case GundalaPowers.FIST -> snapshot.fistReadyAt();
            case GundalaPowers.HANDS -> snapshot.handsReadyAt();
            default -> snapshot.stormReadyAt();
        };
        boolean blocked = minecraft.level.getGameTime() < readyAt
                || snapshot.daya() + 1.0E-4F < GundalaPowers.minDaya(ability);
        if (blocked) {
            HeroHud.deny();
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
