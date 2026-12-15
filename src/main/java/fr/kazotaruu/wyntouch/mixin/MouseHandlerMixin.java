package fr.kazotaruu.wyntouch.mixin;

import com.mojang.blaze3d.platform.Window;
import fr.kazotaruu.wyntouch.ScreenZoom;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Souris en coordonnees de maquette tant qu'un conteneur agrandi est ouvert. */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {

    @Inject(method = "getScaledXPos(Lcom/mojang/blaze3d/platform/Window;D)D", at = @At("RETURN"), cancellable = true)
    private static void wyntouch$x(Window window, double x, CallbackInfoReturnable<Double> info) {
        if (ScreenZoom.factor() != 1) {
            info.setReturnValue(info.getReturnValueD() / ScreenZoom.factor());
        }
    }

    @Inject(method = "getScaledYPos(Lcom/mojang/blaze3d/platform/Window;D)D", at = @At("RETURN"), cancellable = true)
    private static void wyntouch$y(Window window, double y, CallbackInfoReturnable<Double> info) {
        if (ScreenZoom.factor() != 1) {
            info.setReturnValue(info.getReturnValueD() / ScreenZoom.factor());
        }
    }
}
