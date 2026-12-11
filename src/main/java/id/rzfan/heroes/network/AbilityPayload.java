package id.rzfan.heroes.network;

import id.rzfan.heroes.RzfanHeroes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client intent: "I pressed the key for ability N". The server decides everything else.
 */
public record AbilityPayload(int ability) implements CustomPacketPayload {

    public static final Type<AbilityPayload> TYPE = new Type<>(RzfanHeroes.id("ability"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AbilityPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, AbilityPayload::ability,
                    AbilityPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
