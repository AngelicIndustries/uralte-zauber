package org.fentanylsolutions.uraltezauber.common.spell;

import java.util.Objects;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.Vec3;

/** Shared server/client implementation of Wizardry 1.12's Glide motion. */
public final class GlideMovement {

    public static final double ACTIVATION_FALL_SPEED = -0.1;

    /**
     * Applies one Glide tick. The strict vertical threshold and component-wise
     * horizontal speed check intentionally match the official spell.
     *
     * @return whether the caster was descending quickly enough to glide
     */
    public static boolean apply(EntityLivingBase caster, GlideStats stats) {
        Objects.requireNonNull(caster, "caster");
        Objects.requireNonNull(stats, "stats");
        if (!stats.isSupported() || caster.motionY >= ACTIVATION_FALL_SPEED || caster.isInWater()) {
            return false;
        }

        caster.motionY = -stats.getFallSpeed();
        if (Math.abs(caster.motionX) < stats.getSpeed() && Math.abs(caster.motionZ) < stats.getSpeed()) {
            Vec3 look = caster.getLookVec();
            caster.addVelocity(look.xCoord * stats.getAcceleration(), 0, look.zCoord * stats.getAcceleration());
        }
        caster.fallDistance = 0;
        return true;
    }

    private GlideMovement() {}
}
