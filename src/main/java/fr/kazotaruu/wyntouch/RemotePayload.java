package fr.kazotaruu.wyntouch;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Demande d'ouverture a distance : bloc vise (coordonnees et face, quatre VarInt) quand le joueur clique la molette sur
 * un bloc hors de portee. Le serveur verifie tout (distance, ligne de vue, droits) avant d'ouvrir l'interface.
 */
public record RemotePayload(int x, int y, int z, int face) implements CustomPacketPayload {

    public static final Type<RemotePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("wyntouch", "remote"));
    public static final StreamCodec<ByteBuf, RemotePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, RemotePayload::x,
            ByteBufCodecs.VAR_INT, RemotePayload::y,
            ByteBufCodecs.VAR_INT, RemotePayload::z,
            ByteBufCodecs.VAR_INT, RemotePayload::face,
            RemotePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
