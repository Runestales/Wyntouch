package fr.kazotaruu.wyntouch;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Quetes principales du joueur envoyees par le serveur (texte : voir {@link QuestBoard#read}). */
public record QuestsPayload(String text) implements CustomPacketPayload {

    public static final Type<QuestsPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("wyntouch", "quests"));
    public static final StreamCodec<ByteBuf, QuestsPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, QuestsPayload::text, QuestsPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
