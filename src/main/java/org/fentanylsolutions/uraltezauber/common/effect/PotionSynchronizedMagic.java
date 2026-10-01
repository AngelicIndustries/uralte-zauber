package org.fentanylsolutions.uraltezauber.common.effect;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.attributes.BaseAttributeMap;

/** Runtime effect changes must reach already-tracked non-player mobs on 1.7. */
public class PotionSynchronizedMagic extends PotionMagicEffect {

    PotionSynchronizedMagic(int id, boolean harmful, int color, String name) {
        super(id, harmful, color, "potion.uraltezauber." + name, "textures/gui/potion_icons/" + name + ".png");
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
}
