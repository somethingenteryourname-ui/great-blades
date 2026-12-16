package dev.greatblades.net;

import dev.greatblades.GreatBlades;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/**
 * A player's blade mastery. One byte per blade kind (greatsword, katana, twin): {@code levels} = level 0..10,
 * {@code progress} = progress toward the next level 0..100.
 */
public record MasteryS2C(int entityId, int levels, int progress) implements CustomPayload {

    public static final CustomPayload.Id<MasteryS2C> ID = new CustomPayload.Id<>(GreatBlades.id("mastery"));

    public static final PacketCodec<RegistryByteBuf, MasteryS2C> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, MasteryS2C::entityId, PacketCodecs.VAR_INT, MasteryS2C::levels,
            PacketCodecs.VAR_INT, MasteryS2C::progress, MasteryS2C::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
