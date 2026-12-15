package fr.kazotaruu.wyntouch;

/** Interface ajoutee aux cases de conteneur par le mixin : deplace la case (affichage et clic seulement). */
public interface SlotAccessApi {

    void wyntouch$set(int x, int y);

    /** {@code true} : l'objet de la case n'est pas dessine. */
    void wyntouch$blank(boolean blank);

    boolean wyntouch$blank();
}
