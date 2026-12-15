package fr.kazotaruu.wyntouch;

/** Memes coordonnees pour l'affichage, le survol et les clics, quelle que soit l'echelle du jeu. */
record MenuLayout(int width, int height, float scale) {
    static MenuLayout fit(int width, int height) {
        float s = Math.max(1f, Math.min(width / 520f, height / 350f));
        s = Math.min(s, Math.min(width / 320f, height / 240f));
        return new MenuLayout((int) (width / s), (int) (height / s), s);
    }

    Hud.Area logo() {
        int w = Math.min(width - 180, Math.min(Math.round(width * 0.46f), Math.round(height * 0.71f)));
        return new Hud.Area((width - w) / 2, Math.round(height * 0.028f), w, Math.round(w * 500f / 2172));
    }

    Hud.Area plate(MenuCamera.View view, int slot) {
        int w = Math.min(94, (int) (view.step() / scale) - 6);
        int y = Math.round((view.feet() + view.step() * 0.16f) / scale) + 4;
        return new Hud.Area(Math.round(view.x(slot) / scale) - w / 2, Math.min(y, height - 79), w, 28);
    }

    boolean onProfile(MenuCamera.View view, int slot, double x, double y) {
        var label = plate(view, slot);
        return label.contains(x, y) || Math.abs(x - view.x(slot) / scale) <= 0.37 * view.step() / scale
                && y >= (view.feet() - view.tall() * 1.06f) / scale && y < label.y();
    }

    Hud.Area button(MenuStyle.Action action) {
        int gap = Math.clamp(width / 90, 3, 7);
        int play = Math.min(144, width / 4);
        int small = Math.min(94, (width - play - 4 * gap - 16) / 4);
        // Garder la place pour « Multijoueur » aux petites resolutions.
        int inner = Math.max(68, small);
        int outer = 2 * small - inner;
        int left = (width - play) / 2;
        int right = left + play;
        int y = height - Math.round(height * 0.055f) - 16;
        return switch (action) {
            case SOLO -> new Hud.Area(left - 2 * gap - inner - outer, y - 13, outer, 26);
            case MULTI -> new Hud.Area(left - gap - inner, y - 13, inner, 26);
            case PLAY -> new Hud.Area(left, y - 16, play, 32);
            case OPTIONS -> new Hud.Area(right + gap, y - 13, inner, 26);
            case QUIT -> new Hud.Area(right + 2 * gap + inner, y - 13, outer, 26);
            case VANILLA -> new Hud.Area(width - 87, 7, 80, 18);
        };
    }
}
