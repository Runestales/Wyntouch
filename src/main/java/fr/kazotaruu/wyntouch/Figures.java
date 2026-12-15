package fr.kazotaruu.wyntouch;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartNames;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

/** Les personnages du menu (le joueur, une fois par profil), dessines en 3D par-dessus le decor. */
final class Figures {

    private static final int LIT = 0x00F000F0;
    /** Hauteur d'un modele de joueur, en unites de rendu (tete comprise). */
    private static final float MODEL_HEIGHT = 2.0f;

    /** Pose propre a chaque profil, conservee jusqu'au rendu differe du modele. Angles en radians. */
    record Figure(float x, float feet, boolean dark, float yaw, float pitch, float hover, float wave) {
    }

    static final class Motion {
        private float yaw;
        private float pitch;
        private float hover;
        private float greeting = 1;

        void wave() {
            greeting = 0;
        }

        Figure update(float dt, float x, float feet, float tall, int mouseX, int mouseY,
                      boolean active, boolean over, boolean dark) {
            float eye = feet - 0.87f * tall;
            float targetYaw = active ? 0.53f * (float) Math.atan2(x - mouseX, tall * 0.7f) : 0;
            float targetPitch = active ? 0.32f * (float) Math.atan2(mouseY - eye, tall * 0.7f) - 0.15f : 0;
            // Amortissement independant du nombre d'images par seconde.
            float follow = 1 - (float) Math.exp(-13 * dt);
            yaw += (targetYaw - yaw) * follow;
            pitch += (targetPitch - pitch) * follow;
            hover += ((over ? 1 : 0) - hover) * follow;
            greeting = Math.min(1, greeting + dt / 0.85f);
            float lift = Math.min(1, Math.min(greeting, 1 - greeting) * 4);
            float wave = lift * lift * (3 - 2 * lift) * (2.4f + 0.25f * (float) Math.sin(greeting * 6 * Math.PI));
            return new Figure(x, feet, dark, yaw, pitch, hover, wave);
        }
    }

    private static final class ProfileModel extends Model<Figure> {
        private final ModelPart head;
        private final ModelPart rightArm;
        private final ModelPart leftArm;

        ProfileModel(ModelPart root) {
            super(root, RenderTypes::entityTranslucent);
            head = root.getChild(PartNames.HEAD);
            rightArm = root.getChild(PartNames.RIGHT_ARM);
            leftArm = root.getChild(PartNames.LEFT_ARM);
        }

        @Override
        public void setupAnim(Figure figure) {
            super.setupAnim(figure);
            head.yRot = figure.yaw() * 0.75f;
            head.xRot = figure.pitch();
            head.zRot = 0.09f * figure.hover();
            leftArm.zRot = -0.07f - 0.09f * figure.hover();
            rightArm.zRot = -leftArm.zRot + figure.wave();
            rightArm.xRot = -0.12f * figure.wave();
        }
    }

    record State(List<Figure> figures, Model<Figure> player, PlayerSkin skin, float tilt, int x0, int y0, int x1, int y1, float scale,
            ScreenRectangle scissorArea, ScreenRectangle bounds) implements PictureInPictureRenderState {
    }

    private static Model<Figure> wide;
    private static Model<Figure> slim;

    private Figures() {
    }

    static void register() {
        PictureInPictureRendererRegistry.register(context -> new Renderer());
    }

    /**
     * Dessine les personnages sur un ecran de {@code width} x {@code height} ; {@code tall} : leur hauteur en pixels ;
     * {@code tilt} : plongee de la vue, en degres.
     */
    static void draw(GuiGraphicsExtractor g, int width, int height, float tall, float tilt, List<Figure> figures, PlayerSkin skin) {
        Minecraft minecraft = Minecraft.getInstance();
        if (wide == null) {
            wide = new ProfileModel(minecraft.getEntityModels().bakeLayer(ModelLayers.PLAYER));
            slim = new ProfileModel(minecraft.getEntityModels().bakeLayer(ModelLayers.PLAYER_SLIM));
        }
        Model<Figure> player = skin.model() == PlayerModelType.SLIM ? slim : wide;
        g.guiRenderState.addPicturesInPictureState(new State(List.copyOf(figures), player, skin, tilt, 0, 0, width, height,
                tall / MODEL_HEIGHT, null, new ScreenRectangle(0, 0, width, height)));
    }

    private static final class Renderer extends PictureInPictureRenderer<State> {

        @Override
        public Class<State> getRenderStateClass() {
            return State.class;
        }

        @Override
        protected String getTextureLabel() {
            return "wyntouch figures";
        }

        @Override
        protected void renderToTexture(State state, PoseStack pose, SubmitNodeCollector collector) {
            Minecraft.getInstance().gameRenderer.lighting().setupFor(Lighting.Entry.ENTITY_IN_UI);
            // Origine du rendu : bas au milieu de l'ecran, y vers le bas (le sens des modeles d'entite).
            for (Figure figure : state.figures()) {
                pose.pushPose();
                pose.translate((figure.x() - (state.x0() + state.x1()) / 2f) / state.scale(),
                        (figure.feet() - state.y1()) / state.scale(), 0);
                pose.rotateDegrees(Axis.XP, state.tilt() * 0.5f);
                pose.rotate(Axis.YP, figure.yaw() * 0.25f);
                pose.translate(0, -1.501f, 0);
                // La teinte assombrit le modele d'un profil jamais utilise (silhouette).
                collector.submitModel(state.player(), figure, pose,
                        RenderTypes.entityTranslucent(state.skin().body().texturePath()), LIT, OverlayTexture.NO_OVERLAY,
                        figure.dark() ? 0xFF26262E : 0xFFFFFFFF, null, 0);
                pose.popPose();
            }
        }
    }
}
