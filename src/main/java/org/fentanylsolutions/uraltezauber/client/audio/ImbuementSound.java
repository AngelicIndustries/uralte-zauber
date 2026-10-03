package org.fentanylsolutions.uraltezauber.client.audio;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.common.tile.TileEntityImbuementAltar;

/** One ritual's positional sound; cancellation stops it, successful completion keeps its natural tail. */
public final class ImbuementSound extends MovingSound {

    private final TileEntityImbuementAltar source;
    private final long ritualId;

    public ImbuementSound(TileEntityImbuementAltar source) {
        super(new ResourceLocation("uraltezauber:block.imbuement_altar.imbue"));
        this.source = source;
        ritualId = source.getRitualId();
        xPosF = source.xCoord + .5F;
        yPosF = source.yCoord + 1;
        zPosF = source.zCoord + .5F;
        volume = 1;
        field_147663_c = 1;
        repeat = false;
    }

    @Override
    public void update() {
        var world = source.getWorldObj();
        if (source.isInvalid() || world == null
            || world != Minecraft.getMinecraft().theWorld
            || !world.blockExists(source.xCoord, source.yCoord, source.zCoord)
            || world.getTileEntity(source.xCoord, source.yCoord, source.zCoord) != source
            || source.getRitualId() != ritualId
            || (!source.isActive() && !source.isRitualCompleted())) donePlaying = true;
    }
}
