package fr.kazotaruu.wyntouch;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Le serveur demande (ou retire) le mannequin du joueur dans le panneau d'armure de l'ecran Atelier ouvert. */
public record MannequinPayload(boolean shown) implements CustomPacketPayload {

    public static final Type<MannequinPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("wyntouch", "mannequin"));
    public static final StreamCodec<ByteBuf, MannequinPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, MannequinPayload::shown, MannequinPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
