package fr.kazotaruu.wyntouch.mixin;

import fr.kazotaruu.wyntouch.SlotAccessApi;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Ne dessine pas l'objet de remplissage d'un emplacement d'armure vide (la case reste cliquable). */
@Mixin(SlotWidget.class)
public abstract class SlotWidgetMixin {

    @Shadow
    @Final
    private Slot slot;

    @Inject(method = "extractWidgetRenderState", at = @At("HEAD"), cancellable = true)
    private void wyntouch$blank(GuiGraphicsExtractor graphics, CallbackInfo info) {
        if (((SlotAccessApi) (Object) slot).wyntouch$blank()) {
            info.cancel();
        }
    }
}
