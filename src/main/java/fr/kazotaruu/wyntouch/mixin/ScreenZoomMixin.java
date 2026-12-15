package fr.kazotaruu.wyntouch.mixin;

import fr.kazotaruu.wyntouch.ScreenZoom;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Agrandit tout le dessin d'un conteneur habille (fond, cases, objet porte, infobulles). */
@Mixin(Screen.class)
public abstract class ScreenZoomMixin {

    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("HEAD"))
    private void wyntouch$push(GuiGraphicsExtractor graphics, CallbackInfo info) {
        if (ScreenZoom.owns((Screen) (Object) this)) {
            float f = (float) ScreenZoom.factor();
            graphics.pose().pushMatrix();
            graphics.pose().scale(f, f);
            ScreenZoom.drawing(true);
        }
    }

    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("RETURN"))
    private void wyntouch$pop(GuiGraphicsExtractor graphics, CallbackInfo info) {
        if (ScreenZoom.owns((Screen) (Object) this) && ScreenZoom.isDrawing()) {
            graphics.pose().popMatrix();
            ScreenZoom.drawing(false);
        }
    }
}
