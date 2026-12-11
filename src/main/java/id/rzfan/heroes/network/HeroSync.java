package id.rzfan.heroes.network;

import id.rzfan.heroes.hero.HeroData;
import id.rzfan.heroes.hero.HeroUtil;
import id.rzfan.heroes.init.ModAttachments;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

public final class HeroSync {

    public static void send(ServerPlayer player) {
        HeroData data = player.getData(ModAttachments.HERO.get());
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new HeroSyncPayload(
                player.getId(),
                HeroUtil.isFullSet(player),
                data.daya(),
                data.fistReadyAt(),
                data.handsReadyAt(),
                data.stormReadyAt(),
                data.lastStrikeAt(),
                data.castAbility(),
                data.castUntil()));
    }

    private HeroSync() {
    }
}
