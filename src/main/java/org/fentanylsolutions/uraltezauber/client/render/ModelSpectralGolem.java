package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.model.ModelIronGolem;
import net.minecraft.entity.EntityLivingBase;

import org.fentanylsolutions.uraltezauber.common.entity.EntitySpectralGolem;

/** Reuses vanilla geometry without ModelIronGolem's hard cast to the vanilla entity class. */
public final class ModelSpectralGolem extends ModelIronGolem {

    @Override
    public void setLivingAnimations(EntityLivingBase entity, float swing, float amount, float partialTicks) {
        int attack = ((EntitySpectralGolem) entity).getAttackAnimation();
        if (attack > 0) {
            ironGolemRightArm.rotateAngleX = ironGolemLeftArm.rotateAngleX = -2
                + 1.5F * triangle(attack - partialTicks, 10);
        } else {
            float walk = 1.5F * triangle(swing, 13);
            ironGolemRightArm.rotateAngleX = (-0.2F + walk) * amount;
            ironGolemLeftArm.rotateAngleX = (-0.2F - walk) * amount;
        }
    }

    private static float triangle(float time, float period) {
        return (Math.abs(time % period - period / 2) - period / 4) / (period / 4);
    }
}
