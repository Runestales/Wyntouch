package fr.kazotaruu.wyntouch;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Agrandissement d'un conteneur habille : les ecrans Atelier (sans mod) sont dessines a 200 %. L'ecran travaille en
 * coordonnees « maquette » (largeur et hauteur divisees par le facteur) ; le dessin est multiplie par le facteur et la
 * position de la souris divisee : cases, survols, objet porte et infobulles restent exacts.
 */
public final class ScreenZoom {

    private static final double TARGET = 2.0;

    private static Screen owner;
    private static double factor = 1;
    private static boolean drawing;

    private ScreenZoom() {
    }

    /** @return facteur pour cette fenetre : 2 comme les dialogues, moins si l'ecran du jeu est trop petit */
    public static double start(Screen screen, int width, int height) {
        var window = Minecraft.getInstance().getWindow();
        owner = screen;
        factor = Math.min(TARGET, Math.min((window.getGuiScaledWidth() - 4) / (double) width,
                (window.getGuiScaledHeight() - 4) / (double) height));
        return factor;
    }

    public static void stop(Screen screen) {
        if (owner == screen) {
            owner = null;
            factor = 1;
            drawing = false;
        }
    }

    /** @return facteur en cours (1 : aucun conteneur habille ouvert) */
    public static double factor() {
        return factor;
    }

    public static boolean owns(Screen screen) {
        return owner == screen;
    }

    public static void drawing(boolean on) {
        drawing = on;
    }

    /** @return {@code true} pendant le dessin de l'ecran agrandi */
    public static boolean isDrawing() {
        return drawing;
    }
}
