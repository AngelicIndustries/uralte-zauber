package org.fentanylsolutions.uraltezauber.client.audio;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.common.entity.EntityForcefield;

/** Positional loop tied to the entity, including expiry and world unload. */
public final class ForcefieldSound extends MovingSound {

    private final EntityForcefield source;

    public ForcefieldSound(EntityForcefield source) {
        super(new ResourceLocation("uraltezauber:entity.forcefield.ambient"));
        this.source = source;
        volume = 0.5F;
        field_147663_c = 1;
        repeat = true;
        update();
    }

    @Override
    public void update() {
        xPosF = (float) source.posX;
        yPosF = (float) source.posY;
        zPosF = (float) source.posZ;
        volume = 0.5F * source.appearance(0);
        if (source.isDead || source.worldObj != Minecraft.getMinecraft().theWorld) donePlaying = true;
    }
}
