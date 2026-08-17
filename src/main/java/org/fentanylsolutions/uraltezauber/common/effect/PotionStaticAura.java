package org.fentanylsolutions.uraltezauber.common.effect;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.attributes.BaseAttributeMap;

import org.fentanylsolutions.uraltezauber.UralteZauber;

/** Beneficial Static Aura effect with the original persistent electric sparks. */
public final class PotionStaticAura extends PotionMagicEffect {

    public PotionStaticAura(int id) {
        super(id, false, 0, "potion.uraltezauber.static_aura", "textures/gui/potion_icons/static_aura.png");
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
    }

    @Override
    public void applyAttributesModifiersToEntity(EntityLivingBase entity, BaseAttributeMap attributes, int amplifier) {
        super.applyAttributesModifiersToEntity(entity, attributes, amplifier);
        PotionEffectNetworkSync.broadcastApplied(this, entity);
    }

    @Override
    public void removeAttributesModifiersFromEntity(EntityLivingBase entity, BaseAttributeMap attributes,
        int amplifier) {
        super.removeAttributesModifiersFromEntity(entity, attributes, amplifier);
        PotionEffectNetworkSync.broadcastRemoved(this, entity, amplifier);
    }

    @Override
    public void performEffect(EntityLivingBase entity, int amplifier) {
        if (entity.worldObj.isRemote) {
            UralteZauber.proxy.spawnStaticAuraAmbient(entity);
        }
    }
}
