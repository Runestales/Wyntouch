package fr.kazotaruu.wyntouch;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Un module affiche a l'ecran et deplacable avec l'editeur ({@code /modmenueditor}). */
public interface HudModule {

    /** @return identifiant garde dans {@code config/wyntouch.json} */
    String id();

    /** @return nom montre dans l'editeur */
    String label();

    /** @return {@code true} s'il y a quelque chose a montrer en jeu */
    boolean active();

    /** @return taille de dessin */
    default double scale() {
        return 1.0;
    }

    /** @return largeur avant mise a l'echelle */
    int width(boolean preview);

    /** @return hauteur avant mise a l'echelle */
    int height(boolean preview);

    /** Dessine le module ; {@code preview} : exemple montre par l'editeur quand il n'y a rien a afficher. */
    void draw(GuiGraphicsExtractor g, int x, int y, boolean preview);
}
