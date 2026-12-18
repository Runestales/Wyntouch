package fr.kazotaruu.wyntouch;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Tableaux des quetes (principales, secondaires, journalieres), aux couleurs des interfaces Atelier : etapes faites,
 * etapes en cours avec leur progression, et etapes a venir. Les donnees viennent du serveur ({@link QuestsPayload}) ;
 * une touche reglable les affiche ou les masque ; leur place se regle avec {@code /modmenueditor}, le reste (opacite,
 * taille, largeur, details) dans {@code config/wyntouch.json}.
 */
public final class QuestBoard implements HudModule {

    private static final int OUTLINE = Panel.OUTLINE;
    private static final int BORDER = Panel.BORDER;
    private static final int WINDOW = Panel.WINDOW;
    private static final int HEADER = Panel.HEADER;
    private static final int HEADER_HI = Panel.HEADER_HI;
    private static final int CELL_LO = Panel.CELL_LO;
    private static final int WHITE = Panel.WHITE;
    private static final int MUTED = Panel.MUTED;
    private static final int DIM = Panel.DIM;
    private static final int GOLD = Panel.GOLD;
    private static final int GREEN = Panel.GREEN;
    private static final int TEXT = Panel.TEXT;

    /** Une etape : etat ({@code d} faite, {@code a} en cours, {@code u} a venir), progression, objectif, nom et description. */
    private record Step(char state, long amount, long goal, String name, String description) {
    }

    private record Seg(String text, int color) {
    }

    /** Contenu d'un tableau envoye par le serveur. */
    private record Board(String title, List<Step> steps, int more) {
    }

    private static final Board EMPTY = new Board("", List.of(), 0);
    private static final QuestBoard MAIN = new QuestBoard("principal", "Quêtes principales");
    private static final QuestBoard SIDE = new QuestBoard("secondaire", "Quêtes secondaires");
    private static final QuestBoard DAILY = new QuestBoard("journalier", "Quêtes journalières");
    private static final QuestBoard JOBS = new QuestBoard("metiers", "Quêtes de métiers");

    private final String id;
    private final String label;
    private volatile Board board = EMPTY;

    private QuestBoard(String id, String label) {
        this.id = id;
        this.label = label;
    }

    /** Ajoute les trois tableaux aux modules de l'ecran. */
    public static void register() {
        Hud.add(MAIN);
        Hud.add(SIDE);
        Hud.add(DAILY);
        Hud.add(JOBS);
    }

    /** Oublie les quetes (deconnexion). */
    public static void clear() {
        MAIN.board = EMPTY;
        SIDE.board = EMPTY;
        DAILY.board = EMPTY;
        JOBS.board = EMPTY;
    }

    /**
     * Lit le texte envoye par le serveur : titre du tableau principal, puis une ligne
     * {@code etat TAB progression TAB objectif TAB nom TAB description} par etape ; {@code board TAB id TAB titre} passe au
     * tableau suivant.
     */
    public static void read(String text) {
        String[] lines = (text == null ? "" : text).split("\n");
        QuestBoard target = MAIN;
        String title = lines.length > 0 ? lines[0] : "";
        List<Step> found = new ArrayList<>();
        int rest = 0;
        Board side = EMPTY;
        Board daily = EMPTY;
        Board jobs = EMPTY;
        List<StatsModule.Row> stats = new ArrayList<>();
        for (int i = 1; i <= lines.length; i++) {
            String[] part = i < lines.length ? lines[i].split("\t", -1) : null;
            if (part != null && part[0].equals("stat") && part.length > 2) {
                stats.add(new StatsModule.Row(part[1], part[2]));
                continue;
            }
            if (part == null || part[0].equals("board") && part.length > 2) {
                Board done = new Board(title, List.copyOf(found), rest);
                if (target == MAIN) {
                    MAIN.board = done;
                } else if (target == SIDE) {
                    side = done;
                } else if (target == DAILY) {
                    daily = done;
                } else if (target == JOBS) {
                    jobs = done;
                }
                if (part != null) {
                    target = part[1].equals("secondaire") ? SIDE : part[1].equals("journalier") ? DAILY : part[1].equals("metiers") ? JOBS : null;
                    title = part[2];
                    found = new ArrayList<>();
                    rest = 0;
                }
                continue;
            }
            try {
                if (part[0].equals("more") && part.length > 1) {
                    rest = Integer.parseInt(part[1].trim());
                } else if (part.length >= 5) {
                    found.add(new Step(part[0].charAt(0), Long.parseLong(part[1]), Long.parseLong(part[2]), part[3], part[4]));
                }
            } catch (RuntimeException ignored) {
                // ligne illisible : ignoree
            }
        }
        SIDE.board = side;
        DAILY.board = daily;
        JOBS.board = jobs;
        StatsModule.set(stats);
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public String label() {
        return label;
    }

    @Override
    public boolean active() {
        return WynConfig.questsVisible() && !board.steps().isEmpty();
    }

    @Override
    public double scale() {
        return WynConfig.questScale();
    }

    @Override
    public int width(boolean preview) {
        return WynConfig.questWidth();
    }

    @Override
    public int height(boolean preview) {
        return layout(null, shown(preview), Minecraft.getInstance().font, 0, 0, width(preview));
    }

    @Override
    public void draw(GuiGraphicsExtractor g, int x, int y, boolean preview) {
        layout(g, shown(preview), Minecraft.getInstance().font, x, y, width(preview));
    }

    /** Contenu a dessiner : celui du serveur, ou un exemple dans l'editeur quand le tableau est vide. */
    private Board shown(boolean preview) {
        Board current = board;
        if (!preview || !current.steps().isEmpty()) {
            return current;
        }
        return new Board(label.toUpperCase(java.util.Locale.FRANCE),
                List.of(new Step('a', 1, 3, "Exemple de quête", "Exemple de description")), 0);
    }

    /** Dessine (si {@code g} non nul) ou mesure le tableau ; renvoie sa hauteur. */
    private int layout(GuiGraphicsExtractor g, Board current, Font font, int x, int y, int width) {
        int inner = width - 12;
        // Journalieres : le nom dit deja tout, la description n'est montree qu'en « tout detaille ».
        int details = (this == DAILY || this == JOBS) && WynConfig.questDetails() < 2 ? 0 : WynConfig.questDetails();
        int top = y;
        // Fenetre : on mesure d'abord (hauteur), le fond est pose avant le contenu.
        int h;
        List<Runnable> draws = new ArrayList<>();
        int cy = y + 13 + 4;
        for (Step step : current.steps()) {
            int markX = x + 6;
            int textX = x + 6 + 10;
            int textW = inner - 10;
            int color = step.state() == 'a' ? WHITE : step.state() == 'd' ? MUTED : TEXT;
            boolean detailed = step.state() == 'a' && details >= 1 || details >= 2;
            // La description reprend souvent l'objectif du nom (« Tutoriel 6/8 : Achète... » puis « Achète... dans le
            // /shop ») : quand elle est montree, le nom s'arrete avant l'objectif.
            String heading = detailed ? heading(step.name(), step.description()) : step.name();
            List<List<Seg>> name = heading.isEmpty() ? List.of() : wrap(tokens(heading, color), textW, font);
            int rowTop = cy;
            final int ny = cy;
            for (int i = 0; i < name.size(); i++) {
                final int line = i;
                draws.add(() -> drawSegs(g, font, name.get(line), textX, ny + line * 10));
            }
            cy += name.size() * 10;
            if (detailed) {
                List<List<Seg>> text = wrap(tokens(step.description(), step.state() == 'a' ? TEXT : DIM), textW, font);
                final int dy = cy;
                for (int i = 0; i < text.size(); i++) {
                    final int line = i;
                    draws.add(() -> drawSegs(g, font, text.get(line), textX, dy + line * 10));
                }
                cy += text.size() * 10;
            }
            if (step.state() == 'a' && step.goal() > 1) {
                final int by = cy + 1;
                final Step running = step;
                draws.add(() -> bar(g, font, textX, by, textW, running.amount(), running.goal()));
                cy += 12;
            }
            final int mark = rowTop;
            final char state = step.state();
            draws.add(() -> marker(g, markX, mark + 1, state));
            cy += 4;
        }
        if (current.more() > 0) {
            final int my = cy;
            final String text = "+" + current.more() + (current.more() > 1 ? " autres étapes" : " autre étape");
            draws.add(() -> text(g, font, text, x + 6 + 10, my, DIM));
            cy += 12;
        }
        h = cy - top + 2;
        if (g == null) {
            return h;
        }
        fill(g, x - 1, top - 1, x + width + 1, top + h + 1, OUTLINE);
        fill(g, x, top, x + width, top + h, BORDER);
        fill(g, x + 1, top + 1, x + width - 1, top + h - 1, WINDOW);
        fill(g, x + 1, top + 1, x + width - 1, top + 13, HEADER);
        fill(g, x + 1, top + 1, x + width - 1, top + 2, HEADER_HI);
        fill(g, x + 1, top + 12, x + width - 1, top + 13, OUTLINE);
        text(g, font, font.plainSubstrByWidth(current.title(), inner), x + 6, top + 3, GOLD);
        draws.forEach(Runnable::run);
        return h;
    }

    /**
     * Nom a ecrire au-dessus de la description : entier, sauf si la description commence par son objectif (la partie
     * apres « : »), qui n'est alors pas repete ; vide si la description reprend tout le nom.
     */
    static String heading(String name, String description) {
        String full = plain(name);
        int colon = full.indexOf(" : ");
        String objective = (colon < 0 ? full : full.substring(colon + 3)).strip();
        if (objective.isEmpty() || !plain(description).strip().regionMatches(true, 0, objective, 0, objective.length())) {
            return name;
        }
        return colon < 0 ? "" : full.substring(0, colon).strip();
    }

    private static String plain(String text) {
        StringBuilder out = new StringBuilder();
        tokens(text, 0).forEach(seg -> out.append(seg.text()));
        return out.toString();
    }

    /** Petit carre : vert plein (fait), or plein (en cours), contour gris (a venir). */
    private static void marker(GuiGraphicsExtractor g, int x, int y, char state) {
        if (g == null) {
            return;
        }
        int color = state == 'd' ? GREEN : state == 'a' ? GOLD : BORDER;
        fill(g, x, y, x + 6, y + 6, OUTLINE);
        if (state == 'u') {
            fill(g, x + 1, y + 1, x + 5, y + 5, CELL_LO);
            fill(g, x + 1, y + 1, x + 5, y + 2, color);
            fill(g, x + 1, y + 4, x + 5, y + 5, color);
            fill(g, x + 1, y + 1, x + 2, y + 5, color);
            fill(g, x + 4, y + 1, x + 5, y + 5, color);
        } else {
            fill(g, x + 1, y + 1, x + 5, y + 5, color);
        }
    }

    private static void bar(GuiGraphicsExtractor g, Font font, int x, int y, int w, long amount, long goal) {
        if (g == null) {
            return;
        }
        String label = Math.min(amount, goal) + "/" + goal;
        int labelW = font.width(label);
        int barW = w - labelW - 4;
        fill(g, x, y, x + barW, y + 7, OUTLINE);
        fill(g, x + 1, y + 1, x + barW - 1, y + 6, CELL_LO);
        int filled = (int) Math.round((barW - 2) * Math.max(0, Math.min(1.0, goal <= 0 ? 0 : (double) amount / goal)));
        if (filled > 0) {
            fill(g, x + 1, y + 1, x + 1 + filled, y + 6, GOLD);
            fill(g, x + 1, y + 1, x + 1 + filled, y + 2, 0xFFFFE54E);
        }
        text(g, font, label, x + w - labelW, y, TEXT);
    }

    private static void drawSegs(GuiGraphicsExtractor g, Font font, List<Seg> segs, int x, int y) {
        if (g == null) {
            return;
        }
        int cx = x;
        for (Seg seg : segs) {
            text(g, font, seg.text(), cx, y, seg.color());
            cx += font.width(seg.text());
        }
    }

    private static void text(GuiGraphicsExtractor g, Font font, String text, int x, int y, int color) {
        if (g != null) {
            g.text(font, text, x, y, color, false);
        }
    }

    private static void fill(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int color) {
        Panel.fill(g, x1, y1, x2, y2, color);
    }

    /** Texte du serveur ({@code #RRGGBB} change la couleur, {@code &r} la remet, les autres {@code &x} sont ignores) -> morceaux colores. */
    private static List<Seg> tokens(String text, int base) {
        List<Seg> out = new ArrayList<>();
        StringBuilder run = new StringBuilder();
        int color = base;
        String s = text == null ? "" : text;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '#' && i + 6 < s.length() + 0 && isHex(s, i + 1, 6)) {
                flush(out, run, color);
                color = 0xFF000000 | Integer.parseInt(s.substring(i + 1, i + 7), 16);
                i += 6;
            } else if (c == '&' && i + 1 < s.length()) {
                char next = Character.toLowerCase(s.charAt(i + 1));
                if (next == '#' && i + 7 < s.length() + 0 && isHex(s, i + 2, 6)) {
                    flush(out, run, color);
                    color = 0xFF000000 | Integer.parseInt(s.substring(i + 2, i + 8), 16);
                    i += 7;
                } else {
                    if (next == 'r') {
                        flush(out, run, color);
                        color = base;
                    }
                    i++;
                }
            } else {
                run.append(c);
            }
        }
        flush(out, run, color);
        return out;
    }

    private static boolean isHex(String s, int from, int length) {
        if (from + length > s.length()) {
            return false;
        }
        for (int i = from; i < from + length; i++) {
            if (Character.digit(s.charAt(i), 16) < 0) {
                return false;
            }
        }
        return true;
    }

    private static void flush(List<Seg> out, StringBuilder run, int color) {
        if (!run.isEmpty()) {
            out.add(new Seg(run.toString(), color));
            run.setLength(0);
        }
    }

    /** Coupe les morceaux colores en lignes de largeur {@code width} au plus (a la limite des mots). */
    private static List<List<Seg>> wrap(List<Seg> segs, int width, Font font) {
        List<List<Seg>> lines = new ArrayList<>();
        List<Seg> line = new ArrayList<>();
        int used = 0;
        for (Seg seg : segs) {
            String[] words = seg.text().split("(?<= )");
            for (String word : words) {
                int w = font.width(word);
                if (used + w > width && used > 0 && !word.isBlank()) {
                    lines.add(line);
                    line = new ArrayList<>();
                    used = 0;
                    word = word.stripLeading();
                    w = font.width(word);
                }
                while (w > width && width > 0) {
                    // Mot plus long que la ligne : coupe.
                    String head = font.plainSubstrByWidth(word, width);
                    if (head.isEmpty()) {
                        break;
                    }
                    line.add(new Seg(head, seg.color()));
                    lines.add(line);
                    line = new ArrayList<>();
                    word = word.substring(head.length());
                    w = font.width(word);
                    used = 0;
                }
                line.add(new Seg(word, seg.color()));
                used += w;
            }
        }
        if (!line.isEmpty() || lines.isEmpty()) {
            lines.add(line);
        }
        return lines;
    }
}
