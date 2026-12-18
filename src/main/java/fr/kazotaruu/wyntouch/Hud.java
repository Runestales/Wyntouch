package fr.kazotaruu.wyntouch;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/**
 * Modules affiches a l'ecran (quetes, FPS, Spotify) et leur place. Un module jamais deplace garde sa place par defaut
 * (quetes empilees sur un cote, FPS en haut a gauche, Spotify en haut a droite) ; une fois deplace, sa place est gardee
 * en proportion de la place libre, donc il reste a l'ecran quelle que soit la resolution.
 */
public final class Hud {

    /** Place d'un module a l'ecran, en pixels d'interface. */
    public record Area(int x, int y, int width, int height) {
        public boolean contains(double px, double py) {
            return px >= x && px < x + width && py >= y && py < y + height;
        }
    }

    private static final int GAP = 6;
    private static final List<HudModule> MODULES = new ArrayList<>();

    private Hud() {
    }

    public static List<HudModule> modules() {
        return MODULES;
    }

    public static void add(HudModule module) {
        MODULES.add(module);
    }

    /** Branche le dessin sur l'interface du jeu. */
    public static void register() {
        HudElementRegistry.attachElementAfter(VanillaHudElements.SCOREBOARD, Identifier.fromNamespaceAndPath("wyntouch", "modules"),
                Hud::draw);
    }

    private static void draw(GuiGraphicsExtractor g) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.gui.screen() instanceof ModMenuEditor) {
            return;
        }
        layout(g.guiWidth(), g.guiHeight(), false).forEach((module, area) -> {
            if (!WynConfig.moduleHidden(module.id())) {
                paint(g, module, area, false);
            }
        });
    }

    /** Dessine un module dans sa place, a son echelle. */
    public static void paint(GuiGraphicsExtractor g, HudModule module, Area area, boolean preview) {
        float scale = (float) module.scale();
        g.pose().pushMatrix();
        g.pose().scale(scale, scale);
        module.draw(g, Math.round(area.x() / scale), Math.round(area.y() / scale), preview);
        g.pose().popMatrix();
    }

    /** Places des modules a montrer (en apercu : tous). */
    public static Map<HudModule, Area> layout(int screenW, int screenH, boolean preview) {
        Map<HudModule, Area> out = new LinkedHashMap<>();
        List<HudModule> column = new ArrayList<>();
        int total = 0;
        for (HudModule module : MODULES) {
            if (module instanceof QuestBoard && (preview || module.active() && !WynConfig.moduleHidden(module.id()))) {
                column.add(module);
                total += scaled(module.height(preview), module) + (total > 0 ? GAP : 0);
            }
        }
        int columnY = Math.max(2, (screenH - total) / 2 + WynConfig.questOffsetY());
        for (HudModule module : MODULES) {
            if (!preview && !module.active()) {
                continue;
            }
            int w = scaled(module.width(preview), module);
            int h = scaled(module.height(preview), module);
            int x;
            int y;
            double[] saved = WynConfig.modulePosition(module.id());
            if (saved != null) {
                x = (int) Math.round(saved[0] * Math.max(0, screenW - w));
                y = (int) Math.round(saved[1] * Math.max(0, screenH - h));
            } else if (module instanceof QuestBoard) {
                x = "right".equalsIgnoreCase(WynConfig.questSide()) ? screenW - w - WynConfig.questOffsetX() : WynConfig.questOffsetX();
                y = columnY;
                if (column.contains(module)) {
                    columnY += h + GAP;
                }
            } else if (module instanceof StatsModule) {
                x = 4;
                y = 22;
            } else if (module instanceof SpotifyModule) {
                x = screenW - w - 4;
                y = 4;
            } else {
                x = 4;
                y = 4;
            }
            x = Math.max(0, Math.min(x, screenW - w));
            y = Math.max(0, Math.min(y, screenH - h));
            out.put(module, new Area(x, y, w, h));
        }
        return out;
    }

    private static int scaled(int size, HudModule module) {
        return (int) Math.ceil(size * module.scale());
    }
}
