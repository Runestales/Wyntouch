package fr.kazotaruu.wyntouch;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Lecteur Spotify : morceau en cours et trois boutons (precedent, lecture / pause, suivant). Les boutons se cliquent quand
 * le chat est ouvert ; les fleches du clavier font la meme chose en jeu.
 */
final class SpotifyModule implements HudModule {

    private static final int WIDTH = 140;
    private static final int HEIGHT = 46;
    private static final int BUTTON_W = 26;
    private static final int BUTTON_H = 14;
    private static final int[] COMMANDS = {Spotify.PREVIOUS, Spotify.PLAY_PAUSE, Spotify.NEXT};

    @Override
    public String id() {
        return "spotify";
    }

    @Override
    public String label() {
        return "Spotify";
    }

    @Override
    public boolean active() {
        return Spotify.state().open();
    }

    @Override
    public int width(boolean preview) {
        return WIDTH;
    }

    @Override
    public int height(boolean preview) {
        return HEIGHT;
    }

    @Override
    public void draw(GuiGraphicsExtractor g, int x, int y, boolean preview) {
        Spotify.State state = Spotify.state();
        Font font = Minecraft.getInstance().font;
        Panel.window(g, x, y, WIDTH, HEIGHT);
        g.text(font, "SPOTIFY", x + 6, y + 5, Panel.GREEN, false);
        if (state.open() && !state.playing()) {
            g.text(font, "En pause", x + WIDTH - 6 - font.width("En pause"), y + 5, Panel.MUTED, false);
        }
        String track = !state.track().isEmpty() ? state.track() : state.open() ? "Aucun morceau" : "Spotify fermé";
        g.text(font, fit(font, track, WIDTH - 12), x + 6, y + 16, state.playing() ? Panel.WHITE : Panel.TEXT, false);
        for (int i = 0; i < 3; i++) {
            int bx = buttonX(x, i);
            int by = y + HEIGHT - BUTTON_H - 4;
            Panel.fill(g, bx, by, bx + BUTTON_W, by + BUTTON_H, Panel.OUTLINE);
            Panel.fill(g, bx + 1, by + 1, bx + BUTTON_W - 1, by + BUTTON_H - 1, Panel.HEADER);
            Panel.fill(g, bx + 1, by + 1, bx + BUTTON_W - 1, by + 2, Panel.HEADER_HI);
            int cx = bx + BUTTON_W / 2;
            int cy = by + BUTTON_H / 2;
            if (i == 0) {
                bar(g, cx - 5, cy);
                triangle(g, cx - 2, cy, false);
            } else if (i == 2) {
                triangle(g, cx - 3, cy, true);
                bar(g, cx + 3, cy);
            } else if (state.playing()) {
                Panel.fill(g, cx - 3, cy - 4, cx - 1, cy + 4, Panel.WHITE);
                Panel.fill(g, cx + 1, cy - 4, cx + 3, cy + 4, Panel.WHITE);
            } else {
                triangle(g, cx - 2, cy, true);
            }
        }
    }

    /** Clic (pixels d'interface) sur un bouton du lecteur place en {@code area} : la commande est envoyee. */
    static boolean click(Hud.Area area, double mouseX, double mouseY) {
        for (int i = 0; i < 3; i++) {
            int bx = buttonX(area.x(), i);
            int by = area.y() + HEIGHT - BUTTON_H - 4;
            if (mouseX >= bx && mouseX < bx + BUTTON_W && mouseY >= by && mouseY < by + BUTTON_H) {
                Spotify.send(COMMANDS[i]);
                return true;
            }
        }
        return false;
    }

    private static int buttonX(int x, int index) {
        return x + (WIDTH - 3 * BUTTON_W - 2 * 6) / 2 + index * (BUTTON_W + 6);
    }

    private static void bar(GuiGraphicsExtractor g, int x, int cy) {
        Panel.fill(g, x, cy - 4, x + 2, cy + 4, Panel.WHITE);
    }

    /** Triangle plein de 5 pixels de large, pointe a droite ({@code right}) ou a gauche. */
    private static void triangle(GuiGraphicsExtractor g, int x, int cy, boolean right) {
        for (int i = 0; i < 5; i++) {
            int half = right ? 4 - i : i;
            Panel.fill(g, x + i, cy - half, x + i + 1, cy + Math.max(1, half), Panel.WHITE);
        }
    }

    private static String fit(Font font, String text, int width) {
        if (font.width(text) <= width) {
            return text;
        }
        return font.plainSubstrByWidth(text, width - font.width("...")) + "...";
    }
}
