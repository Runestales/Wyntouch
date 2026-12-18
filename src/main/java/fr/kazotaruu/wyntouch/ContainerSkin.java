package fr.kazotaruu.wyntouch;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Habillage d'un conteneur Interface : le meme ecran que les dialogues Atelier sans mod (memes cotes, couleurs et
 * boutons, maquette de 444 x 230 dessinee a 200 %), mais avec les vraies cases du jeu : tous les deplacements sont
 * natifs. Le serveur ouvre un coffre ; son titre (ou une annonce) porte {@link #MARK}, l'en-tete, {@link #SEP} et le nom.
 */
public final class ContainerSkin {

    public static final String MARK = "⁣⁢";
    public static final String SEP = "⁣⁤";

    public static final int WIDTH = 444;
    public static final int HEIGHT = 230;

    // Couleurs et cotes : celles de CraftSkin, CraftLayout et ChestView du plugin Interface.
    private static final int OUTLINE = 0xFF111113;
    private static final int BORDER = 0xFF4E4E54;
    private static final int WINDOW = 0xFF2D2D30;
    private static final int HEADER = 0xFF38383C;
    private static final int HEADER_HI = 0xFF46464B;
    private static final int TABS_BOX = 0xFF232326;
    private static final int TAB_ON = 0xFF4B4B51;
    private static final int TAB_ON_HI = 0xFF606067;
    private static final int PANEL = 0xFF262629;
    private static final int PANEL_EDGE = 0xFF3C3C41;
    private static final int STRIP = 0xFF3A3A3F;
    private static final int STRIP_HI = 0xFF48484E;
    private static final int CELL_FILL = 0xFF333337;
    private static final int CELL_HI = 0xFF404045;
    private static final int CELL_LO = 0xFF1F1F22;
    private static final int BUTTON_FILL = 0xFF3D3D42;
    private static final int BUTTON_HI = 0xFF505056;
    private static final int BUTTON_LO = 0xFF26262A;
    private static final int INSET = 0xFF1D1D20;
    private static final int SELECT = 0xFFB8B8C0;
    private static final int GREEN = 0xFF3E9E48;
    private static final int GREEN_HI = 0xFF5CC266;
    private static final int GREEN_LO = 0xFF276B2E;
    private static final int TEXT = 0xFFD8D8DC;
    private static final int MUTED = 0xFF8C8C92;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int GOLD = 0xFFFCC829;

    private static final int PANEL_Y = 26;
    private static final int PANEL_H = 200;
    private static final int LEFT_X = 3;
    private static final int LEFT_W = 190;
    private static final int RIGHT_X = 196;
    private static final int RIGHT_W = 245;
    private static final int INNER_X = 203;
    private static final int INNER_RIGHT = 436;
    private static final int BAR_Y = 195;
    private static final int STEP = 18;
    private static final int INV_X = 17;
    private static final int INV_ICONS_Y = 54;
    private static final int INV_MAIN_Y = 82;
    private static final int INV_HOTBAR_Y = 145;
    private static final int INV_SHULKER_Y = 172;
    private static final int CHEST_X = 238;
    private static final int CHEST_Y = 64;
    private static final int HIDDEN = -10000;
    private static final int[] ARMOR_Y = {44, 89, 134, 179};
    private static final int MANNEQUIN_X = 252;

    private ContainerSkin() {
    }

    // ------------------------------------------------------------------ annonces du serveur

    /** @return {@code true} si ce titre est celui d'un conteneur Interface */
    public static boolean ours(Component title) {
        return title != null && title.getString().startsWith(MARK) && WynTouch.command() != null;
    }

    /** @return {@code true} pour les ecrans de conteneur que le mod sait habiller */
    public static boolean supports(Object screen) {
        return screen instanceof net.minecraft.client.gui.screens.inventory.ContainerScreen
                || screen instanceof net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen
                || screen instanceof net.minecraft.client.gui.screens.inventory.HopperScreen
                || screen instanceof net.minecraft.client.gui.screens.inventory.DispenserScreen;
    }

    private static volatile String pendingRaw;
    private static volatile long pendingUntil;
    /** Onglet « Assortis » choisi. */
    private static boolean matching;

    /**
     * Le serveur annonce qu'il ouvre un conteneur du jeu (coffre de l'Ender...) a habiller : en-tete, SEP, nom. Valable
     * quelques secondes ; l'ecran qui s'ouvre ensuite prend le fond Interface.
     */
    public static void hint(String text) {
        controls = List.of();
        pendingRaw = MARK + "0" + (text == null ? "" : text);
        pendingUntil = System.currentTimeMillis() + 4000;
    }

    /** @return le titre Interface a utiliser pour cet ecran (marqueur dans le titre, ou annonce recente), sinon {@code null} */
    public static String resolve(Component title) {
        if (WynTouch.command() == null) {
            return null;
        }
        matching = false;
        if (title != null && title.getString().startsWith(MARK)) {
            return title.getString();
        }
        String raw = pendingRaw;
        if (raw != null && System.currentTimeMillis() < pendingUntil) {
            pendingRaw = null;
            return raw + (raw.contains(SEP) ? "" : SEP + (title == null ? "" : title.getString()));
        }
        return null;
    }

    private static String[] parts(String raw) {
        String rest = raw.substring(Math.min(raw.length(), MARK.length() + 1));
        int sep = rest.indexOf(SEP);
        return sep < 0 ? new String[] {"", rest} : new String[] {rest.substring(0, sep), rest.substring(sep + SEP.length())};
    }

    /** Un bouton du serveur : icone, nom et lignes d'infobulle. */
    private record Control(int index, ItemStack icon, String name, List<String> lore) {

        String plain() {
            return name.replaceAll("&#[0-9a-fA-F]{6}|&.", "");
        }
    }

    private static volatile List<Control> controls = List.of();

    /** Efface les boutons (fermeture, deconnexion). */
    public static void clear() {
        controls = List.of();
    }

    /** Lit les boutons envoyes par le serveur : {@code numero TAB icone TAB nom TAB lignes (separees par U+0001)}. */
    public static void readControls(String text) {
        List<Control> out = new ArrayList<>();
        for (String line : (text == null ? "" : text).split("\n")) {
            String[] part = line.split("\t", -1);
            if (part.length < 4) {
                continue;
            }
            ItemStack icon = ItemStack.EMPTY;
            try {
                if (part[1].startsWith("m:")) {
                    icon = new ItemStack(Items.PAPER);
                    icon.set(DataComponents.ITEM_MODEL, net.minecraft.resources.Identifier.parse(part[1].substring(2)));
                } else if (part[1].startsWith("v:")) {
                    icon = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM
                            .getValue(net.minecraft.resources.Identifier.parse(part[1].substring(2))));
                }
            } catch (RuntimeException ignored) {
                icon = new ItemStack(Items.PAPER);
            }
            List<String> lore = part[3].isEmpty() ? List.of() : List.of(part[3].split("\u0001"));
            out.add(new Control(out.size(), icon, part[2], lore));
        }
        controls = List.copyOf(out);
    }

    // ------------------------------------------------------------------ raretes

    private record Rarity(int edge, int fill, String chars, List<String> styles) {
    }

    private static final List<Rarity> RARITIES = new java.util.concurrent.CopyOnWriteArrayList<>();

    public static void clearRarities() {
        RARITIES.clear();
    }

    /** Ligne du serveur : {@code contour;fond;caracteres (hexa, virgules);styles d'infobulle (virgules)}. */
    public static void readRarity(String text) {
        try {
            String[] part = text.split(";", -1);
            StringBuilder chars = new StringBuilder();
            for (String hex : part[2].split(",")) {
                if (!hex.isEmpty()) {
                    chars.appendCodePoint(Integer.parseInt(hex, 16));
                }
            }
            RARITIES.add(new Rarity(0xFF000000 | Integer.parseInt(part[0], 16), 0xFF000000 | Integer.parseInt(part[1], 16),
                    chars.toString(), part[3].isEmpty() ? List.of() : List.of(part[3].split(","))));
        } catch (RuntimeException ignored) {
            // ligne illisible : case sans couleur
        }
    }

    private static Rarity rarity(ItemStack stack) {
        if (stack.isEmpty() || RARITIES.isEmpty()) {
            return null;
        }
        var lore = stack.get(DataComponents.LORE);
        if (lore != null) {
            for (Component line : lore.lines()) {
                String plain = line.getString();
                for (Rarity r : RARITIES) {
                    for (int i = 0; i < r.chars.length(); i++) {
                        if (plain.indexOf(r.chars.charAt(i)) >= 0) {
                            return r;
                        }
                    }
                }
            }
        }
        var style = stack.get(DataComponents.TOOLTIP_STYLE);
        if (style != null) {
            for (Rarity r : RARITIES) {
                if (r.styles.contains(style.toString())) {
                    return r;
                }
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ disposition

    private static boolean is(ItemStack stack, String id) {
        return !stack.isEmpty() && net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().equals(id);
    }

    private static int topCount(AbstractContainerMenu menu) {
        return Math.max(0, menu.slots.size() - 36);
    }

    private static Control control(String name) {
        for (Control c : controls) {
            if (c.plain().equals(name)) {
                return c;
            }
        }
        return null;
    }

    /** 0 : coffre ; 1 : /inventaire (armure a droite) ; 2 : /inventaire avec une boite de Shulker ouverte. */
    public static int layout(AbstractContainerMenu menu) {
        if (topCount(menu) < 45) {
            return 0;
        }
        return control("Retour") != null ? 2 : control("Boîtes de Shulker") != null ? 1 : 0;
    }

    /** Replace les cases : inventaire a gauche, stockage (ou armure) a droite. @return disposition employee */
    public static int relocate(AbstractContainerMenu menu) {
        int layout = layout(menu);
        int top = topCount(menu);
        for (Slot slot : menu.slots) {
            int i = slot.index;
            int x = HIDDEN;
            int y = HIDDEN;
            boolean blank = false;
            if (i >= top) {
                int j = i - top;
                x = INV_X + (j % 9) * STEP + 1;
                y = (j < 27 ? INV_MAIN_Y + (j / 9) * STEP : INV_HOTBAR_Y) + 1;
            } else if (layout == 0) {
                x = CHEST_X + (i % 9) * STEP + 1;
                y = CHEST_Y + (i / 9) * STEP + 1;
            } else if (i >= 9 && i < 18) {
                x = INV_X + (i - 9) * STEP + 1;
                y = INV_SHULKER_Y + 1;
            } else if (layout == 1 && i < 5) {
                x = (i < 4 ? INNER_X + 2 : MANNEQUIN_X + 128) + 12;
                y = ARMOR_Y[i < 4 ? i : 0] + 12;
            } else if (layout == 2 && i >= 18 && i < 45) {
                x = CHEST_X + ((i - 18) % 9) * STEP + 1;
                y = CHEST_Y + ((i - 18) / 9) * STEP + 1;
            }
            ((SlotAccessApi) (Object) slot).wyntouch$set(x, y);
            ((SlotAccessApi) (Object) slot).wyntouch$blank(blank);
        }
        return layout;
    }

    // ------------------------------------------------------------------ boutons

    private enum Kind { TAB_ALL, TAB_MATCHING, CLOSE, CONTROL, TAKE_ALL, ICON, PANEL, ARROW }

    /** Zone cliquable ou dessinee ; {@code control} : bouton du serveur (ou {@code null}). */
    private record Zone(Kind kind, int x, int y, int w, int h, Control control, boolean on, String label) {

        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private record Parts(List<Zone> zones, Control info, int rows) {
    }

    private static int storageCount(AbstractContainerMenu menu, int layout) {
        int from = layout == 2 ? 18 : 0;
        int to = layout == 2 ? 45 : layout == 1 ? 0 : topCount(menu);
        int used = 0;
        for (int i = from; i < to; i++) {
            if (!menu.slots.get(i).getItem().isEmpty()) {
                used++;
            }
        }
        return used;
    }

    private static int playerCount(AbstractContainerMenu menu) {
        int used = 0;
        for (int i = topCount(menu); i < menu.slots.size(); i++) {
            if (!menu.slots.get(i).getItem().isEmpty()) {
                used++;
            }
        }
        return used;
    }

    private static boolean matches(AbstractContainerMenu menu, ItemStack stack) {
        for (int i = 0; i < topCount(menu); i++) {
            ItemStack other = menu.slots.get(i).getItem();
            if (!other.isEmpty() && ItemStack.isSameItem(stack, other)) {
                return true;
            }
        }
        return false;
    }

    private static int tabWidth(int content) {
        int w = Math.max(24, content);
        return Math.min(120, 24 + ((w - 24 + 3) / 4) * 4);
    }

    /** Toutes les zones de boutons de l'ecran, dans l'ordre de dessin. */
    private static Parts parts(AbstractContainerMenu menu) {
        Font font = Minecraft.getInstance().font;
        int layout = layout(menu);
        int top = topCount(menu);
        int rows = layout == 2 ? 3 : Math.max(1, Math.min(6, (top + 8) / 9));
        List<Zone> zones = new ArrayList<>();
        zones.add(new Zone(Kind.CLOSE, 425, 3, 17, 17, null, false, ""));

        Control previous = null;
        Control next = null;
        Control info = null;
        Control deposit = null;
        Control primary = null;
        Control back = null;
        List<Control> icons = new ArrayList<>();
        List<Control> panel = new ArrayList<>();
        for (Control c : controls) {
            String name = c.plain();
            if (name.equals("Page précédente")) {
                previous = c;
            } else if (name.equals("Page suivante")) {
                next = c;
            } else if (name.equals("Tout déposer")) {
                deposit = c;
            } else if (c.icon().is(Items.BOOK) && c.index() == controls.size() - 1) {
                info = c;
            } else if (is(c.icon(), "lime_dye") || is(c.icon(), "gray_dye")) {
                primary = c;
            } else if (name.equals("Retour")) {
                back = c;
            } else if (name.equals("Ranger") || name.equals("Trier mon inventaire")) {
                icons.add(c);
            } else if (!name.equals("Boîtes de Shulker")) {
                panel.add(c);
            }
        }

        // Onglets : seulement pour un coffre ou le serveur propose les boutons (pas pour un menu).
        if (!controls.isEmpty()) {
            int x = 75;
            String[] labels = {"Tout " + playerCount(menu), "Assortis " + matchingCount(menu)};
            for (int i = 0; i < (layout == 0 ? 2 : 1); i++) {
                int w = tabWidth(font.width(labels[i]) + 16);
                zones.add(new Zone(i == 0 ? Kind.TAB_ALL : Kind.TAB_MATCHING, x, 3, w, 17, null, (i == 1) == matching, labels[i]));
                x += w;
            }
        }

        // Boutons de la machine ou du coffre : deux colonnes sous les cases ; ce qui n'y tient pas rejoint les icones.
        int infoY = CHEST_Y + rows * STEP + 4;
        int by = infoY + Math.floorMod(8 - infoY, 9);
        if (back != null) {
            panel.add(back);
        }
        int column = 0;
        for (Control c : panel) {
            if (column == 2) {
                column = 0;
                by += 26;
                by += Math.floorMod(8 - by, 9);
            }
            if (layout == 1 || by + 22 > BAR_Y - 2) {
                icons.add(c);
                continue;
            }
            zones.add(new Zone(Kind.PANEL, INNER_X + column * ((INNER_RIGHT - INNER_X) / 2), by, (INNER_RIGHT - INNER_X) / 2, 22, c,
                    c.name().startsWith("&#4BEA52") || c.name().startsWith("&#4bea52"), c == back ? "Voir l'armure" : c.plain()));
            column++;
        }
        for (int i = 0; i < icons.size() && i < 8; i++) {
            zones.add(new Zone(Kind.ICON, 13 + i * 21, INV_ICONS_Y, 20, 20, icons.get(i), false, ""));
        }

        if (deposit != null) {
            zones.add(new Zone(Kind.CONTROL, LEFT_X + (LEFT_W - 84) / 2, BAR_Y, 84, 22, deposit, true, "Tout déposer"));
        }
        if (primary != null) {
            zones.add(new Zone(Kind.CONTROL, 320, BAR_Y, 116, 22, primary, is(primary.icon(), "lime_dye"), primary.plain()));
        } else if (deposit != null && layout == 0) {
            zones.add(new Zone(Kind.TAKE_ALL, 320, BAR_Y, 116, 22, null, storageCount(menu, 0) > 0, "Tout prendre"));
        }
        if (previous != null && next != null) {
            int right = RIGHT_X + RIGHT_W - 4;
            zones.add(new Zone(Kind.ARROW, right - 12, PANEL_Y + 2, 12, 12, next, true, ""));
            int stateWidth = font.width(state(menu, layout, info));
            zones.add(new Zone(Kind.ARROW, right - 15 - stateWidth - 15, PANEL_Y + 2, 12, 12, previous, false, ""));
        }
        return new Parts(zones, info, rows);
    }

    private static int matchingCount(AbstractContainerMenu menu) {
        int used = 0;
        for (int i = topCount(menu); i < menu.slots.size(); i++) {
            ItemStack stack = menu.slots.get(i).getItem();
            if (!stack.isEmpty() && matches(menu, stack)) {
                used++;
            }
        }
        return used;
    }

    /** Texte a droite du bandeau : page si le serveur en a plusieurs, sinon cases occupees. */
    private static String state(AbstractContainerMenu menu, int layout, Control info) {
        if (info != null && !info.lore().isEmpty()) {
            String page = info.lore().get(0).replaceAll("&#[0-9a-fA-F]{6}|&.", "");
            if (page.startsWith("Page ") && !page.equals("Page 1/1")) {
                return page;
            }
        }
        return storageCount(menu, layout) + "/" + (layout == 2 ? 27 : topCount(menu));
    }

    /** @return {@code true} si le clic a touche un bouton de l'ecran */
    public static boolean click(Screen screen, String raw, AbstractContainerMenu menu, double mx, double my) {
        for (Zone zone : parts(menu).zones()) {
            if (!zone.contains(mx, my)) {
                continue;
            }
            Minecraft minecraft = Minecraft.getInstance();
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
            switch (zone.kind()) {
                case CLOSE -> screen.onClose();
                case TAB_ALL -> matching = false;
                case TAB_MATCHING -> matching = true;
                case TAKE_ALL -> takeAll(menu);
                default -> {
                    if (net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(ControlPayload.TYPE)) {
                        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new ControlPayload(zone.control().index()));
                    }
                }
            }
            return true;
        }
        return false;
    }

    /** Maj + clic du jeu sur chaque case occupee du stockage. */
    private static void takeAll(AbstractContainerMenu menu) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gameMode == null || minecraft.player == null || !menu.getCarried().isEmpty()) {
            return;
        }
        for (int i = 0; i < topCount(menu); i++) {
            if (!menu.slots.get(i).getItem().isEmpty()) {
                minecraft.gameMode.handleContainerInput(menu.containerId, i, 0, ContainerInput.QUICK_MOVE, minecraft.player);
            }
        }
    }

    // ------------------------------------------------------------------ dessin

    /** Dessine l'ecran derriere les objets. */
    public static void drawBackground(GuiGraphicsExtractor g, String raw, AbstractContainerMenu menu, int left, int top) {
        Font font = Minecraft.getInstance().font;
        String[] text = parts(raw);
        int layout = layout(menu);
        Parts parts = parts(menu);
        g.pose().pushMatrix();
        g.pose().translate((float) left, (float) top);

        // Fenetre, bandeau, les deux panneaux.
        g.fill(0, 0, WIDTH - 1, HEIGHT, OUTLINE);
        g.fill(1, 1, WIDTH - 2, HEIGHT - 1, BORDER);
        g.fill(2, 2, WIDTH - 3, HEIGHT - 2, WINDOW);
        g.fill(2, 2, WIDTH - 3, 23, HEADER);
        g.fill(2, 2, WIDTH - 3, 3, HEADER_HI);
        g.fill(2, 23, WIDTH - 3, 24, OUTLINE);
        panel(g, LEFT_X, PANEL_Y, LEFT_W, PANEL_H);
        panel(g, RIGHT_X, PANEL_Y, RIGHT_W, PANEL_H);

        g.text(font, Component.literal(text[0]).withStyle(ChatFormatting.BOLD), 8, 8, GOLD, false);
        g.text(font, "Inventaire", LEFT_X + 6, PANEL_Y + 5, WHITE, false);
        String count = String.valueOf(playerCount(menu));
        g.text(font, count, LEFT_X + LEFT_W - 6 - font.width(count), PANEL_Y + 5, MUTED, false);

        for (Slot slot : menu.slots) {
            if (slot.x > HIDDEN && !(layout != 0 && slot.index < 5)) {
                cell(g, slot.x - 1, slot.y - 1, rarity(slot.getItem()));
            }
        }

        if (layout == 1) {
            armor(g, font, menu);
        } else {
            chest(g, font, menu, layout, parts, text[1]);
        }
        if (layout != 0) {
            String hint = layout == 2 ? "Maj + clic pour le déposer dans la boîte" : "Clique un objet pour le déplacer";
            g.text(font, font.plainSubstrByWidth(hint, LEFT_W - 20), LEFT_X + 10, BAR_Y + 8, MUTED, false);
        }
        zones(g, font, parts);
        g.pose().popMatrix();

        if (layout == 1) {
            mannequin(g, left, top);
        }
    }

    /** Panneau droit d'un coffre : nom, etat, phrase d'aide, cases vides au-dela du conteneur, lignes d'information. */
    private static void chest(GuiGraphicsExtractor g, Font font, AbstractContainerMenu menu, int layout, Parts parts, String name) {
        String title = name;
        if (layout == 2) {
            for (int i = 9; i < 18; i++) {
                ItemStack box = menu.slots.get(i).getItem();
                var lore = box.get(DataComponents.LORE);
                if (lore != null && lore.lines().stream().anyMatch(line -> line.getString().equals("Ouverte"))) {
                    title = box.getHoverName().getString();
                }
            }
        }
        g.text(font, font.plainSubstrByWidth(title, RIGHT_W - 90), RIGHT_X + 6, PANEL_Y + 5, WHITE, false);
        String state = state(menu, layout, parts.info());
        boolean arrows = parts.zones().stream().anyMatch(z -> z.kind() == Kind.ARROW);
        g.text(font, state, RIGHT_X + RIGHT_W - 4 - (arrows ? 15 : 0) - font.width(state), PANEL_Y + 5, GOLD, false);
        // Un menu (aucun bouton du serveur) n'a pas de phrase d'aide de coffre.
        if (!controls.isEmpty()) {
            g.text(font, storageCount(menu, layout) == 0 ? "Vide : clique un objet à gauche" : "Clique une case pour prendre ses objets",
                    INNER_X, 50, MUTED, false);
        }
        int storage = layout == 2 ? 27 : topCount(menu);
        for (int i = storage; i < parts.rows() * 9; i++) {
            cell(g, CHEST_X + (i % 9) * STEP, CHEST_Y + (i / 9) * STEP, null);
        }
        if (parts.info() != null) {
            int y = CHEST_Y + parts.rows() * STEP + 4;
            for (Zone zone : parts.zones()) {
                if (zone.kind() == Kind.PANEL) {
                    y = Math.max(y, zone.y() + 25);
                }
            }
            for (int i = 1; i < parts.info().lore().size() && y < BAR_Y - 8; i++, y += 11) {
                g.text(font, colored(parts.info().lore().get(i), MUTED), INNER_X, y, MUTED, false);
            }
        }
    }

    /** Panneau droit de /inventaire : armure en colonne, mannequin, vie et totaux. */
    private static void armor(GuiGraphicsExtractor g, Font font, AbstractContainerMenu menu) {
        var player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        g.text(font, "Armure", RIGHT_X + 6, PANEL_Y + 5, WHITE, false);
        String points = player.getArmorValue() + " pts";
        g.text(font, points, RIGHT_X + RIGHT_W - 6 - font.width(points), PANEL_Y + 5, GOLD, false);
        for (int i = 0; i < 5; i++) {
            int x = i < 4 ? INNER_X + 2 : MANNEQUIN_X + 128;
            int y = ARMOR_Y[i < 4 ? i : 0];
            g.fill(x, y, x + 40, y + 40, CELL_LO);
            g.fill(x + 1, y + 1, x + 39, y + 39, BORDER);
            g.fill(x + 2, y + 2, x + 38, y + 38, INSET);
            Slot slot = menu.slots.get(i);
            ((SlotAccessApi) (Object) slot).wyntouch$blank(is(slot.getItem(), "gray_stained_glass_pane"));
        }
        int mx = MANNEQUIN_X;
        inset(g, mx, ARMOR_Y[0], 120, 129);
        inset(g, mx, ARMOR_Y[3], 120, 40);
        float max = player.getMaxHealth();
        g.text(font, "Vie", mx + 6, ARMOR_Y[3] + 5, MUTED, false);
        // Le serveur met dans l'objet de la case 6 la vie reelle (le client la voit ramenee a 20) et les stats du joueur :
        // lore = [armure, "Vie x / y", puis une ligne par stat]. Sans lui (autre serveur), la vie du client.
        String serverHealth = null;
        java.util.List<String> stats = new java.util.ArrayList<>();
        if (menu.slots.size() > 6) {
            ItemStack info = menu.slots.get(6).getItem();
            var lore = is(info, "red_dye") ? info.get(net.minecraft.core.component.DataComponents.LORE) : null;
            if (lore != null) {
                for (int i = 1; i < lore.lines().size(); i++) {
                    String line = lore.lines().get(i).getString();
                    if (line.startsWith("Vie ")) {
                        serverHealth = line.substring(4);
                    } else {
                        stats.add(line);
                    }
                }
            }
        }
        String health = serverHealth != null ? serverHealth : hearts(player.getHealth()) + " / " + hearts(max);
        g.text(font, health, mx + 114 - font.width(health), ARMOR_Y[3] + 5, WHITE, false);
        g.fill(mx + 5, ARMOR_Y[3] + 21, mx + 115, ARMOR_Y[3] + 31, OUTLINE);
        g.fill(mx + 6, ARMOR_Y[3] + 22, mx + 114, ARMOR_Y[3] + 30, INSET);
        int bar = (int) Math.round(Math.max(0, Math.min(1, max <= 0 ? 0 : player.getHealth() / max)) * 108);
        g.fill(mx + 6, ARMOR_Y[3] + 22, mx + 6 + bar, ARMOR_Y[3] + 30, 0xFFD8283C);
        g.fill(mx + 6, ARMOR_Y[3] + 22, mx + 6 + bar, ARMOR_Y[3] + 23, 0xFFFF6B7D);
        g.fill(mx + 6, ARMOR_Y[3] + 29, mx + 6 + bar, ARMOR_Y[3] + 30, 0xFF8E1424);
        double toughness = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR_TOUGHNESS);
        g.text(font, "Armure " + player.getArmorValue(), mx + 128, ARMOR_Y[1] + 6, TEXT, false);
        g.text(font, "Robust. " + (int) Math.round(toughness), mx + 128, ARMOR_Y[1] + 18, TEXT, false);
        for (int i = 0; i < stats.size() && i < 6; i++) {
            g.text(font, stats.get(i), mx + 128, ARMOR_Y[1] + 34 + i * 12, TEXT, false);
        }
    }

    private static String hearts(float points) {
        double value = points / 2.0;
        return value == Math.floor(value) ? String.valueOf((long) value) : String.format(java.util.Locale.FRANCE, "%.1f", value);
    }

    /**
     * Le joueur au milieu du panneau d'armure. Les portraits ignorent la mise a l'echelle : la zone est donnee en
     * coordonnees de la fenetre, et l'orientation calculee ici (la tete suit la souris).
     */
    private static void mannequin(GuiGraphicsExtractor g, int left, int top) {
        var player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        double f = ScreenZoom.factor();
        int x0 = (int) Math.round((left + MANNEQUIN_X) * f);
        int y0 = (int) Math.round((top + ARMOR_Y[0]) * f);
        int x1 = (int) Math.round((left + MANNEQUIN_X + 120) * f);
        int y1 = (int) Math.round((top + ARMOR_Y[0] + 129) * f);
        float size = (float) ((y1 - y0) * 0.43);
        var dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        var state = dispatcher.getRenderer(player).createRenderState(player, 1.0f);
        state.shadowPieces.clear();
        state.outlineColor = 0;
        var living = state instanceof net.minecraft.client.renderer.entity.state.LivingEntityRenderState l ? l : null;
        if (living != null) {
            living.boundingBoxWidth /= living.scale;
            living.boundingBoxHeight /= living.scale;
            living.eyeHeight /= living.scale;
            living.scale = 1.0f;
        }
        float lift = state.boundingBoxHeight / 2.0f + 0.0625f;
        float xAngle = (float) Math.atan(((x0 + x1) / 2.0 - g.mouseX() * f) / (40.0 * f));
        float yAngle = (float) Math.atan(((y0 + y1) / 2.0 + (lift - state.eyeHeight) * size - g.mouseY() * f) / (40.0 * f));
        var rotation = new org.joml.Quaternionf().rotateZ((float) Math.PI);
        var tilt = new org.joml.Quaternionf().rotateX(yAngle * 20.0f * ((float) Math.PI / 180));
        rotation.mul(tilt);
        if (living != null) {
            living.bodyRot = 180.0f + xAngle * 20.0f;
            living.yRot = xAngle * 20.0f;
            living.xRot = -yAngle * 20.0f;
        }
        g.entity(state, size, new org.joml.Vector3f(0, lift, 0), rotation, tilt, x0, y0, x1, y1);
    }

    private static void zones(GuiGraphicsExtractor g, Font font, Parts parts) {
        for (Zone zone : parts.zones()) {
            int x = zone.x();
            int y = zone.y();
            switch (zone.kind()) {
                case CLOSE -> {
                    button(g, x, y, 17, 17, BUTTON_FILL, BUTTON_HI, BUTTON_LO);
                    for (int i = 0; i < 7; i++) {
                        g.fill(x + 5 + i, y + 5 + i, x + 6 + i, y + 6 + i, WHITE);
                        g.fill(x + 11 - i, y + 5 + i, x + 12 - i, y + 6 + i, WHITE);
                    }
                }
                case TAB_ALL, TAB_MATCHING -> {
                    g.fill(x, y, x + zone.w(), y + 17, zone.on() ? TAB_ON : TABS_BOX);
                    if (zone.on()) {
                        g.fill(x, y, x + zone.w(), y + 1, TAB_ON_HI);
                    }
                    int space = zone.label().lastIndexOf(' ');
                    String label = zone.label().substring(0, space + 1);
                    int tx = x + (zone.w() - font.width(zone.label())) / 2;
                    g.text(font, label, tx, y + 5, zone.on() ? WHITE : TEXT, false);
                    g.text(font, zone.label().substring(space + 1), tx + font.width(label), y + 5, zone.on() ? TEXT : MUTED, false);
                }
                case ICON -> {
                    cellBox(g, x, y, 20);
                    g.item(zone.control().plain().equals("Ranger") ? new ItemStack(Items.HOPPER) : zone.control().icon(), x + 2, y + 2);
                }
                case PANEL -> {
                    cellBox(g, x, y, 22);
                    if (zone.on()) {
                        g.fill(x, y, x + 22, y + 22, 0x28B8B8C0);
                        g.outline(x, y, 22, 22, SELECT);
                    }
                    g.item(zone.control().icon(), x + 3, y + 3);
                    g.text(font, font.plainSubstrByWidth(zone.label(), zone.w() - 32), x + 26, y + 8, zone.on() ? 0xFF5ED46A : TEXT, false);
                }
                case CONTROL, TAKE_ALL -> {
                    if (zone.on()) {
                        button(g, x, y, zone.w(), 22, GREEN, GREEN_HI, GREEN_LO);
                    } else {
                        button(g, x, y, zone.w(), 22, BUTTON_LO, BUTTON_FILL, OUTLINE);
                    }
                    String label = font.plainSubstrByWidth(zone.label(), zone.w() - 8);
                    g.text(font, label, x + (zone.w() - font.width(label)) / 2, y + 8, zone.on() ? WHITE : MUTED, false);
                }
                case ARROW -> {
                    button(g, x, y, 12, 12, BUTTON_FILL, BUTTON_HI, BUTTON_LO);
                    for (int i = 0; i < 3; i++) {
                        int px = zone.on() ? x + 5 + i : x + 7 - i;
                        g.fill(px, y + 3 + i, px + 1, y + 9 - i, WHITE);
                    }
                }
            }
        }
    }

    /** Apres les objets, avant l'objet porte : voile des objets non assortis et infobulle du bouton survole. */
    public static void drawOverlay(GuiGraphicsExtractor g, String raw, AbstractContainerMenu menu, int left, int top) {
        g.nextStratum();
        if (matching && layout(menu) == 0) {
            for (int i = topCount(menu); i < menu.slots.size(); i++) {
                Slot slot = menu.slots.get(i);
                if (!slot.getItem().isEmpty() && !matches(menu, slot.getItem())) {
                    g.fill(left + slot.x, top + slot.y, left + slot.x + 16, top + slot.y + 16, 0xC0262629);
                }
            }
        }
        if (!menu.getCarried().isEmpty()) {
            return;
        }
        for (Zone zone : parts(menu).zones()) {
            if (zone.control() == null || !zone.contains(g.mouseX() - left, g.mouseY() - top)) {
                continue;
            }
            List<Component> lines = new ArrayList<>();
            lines.add(colored(zone.control().name(), WHITE));
            for (String line : zone.control().lore()) {
                lines.add(colored(line, 0xFFB5A9BC));
            }
            g.setComponentTooltipForNextFrame(Minecraft.getInstance().font, lines, g.mouseX(), g.mouseY());
        }
    }

    /** Texte du serveur ({@code &#RRGGBB} change la couleur, {@code &x} ignore) en composant colore. */
    private static Component colored(String text, int base) {
        Component plain = colors(text, base);
        String all = plain.getString();
        if (all.chars().noneMatch(ContainerSkin::nexoGlyph)) {
            return plain;
        }
        // Le texte recu a perdu la police des glyphes Nexo : ces caracteres la reprennent, en blanc (image d'origine).
        MutableComponent out = Component.empty();
        plain.visit((style, part) -> {
            int from = 0;
            for (int i = 0; i <= part.length(); i++) {
                boolean end = i == part.length();
                if (!end && !nexoGlyph(part.charAt(i))) {
                    continue;
                }
                if (i > from) {
                    out.append(Component.literal(part.substring(from, i)).withStyle(style));
                }
                if (!end) {
                    out.append(Component.literal(String.valueOf(part.charAt(i))).withStyle(style.withColor(0xFFFFFF)
                            .withFont(new net.minecraft.network.chat.FontDescription.Resource(
                                    net.minecraft.resources.Identifier.fromNamespaceAndPath("nexo", "default")))));
                }
                from = i + 1;
            }
            return java.util.Optional.<Boolean>empty();
        }, Boolean.FALSE, net.minecraft.network.chat.Style.EMPTY);
        return out;
    }

    /** Caracteres employes par les glyphes Nexo (syllabaires yi et voisins), absents des textes ordinaires. */
    private static boolean nexoGlyph(int c) {
        return c >= 0xA000 && c <= 0xABFF;
    }

    private static Component colors(String text, int base) {
        MutableComponent out = Component.empty();
        StringBuilder run = new StringBuilder();
        int color = base & 0xFFFFFF;
        String s = text == null ? "" : text;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '&' && i + 1 < s.length()) {
                if (!run.isEmpty()) {
                    final int shade = color;
                    out.append(Component.literal(run.toString()).withStyle(style -> style.withColor(shade)));
                    run.setLength(0);
                }
                if (s.charAt(i + 1) == '#' && i + 8 <= s.length() && s.substring(i + 2, i + 8).matches("[0-9a-fA-F]{6}")) {
                    color = Integer.parseInt(s.substring(i + 2, i + 8), 16);
                    i += 7;
                } else {
                    if (Character.toLowerCase(s.charAt(i + 1)) == 'r') {
                        color = base & 0xFFFFFF;
                    }
                    i++;
                }
            } else {
                run.append(c);
            }
        }
        if (!run.isEmpty()) {
            final int shade = color;
            out.append(Component.literal(run.toString()).withStyle(style -> style.withColor(shade)));
        }
        return out;
    }

    private static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, OUTLINE);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, PANEL_EDGE);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, PANEL);
        g.fill(x + 1, y + 1, x + w - 1, y + 15, STRIP);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, STRIP_HI);
        g.fill(x + 1, y + 15, x + w - 1, y + 16, OUTLINE);
    }

    private static void cellBox(GuiGraphicsExtractor g, int x, int y, int size) {
        g.fill(x, y, x + size, y + size, CELL_LO);
        g.fill(x + 1, y + 1, x + size - 1, y + size - 1, CELL_FILL);
        g.fill(x + 1, y + 1, x + size - 1, y + 2, CELL_HI);
    }

    /** Case de 17 px ; aux couleurs de la rarete de son objet s'il en a une. */
    private static void cell(GuiGraphicsExtractor g, int x, int y, Rarity rarity) {
        if (rarity == null) {
            cellBox(g, x, y, 17);
        } else {
            g.fill(x, y, x + 17, y + 17, rarity.edge());
            g.fill(x + 1, y + 1, x + 16, y + 16, rarity.fill());
        }
    }

    private static void inset(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, CELL_LO);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, INSET);
    }

    private static void button(GuiGraphicsExtractor g, int x, int y, int w, int h, int fill, int hi, int lo) {
        g.fill(x, y, x + w, y + h, OUTLINE);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, hi);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, lo);
    }
}
