package fr.kazotaruu.wyntouch;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

/**
 * Les trois profils du compte, vus par le menu : celui choisi et ce qu'on sait de chacun (envoye par le serveur a la
 * derniere connexion, garde dans {@code config/wyntouch-profils.json}).
 */
public final class Profiles {

    static final int SLOTS = 3;

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("wyntouch-profils.json");
    private static JsonObject data;
    /** Profil demande par le bouton « Jouer », repondu a la prochaine connexion (0 : aucun). */
    private static volatile int pending;

    private Profiles() {
    }

    private static synchronized JsonObject account() {
        if (data == null) {
            data = new JsonObject();
            try {
                if (Files.exists(FILE)) {
                    data = JsonParser.parseString(Files.readString(FILE, StandardCharsets.UTF_8)).getAsJsonObject();
                }
            } catch (IOException | RuntimeException exception) {
                // fichier illisible : reconstruit a la prochaine connexion
            }
        }
        String key = String.valueOf(Minecraft.getInstance().getUser().getProfileId());
        if (!data.has(key)) {
            data.add(key, new JsonObject());
        }
        return data.getAsJsonObject(key);
    }

    static synchronized int selected() {
        JsonObject account = account();
        int slot = account.has("selected") ? account.get("selected").getAsInt() : 1;
        return slot >= 1 && slot <= SLOTS && !locked(slot) ? slot : 1;
    }

    static synchronized void select(int slot) {
        account().addProperty("selected", slot);
        save();
    }

    /** @return {@code true} si le serveur a dit que ce profil n'a jamais servi */
    static synchronized boolean unused(int slot) {
        JsonObject account = account();
        return account.has("slots") && !account.getAsJsonObject("slots").has(String.valueOf(slot));
    }

    /** @return {@code true} si le serveur a dit que le grade du compte n'ouvre pas ce profil */
    static synchronized boolean locked(int slot) {
        JsonObject account = account();
        if (account.has("locked")) {
            for (var entry : account.getAsJsonArray("locked")) {
                if (entry.getAsInt() == slot) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Ligne sous le nom du profil : grade requis, temps de jeu, ou « Nouveau profil ». */
    static synchronized String detail(int slot) {
        JsonObject account = account();
        if (locked(slot) || slot == 3 && !account.has("locked")) {
            return "Grade Divinité requis";
        }
        if (!account.has("slots")) {
            return "";
        }
        JsonObject slots = account.getAsJsonObject("slots");
        String key = String.valueOf(slot);
        if (!slots.has(key)) {
            return "Nouveau profil";
        }
        long seconds = slots.getAsJsonObject(key).get("playSeconds").getAsLong();
        return seconds / 3600 + " h " + seconds / 60 % 60 + " min";
    }

    /** Etat envoye par le serveur : {@code {"selected":n,"slots":{"1":{...}}}}. */
    static synchronized void read(String json) {
        try {
            JsonObject received = JsonParser.parseString(json).getAsJsonObject();
            JsonObject account = account();
            account.add("selected", received.get("selected"));
            account.add("slots", received.get("slots"));
            if (received.has("locked")) {
                account.add("locked", received.get("locked"));
            }
            save();
        } catch (RuntimeException ignored) {
            // message illisible : ignore
        }
    }

    static void request(int slot) {
        pending = slot;
    }

    /** @return le profil demande par le menu (0 : aucun), une seule fois */
    static int takeRequest() {
        int slot = pending;
        pending = 0;
        return slot;
    }

    private static void save() {
        try {
            Files.writeString(FILE, new Gson().toJson(data), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            // garde en memoire jusqu'a la fermeture du jeu
        }
    }
}
