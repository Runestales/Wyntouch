package fr.kazotaruu.wyntouch;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Annonce du serveur : WynTouch actif, avec la commande a lancer (chaine UTF-8 precedee de sa longueur). */
public record HelloPayload(String command) implements CustomPacketPayload {

    public static final Type<HelloPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("wyntouch", "hello"));
    public static final StreamCodec<ByteBuf, HelloPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, HelloPayload::command, HelloPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
