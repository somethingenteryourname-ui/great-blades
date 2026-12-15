package dev.greatblades.net;

import dev.greatblades.GreatBlades;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** Play body animation {@code anim} (see {@link dev.greatblades.item.Anim}) on entity {@code entityId}. */
public record AnimS2C(int entityId, int anim) implements CustomPayload {

    public static final CustomPayload.Id<AnimS2C> ID = new CustomPayload.Id<>(GreatBlades.id("anim"));

    public static final PacketCodec<RegistryByteBuf, AnimS2C> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, AnimS2C::entityId, PacketCodecs.VAR_INT, AnimS2C::anim, AnimS2C::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
