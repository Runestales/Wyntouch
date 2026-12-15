package fr.kazotaruu.wyntouch.mixin;

import fr.kazotaruu.wyntouch.WynTab;
import fr.kazotaruu.wyntouch.WynTouch;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Liste des joueurs aux couleurs des ecrans Atelier, sur les serveurs qui annoncent WynTouch. */
@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabOverlayMixin {

    @Shadow
    private @Nullable Component header;

    @Shadow
    private @Nullable Component footer;

    @Shadow
    private List<PlayerInfo> getPlayerInfos() {
        throw new AssertionError();
    }

    @Shadow
    public abstract Component getNameForDisplay(PlayerInfo info);

    @Inject(method = "extractContents", at = @At("HEAD"), cancellable = true)
    private void wyntouch$tab(GuiGraphicsExtractor graphics, int screenWidth, Scoreboard scoreboard, @Nullable Objective objective,
                              CallbackInfo info) {
        if (WynTouch.command() == null || !WynTouch.customTab()) {
            return;
        }
        WynTab.draw(graphics, screenWidth, getPlayerInfos(), header, footer, scoreboard, objective, this::getNameForDisplay);
        info.cancel();
    }
}
