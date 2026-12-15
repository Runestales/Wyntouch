package fr.kazotaruu.wyntouch;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.blockentity.AbstractEndPortalRenderer;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;

/** Les trois surfaces de l'End, puis leurs reflets, sous les pieds des personnages. */
record MenuPortals(MenuCamera.View view, List<Figures.Figure> figures, int selected, float time,
                   ScreenRectangle bounds, GuiPipeline pipeline, TextureSetup textureSetup) implements GuiElementRenderState {
    private static final float HALF = 0.37f; // conserver le rebord vert du cadre de 1 x 1 bloc

    static void draw(GuiGraphicsExtractor g, MenuCamera.View view, List<Figures.Figure> figures,
                     int selected, float time) {
        var textures = Minecraft.getInstance().getTextureManager();
        var sky = textures.getTexture(AbstractEndPortalRenderer.END_SKY_LOCATION);
        var end = textures.getTexture(AbstractEndPortalRenderer.END_PORTAL_LOCATION);
        var setup = TextureSetup.doubleTexture(sky.textureView(), sky.sampler(), end.textureView(), end.sampler());
        var bounds = new ScreenRectangle(0, 0, g.guiWidth(), g.guiHeight());
        var poses = List.copyOf(figures);
        g.guiRenderState.addGuiElement(new MenuPortals(view, poses, selected, time, bounds, GuiPipeline.END_PORTAL, setup));
        g.guiRenderState.addGuiElement(new MenuPortals(view, poses, selected, time, bounds, GuiPipeline.DEFAULT, TextureSetup.noTexture()));
    }

    @Override
    public ScreenRectangle scissorArea() {
        return null;
    }

    @Override
    public void buildVertices(VertexConsumer out) {
        for (int slot = 1; slot <= figures.size(); slot++) {
            var back = view.edge(slot, HALF, HALF);
            var front = view.edge(slot, -HALF, HALF);
            if (pipeline == GuiPipeline.END_PORTAL) {
                quad(out, back, front, 0xFFFFFFFF, 0xFFFFFFFF);
            } else {
                float hover = figures.get(slot - 1).hover();
                int light = slot == selected ? 0xFFDA55 : hover > 0.1f ? 0xED8CFF : 0x57FFE0;
                int edge = light | (slot == selected ? 0xDC000000 : (int) (120 + 100 * hover) << 24);
                // Liseré lumineux sur les quatre bords, estompé vers le centre.
                var innerBack = view.edge(slot, 0.30f, 0.30f);
                var innerFront = view.edge(slot, -0.30f, 0.30f);
                quad(out, back, innerBack, edge, light);
                quad(out, innerFront, front, light, edge);
                vertex(out, back.left(), back.y(), edge);
                vertex(out, front.left(), front.y(), edge);
                vertex(out, innerFront.left(), innerFront.y(), light);
                vertex(out, innerBack.left(), innerBack.y(), light);
                vertex(out, innerBack.right(), innerBack.y(), light);
                vertex(out, innerFront.right(), innerFront.y(), light);
                vertex(out, front.right(), front.y(), edge);
                vertex(out, back.right(), back.y(), edge);
                glow(out, slot, light, hover);
                shadow(out, slot);
                sparks(out, slot, light);
            }
        }
    }

    /** La lumiere remonte derriere les chevilles sans masquer le cadre. */
    private void glow(VertexConsumer out, int slot, int light, float hover) {
        float unit = view.step() / 4;
        float x = view.x(slot);
        float y = view.feet() - 0.18f * unit;
        int intensity = slot == selected ? 144 : Math.round(84 + 42 * hover);
        int color = intensity << 24 | light;
        float dx = unit * 0.74f;
        float dy = unit * 0.37f;
        float lastX = x + dx;
        float lastY = y;
        for (int i = 1; i <= 16; i++) {
            double angle = -i * Math.PI / 8;
            float nextX = x + dx * (float) Math.cos(angle);
            float nextY = y + dy * (float) Math.sin(angle);
            vertex(out, x, y, color);
            vertex(out, lastX, lastY, light);
            vertex(out, nextX, nextY, light);
            vertex(out, x, y, color);
            lastX = nextX;
            lastY = nextY;
        }
    }

    private void shadow(VertexConsumer out, int slot) {
        var mid = view.edge(slot, 0, 0.33f);
        quad(out, view.edge(slot, 0.20f, 0.20f), mid, 0, 0xC0000010);
        quad(out, mid, view.edge(slot, -0.20f, 0.20f), 0xC0000010, 0);
    }

    private void sparks(VertexConsumer out, int slot, int light) {
        float unit = view.step() / 4;
        for (int i = 0; i < 10; i++) {
            double phase = (time * (0.50 + (i % 3) * 0.09) + i * 0.618 + slot * 0.23) % 1;
            float drift = (float) Math.sin(phase * 4 + i * 7 + slot);
            float x = view.x(slot) + unit * ((i % 2 == 0 ? 1 : -1) * (0.31f + 0.05f * (i % 4)) + drift * 0.07f);
            float y = view.feet() - unit * (float) (phase * (0.46 + 0.16 * (i % 4)));
            float glow = (float) Math.sin(phase * Math.PI);
            float r = unit * (i % 3 == 0 ? 0.031f : 0.017f) * glow;
            int color = (int) (glow * 235) << 24 | (i % 3 == 0 ? 0xC4FFF9 : light);
            vertex(out, x, y - 1.5f * r, color);
            vertex(out, x - r, y, color);
            vertex(out, x, y + 1.5f * r, color);
            vertex(out, x + r, y, color);
        }
    }

    private static void quad(VertexConsumer out, MenuCamera.Edge top, MenuCamera.Edge bottom, int a, int b) {
        vertex(out, top.left(), top.y(), a);
        vertex(out, bottom.left(), bottom.y(), b);
        vertex(out, bottom.right(), bottom.y(), b);
        vertex(out, top.right(), top.y(), a);
    }

    private static void vertex(VertexConsumer out, float x, float y, int color) {
        out.addVertex(x, y, 0).setColor(color);
    }
}
