package fr.kazotaruu.wyntouch.mixin;

import fr.kazotaruu.wyntouch.WynTouch;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Touche d'inventaire : la commande du serveur a la place de l'inventaire vanilla (avant la boucle du jeu). */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {

    /**
     * Clic molette sur un bloc hors de portee : demande au serveur d'ouvrir son interface a distance. Un bloc a portee
     * garde le comportement du jeu (prendre le bloc).
     */
    @Inject(method = "pickBlockOrEntity", at = @At("HEAD"), cancellable = true)
    private void wyntouch$remote(CallbackInfo info) {
        Minecraft minecraft = (Minecraft) (Object) this;
        double range = WynTouch.remoteRange();
        if (range <= 0 || minecraft.player == null || minecraft.getConnection() == null
                || !net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(fr.kazotaruu.wyntouch.RemotePayload.TYPE)) {
            return;
        }
        // Un bloc a portee : comportement du jeu (prendre le bloc). Sinon on demande au serveur ce qui est vise (bloc,
        // meuble ou machine, jusqu'a la portee annoncee) : lui seul sait les ouvrir.
        net.minecraft.world.phys.HitResult near = minecraft.player.pick(minecraft.player.blockInteractionRange(), 1.0f, false);
        if (near.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK || minecraft.crosshairPickEntity != null) {
            return;
        }
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new fr.kazotaruu.wyntouch.RemotePayload(0, 0, 0, -1));
        info.cancel();
    }

    @Inject(method = "handleKeybinds", at = @At("HEAD"))
    private void wyntouch$inventoryKey(CallbackInfo info) {
        Minecraft minecraft = (Minecraft) (Object) this;
        String command = WynTouch.command();
        if (command == null || minecraft.player == null || minecraft.gameMode == null || minecraft.getConnection() == null) {
            return;
        }
        // Monture avec inventaire, creatif, ou accroupi : comportement vanilla.
        if (minecraft.gameMode.isServerControlledInventory() || minecraft.player.hasInfiniteMaterials()
                || minecraft.player.isShiftKeyDown()) {
            return;
        }
        while (minecraft.options.keyInventory.consumeClick()) {
            minecraft.getConnection().sendCommand(command);
        }
    }
}
