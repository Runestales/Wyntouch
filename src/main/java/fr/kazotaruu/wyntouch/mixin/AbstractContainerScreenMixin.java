package fr.kazotaruu.wyntouch.mixin;

import fr.kazotaruu.wyntouch.ContainerSkin;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Masque les textes d'origine (titre, « Inventaire ») d'un conteneur Interface : le fond dessine les siens. */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin extends Screen implements fr.kazotaruu.wyntouch.SkinFlag {

    @org.spongepowered.asm.mixin.Unique
    private String wyntouch$raw;

    @Override
    public String wyntouch$raw() {
        return wyntouch$raw;
    }

    protected AbstractContainerScreenMixin(net.minecraft.network.chat.Component title) {
        super(title);
    }

    @org.spongepowered.asm.mixin.Mutable
    @org.spongepowered.asm.mixin.Final
    @org.spongepowered.asm.mixin.Shadow
    protected int imageWidth;

    @org.spongepowered.asm.mixin.Mutable
    @org.spongepowered.asm.mixin.Final
    @org.spongepowered.asm.mixin.Shadow
    protected int imageHeight;

    @org.spongepowered.asm.mixin.Shadow
    protected net.minecraft.world.inventory.AbstractContainerMenu menu;

    @org.spongepowered.asm.mixin.Shadow
    protected int leftPos;

    @org.spongepowered.asm.mixin.Shadow
    protected int topPos;

    @org.spongepowered.asm.mixin.Unique
    private int wyntouch$layout;

    /** Conteneur Interface : ecran agrandi, fenetre de la taille du dialogue, cases replacees (avant leur creation). */
    @Inject(method = "init", at = @At("HEAD"))
    private void wyntouch$layout(CallbackInfo info) {
        if (!ContainerSkin.supports(this)) {
            return;
        }
        // init est rappele au redimensionnement : on garde l'habillage deja trouve (l'annonce ne sert qu'une fois).
        if (wyntouch$raw == null) {
            wyntouch$raw = ContainerSkin.resolve(this.title);
        }
        if (wyntouch$raw != null) {
            double factor = fr.kazotaruu.wyntouch.ScreenZoom.start(this, ContainerSkin.WIDTH, ContainerSkin.HEIGHT);
            net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getInstance();
            this.width = (int) Math.round(minecraft.getWindow().getGuiScaledWidth() / factor);
            this.height = (int) Math.round(minecraft.getWindow().getGuiScaledHeight() / factor);
            this.imageWidth = ContainerSkin.WIDTH;
            this.imageHeight = ContainerSkin.HEIGHT;
            wyntouch$layout = ContainerSkin.relocate(this.menu);
        }
    }

    @Inject(method = "removed", at = @At("HEAD"))
    private void wyntouch$removed(CallbackInfo info) {
        fr.kazotaruu.wyntouch.ScreenZoom.stop(this);
    }

    /** Une boite de Shulker ouverte ou fermee change la place des cases. */
    @Inject(method = "tick", at = @At("TAIL"))
    private void wyntouch$tick(CallbackInfo info) {
        if (wyntouch$raw != null && ContainerSkin.layout(this.menu) != wyntouch$layout) {
            this.rebuildWidgets();
        }
    }

    @Inject(method = "extractLabels", at = @At("HEAD"), cancellable = true)
    private void wyntouch$labels(GuiGraphicsExtractor graphics, CallbackInfo info) {
        if (wyntouch$raw != null) {
            info.cancel();
        }
    }

    /** Apres les cases, avant l'objet porte : voile de l'onglet « Assortis » et infobulles des boutons. */
    @Inject(method = "extractCarriedItem", at = @At("HEAD"))
    private void wyntouch$overlay(GuiGraphicsExtractor graphics, CallbackInfo info) {
        if (wyntouch$raw != null) {
            ContainerSkin.drawOverlay(graphics, wyntouch$raw, this.menu, this.leftPos, this.topPos);
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void wyntouch$click(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick,
                                org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> info) {
        if (wyntouch$raw != null && event.isLeftMouse()
                && ContainerSkin.click((Screen) this, wyntouch$raw, this.menu, event.x() - this.leftPos, event.y() - this.topPos)) {
            info.setReturnValue(true);
        }
    }
}
