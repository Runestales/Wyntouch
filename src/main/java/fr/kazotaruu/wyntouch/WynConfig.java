package fr.kazotaruu.wyntouch;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Reglages du joueur : {@code config/wyntouch.json}, relu des qu'il change (modifiable sans relancer le jeu).
 * {@code tabOpacity} : opacite des fonds de la liste des joueurs (0.0 transparent a 1.0 opaque) ;
 * {@code tabMaxScale} : agrandissement maximal de la liste (1.0 a 3.0 ; elle est reduite si elle ne tient pas a l'ecran).
 */
public final class WynConfig {

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("wyntouch.json");
    private static volatile double tabOpacity = 1.0;
    private static volatile double tabMaxScale = 1.5;
    private static volatile double questOpacity = 0.85;
    private static volatile double questScale = 1.0;
    private static volatile int questWidth = 170;
    private static volatile String questSide = "left";
    private static volatile int questOffsetX = 6;
    private static volatile int questOffsetY = 0;
    private static volatile int questDetails = 1;
    private static volatile boolean questsVisible = true;
    private static volatile java.util.Map<String, double[]> positions = java.util.Map.of();
    private static volatile java.util.Set<String> hidden = java.util.Set.of();
    private static volatile boolean customMenu = true;
    private static volatile String menuServer = "play.runestales.fr";
    private static long loadedAt = Long.MIN_VALUE;
    private static long checkedAt;

    private WynConfig() {
    }

    /** @return opacite des fonds du Tab (0..1) */
    public static double tabOpacity() {
        refresh();
        return tabOpacity;
    }

    /** @return agrandissement maximal du Tab */
    public static double tabMaxScale() {
        refresh();
        return tabMaxScale;
    }

    /** @return opacite des fonds du tableau des quetes (0..1) */
    public static double questOpacity() {
        refresh();
        return questOpacity;
    }

    /** @return taille du tableau des quetes (0.5 a 3.0) */
    public static double questScale() {
        refresh();
        return questScale;
    }

    /** @return largeur du tableau des quetes en pixels (100 a 300) */
    public static int questWidth() {
        refresh();
        return questWidth;
    }

    /** @return {@code "left"} ou {@code "right"} */
    public static String questSide() {
        refresh();
        return questSide;
    }

    /** @return marge horizontale par rapport au bord de l'ecran */
    public static int questOffsetX() {
        refresh();
        return questOffsetX;
    }

    /** @return decalage vertical par rapport au milieu de l'ecran */
    public static int questOffsetY() {
        refresh();
        return questOffsetY;
    }

    /** @return 0 : noms seuls, 1 : description de l'etape en cours, 2 : description de toutes les etapes */
    public static int questDetails() {
        refresh();
        return questDetails;
    }

    /** @return {@code true} si le tableau des quetes est affiche */
    public static boolean questsVisible() {
        refresh();
        return questsVisible;
    }

    /** @return {@code true} si le menu RunesTales remplace l'ecran-titre */
    public static boolean customMenu() {
        refresh();
        return customMenu;
    }

    /** @return adresse du bouton « Jouer » du menu */
    public static String menuServer() {
        refresh();
        return menuServer;
    }

    /** Choisit entre le menu RunesTales et l'ecran-titre du jeu. */
    public static synchronized void setCustomMenu(boolean custom) {
        customMenu = custom;
        try {
            JsonObject json = Files.exists(FILE) ? JsonParser.parseString(Files.readString(FILE, StandardCharsets.UTF_8)).getAsJsonObject() : new JsonObject();
            json.addProperty("customMenu", custom);
            write(json);
        } catch (IOException | RuntimeException exception) {
            // pas retenu : valable jusqu'a la fermeture du jeu
        }
    }

    /** @return place choisie dans l'editeur (proportions 0..1 de la place libre), ou {@code null} */
    public static double[] modulePosition(String id) {
        refresh();
        return positions.get(id);
    }

    /** @return {@code true} si le joueur a masque ce module dans l'editeur */
    public static boolean moduleHidden(String id) {
        refresh();
        return hidden.contains(id);
    }

    /** Garde la place d'un module. */
    public static void setModulePosition(String id, double x, double y) {
        editModule(id, module -> {
            module.addProperty("x", clamp(x, 0.0, 1.0));
            module.addProperty("y", clamp(y, 0.0, 1.0));
        });
    }

    /** Masque ou montre un module. */
    public static void setModuleHidden(String id, boolean hide) {
        editModule(id, module -> module.addProperty("hidden", hide));
    }

    /** Remet tous les modules a leur place d'origine. */
    public static synchronized void resetModules() {
        try {
            JsonObject json = Files.exists(FILE) ? JsonParser.parseString(Files.readString(FILE, StandardCharsets.UTF_8)).getAsJsonObject() : new JsonObject();
            json.remove("modules");
            write(json);
        } catch (IOException | RuntimeException exception) {
            // fichier illisible : places gardees pour cette partie
        }
        positions = java.util.Map.of();
        hidden = java.util.Set.of();
    }

    private static synchronized void editModule(String id, java.util.function.Consumer<JsonObject> change) {
        try {
            JsonObject json = Files.exists(FILE) ? JsonParser.parseString(Files.readString(FILE, StandardCharsets.UTF_8)).getAsJsonObject() : new JsonObject();
            JsonObject modules = json.has("modules") ? json.getAsJsonObject("modules") : new JsonObject();
            JsonObject module = modules.has(id) ? modules.getAsJsonObject(id) : new JsonObject();
            change.accept(module);
            modules.add(id, module);
            json.add("modules", modules);
            write(json);
            readModules(json);
        } catch (IOException | RuntimeException exception) {
            // fichier illisible : changement non retenu
        }
    }

    private static void readModules(JsonObject json) {
        java.util.Map<String, double[]> found = new java.util.HashMap<>();
        java.util.Set<String> off = new java.util.HashSet<>();
        if (json.has("modules")) {
            for (var entry : json.getAsJsonObject("modules").entrySet()) {
                JsonObject module = entry.getValue().getAsJsonObject();
                if (module.has("x") && module.has("y")) {
                    found.put(entry.getKey(), new double[] {number(module, "x", 0), number(module, "y", 0)});
                }
                if (module.has("hidden") && module.get("hidden").getAsBoolean()) {
                    off.add(entry.getKey());
                }
            }
        }
        positions = found;
        hidden = off;
    }

    /** Affiche ou masque le tableau des quetes (et le retient dans le fichier). */
    public static synchronized void setQuestsVisible(boolean visible) {
        questsVisible = visible;
        try {
            JsonObject json = Files.exists(FILE) ? JsonParser.parseString(Files.readString(FILE, StandardCharsets.UTF_8)).getAsJsonObject() : new JsonObject();
            json.addProperty("questsVisible", visible);
            write(json);
            loadedAt = Files.getLastModifiedTime(FILE).toMillis();
        } catch (IOException | RuntimeException exception) {
            // pas retenu : valable jusqu'a la fermeture du jeu
        }
    }

    private static void write(JsonObject json) throws IOException {
        Gson gson = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
        Files.writeString(FILE, gson.toJson(json) + "\n", StandardCharsets.UTF_8);
    }

    private static boolean ensure(JsonObject json, String key, Object value) {
        if (json.has(key)) {
            return false;
        }
        if (value instanceof Number number) {
            json.addProperty(key, number);
        } else if (value instanceof Boolean flag) {
            json.addProperty(key, flag);
        } else {
            json.addProperty(key, String.valueOf(value));
        }
        return true;
    }

    private static void refresh() {
        long now = System.currentTimeMillis();
        if (now - checkedAt < 1000) {
            return;
        }
        checkedAt = now;
        try {
            JsonObject json = Files.exists(FILE) ? JsonParser.parseString(Files.readString(FILE, StandardCharsets.UTF_8)).getAsJsonObject() : new JsonObject();
            // Reglages absents : ajoutes avec leur valeur par defaut (le fichier reste modifiable a la main).
            boolean added = ensure(json, "_aide", "tabOpacity : opacite des fonds du Tab (0.0 a 1.0) ; tabMaxScale : agrandissement maximal (1.0 a 3.0). "
                    + "Tableau des quetes : questOpacity (0.0 a 1.0), questScale (0.5 a 3.0), questWidth (100 a 300), questSide (left ou right), "
                    + "questOffsetX / questOffsetY (pixels), questDetails (0 noms seuls, 1 etape en cours detaillee, 2 tout detaille), "
                    + "questsVisible (la touche du tableau l'affiche ou le masque). Modifiable en jeu.");
            added |= ensure(json, "tabOpacity", 1.0);
            added |= ensure(json, "tabMaxScale", 1.5);
            added |= ensure(json, "questOpacity", 0.85);
            added |= ensure(json, "questScale", 1.0);
            added |= ensure(json, "questWidth", 170);
            added |= ensure(json, "questSide", "left");
            added |= ensure(json, "questOffsetX", 6);
            added |= ensure(json, "questOffsetY", 0);
            added |= ensure(json, "questDetails", 1);
            added |= ensure(json, "questsVisible", true);
            added |= ensure(json, "customMenu", true);
            added |= ensure(json, "menuServer", "play.runestales.fr");
            if (added) {
                write(json);
            }
            long modified = Files.getLastModifiedTime(FILE).toMillis();
            if (modified == loadedAt) {
                return;
            }
            loadedAt = modified;
            tabOpacity = clamp(number(json, "tabOpacity", 1.0), 0.0, 1.0);
            tabMaxScale = clamp(number(json, "tabMaxScale", 1.5), 1.0, 3.0);
            questOpacity = clamp(number(json, "questOpacity", 0.85), 0.0, 1.0);
            questScale = clamp(number(json, "questScale", 1.0), 0.5, 3.0);
            questWidth = (int) clamp(number(json, "questWidth", 170), 100, 300);
            questSide = json.has("questSide") ? json.get("questSide").getAsString() : "left";
            questOffsetX = (int) clamp(number(json, "questOffsetX", 6), -2000, 2000);
            questOffsetY = (int) clamp(number(json, "questOffsetY", 0), -2000, 2000);
            questDetails = (int) clamp(number(json, "questDetails", 1), 0, 2);
            questsVisible = !json.has("questsVisible") || json.get("questsVisible").getAsBoolean();
            readModules(json);
            customMenu = !json.has("customMenu") || json.get("customMenu").getAsBoolean();
            menuServer = json.has("menuServer") ? json.get("menuServer").getAsString() : "play.runestales.fr";
        } catch (IOException | RuntimeException exception) {
            // fichier illisible : valeurs precedentes gardees
        }
    }

    private static double number(JsonObject json, String key, double fallback) {
        return json.has(key) ? json.get(key).getAsDouble() : fallback;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
