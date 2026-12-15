package fr.kazotaruu.wyntouch.mixin;

import fr.kazotaruu.wyntouch.WynTouch;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ServerboundCustomClickActionPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Clic dans un dialogue : l'etat de Shift / Ctrl part au serveur juste avant, dans la meme connexion (donc lu avant le
 * clic). Sans cela, l'etat n'etait envoye qu'a la fin du tick : un appui suivi d'un clic immediat pouvait arriver apres.
 */
@Mixin(ClientCommonPacketListenerImpl.class)
public abstract class ClientPacketMixin {

    @Inject(method = "send", at = @At("HEAD"))
    private void wyntouch$keysBeforeClick(Packet<?> packet, CallbackInfo info) {
        if (packet instanceof ServerboundCustomClickActionPacket) {
            WynTouch.flushKeys();
        }
    }
}
