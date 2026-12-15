package fr.kazotaruu.wyntouch;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Etat des profils envoye par le proxy (texte JSON, voir {@link Profiles#read}). */
public record ProfilesPayload(String text) implements CustomPacketPayload {

    public static final Type<ProfilesPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("profils", "list"));
    public static final StreamCodec<ByteBuf, ProfilesPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, ProfilesPayload::text, ProfilesPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
