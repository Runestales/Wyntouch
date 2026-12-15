package fr.kazotaruu.wyntouch;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureProvider2d;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.PlayerSkin;

/**
 * Menu principal RunesTales : la cour du chateau (photographie prise en jeu) et le joueur une fois par profil, debout sur
 * les trois dalles. Cliquer un personnage choisit le profil, « Jouer » le demande au serveur. « Menu vanilla » rend
 * l'ecran-titre du jeu (retenu dans la config).
 */
final class HomeScreen extends Screen {

    private static final Identifier COURT = Identifier.fromNamespaceAndPath("wyntouch", "textures/menu/court.png");
    private static final Identifier[] INTRO = new Identifier[MenuCamera.FRAMES];
    static {
        for (int i = 0; i < INTRO.length; i++) {
            INTRO[i] = Identifier.fromNamespaceAndPath("wyntouch", "textures/menu/intro/" + (i < 10 ? "0" : "") + i + ".png");
        }
    }

    /** Filtrage lineaire pour eviter le scintillement des details du decor pendant le zoom. */
    private static final TextureProvider2d SCENERY = new TextureProvider2d() {
        @Override
        public TextureResources createTexture(TextureContents contents, Identifier id) {
            return TextureResources.from2dImage(id::toString, contents.image(),
                    RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
        }
    };

    /** L'entree de camera n'est jouee qu'une fois par lancement du jeu. */
    private static boolean introSeen;
    private final MenuCamera camera = new MenuCamera(introSeen);
    private final Figures.Motion[] motions = new Figures.Motion[Profiles.SLOTS];
    private MenuCamera.View view;
    private boolean interactive;
    private float delta;
    private int loaded;

    private MenuLayout layout;
    private float portalTime;

    private Supplier<PlayerSkin> skin;

    HomeScreen() {
        super(Component.literal("RunesTales"));
        for (int i = 0; i < motions.length; i++) {
            motions[i] = new Figures.Motion();
        }
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    /** Pendant le chargement du jeu, repartir le decodage des PNG sur plusieurs rendus. */
    private boolean prepareIntro() {
        if (camera.arrived() || loaded == INTRO.length) {
            return true;
        }
        var textures = minecraft.getTextureManager();
        if (loaded == 0) {
            textures.registerProvider(MenuStyle.LOGO, SCENERY);
            textures.getTexture(MenuStyle.LOGO);
            textures.registerProvider(COURT, SCENERY);
            textures.getTexture(COURT);
        }
        int end = Math.min(loaded + 4, INTRO.length);
        while (loaded < end) {
            Identifier id = INTRO[loaded++];
            textures.registerProvider(id, SCENERY);
            textures.getTexture(id);
        }
        return loaded == INTRO.length;
    }

    @Override
    public void removed() {
        for (int i = 0; i < loaded; i++) {
            minecraft.getTextureManager().release(INTRO[i]);
        }
        loaded = 0;
        super.removed();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        boolean ready = prepareIntro() && minecraft.gui.overlay() == null && minecraft.isWindowActive()
                && minecraft.gui.screen() == this;
        delta = camera.advance(System.nanoTime(), ready);
        introSeen = camera.arrived();
        interactive = ready && introSeen;
        portalTime += delta;
        view = camera.view(width, height);
        layout = MenuLayout.fit(width, height);

        int index = (int) view.frame();
        drawFrame(g, index, 255);
        int alpha = (int) Math.round((view.frame() - index) * 255);
        if (alpha > 0) {
            drawFrame(g, index + 1, alpha);
        }
        g.fillGradient(0, 0, width, height / 3, 0xE219082D, 0x00140721);
        g.fillGradient(0, height * 2 / 3, width, height, 0x00140721, 0xF1130625);
    }

    private void drawFrame(GuiGraphicsExtractor g, int index, int alpha) {
        MenuCamera.Projection source = MenuCamera.project(index);
        float scale = view.step() / source.step();
        // La transformation garde les fractions de pixel, meme avec une grande echelle d'interface.
        g.pose().pushMatrix();
        g.pose().translate(view.center(), view.feet());
        g.pose().scale(scale, scale);
        g.pose().translate(-MenuCamera.WIDTH / 2f, -source.feet());
        g.blit(GuiPipeline.TEXTURED, index == INTRO.length ? COURT : INTRO[index], 0, 0, 0, 0,
                MenuCamera.WIDTH, MenuCamera.HEIGHT, MenuCamera.WIDTH, MenuCamera.HEIGHT, (alpha << 24) | 0xFFFFFF);
        g.pose().popMatrix();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        if (skin == null) {
            skin = minecraft.getSkinManager().createLookup(minecraft.getGameProfile(), true);
        }
        int selected = Profiles.selected();
        double mouseX = g.mouseX() / layout.scale();
        double mouseY = g.mouseY() / layout.scale();
        List<Figures.Figure> figures = new ArrayList<>();
        for (int slot = 1; slot <= Profiles.SLOTS; slot++) {
            boolean locked = Profiles.locked(slot);
            boolean over = interactive && layout.onProfile(view, slot, mouseX, mouseY);
            if (over) {
                g.requestCursor(locked ? CursorTypes.NOT_ALLOWED : CursorTypes.POINTING_HAND);
            }
            figures.add(motions[slot - 1].update(delta, view.x(slot), view.feet(), view.tall(), g.mouseX(), g.mouseY(),
                    interactive && !locked, over && !locked, Profiles.unused(slot) || locked));
        }
        MenuPortals.draw(g, view, figures, selected, portalTime);
        Figures.draw(g, width, height, view.tall(), view.tilt(), figures, skin.get());

        g.pose().pushMatrix();
        g.pose().scale(layout.scale(), layout.scale());
        MenuStyle.header(g, font, layout, minecraft.getUser().getName());
        if (camera.arrived()) {
            for (int slot = 1; slot <= Profiles.SLOTS; slot++) {
                MenuStyle.plate(g, font, layout.plate(view, slot), slot, Profiles.detail(slot),
                        slot == selected, figures.get(slot - 1).hover() > 0.1f, Profiles.locked(slot));
            }
            for (MenuStyle.Action action : MenuStyle.Action.values()) {
                Hud.Area area = layout.button(action);
                boolean over = interactive && area.contains(mouseX, mouseY);
                if (over) {
                    g.requestCursor(CursorTypes.POINTING_HAND);
                }
                MenuStyle.button(g, font, layout, action, over);
            }
        }
        g.pose().popMatrix();
    }

    private void activate(MenuStyle.Action action) {
        switch (action) {
            case SOLO -> minecraft.gui.setScreen(new SelectWorldScreen(this));
            case MULTI -> minecraft.gui.setScreen(new JoinMultiplayerScreen(this));
            case PLAY -> join(minecraft);
            case OPTIONS -> minecraft.gui.setScreen(new OptionsScreen(this, minecraft.options));
            case QUIT -> minecraft.stop();
            case VANILLA -> {
                WynConfig.setCustomMenu(false);
                minecraft.gui.setScreen(new net.minecraft.client.gui.screens.TitleScreen());
            }
        }
    }

    private void join(Minecraft client) {
        String address = WynConfig.menuServer();
        Profiles.request(Profiles.selected());
        ConnectScreen.startConnecting(this, client, ServerAddress.parseString(address),
                new ServerData("RunesTales", address, ServerData.Type.OTHER), false, null);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!event.isLeftMouse()) {
            return false;
        }
        if (!camera.arrived()) {
            // Un clic passe l'entree de camera.
            camera.skip();
            introSeen = true;
            return true;
        }
        if (!interactive) {
            return true;
        }
        double x = event.x() / layout.scale();
        double y = event.y() / layout.scale();
        for (MenuStyle.Action action : MenuStyle.Action.values()) {
            if (layout.button(action).contains(x, y)) {
                click();
                activate(action);
                return true;
            }
        }
        for (int slot = 1; slot <= Profiles.SLOTS; slot++) {
            if (layout.onProfile(view, slot, x, y) && !Profiles.locked(slot)) {
                click();
                if (doubleClick && Profiles.selected() == slot) {
                    join(Minecraft.getInstance());
                } else {
                    Profiles.select(slot);
                    motions[slot - 1].wave();
                }
                return true;
            }
        }
        return false;
    }

    private static void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
    }
}
