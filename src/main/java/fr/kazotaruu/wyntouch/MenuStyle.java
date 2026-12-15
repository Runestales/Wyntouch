package fr.kazotaruu.wyntouch;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;

/** Habillage du menu des profils, dans les tons or et amethyste du logo. */
final class MenuStyle {
    static final Identifier LOGO = Identifier.fromNamespaceAndPath("wyntouch", "textures/menu/runestales.png");
    private static final int INK = 0xFF190921;
    private static final int GOLD = 0xFFFFD443;
    private static final int WHITE = 0xFFFFF6FF;
    private static final int LILAC = 0xFFE6C9FF;

    // Pictogrammes en pixels, de haut en bas.
    enum Action {
        SOLO("Solo", 0x038, 0x07C, 0x0FE, 0x1FF, 0x0BA, 0x0FE, 0x0EE, 0x0EE, 0x0EE),
        MULTI("Multijoueur", 0x07C, 0x0AA, 0x129, 0x129, 0x1FF, 0x129, 0x129, 0x0AA, 0x07C),
        PLAY("JOUER", 0x100, 0x1C0, 0x1F0, 0x1FC, 0x1FF, 0x1FC, 0x1F0, 0x1C0, 0x100),
        OPTIONS("Options", 0x038, 0x0FE, 0x0C6, 0x183, 0x193, 0x183, 0x0C6, 0x0FE, 0x038),
        QUIT("Quitter", 0x010, 0x092, 0x111, 0x111, 0x111, 0x101, 0x082, 0x044, 0x038),
        VANILLA("Menu vanilla");

        final String label;
        final int[] icon;

        Action(String label, int... icon) {
            this.label = label;
            this.icon = icon;
        }
    }

    private MenuStyle() {
    }

    static void header(GuiGraphicsExtractor g, Font font, MenuLayout layout, String username) {
        var logo = layout.logo();
        // La texture originale est transparente. Ne pas compter les marges dans la hauteur du titre.
        g.blit(GuiPipeline.TEXTURED, LOGO, logo.x(), logo.y(), 0, 108,
                logo.width(), logo.height(), 2172, 500, 2172, 724);
        int y = logo.y() + logo.height() + 5;
        String game = "OneBlock ";
        String version = "26.4";
        String discord = "discord.gg/runestales";
        int x = (layout.width() - font.width(game) - font.width(version) - 16 - font.width(discord)) / 2;
        g.text(font, game, x, y, WHITE, true);
        x += font.width(game);
        g.text(font, version, x, y, GOLD, true);
        x += font.width(version);
        diamond(g, x + 7, y + 3, 0xFFF178FF);
        g.text(font, discord, x + 16, y, LILAC, true);
        int nameWidth = Math.min(78, font.width(username));
        centered(g, font, username, 8 + nameWidth / 2, 12, 78, 1, WHITE, true);
    }

    static void plate(GuiGraphicsExtractor g, Font font, Hud.Area a, int slot, String detail,
                      boolean chosen, boolean over, boolean locked) {
        int cx = a.x() + a.width() / 2;
        int accent = chosen ? GOLD : over ? 0xFFF884FF : 0xFF925AC0;
        cut(g, a.x(), a.y(), a.width(), a.height(), INK, INK);
        cut(g, a.x() + 1, a.y() + 1, a.width() - 2, a.height() - 2, accent, chosen ? 0xFFC57311 : 0xFF563175);
        cut(g, a.x() + 2, a.y() + 2, a.width() - 4, a.height() - 4,
                over ? 0xFF622C78 : 0xFF382047, 0xFF1E102E);
        int y = a.y() + (detail.isEmpty() ? 10 : 5);
        centered(g, font, "Profil " + slot, cx, y, a.width() - 8, 1, chosen ? GOLD : WHITE, true);
        if (chosen) {
            diamond(g, cx - 28, y + 3, GOLD);
            diamond(g, cx + 28, y + 3, GOLD);
        }
        if (!detail.isEmpty()) {
            centered(g, font, detail, cx, a.y() + 16, a.width() - 10, 1, locked ? 0xFFFF94BA : LILAC, false);
        }
    }

    static void button(GuiGraphicsExtractor g, Font font, MenuLayout layout, Action action, boolean over) {
        Hud.Area a = layout.button(action);
        boolean play = action == Action.PLAY;
        boolean vanilla = action == Action.VANILLA;
        int x = a.x(), y = a.y() - (over ? 1 : 0), w = a.width(), h = a.height();
        int depth = vanilla ? 1 : play ? 4 : 3;
        int rim = play ? 0xFFFFED84 : over ? 0xFFFFA0FF : 0xFFCA78EF;
        int base = play ? 0xFFB04605 : 0xFF420C60;
        int top = play ? over ? 0xFFFFF078 : 0xFFFFE34D : over ? 0xFFAD46CC : 0xFF6D3192;
        int bottom = play ? over ? 0xFFFFC42B : 0xFFFFA817 : over ? 0xFF762998 : 0xFF361454;
        if (vanilla && !over) {
            rim = 0xFF965DB6;
            top = 0xFF412252;
            bottom = 0xFF241135;
        }
        cut(g, x, y + 2, w, h, 0x700C0317, 0x700C0317);
        cut(g, x, y, w, h, INK, INK);
        cut(g, x + 1, y + 1, w - 2, h - 2, rim, base);
        cut(g, x + 2, y + 2, w - 4, h - depth - 3, top, bottom);
        g.fill(x + 4, y + 2, x + w - 4, y + 3, play ? 0xCBFFFFC5 : 0x68FFD8FF);
        if (!vanilla) {
            g.fill(x + 4, y + h - depth - 2, x + w - 4, y + h - depth - 1, play ? 0xA0FFDF40 : 0x65DA6AF9);
        }

        int color = play ? 0xFF45142A : WHITE;
        boolean icon = play || !vanilla && layout.width() >= 460;
        int size = play ? 14 : 9;
        int gap = play ? 6 : 4;
        int room = w - 8 - (icon ? size + gap : 0);
        float scale = Math.min(play ? 1.5f : 1f, (float) room / font.width(action.label));
        int cy = y + (h - depth + 1) / 2;
        int cx = x + w / 2;
        if (icon) {
            int start = cx - Math.round((font.width(action.label) * scale + size + gap) / 2);
            icon(g, action.icon, start, cy - size / 2, size, play ? color : over ? WHITE : LILAC);
            cx += (size + gap) / 2;
        }
        centered(g, font, action.label, cx, cy - 4, room, scale, color, !play);
    }

    private static void centered(GuiGraphicsExtractor g, Font font, String text, int cx, int y, int width,
                                 float scale, int color, boolean shadow) {
        int length = font.width(text);
        if (length == 0) {
            return;
        }
        scale = Math.min(scale, width / (float) length);
        g.pose().pushMatrix();
        g.pose().translate(Math.round(cx - length * scale / 2), Math.round(y + 4 - 4 * scale));
        g.pose().scale(scale, scale);
        g.text(font, text, 0, 0, color, shadow);
        g.pose().popMatrix();
    }

    /** Biseau a coins coupes de deux pixels. */
    private static void cut(GuiGraphicsExtractor g, int x, int y, int w, int h, int top, int bottom) {
        g.fillGradient(x + 2, y, x + w - 2, y + h, top, bottom);
        g.fillGradient(x + 1, y + 1, x + 2, y + h - 1, top, bottom);
        g.fillGradient(x + w - 2, y + 1, x + w - 1, y + h - 1, top, bottom);
        g.fillGradient(x, y + 2, x + 1, y + h - 2, top, bottom);
        g.fillGradient(x + w - 1, y + 2, x + w, y + h - 2, top, bottom);
    }

    private static void diamond(GuiGraphicsExtractor g, int x, int y, int color) {
        g.fill(x, y - 2, x + 1, y + 3, color);
        g.fill(x - 1, y - 1, x + 2, y + 2, color);
        g.fill(x - 2, y, x + 3, y + 1, color);
        g.fill(x, y - 1, x + 1, y, WHITE);
    }

    private static void icon(GuiGraphicsExtractor g, int[] rows, int x, int y, int size, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(size / 9f, size / 9f);
        for (int row = 0; row < rows.length; row++) {
            int bits = rows[row];
            while (bits != 0) {
                int start = Integer.numberOfTrailingZeros(bits);
                int end = start + Integer.numberOfTrailingZeros(~(bits >> start));
                g.fill(9 - end, row, 9 - start, row + 1, color);
                bits &= -1 << end;
            }
        }
        g.pose().popMatrix();
    }
}
