package fr.kazotaruu.wyntouch;

import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinDef;
import com.sun.jna.ptr.IntByReference;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * L'application Spotify du joueur (Windows) : on lit le titre de sa fenetre (« Artiste - Morceau » pendant la lecture,
 * « Spotify... » en pause) et on lui envoie les commandes multimedia (lecture / pause, suivant, precedent). Rien n'est
 * envoye au serveur, et seule Spotify recoit les commandes.
 */
final class Spotify {

    static final int NEXT = 11;
    static final int PREVIOUS = 12;
    static final int PLAY_PAUSE = 14;
    private static final int WM_APPCOMMAND = 0x0319;
    private static final int SMTO_ABORTIFHUNG = 0x0002;

    /** Etat lu : Spotify ouvert, lecture en cours, et dernier morceau vu (vide s'il n'y en a pas encore eu). */
    record State(boolean open, boolean playing, String track) {
    }

    private record Window(WinDef.HWND handle, String title) {
    }

    private static final boolean WINDOWS = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows");
    private static volatile State state = new State(false, false, "");
    private static volatile WinDef.HWND window;
    private static ScheduledExecutorService worker;

    private Spotify() {
    }

    static State state() {
        return state;
    }

    /** Lance la surveillance (un fil a part : la recherche de la fenetre ne doit pas ralentir le jeu). */
    static synchronized void start() {
        if (!WINDOWS || worker != null) {
            return;
        }
        worker = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "WynTouch-Spotify");
            thread.setDaemon(true);
            return thread;
        });
        worker.scheduleWithFixedDelay(Spotify::refresh, 1, 1, TimeUnit.SECONDS);
    }

    /** Envoie une commande multimedia a Spotify, puis relit son titre. */
    static void send(int command) {
        ScheduledExecutorService run = worker;
        if (run == null) {
            return;
        }
        run.execute(() -> {
            WinDef.HWND target = window;
            if (target == null) {
                return;
            }
            try {
                User32.INSTANCE.SendMessageTimeout(target, WM_APPCOMMAND, new WinDef.WPARAM(0), new WinDef.LPARAM((long) command << 16),
                        SMTO_ABORTIFHUNG, 500, new WinDef.DWORDByReference());
            } catch (RuntimeException | LinkageError ignored) {
                // fenetre fermee entre-temps
            }
        });
        run.schedule(Spotify::refresh, 300, TimeUnit.MILLISECONDS);
    }

    private static void refresh() {
        try {
            Window found = find();
            if (found == null) {
                window = null;
                state = new State(false, false, "");
                return;
            }
            window = found.handle();
            String title = found.title();
            boolean playing = !title.startsWith("Spotify");
            state = new State(true, playing, playing ? title : state.track());
        } catch (RuntimeException | LinkageError error) {
            window = null;
            state = new State(false, false, "");
        }
    }

    /** Fenetre principale de Spotify : classe {@code Chrome_WidgetWin_*}, avec un titre, d'un processus Spotify.exe. */
    private static Window find() {
        Map<Integer, Boolean> spotify = new HashMap<>();
        Window[] found = new Window[1];
        User32.INSTANCE.EnumWindows((handle, data) -> {
            char[] buffer = new char[512];
            int length = User32.INSTANCE.GetClassName(handle, buffer, buffer.length);
            if (!new String(buffer, 0, Math.max(0, length)).startsWith("Chrome_WidgetWin")) {
                return true;
            }
            IntByReference pid = new IntByReference();
            User32.INSTANCE.GetWindowThreadProcessId(handle, pid);
            boolean ours = spotify.computeIfAbsent(pid.getValue(), id -> ProcessHandle.of(id)
                    .flatMap(process -> process.info().command())
                    .map(path -> path.toLowerCase(Locale.ROOT).endsWith("spotify.exe"))
                    .orElse(false));
            if (!ours) {
                return true;
            }
            length = User32.INSTANCE.GetWindowText(handle, buffer, buffer.length);
            if (length <= 0) {
                return true;
            }
            found[0] = new Window(handle, new String(buffer, 0, length));
            return false;
        }, null);
        return found[0];
    }
}
