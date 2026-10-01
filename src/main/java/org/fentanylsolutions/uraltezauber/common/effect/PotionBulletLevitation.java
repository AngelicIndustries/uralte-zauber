package org.fentanylsolutions.uraltezauber.common.effect;

import net.minecraft.entity.EntityLivingBase;

/** The hostile vanilla-style status, separate from the directed Levitation spell. */
public final class PotionBulletLevitation extends PotionSynchronizedMagic {

    public PotionBulletLevitation(int id) {
        super(id, true, 0xcec0dc, "bullet_levitation");
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
    }

    @Override
    public void performEffect(EntityLivingBase living, int amplifier) {
        living.motionY = nextVelocity(living.motionY, amplifier);
        living.fallDistance = 0;
    }

    public static double nextVelocity(double current, int amplifier) {
        return current + (0.05 * (1 + Math.max(0, Math.min(255, amplifier))) - current) * 0.2;
    }
}
