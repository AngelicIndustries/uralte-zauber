package org.fentanylsolutions.uraltezauber.common.effect;

import net.minecraft.entity.EntityLivingBase;

import org.fentanylsolutions.uraltezauber.UralteZauber;

/** Beneficial Ice Shroud effect with the official sparkle-and-snow ambience. */
public final class PotionIceShroud extends PotionMagicEffect {

    public PotionIceShroud(int id) {
        super(id, false, 0, "potion.uraltezauber.ice_shroud", "textures/gui/potion_icons/ice_shroud.png");
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
    }

    @Override
    public void performEffect(EntityLivingBase entity, int amplifier) {
        if (entity.worldObj.isRemote) {
            UralteZauber.proxy.spawnIceShroudAmbient(entity);
        }
    }
}
