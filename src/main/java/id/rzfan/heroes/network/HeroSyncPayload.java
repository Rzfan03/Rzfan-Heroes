package id.rzfan.heroes.network;

import id.rzfan.heroes.RzfanHeroes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server -> client snapshot of one hero. Sent to the owner and to every player
 * tracking them, so other players see the same HUD state and VFX.
 */
public record HeroSyncPayload(int entityId, boolean fullSet, float daya,
                             long fistReadyAt, long handsReadyAt, long stormReadyAt,
                             long strikeAt, int castAbility, long castUntil)
        implements CustomPacketPayload {

    public static final Type<HeroSyncPayload> TYPE = new Type<>(RzfanHeroes.id("hero_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, HeroSyncPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, payload) -> {
                        buf.writeVarInt(payload.entityId);
                        buf.writeBoolean(payload.fullSet);
                        buf.writeFloat(payload.daya);
                        buf.writeLong(payload.fistReadyAt);
                        buf.writeLong(payload.handsReadyAt);
                        buf.writeLong(payload.stormReadyAt);
                        buf.writeLong(payload.strikeAt);
                        buf.writeVarInt(payload.castAbility);
                        buf.writeLong(payload.castUntil);
                    },
                    buf -> new HeroSyncPayload(
                            buf.readVarInt(),
                            buf.readBoolean(),
                            buf.readFloat(),
                            buf.readLong(),
                            buf.readLong(),
                            buf.readLong(),
                            buf.readLong(),
                            buf.readVarInt(),
                            buf.readLong()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
