package fr.kazotaruu.wyntouch.mixin;

import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;

/** Permet au mod de deplacer une case de conteneur (position affichee uniquement). */
@Mixin(Slot.class)
public abstract class SlotAccess implements fr.kazotaruu.wyntouch.SlotAccessApi {

    @Mutable
    @Final
    @Shadow
    public int x;

    @Mutable
    @Final
    @Shadow
    public int y;

    @Override
    public void wyntouch$set(int newX, int newY) {
        this.x = newX;
        this.y = newY;
    }

    @org.spongepowered.asm.mixin.Unique
    private boolean wyntouch$blank;

    @Override
    public void wyntouch$blank(boolean blank) {
        this.wyntouch$blank = blank;
    }

    @Override
    public boolean wyntouch$blank() {
        return wyntouch$blank;
    }
}
