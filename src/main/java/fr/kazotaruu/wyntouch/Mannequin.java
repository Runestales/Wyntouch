package fr.kazotaruu.wyntouch;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.FocusableTextWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.dialog.DialogScreen;
import net.minecraft.client.gui.screens.social.EntityPortraitWidget;

/**
 * Mannequin : le joueur lui-meme (peau, armure vanilla / Nexo / MythicArmor : le jeu dessine ce qu'il porte), rendu par le
 * jeu par-dessus l'ecran Atelier ouvert, dans la zone que le serveur reserve au milieu du panneau d'armure. La tete suit la
 * souris, comme dans l'inventaire du jeu. Les dimensions de la zone sont celles de l'ecran Atelier (maquette de 444 px de large).
 */
public final class Mannequin {

    /** Zone du mannequin dans la maquette de l'ecran Atelier : x, y, largeur, hauteur (px de maquette). */
    private static final int X = 252;
    private static final int Y = 44;
    private static final int W = 120;
    private static final int H = 129;
    private static final int DESIGN_WIDTH = 444;
    /** Marge du corps du dialogue : largeur de l'image + 16 ; le texte commence 8 px apres le bord et 4 px sous le haut. */
    private static final int BODY_MARGIN = 16;

    private static volatile boolean shown;

    private Mannequin() {
    }

    /** @param on le serveur veut le mannequin sur l'ecran Atelier actuellement ouvert */
    public static void set(boolean on) {
        shown = on;
    }

    /** Branche le dessin sur chaque dialogue ouvert. */
    static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof DialogScreen<?>) {
                ScreenEvents.afterExtract(screen).register((s, graphics) -> draw(s, graphics));
            }
        });
    }

    private static void draw(Screen screen, GuiGraphicsExtractor graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!shown || WynTouch.command() == null || minecraft.player == null) {
            return;
        }
        FocusableTextWidget body = null;
        for (Object child : screen.children()) {
            if (child instanceof FocusableTextWidget widget && widget.getWidth() > 300) {
                body = widget;
                break;
            }
        }
        if (body == null) {
            return;
        }
        double scale = (body.getWidth() - BODY_MARGIN) / (double) DESIGN_WIDTH;
        double ox = body.getX() + BODY_MARGIN / 2.0;
        double oy = body.getY() + 4;
        int x1 = (int) Math.round(ox + X * scale);
        int y1 = (int) Math.round(oy + Y * scale);
        int x2 = (int) Math.round(ox + (X + W) * scale);
        int y2 = (int) Math.round(oy + (Y + H) * scale);
        // Meme proportion que l'inventaire du jeu (echelle 30 pour une zone de 70 px de haut).
        float size = (float) ((y2 - y1) * 0.43);
        EntityPortraitWidget.extractEntityInInventoryFollowsMouse(graphics, x1, y1, x2, y2, size, 0.0625f, minecraft.player);
    }
}
