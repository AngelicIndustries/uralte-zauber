package org.fentanylsolutions.uraltezauber.common.effect;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.attributes.BaseAttributeMap;

/** Synchronized Mind Control marker potion; targeting mechanics live in its event handler. */
public final class PotionMindControl extends PotionMagicEffect {

    PotionMindControl(int id) {
        super(id, true, 0x320b44, "potion.uraltezauber.mind_control", "textures/gui/potion_icons/mind_control.png");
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
        // During an effect refresh, 1.7 removes and reapplies modifiers while
        // the potion remains in the active map. Only a true removal ends control.
        if (!entity.isPotionActive(this) && entity instanceof EntityLiving living) {
            MindControlEffectHandler.stopControlling(living);
        }
        PotionEffectNetworkSync.broadcastRemoved(this, entity, amplifier);
    }
}
