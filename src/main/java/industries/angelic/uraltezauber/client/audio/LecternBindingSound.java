package industries.angelic.uraltezauber.client.audio;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.util.ResourceLocation;

import industries.angelic.uraltezauber.common.tile.TileEntityLectern;

/** The portal's rising note lasts only as long as the book is being read. */
public final class LecternBindingSound extends MovingSound {

    private final TileEntityLectern lectern;

    public LecternBindingSound(TileEntityLectern lectern) {
        super(new ResourceLocation("portal.trigger"));
        this.lectern = lectern;
        xPosF = lectern.xCoord + .5F;
        yPosF = lectern.yCoord + 1;
        zPosF = lectern.zCoord + .5F;
        // Compress the slow portal buildup into the 30-tick hold, leaving the chime to finish it.
        field_147663_c = 2;
        volume = 1;
        repeat = false;
    }

    @Override
    public void update() {
        if (!lectern.busy() || lectern.isInvalid() || lectern.getWorldObj() != Minecraft.getMinecraft().theWorld)
            donePlaying = true;
    }
}
