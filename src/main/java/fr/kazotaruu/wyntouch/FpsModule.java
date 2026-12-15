package fr.kazotaruu.wyntouch;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Images par seconde du client. */
final class FpsModule implements HudModule {

    @Override
    public String id() {
        return "fps";
    }

    @Override
    public String label() {
        return "FPS";
    }

    @Override
    public boolean active() {
        return true;
    }

    @Override
    public int width(boolean preview) {
        return font().width(Minecraft.getInstance().getFps() + " FPS") + 10;
    }

    @Override
    public int height(boolean preview) {
        return 13;
    }

    @Override
    public void draw(GuiGraphicsExtractor g, int x, int y, boolean preview) {
        int fps = Minecraft.getInstance().getFps();
        String number = String.valueOf(fps);
        int color = fps >= 60 ? Panel.GREEN : fps >= 30 ? Panel.GOLD : Panel.RED;
        Panel.window(g, x, y, width(preview), height(preview));
        g.text(font(), number, x + 5, y + 3, color, false);
        g.text(font(), " FPS", x + 5 + font().width(number), y + 3, Panel.TEXT, false);
    }

    private static Font font() {
        return Minecraft.getInstance().font;
    }
}
