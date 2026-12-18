package fr.kazotaruu.wyntouch;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import io.netty.buffer.Unpooled;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.networking.v1.ClientLoginNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * WynTouch : sur un serveur qui l'annonce (paquet {@code wyntouch:hello} envoye par le plugin Atelier), la touche
 * d'inventaire lance la commande du serveur ({@code /inventaire}) au lieu d'ouvrir l'inventaire vanilla, et deux
 * touches reglables (Options > Commandes > WynTouch) ouvrent le coffre de l'Ender et le sac. Sur les autres
 * serveurs, en creatif ou accroupi : inventaire vanilla ; les touches de raccourci ne font rien.
 *
 * <p>Annonce : 1re ligne = commande de l'inventaire, puis une ligne {@code id=commande} par raccourci.</p>
 */
public final class WynTouch implements ClientModInitializer {

    /** Commande annoncee par le serveur ({@code null} : serveur sans WynTouch). */
    private static volatile String command;
    /** Commandes des raccourcis annoncees par le serveur (enderchest, sac...). */
    private static volatile Map<String, String> shortcuts = Map.of();

    /** Glyphe de grade dessine comme une image : texture, taille de l'image, hauteur et ascent du glyphe. */
    public record GlyphImage(net.minecraft.resources.Identifier texture, int width, int height, int glyphHeight, int ascent) {
    }

    private static volatile Map<Integer, GlyphImage> glyphs = Map.of();

    /** @return glyphes dessines comme des images (annonce du serveur) */
    public static Map<Integer, GlyphImage> glyphs() {
        return glyphs;
    }

    /** Portee de l'ouverture a distance annoncee par le serveur (0 : desactivee). */
    private static volatile double remoteRange = 0;

    /** @return portee de l'ouverture a distance par clic molette (0 : desactivee) */
    public static double remoteRange() {
        return remoteRange;
    }

    private static KeyMapping enderChest;
    private static KeyMapping bag;
    private static KeyMapping quests;
    private static KeyMapping previousTrack;
    private static KeyMapping playPause;
    private static KeyMapping nextTrack;
    /** Editeur demande par la commande : ouvert au tick suivant, apres la fermeture du chat. */
    private static volatile boolean openEditor;

    /** Liste des joueurs aux couleurs d'Atelier (annonce : ligne {@code tab=false} pour la couper). */
    private static volatile boolean customTab = true;

    /** @return {@code true} si la liste des joueurs est redessinee */
    public static boolean customTab() {
        return customTab;
    }

    /** @return commande de la touche d'inventaire, ou {@code null} */
    public static String command() {
        return command;
    }

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("wyntouch", "main"));
        enderChest = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.wyntouch.enderchest",
                InputConstants.KEY_H, category));
        bag = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.wyntouch.bag",
                InputConstants.KEY_J, category));
        quests = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.wyntouch.quests",
                InputConstants.KEY_K, category));

        PayloadTypeRegistry.clientboundPlay().register(HelloPayload.TYPE, HelloPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(MannequinPayload.TYPE, MannequinPayload.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(MannequinPayload.TYPE, (payload, context) -> Mannequin.set(payload.shown()));
        Mannequin.register();
        PayloadTypeRegistry.clientboundPlay().register(QuestsPayload.TYPE, QuestsPayload.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(QuestsPayload.TYPE, (payload, context) -> QuestBoard.read(payload.text()));
        QuestBoard.register();
        Hud.add(new FpsModule());
        Hud.add(new StatsModule());
        Hud.add(new SpotifyModule());
        Hud.register();
        Figures.register();
        // Profils : etat envoye par le proxy, et reponse a la question posee pendant la connexion.
        PayloadTypeRegistry.clientboundPlay().register(ProfilesPayload.TYPE, ProfilesPayload.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(ProfilesPayload.TYPE, (payload, context) -> Profiles.read(payload.text()));
        ClientLoginNetworking.registerGlobalReceiver(Identifier.fromNamespaceAndPath("profils", "choose"),
                (client, handler, request, listeners) -> {
                    FriendlyByteBuf answer = new FriendlyByteBuf(Unpooled.buffer());
                    answer.writeByte(Profiles.takeRequest());
                    return CompletableFuture.completedFuture(answer);
                });
        // Sur l'ecran-titre du jeu (menu vanilla choisi) : un bouton pour revenir au menu RunesTales.
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof TitleScreen && !WynConfig.customMenu()) {
                Screens.getWidgets(screen).add(Button.builder(Component.literal("Menu RunesTales"), button -> {
                    WynConfig.setCustomMenu(true);
                    client.gui.setScreen(new HomeScreen());
                }).bounds(width - 106, 6, 100, 20).build());
            }
        });
        Spotify.start();
        previousTrack = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.wyntouch.previous", InputConstants.KEY_LEFT, category));
        playPause = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.wyntouch.playpause", InputConstants.KEY_DOWN, category));
        nextTrack = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.wyntouch.next", InputConstants.KEY_RIGHT, category));
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> dispatcher.register(
                ClientCommands.literal("modmenueditor").executes(command -> {
                    openEditor = true;
                    return 1;
                })));
        // Boutons du lecteur : cliquables quand le chat est ouvert.
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof ChatScreen)) {
                return;
            }
            ScreenMouseEvents.allowMouseClick(screen).register((open, event) -> {
                if (!event.isLeftMouse()) {
                    return true;
                }
                for (var entry : Hud.layout(open.width, open.height, false).entrySet()) {
                    if (entry.getKey() instanceof SpotifyModule && !WynConfig.moduleHidden(entry.getKey().id())
                            && SpotifyModule.click(entry.getValue(), event.x(), event.y())) {
                        return false;
                    }
                }
                return true;
            });
        });
        PayloadTypeRegistry.clientboundPlay().register(ControlsPayload.TYPE, ControlsPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ControlPayload.TYPE, ControlPayload.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(ControlsPayload.TYPE, (payload, context) -> ContainerSkin.readControls(payload.text()));
        PayloadTypeRegistry.clientboundPlay().register(SkinPayload.TYPE, SkinPayload.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(SkinPayload.TYPE, (payload, context) -> ContainerSkin.hint(payload.text()));
        PayloadTypeRegistry.serverboundPlay().register(KeysPayload.TYPE, KeysPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(RemotePayload.TYPE, RemotePayload.CODEC);
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> lastKeys = -1);
        ClientPlayNetworking.registerGlobalReceiver(HelloPayload.TYPE, (payload, context) -> read(payload.command()));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            Mannequin.set(false);
            QuestBoard.clear();
            StatsModule.clear();
            ContainerSkin.clear();
            command = null;
            remoteRange = 0;
            shortcuts = Map.of();
        });
        ClientTickEvents.END_CLIENT_TICK.register(WynTouch::tick);
    }

    private static void read(String text) {
        String[] lines = (text == null ? "" : text).split("\n");
        command = clean(lines.length > 0 ? lines[0] : "");
        Map<String, String> found = new HashMap<>();
        Map<Integer, GlyphImage> images = new HashMap<>();
        ContainerSkin.clearRarities();
        for (int i = 1; i < lines.length; i++) {
            int eq = lines[i].indexOf('=');
            if (eq > 0 && lines[i].startsWith("rarity:")) {
                ContainerSkin.readRarity(lines[i].substring(eq + 1));
            } else if (eq > 0 && lines[i].startsWith("glyph:")) {
                // glyph:<code hexa>=<texture>;<largeur>;<hauteur>;<hauteur du glyphe>;<ascent>
                try {
                    String[] part = lines[i].substring(eq + 1).split(";");
                    images.put(Integer.parseInt(lines[i].substring(6, eq), 16), new GlyphImage(
                            net.minecraft.resources.Identifier.parse(part[0]), Integer.parseInt(part[1]), Integer.parseInt(part[2]),
                            Integer.parseInt(part[3]), Integer.parseInt(part[4])));
                } catch (RuntimeException ignored) {
                    // ligne illisible : glyphe laisse a la police
                }
            } else if (eq > 0) {
                String value = clean(lines[i].substring(eq + 1));
                if (value != null) {
                    found.put(lines[i].substring(0, eq).trim(), value);
                }
            }
        }
        glyphs = Map.copyOf(images);
        try {
            remoteRange = Math.max(0, Double.parseDouble(found.getOrDefault("remote", "0")));
        } catch (NumberFormatException exception) {
            remoteRange = 0;
        }
        found.remove("remote");
        customTab = !"false".equalsIgnoreCase(found.getOrDefault("tab", "true"));
        found.remove("tab");
        found.remove("quests");
        shortcuts = Map.copyOf(found);
    }

    private static String clean(String value) {
        String v = value == null ? "" : value.trim();
        if (v.startsWith("/")) {
            v = v.substring(1);
        }
        return v.isEmpty() ? null : v;
    }

    /** Dernier etat des touches envoye au serveur (-1 : rien envoye depuis la connexion). */
    private static int lastKeys = -1;

    /** Envoie l'etat de Shift / Ctrl au serveur quand il change (Shift + clic dans les ecrans Atelier). */
    private static void sendKeys(Minecraft minecraft) {
        if (command == null || minecraft.getConnection() == null) {
            return;
        }
        int flags = (InputConstants.isKeyDown(InputConstants.KEY_LSHIFT) || InputConstants.isKeyDown(InputConstants.KEY_RSHIFT) ? 1 : 0)
                | (InputConstants.isKeyDown(InputConstants.KEY_LCONTROL) || InputConstants.isKeyDown(InputConstants.KEY_RCONTROL) ? 2 : 0)
                | (InputConstants.isKeyDown(InputConstants.KEY_LALT) || InputConstants.isKeyDown(InputConstants.KEY_RALT) ? 4 : 0)
                | 8 // 8 : ce mod sait habiller un conteneur Interface
                | 16; // 16 : ce mod affiche aussi les quetes secondaires et journalieres
        if (flags == lastKeys) {
            return;
        }
        if (ClientPlayNetworking.canSend(KeysPayload.TYPE)) {
            ClientPlayNetworking.send(new KeysPayload(flags));
            lastKeys = flags;
        }
    }

    /** Envoie tout de suite l'etat de Shift / Ctrl s'il a change (appele juste avant un clic de dialogue). */
    public static void flushKeys() {
        sendKeys(Minecraft.getInstance());
    }

    private static void tick(Minecraft minecraft) {
        sendKeys(minecraft);
        if (minecraft.gui.screen() instanceof TitleScreen && WynConfig.customMenu()) {
            minecraft.gui.setScreen(new HomeScreen());
        }
        run(minecraft, enderChest, "enderchest");
        run(minecraft, bag, "sac");
        media(previousTrack, Spotify.PREVIOUS);
        media(playPause, Spotify.PLAY_PAUSE);
        media(nextTrack, Spotify.NEXT);
        if (openEditor && minecraft.gui.screen() == null) {
            openEditor = false;
            minecraft.gui.setScreen(new ModMenuEditor());
        }
        while (quests.consumeClick()) {
            if (minecraft.gui.screen() == null) {
                WynConfig.setQuestsVisible(!WynConfig.questsVisible());
            }
        }
    }

    private static void media(KeyMapping key, int command) {
        while (key.consumeClick()) {
            Spotify.send(command);
        }
    }

    /** Appui sur un raccourci : sa commande, si le serveur l'a annoncee et qu'aucun ecran n'est ouvert. */
    private static void run(Minecraft minecraft, KeyMapping key, String id) {
        while (key.consumeClick()) {
            String cmd = shortcuts.get(id);
            if (cmd != null && minecraft.player != null && minecraft.getConnection() != null && minecraft.gui.screen() == null) {
                minecraft.getConnection().sendCommand(cmd);
            }
        }
    }
}
