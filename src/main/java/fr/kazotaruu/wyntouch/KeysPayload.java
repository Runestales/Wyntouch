package fr.kazotaruu.wyntouch;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Etat des touches de modification, envoye au serveur a chaque changement (un clic dans un dialogue ne porte pas Shift) :
 * bit 0 = Shift, bit 1 = Ctrl. Un VarInt : un seul octet.
 */
public record KeysPayload(int flags) implements CustomPacketPayload {

    public static final Type<KeysPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("wyntouch", "keys"));
    public static final StreamCodec<ByteBuf, KeysPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, KeysPayload::flags, KeysPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
