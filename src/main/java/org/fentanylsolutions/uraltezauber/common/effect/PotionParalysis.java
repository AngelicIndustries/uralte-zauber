package org.fentanylsolutions.uraltezauber.common.effect;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.potion.PotionEffect;

import org.fentanylsolutions.uraltezauber.UralteZauber;

/** Prevents voluntary control without cancelling entity ticks, potion expiry, gravity, or damage. */
public final class PotionParalysis extends PotionSynchronizedMagic {

    public PotionParalysis(int id) {
        super(id, true, 0, "paralysis");
        func_111184_a(SharedMonsterAttributes.movementSpeed, "ad2b4fdc-68c4-4c56-987a-8562443be68d", -1, 2);
    }

    public static boolean active(Entity entity) {
        if (!(entity instanceof EntityLivingBase living) || ModPotions.paralysis == null) return false;
        PotionEffect effect = living.getActivePotionEffect(ModPotions.paralysis);
        return effect != null && effect.getDuration() > 0;
    }

    public static void clearInput(EntityLivingBase living) {
        living.moveForward = living.moveStrafing = 0;
        living.setJumping(false);
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
    }

    @Override
    public void performEffect(EntityLivingBase living, int amplifier) {
        clearInput(living);
        if (living.worldObj != null && living.worldObj.isRemote) UralteZauber.proxy.updateParalysis(living);
    }
}
