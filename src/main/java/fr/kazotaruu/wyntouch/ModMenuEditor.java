package fr.kazotaruu.wyntouch;

import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Editeur de l'ecran ({@code /modmenueditor}) : glisser un module pour le deplacer, clic droit pour le masquer ou le
 * montrer, bouton « Réinitialiser » pour retrouver les places d'origine. Tout est garde aussitot.
 */
final class ModMenuEditor extends Screen {

    private static final int SNAP = 5;
    private static final String RESET = "Réinitialiser";

    private HudModule dragged;
    private double grabX;
    private double grabY;

    ModMenuEditor() {
        super(Component.literal("Éditeur des modules"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        g.fill(0, 0, width, height, 0x90000000);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        layout().forEach((module, area) -> {
            Hud.paint(g, module, area, true);
            boolean off = WynConfig.moduleHidden(module.id());
            if (off) {
                g.fill(area.x(), area.y(), area.x() + area.width(), area.y() + area.height(), 0xB0000000);
            }
            frame(g, area, module == dragged ? Panel.GOLD : off ? Panel.RED : Panel.WHITE);
            String name = off ? module.label() + " (masqué)" : module.label();
            // Le nom a cote du module (a droite s'il y a la place), pour ne pas recouvrir ses voisins.
            int tx = area.x() + area.width() + 6;
            if (tx + font.width(name) > width) {
                tx = Math.max(0, area.x() - 6 - font.width(name));
            }
            int ty = area.y() + 3;
            g.text(font, name, tx, ty, off ? Panel.RED : Panel.GOLD, true);
        });
        String help = "Glisser : déplacer   Clic droit : masquer / montrer   Échap : fermer";
        g.text(font, help, (width - font.width(help)) / 2, 10, Panel.WHITE, true);
        Hud.Area reset = resetButton();
        Panel.window(g, reset.x(), reset.y(), reset.width(), reset.height());
        g.text(font, RESET, reset.x() + (reset.width() - font.width(RESET)) / 2, reset.y() + 4, Panel.WHITE, false);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.isLeftMouse() && resetButton().contains(event.x(), event.y())) {
            WynConfig.resetModules();
            return true;
        }
        HudModule module = at(event.x(), event.y());
        if (module == null) {
            return false;
        }
        if (event.isRightMouse()) {
            WynConfig.setModuleHidden(module.id(), !WynConfig.moduleHidden(module.id()));
        } else if (event.isLeftMouse()) {
            Hud.Area area = layout().get(module);
            dragged = module;
            grabX = event.x() - area.x();
            grabY = event.y() - area.y();
        }
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (dragged == null) {
            return false;
        }
        Hud.Area area = layout().get(dragged);
        int freeW = Math.max(1, width - area.width());
        int freeH = Math.max(1, height - area.height());
        double x = snap(event.x() - grabX, freeW);
        double y = snap(event.y() - grabY, freeH);
        // Les tableaux jamais deplaces sont empiles : on fige leurs places pour qu'ils ne sautent pas quand l'un d'eux part.
        layout().forEach((module, where) -> {
            if (WynConfig.modulePosition(module.id()) == null) {
                WynConfig.setModulePosition(module.id(), (double) where.x() / Math.max(1, width - where.width()),
                        (double) where.y() / Math.max(1, height - where.height()));
            }
        });
        WynConfig.setModulePosition(dragged.id(), x / freeW, y / freeH);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragged = null;
        return true;
    }

    private Map<HudModule, Hud.Area> layout() {
        return Hud.layout(width, height, true);
    }

    /** Module sous la souris (le dernier dessine d'abord). */
    private HudModule at(double x, double y) {
        HudModule found = null;
        for (var entry : layout().entrySet()) {
            if (entry.getValue().contains(x, y)) {
                found = entry.getKey();
            }
        }
        return found;
    }

    /** Reste a l'ecran, et colle au bord ou au milieu quand on en est tout pres. */
    private static double snap(double value, int free) {
        double v = Math.max(0, Math.min(value, free));
        if (v <= SNAP) {
            return 0;
        }
        if (v >= free - SNAP) {
            return free;
        }
        return Math.abs(v - free / 2.0) <= SNAP ? free / 2.0 : v;
    }

    private Hud.Area resetButton() {
        int w = font.width(RESET) + 16;
        return new Hud.Area((width - w) / 2, 22, w, 16);
    }

    private static void frame(GuiGraphicsExtractor g, Hud.Area area, int color) {
        g.fill(area.x() - 1, area.y() - 1, area.x() + area.width() + 1, area.y(), color);
        g.fill(area.x() - 1, area.y() + area.height(), area.x() + area.width() + 1, area.y() + area.height() + 1, color);
        g.fill(area.x() - 1, area.y(), area.x(), area.y() + area.height(), color);
        g.fill(area.x() + area.width(), area.y(), area.x() + area.width() + 1, area.y() + area.height(), color);
    }
}
