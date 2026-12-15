package fr.kazotaruu.wyntouch.mixin;

import fr.kazotaruu.wyntouch.ScreenZoom;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Taille de l'ecran vue par les infobulles pendant le dessin agrandi : elles restent dans la fenetre. */
@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiExtractorMixin {

    @Inject(method = "guiWidth", at = @At("RETURN"), cancellable = true)
    private void wyntouch$width(CallbackInfoReturnable<Integer> info) {
        if (ScreenZoom.isDrawing()) {
            info.setReturnValue((int) Math.round(info.getReturnValueI() / ScreenZoom.factor()));
        }
    }

    @Inject(method = "guiHeight", at = @At("RETURN"), cancellable = true)
    private void wyntouch$height(CallbackInfoReturnable<Integer> info) {
        if (ScreenZoom.isDrawing()) {
            info.setReturnValue((int) Math.round(info.getReturnValueI() / ScreenZoom.factor()));
        }
    }
}
