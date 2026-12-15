package fr.kazotaruu.wyntouch;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Le serveur ouvre un conteneur du jeu a habiller aux couleurs d'Interface : en-tete, separateur, nom. */
public record SkinPayload(String text) implements CustomPacketPayload {

    public static final Type<SkinPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("wyntouch", "skin"));
    public static final StreamCodec<ByteBuf, SkinPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, SkinPayload::text, SkinPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
