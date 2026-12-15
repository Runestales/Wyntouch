package fr.kazotaruu.wyntouch;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Fenetre et couleurs communes des modules (celles des interfaces Atelier). */
final class Panel {

    static final int OUTLINE = 0xFF111113;
    static final int BORDER = 0xFF4E4E54;
    static final int WINDOW = 0xF02D2D30;
    static final int HEADER = 0xFF38383C;
    static final int HEADER_HI = 0xFF46464B;
    static final int CELL_LO = 0xFF1F1F22;
    static final int WHITE = 0xFFF3ECF5;
    static final int MUTED = 0xFF8A8A94;
    static final int DIM = 0xFF6E6272;
    static final int GOLD = 0xFFFCC829;
    static final int GREEN = 0xFF4BEA52;
    static final int RED = 0xFFFF4D6A;
    static final int TEXT = 0xFFB5A9BC;

    private Panel() {
    }

    /** Fond : la couleur avec son alpha multiplie par l'opacite reglee ({@code questOpacity}). */
    static void fill(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int color) {
        int alpha = (int) Math.round(((color >>> 24) & 0xFF) * WynConfig.questOpacity());
        g.fill(x1, y1, x2, y2, (alpha << 24) | (color & 0xFFFFFF));
    }

    static void window(GuiGraphicsExtractor g, int x, int y, int width, int height) {
        fill(g, x, y, x + width, y + height, OUTLINE);
        fill(g, x + 1, y + 1, x + width - 1, y + height - 1, BORDER);
        fill(g, x + 2, y + 2, x + width - 2, y + height - 2, WINDOW);
    }
}
