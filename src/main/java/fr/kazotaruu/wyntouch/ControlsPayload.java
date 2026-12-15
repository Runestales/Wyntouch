package fr.kazotaruu.wyntouch;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Boutons d'un conteneur Interface (texte : une ligne par bouton, voir {@link ContainerSkin#readControls}). */
public record ControlsPayload(String text) implements CustomPacketPayload {

    public static final Type<ControlsPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("wyntouch", "controls"));
    public static final StreamCodec<ByteBuf, ControlsPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, ControlsPayload::text, ControlsPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
