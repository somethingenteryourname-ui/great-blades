package dev.greatblades.net;

import dev.greatblades.GreatBlades;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** The client pressed a move key: 0 = R, 1 = G, 2 = H. */
public record UseMoveC2S(int slot) implements CustomPayload {

    public static final CustomPayload.Id<UseMoveC2S> ID = new CustomPayload.Id<>(GreatBlades.id("use_move"));

    public static final PacketCodec<RegistryByteBuf, UseMoveC2S> CODEC =
            PacketCodec.tuple(PacketCodecs.VAR_INT, UseMoveC2S::slot, UseMoveC2S::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
