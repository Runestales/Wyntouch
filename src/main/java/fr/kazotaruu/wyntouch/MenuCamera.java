package fr.kazotaruu.wyntouch;

/** Trajet du menu et projection des trois dalles sur les images de la cour. */
final class MenuCamera {
    static final int WIDTH = 1920;
    static final int HEIGHT = 1080;
    static final int FRAMES = 48; // 00..47, puis court.png
    private static final long DURATION = 3_000_000_000L;
    private static final double FOCAL = 771.2; // champ vertical de 70 degres

    private static final Projection ARRIVAL = project(FRAMES);

    private long previous;
    private long elapsed;

    MenuCamera(boolean seen) {
        if (seen) {
            skip();
        }
    }

    void skip() {
        elapsed = DURATION;
        previous = 0;
    }

    boolean arrived() {
        return elapsed >= DURATION;
    }

    /** Un seul pas par rendu. Pas de rattrapage apres un chargement ou une perte de focus. */
    float advance(long now, boolean ready) {
        long delta = ready && previous != 0 ? Math.clamp(now - previous, 0L, 75_000_000L) : 0;
        previous = ready ? now : 0;
        elapsed += delta;
        return delta * 1.0e-9f;
    }

    /** Coordonnees dans une capture ramenee a 1920 x 1080. Les dalles sont espacees de quatre blocs. */
    record Projection(float step, float feet, float tilt, float perspective, float slope) {
    }

    static Projection project(double frame) {
        // Les captures suivent une courbe smoothstep entre les deux positions de la camera.
        double u = frame / FRAMES;
        double p = u * u * (3 - 2 * u);
        double dz = 134.5 - (108.5 + 19 * p);
        double dy = 94.8125 - (104.12 - 6.02 * p);
        double tilt = 28 - 8 * p;
        double pitch = Math.toRadians(tilt);
        double forward = dz * Math.cos(pitch) - dy * Math.sin(pitch);
        double up = dy * Math.cos(pitch) + dz * Math.sin(pitch);
        return new Projection((float) (4 * FOCAL / forward), (float) (HEIGHT / 2.0 - FOCAL * up / forward),
                (float) tilt, (float) (Math.cos(pitch) / forward), (float) (dy / forward));
    }

    record Edge(float left, float right, float y) {
    }

    /** Coordonnees d'interface communes au decor, aux personnages et aux clics. */
    record View(double frame, float center, float step, float feet, float tall, Projection camera, float zoom) {
        float x(int slot) {
            return center + (slot - 2) * step;
        }

        float tilt() {
            return camera.tilt;
        }

        /** Bord d'un carre horizontal, en blocs par rapport au centre du cadre. */
        Edge edge(int slot, float depth, float halfWidth) {
            float unit = step / (4 * (1 + camera.perspective * depth));
            float offset = (slot - 2) * 4;
            return new Edge(center + (offset - halfWidth) * unit, center + (offset + halfWidth) * unit,
                    feet + camera.slope * depth * unit);
        }
    }

    View view(int width, int height) {
        double t = Math.min(1, elapsed / (double) DURATION);
        double frame = FRAMES * (t + 0.42 * t * (1 - t));
        // Recaler les deux images du fondu sur les memes dalles. Une image d'avance suffit
        // pour que meme la plus proche couvre tout l'ecran, sans bord vide.
        Projection target = project(Math.min(frame + 1, FRAMES));
        double idle = Math.max(0, elapsed - DURATION) / 2.6e9;
        float breath = (float) (1 + 0.012 * (1 - Math.cos(idle)));
        float zoom = breath * Math.max(width / (float) WIDTH, height / (float) HEIGHT);
        // Les pieds tiennent sur un cadre d'un bloc. Laisser de la place au logo sur ecran extra-large.
        float tall = target.step * zoom * Math.min(2.35f / 4, height * 0.30f / (ARRIVAL.step * zoom));
        return new View(frame, width / 2f, target.step * zoom,
                height / 2f + (target.feet - HEIGHT / 2f) * zoom, tall, target, zoom);
    }
}
