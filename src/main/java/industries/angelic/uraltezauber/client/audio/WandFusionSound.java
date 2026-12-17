package industries.angelic.uraltezauber.client.audio;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.util.ResourceLocation;

import industries.angelic.uraltezauber.common.tile.TileEntityArcaneWorkbench;

public final class WandFusionSound extends MovingSound {

    private static final Set<TileEntityArcaneWorkbench> ACTIVE = Collections.newSetFromMap(new WeakHashMap<>());
    private final TileEntityArcaneWorkbench tile;

    private WandFusionSound(TileEntityArcaneWorkbench tile) {
        super(new ResourceLocation("uraltezauber", "block.arcane_workbench.fuse"));
        this.tile = tile;
        xPosF = tile.xCoord + .5F;
        yPosF = tile.yCoord + 1;
        zPosF = tile.zCoord + .5F;
        repeat = true;
        volume = .32F;
        field_147663_c = .8F;
    }

    public static void play(TileEntityArcaneWorkbench tile) {
        if (!ACTIVE.add(tile)) return;
        WandFusionSound sound = new WandFusionSound(tile);
        Minecraft.getMinecraft()
            .getSoundHandler()
            .playSound(sound);
    }

    @Override
    public void update() {
        field_147663_c = .8F + tile.assembly.progress(0) * .5F;
        if (!tile.assembly.working() || tile.isInvalid() || tile.getWorldObj() != Minecraft.getMinecraft().theWorld) {
            donePlaying = true;
            ACTIVE.remove(tile);
        }
    }
}
