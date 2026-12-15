package fr.kazotaruu.wyntouch;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Clic sur un bouton d'un conteneur Interface (numero du bouton). */
public record ControlPayload(int index) implements CustomPacketPayload {

    public static final Type<ControlPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("wyntouch", "control"));
    public static final StreamCodec<ByteBuf, ControlPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ControlPayload::index, ControlPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
