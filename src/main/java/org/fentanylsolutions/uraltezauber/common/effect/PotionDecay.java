package org.fentanylsolutions.uraltezauber.common.effect;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.BaseAttributeMap;
import net.minecraft.util.DamageSource;

/** Official damaging and slowing Decay effect. */
public final class PotionDecay extends PotionMagicEffect {

    private static final String SPEED_MODIFIER_ID = "85602e0b-4801-4a87-94f3-bf617c97014e";

    PotionDecay(int id) {
        super(id, true, 0x3c006c, "potion.uraltezauber.decay", "textures/gui/potion_icons/decay.png");
        func_111184_a(SharedMonsterAttributes.movementSpeed, SPEED_MODIFIER_ID, -0.2, 2);
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        int interval = 25 >> amplifier;
        return interval <= 0 || duration % interval == 0;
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
        entity.attackEntityFrom(DamageSource.wither, 1);
    }
}
