package fr.kazotaruu.wyntouch;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Stats du profil du joueur (niveau, vie, attaque, defense, agilite, vitesse) envoyees par le serveur avec les quetes
 * (lignes {@code stat TAB nom TAB valeur}, voir {@link QuestBoard#read}). Deplacable et masquable avec {@code /modmenueditor}.
 */
final class StatsModule implements HudModule {

    record Row(String label, String value) {
    }

    private static final List<Row> EXAMPLE = List.of(new Row("Niveau", "50"), new Row("Vie", "1080 / 1080"),
            new Row("Attaque", "109"), new Row("Défense", "216"), new Row("Agilité", "5 %"), new Row("Vitesse", "100 %"));
    private static final int ROW = 10;
    private static final int WIDTH = 104;

    private static volatile List<Row> rows = List.of();

    static void set(List<Row> value) {
        rows = List.copyOf(value);
    }

    static void clear() {
        rows = List.of();
    }

    @Override
    public String id() {
        return "stats";
    }

    @Override
    public String label() {
        return "Stats du profil";
    }

    @Override
    public boolean active() {
        return !rows.isEmpty();
    }

    @Override
    public int width(boolean preview) {
        return WIDTH;
    }

    @Override
    public int height(boolean preview) {
        return 13 + 4 + shown(preview).size() * ROW + 2;
    }

    @Override
    public void draw(GuiGraphicsExtractor g, int x, int y, boolean preview) {
        Font font = Minecraft.getInstance().font;
        List<Row> list = shown(preview);
        int h = height(preview);
        Panel.window(g, x, y, WIDTH, h);
        g.fill(x + 1, y + 1, x + WIDTH - 1, y + 13, Panel.HEADER);
        g.fill(x + 1, y + 1, x + WIDTH - 1, y + 2, Panel.HEADER_HI);
        g.fill(x + 1, y + 12, x + WIDTH - 1, y + 13, Panel.OUTLINE);
        g.text(font, "STATS", x + 6, y + 3, Panel.GOLD, false);
        int cy = y + 13 + 4;
        for (Row row : list) {
            g.text(font, row.label(), x + 6, cy, Panel.MUTED, false);
            g.text(font, row.value(), x + WIDTH - 6 - font.width(row.value()), cy, Panel.WHITE, false);
            cy += ROW;
        }
    }

    private static List<Row> shown(boolean preview) {
        List<Row> current = rows;
        return current.isEmpty() && preview ? EXAMPLE : current;
    }
}
