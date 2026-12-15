package fr.kazotaruu.wyntouch;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.level.GameType;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

/**
 * Liste des joueurs (touche Tab) aux couleurs des ecrans Atelier : fenetre sombre a liseres, bandeau du serveur en
 * haut, panneau « Joueurs » avec sa bande de titre et son compte, une pastille par joueur (tete, nom, score, barres
 * de latence), pied de page du serveur en bas.
 */
public final class WynTab {

    // Palette des ecrans Atelier (CraftSkin).
    static final int OUTLINE = 0xFF111113;
    static final int BORDER = 0xFF4E4E54;
    static final int WINDOW = 0xF02D2D30;
    static final int HEADER = 0xFF38383C;
    static final int HEADER_HI = 0xFF46464B;
    static final int PANEL = 0xFF262629;
    static final int PANEL_EDGE = 0xFF3C3C41;
    static final int STRIP = 0xFF3A3A3F;
    static final int STRIP_HI = 0xFF48484E;
    static final int CELL = 0xFF333337;
    static final int CELL_HI = 0xFF404045;
    static final int CELL_LO = 0xFF1F1F22;
    static final int WHITE = 0xFFF3ECF5;
    static final int MUTED = 0xFF8A8A94;
    static final int GOLD = 0xFFFCC829;

    /** Version du mod, affichee en petit en bas de la fenetre. */
    static final String VERSION = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("wyntouch")
            .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?");

    static final int MAX_ROWS = 20;
    static final int ROW_H = 11;
    static final int ROW_STEP = 12;
    static final int COL_GAP = 4;
    static final int STRIP_H = 13;

    private WynTab() {
    }

    /** Dessine la liste a la place de celle du jeu. */
    public static void draw(GuiGraphicsExtractor g, int screenWidth, List<PlayerInfo> players, Component header, Component footer,
                            Scoreboard scoreboard, Objective objective, java.util.function.Function<PlayerInfo, Component> names) {
        // Le plus grand possible, jusqu'a tabMaxScale (config), sans depasser l'ecran : on mesure puis on dessine mis a l'echelle.
        double max = WynConfig.tabMaxScale();
        double scale = 1.0;
        for (double candidate = max; candidate > 1.0; candidate -= 0.05) {
            render(null, (int) (screenWidth / candidate), players, header, footer, scoreboard, objective, names);
            if ((measuredH + 6) * candidate <= g.guiHeight() && (measuredW + 6) * candidate <= screenWidth) {
                scale = candidate;
                break;
            }
        }
        if (scale <= 1.0) {
            scale = 1.0;
        }
        g.pose().pushMatrix();
        g.pose().scale((float) scale, (float) scale);
        render(g, (int) (screenWidth / scale), players, header, footer, scoreboard, objective, names);
        g.pose().popMatrix();
    }

    /** Taille de la fenetre mesuree par le dernier appel a blanc de {@link #render}. */
    private static int measuredW;
    private static int measuredH;

    /** Dessine la liste dans une largeur d'ecran de {@code screenWidth} ; {@code g == null} : mesure seulement. */
    private static void render(GuiGraphicsExtractor g, int screenWidth, List<PlayerInfo> players, Component header, Component footer,
                               Scoreboard scoreboard, Objective objective, java.util.function.Function<PlayerInfo, Component> names) {
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        boolean heads = mc.getConnection() != null && mc.getConnection().onlineMode();
        boolean hearts = objective != null && objective.getRenderType() == ObjectiveCriteria.RenderType.HEARTS;

        // Le joueur local est toujours dans la liste (le jeu coupe a 80 entrees, le serveur peut ne pas le lister).
        java.util.UUID self = mc.player == null ? null : mc.player.getUUID();
        if (self != null) {
            PlayerInfo mine = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(self);
            boolean present = false;
            for (PlayerInfo info : players) {
                present |= info.getProfile().id().equals(self);
            }
            if (mine != null && !present) {
                List<PlayerInfo> copy = new ArrayList<>(players.size() + 1);
                copy.add(mine);
                copy.addAll(players.size() >= 80 ? players.subList(0, 79) : players);
                players = copy;
            }
        }
        Component selfDisplay = null;
        List<Component> shownNames = new ArrayList<>();
        List<Component> scores = new ArrayList<>();
        int nameW = 0;
        int scoreW = 0;
        for (PlayerInfo info : players) {
            Component name = names.apply(info);
            if (self != null && info.getProfile().id().equals(self)) {
                selfDisplay = name;
                if (name == null || name.getString().isBlank()) {
                    name = Component.literal(info.getProfile().name());
                }
            }
            if (name == null || name.getString().isBlank()) {
                name = Component.literal(info.getProfile().name());
            }
            shownNames.add(name);
            nameW = Math.max(nameW, font.width(name));
            Component score = null;
            if (objective != null) {
                ReadOnlyScoreInfo value = scoreboard.getPlayerScoreInfo(ScoreHolder.fromGameProfile(info.getProfile()), objective);
                if (value != null) {
                    score = hearts ? Component.literal(value.value() / 2.0 + " ❤")
                            : value.formatValue(objective.numberFormatOrDefault(StyledFormat.PLAYER_LIST_DEFAULT));
                }
            }
            scores.add(score);
            if (score != null) {
                scoreW = Math.max(scoreW, font.width(score));
            }
        }
        int count = players.size();
        int rows = Math.max(1, count);
        int cols = 1;
        while (rows > MAX_ROWS) {
            rows = (count + ++cols - 1) / cols;
        }
        int slotW = 4 + (heads ? 11 : 0) + nameW + (scoreW > 0 ? 6 + scoreW : 0) + 6 + 9 + 4;
        int maxW = screenWidth - 40;
        slotW = Math.min(slotW, (maxW - (cols - 1) * COL_GAP - 12) / cols);
        int gridW = cols * slotW + (cols - 1) * COL_GAP;

        List<FormattedCharSequence> headLines = header == null ? List.of() : font.split(header, maxW - 16);
        List<FormattedCharSequence> footLines = footer == null ? List.of() : font.split(footer, maxW - 16);
        int textW = 0;
        for (FormattedCharSequence line : headLines) {
            textW = Math.max(textW, font.width(line));
        }
        for (FormattedCharSequence line : footLines) {
            textW = Math.max(textW, font.width(line));
        }
        int innerW = Math.max(Math.max(gridW + 12, textW + 16), 150);
        int winW = innerW + 6;
        int headH = headLines.isEmpty() ? 0 : headLines.size() * 9 + 8;
        int panelH = STRIP_H + 2 + 4 + rows * ROW_STEP + 3;
        int footH = footLines.isEmpty() ? 0 : footLines.size() * 9 + 8;
        int winH = 3 + headH + panelH + (footH > 0 ? footH + 3 : 0) + 3 + 9 + (DEBUG ? 54 : 0);
        int x0 = screenWidth / 2 - winW / 2;
        int y0 = 8;
        if (g == null) {
            measuredW = winW;
            measuredH = winH + y0;
            return;
        }

        // Fenetre.
        fill(g, x0, y0, x0 + winW, y0 + winH, OUTLINE);
        fill(g, x0 + 1, y0 + 1, x0 + winW - 1, y0 + winH - 1, BORDER);
        fill(g, x0 + 2, y0 + 2, x0 + winW - 2, y0 + winH - 2, WINDOW);
        int y = y0 + 3;

        // Bandeau du serveur.
        if (headH > 0) {
            band(g, x0 + 3, y, winW - 6, headH);
            int ty = y + 4;
            for (FormattedCharSequence line : headLines) {
                g.text(font, line, x0 + winW / 2 - font.width(line) / 2, ty, -1, false);
                ty += 9;
            }
            y += headH;
        }

        // Panneau des joueurs : bande de titre puis pastilles.
        int px = x0 + 3;
        int pw = winW - 6;
        fill(g, px, y, px + pw, y + panelH, OUTLINE);
        fill(g, px + 1, y + 1, px + pw - 1, y + panelH - 1, PANEL_EDGE);
        fill(g, px + 2, y + 2, px + pw - 2, y + panelH - 2, PANEL);
        fill(g, px + 1, y + 1, px + pw - 1, y + 1 + STRIP_H, STRIP);
        fill(g, px + 1, y + 1, px + pw - 1, y + 2, STRIP_HI);
        fill(g, px + 1, y + 1 + STRIP_H, px + pw - 1, y + 2 + STRIP_H, OUTLINE);
        g.text(font, Component.literal("Joueurs"), px + 6, y + 4, WHITE, false);
        String total = String.valueOf(count);
        g.text(font, total, px + pw - 6 - font.width(total), y + 4, GOLD, false);

        int selfX = -1;
        int selfY = -1;
        int selfTextX = -1;
        Component selfName = null;
        int gridX = px + pw / 2 - gridW / 2;
        int gridY = y + STRIP_H + 6;
        for (int i = 0; i < count; i++) {
            int col = i / rows;
            int row = i % rows;
            int cx = gridX + col * (slotW + COL_GAP);
            int cy = gridY + row * ROW_STEP;
            fill(g, cx, cy, cx + slotW, cy + ROW_H, CELL_LO);
            fill(g, cx + 1, cy + 1, cx + slotW - 1, cy + ROW_H - 1, CELL);
            fill(g, cx + 1, cy + 1, cx + slotW - 1, cy + 2, CELL_HI);
            PlayerInfo info = players.get(i);
            if (self != null && info.getProfile().id().equals(self)) {
                // Toi : contour dore.
                g.fill(cx, cy, cx + slotW, cy + 1, GOLD);
                g.fill(cx, cy + ROW_H - 1, cx + slotW, cy + ROW_H, GOLD);
                g.fill(cx, cy, cx + 1, cy + ROW_H, GOLD);
                g.fill(cx + slotW - 1, cy, cx + slotW, cy + ROW_H, GOLD);
            }
            int tx = cx + 4;
            boolean mine = self != null && info.getProfile().id().equals(self);
            if (mine) {
                // Ta ligne : dessinee en dernier, par-dessus tout (voir plus bas).
                selfX = tx;
                selfY = cy;
            }
            if (heads && !mine) {
                PlayerFaceExtractor.extractRenderState(g, faceOf(info), tx, cy + 2, 8, info.showHat(), false, -1);
            }
            if (heads) {
                tx += 11;
            }
            boolean spectator = info.getGameMode() == GameType.SPECTATOR;
            if (!mine) {
                parts(g, font, shownNames.get(i), tx, cy + 2, spectator ? MUTED : WHITE);
            } else {
                selfTextX = tx;
                selfName = shownNames.get(i);
            }
            Component score = scores.get(i);
            int pingX = cx + slotW - 4 - 9;
            if (score != null && !spectator) {
                g.text(font, score, pingX - 6 - font.width(score), cy + 2, hearts ? 0xFFFF4D6A : GOLD, false);
            }
            ping(g, pingX, cy + 2, info.getLatency());
        }
        y += panelH;

        // Ta ligne, par-dessus le reste : tete du personnage et pseudo (le nom affiche par le serveur peut etre invisible).
        if (selfY >= 0 && mc.player != null) {
            if (heads) {
                // Tete par defaut dessous (si ta peau n'est pas chargee), ta tete par-dessus.
                PlayerFaceExtractor.extractRenderState(g, net.minecraft.client.resources.DefaultPlayerSkin.get(mc.player.getUUID()),
                        selfX, selfY + 2, 8);
                PlayerFaceExtractor.extractRenderState(g,
                        net.minecraft.world.item.component.ResolvableProfile.createResolved(mc.player.getGameProfile()), selfX, selfY + 2, 8);
            }
            parts(g, font, selfName != null ? selfName : Component.literal(mc.player.getGameProfile().name()), selfTextX, selfY + 2, WHITE);
        }

        // Pied de page du serveur.
        if (footH > 0) {
            y += 3;
            band(g, x0 + 3, y, winW - 6, footH);
            int ty = y + 4;
            for (FormattedCharSequence line : footLines) {
                g.text(font, line, x0 + winW / 2 - font.width(line) / 2, ty, -1, false);
                ty += 9;
            }
        }
        version(g, font, x0 + winW - 5, y0 + winH - 11 - (DEBUG ? 54 : 0));
        if (DEBUG && selfDisplay != null) {
            debug(g, font, selfDisplay, x0 + 6, y0 + winH - 58, winW - 12);
        }
        if (DEBUG && mc.player != null && selfY >= 0) {
            // Diagnostic des tetes : A = peau de ta ligne, B = peau du joueur, C = peau par defaut.
            PlayerInfo mineInfo = mc.getConnection().getPlayerInfo(self);
            int hx = x0 + winW - 120;
            int hy = y0 + winH - 18;
            String a = mineInfo == null ? "-" : String.valueOf(mineInfo.getSkin().body().texturePath());
            String b = String.valueOf(mc.player.getSkin().body().texturePath());
            String c = String.valueOf(net.minecraft.client.resources.DefaultPlayerSkin.get(self).body().texturePath());
            if (mineInfo != null) {
                PlayerFaceExtractor.extractRenderState(g, mineInfo.getSkin().body().texturePath(), hx, hy, 8, true, false, -1);
            }
            PlayerFaceExtractor.extractRenderState(g, mc.player.getSkin().body().texturePath(), hx + 12, hy, 8, true, false, -1);
            PlayerFaceExtractor.extractRenderState(g, net.minecraft.client.resources.DefaultPlayerSkin.get(self).body().texturePath(), hx + 24, hy, 8, true, false, -1);
            g.text(font, "A B C  " + glyphsInfo(), hx + 38, hy, 0xFF8A8A94, false);
            g.text(font, font.plainSubstrByWidth("A " + a, winW - 12), x0 + 6, hy - 27, 0xFF6E6272, false);
            g.text(font, font.plainSubstrByWidth("B " + b, winW - 12), x0 + 6, hy - 18, 0xFF6E6272, false);
            g.text(font, font.plainSubstrByWidth("C " + c, winW - 12), x0 + 6, hy - 9, 0xFF6E6272, false);
        }
    }

    /**
     * Nom dessine morceau par morceau, chacun avec son style (couleur, police du glyphe de grade) : un morceau en police
     * absente ne cache pas les autres.
     */
    private static void parts(GuiGraphicsExtractor g, Font font, Component name, int x, int y, int color) {
        int[] cursor = {x};
        java.util.Map<Integer, WynTouch.GlyphImage> glyphs = WynTouch.glyphs();
        name.visitUnbounded((style, text) -> {
            StringBuilder run = new StringBuilder();
            for (int i = 0; i < text.length(); ) {
                int cp = text.codePointAt(i);
                i += Character.charCount(cp);
                WynTouch.GlyphImage image = glyphs.get(cp);
                if (image == null) {
                    run.appendCodePoint(cp);
                    continue;
                }
                flush(g, font, run, style, cursor, y, color);
                // Glyphe de grade : l'image du pack, a la taille du glyphe (haut a 7 - ascent comme une police).
                int w = Math.max(1, Math.round(image.width() * (float) image.glyphHeight() / image.height()));
                g.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, image.texture(), cursor[0], y + 7 - image.ascent(),
                        0.0f, 0.0f, w, image.glyphHeight(), image.width(), image.height(), image.width(), image.height(), -1);
                cursor[0] += w + 1;
            }
            flush(g, font, run, style, cursor, y, color);
            return java.util.Optional.empty();
        }, net.minecraft.network.chat.Style.EMPTY);
    }

    private static void flush(GuiGraphicsExtractor g, Font font, StringBuilder run, net.minecraft.network.chat.Style style,
                              int[] cursor, int y, int color) {
        if (run.length() == 0) {
            return;
        }
        Component piece = Component.literal(run.toString()).withStyle(style);
        g.text(font, piece, cursor[0], y, color, false);
        cursor[0] += font.width(piece);
        run.setLength(0);
    }

    /** Diagnostic temporaire : contenu du nom affiche du joueur local (texte avec codes des caracteres speciaux, puis JSON). */
    static final boolean DEBUG = false;

    private static void debug(GuiGraphicsExtractor g, Font font, Component display, int x, int y, int w) {
        StringBuilder text = new StringBuilder("nom: ");
        display.getString().codePoints().forEach(cp -> {
            if (cp < 128) {
                text.appendCodePoint(cp);
            } else {
                text.append("{U+").append(Integer.toHexString(cp).toUpperCase()).append('}');
            }
        });
        String json = net.minecraft.network.chat.ComponentSerialization.CODEC
                .encodeStart(com.mojang.serialization.JsonOps.INSTANCE, display).result().map(Object::toString).orElse("?");
        String a = text.toString();
        g.text(font, font.plainSubstrByWidth(a, w), x, y, 0xFFB5A9BC, false);
        // JSON : deux lignes de 120 caracteres.
        String l1 = json.substring(0, Math.min(json.length(), 120));
        String l2 = json.length() > 120 ? json.substring(120, Math.min(json.length(), 240)) : "";
        g.text(font, font.plainSubstrByWidth(l1, w), x, y + 9, 0xFF8A8A94, false);
        g.text(font, font.plainSubstrByWidth(l2, w), x, y + 18, 0xFF8A8A94, false);
    }

    /**
     * Texture de la tete : celle d'Essential (skin des faux slots, {@code layout.default-skin}) quand le serveur en envoie
     * une ; un faux slot sans skin affiche la tete Steve (le jeu en inventerait une differente par slot).
     */
    private static net.minecraft.resources.Identifier faceOf(PlayerInfo info) {
        GameProfile profile = info.getProfile();
        String name = profile.name();
        // Faux slots d'Essential : « §r » + 14 chiffres (remplissage) ou « infoN » (colonne d'infos) ; un vrai pseudo
        // ne contient que des lettres, chiffres et _ et n'est jamais fait que de chiffres.
        boolean fake = name.startsWith("\u00a7") || name.matches("info\\d+") || name.matches("\\d{8,}")
                || !name.matches("[A-Za-z0-9_.]{1,16}");
        if (fake) {
            // Un skin signe est accepte par le jeu : on l'affiche. Sans skin, ou non signe (ignore par le jeu, qui invente une
            // tete par defaut differente par slot) : la tete Steve.
            boolean signed = false;
            for (com.mojang.authlib.properties.Property property : profile.properties().get("textures")) {
                signed |= property.hasSignature();
            }
            if (!signed) {
                return net.minecraft.client.resources.DefaultPlayerSkin.getDefaultSkin().body().texturePath();
            }
        }
        return info.getSkin().body().texturePath();
    }

    private static String glyphsInfo() {
        return "glyphes: " + WynTouch.glyphs().size();
    }

    private static void version(GuiGraphicsExtractor g, Font font, int x, int y) {
        String text = "WynTouch " + VERSION + (WynTouch.glyphs().isEmpty() ? "" : "  -  " + WynTouch.glyphs().size() + " grades");
        g.text(font, text, x - font.width(text), y, 0xFF6E6272, false);
    }

    /** Fond : la couleur avec son alpha multiplie par l'opacite reglee ({@code tabOpacity} de config/wyntouch.json). */
    private static void fill(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int color) {
        int alpha = (int) Math.round(((color >>> 24) & 0xFF) * WynConfig.tabOpacity());
        g.fill(x1, y1, x2, y2, (alpha << 24) | (color & 0xFFFFFF));
    }

    private static void band(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        fill(g, x, y, x + w, y + h, HEADER);
        fill(g, x, y, x + w, y + 1, HEADER_HI);
        fill(g, x, y + h - 1, x + w, y + h, OUTLINE);
    }

    /** Barres de latence : 4 barres, couleur selon le ping (vert, jaune, orange, rouge), grises si vides. */
    private static void ping(GuiGraphicsExtractor g, int x, int y, int latency) {
        int filled = latency < 0 ? 0 : latency < 150 ? 4 : latency < 300 ? 3 : latency < 600 ? 2 : 1;
        int color = filled >= 4 ? 0xFF4BEA52 : filled == 3 ? 0xFFFCC829 : filled == 2 ? 0xFFF0941A : 0xFFFF4D6A;
        for (int b = 0; b < 4; b++) {
            int h = 2 + b * 2;
            int bx = x + b * 2 + b / 2;
            g.fill(bx, y + 8 - h, bx + 2, y + 8, b < filled ? color : 0xFF4E4E54);
        }
    }
}
