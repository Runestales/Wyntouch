package fr.kazotaruu.wyntouch.mixin;

import fr.kazotaruu.wyntouch.ContainerSkin;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fond d'un conteneur Interface (coffre de 6 lignes ouvert par le serveur) aux couleurs des interfaces. */
@Mixin({ContainerScreen.class, net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen.class,
        net.minecraft.client.gui.screens.inventory.HopperScreen.class, net.minecraft.client.gui.screens.inventory.DispenserScreen.class})
public abstract class ContainerScreenMixin extends AbstractContainerScreen<net.minecraft.world.inventory.AbstractContainerMenu> {

    protected ContainerScreenMixin(net.minecraft.world.inventory.AbstractContainerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void wyntouch$background(GuiGraphicsExtractor graphics, CallbackInfo info) {
        String raw = ((fr.kazotaruu.wyntouch.SkinFlag) (Object) this).wyntouch$raw();
        if (raw == null) {
            return;
        }
        super.extractBackground(graphics);
        ContainerSkin.drawBackground(graphics, raw, this.menu, this.leftPos, this.topPos);
        info.cancel();
    }
}
