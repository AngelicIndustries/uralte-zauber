package org.fentanylsolutions.uraltezauber.common.spell;

import java.util.Objects;

import net.minecraft.entity.EntityLivingBase;

/** Shared server/client implementation of Wizardry 1.12's Levitation motion. */
public final class LevitationMovement {

    /**
     * Applies one Levitation tick. The speed comparison deliberately happens
     * before acceleration and does not clamp the result, matching the original
     * spell's motion exactly.
     */
    public static boolean apply(EntityLivingBase caster, LevitationStats stats) {
        Objects.requireNonNull(caster, "caster");
        Objects.requireNonNull(stats, "stats");
        if (!stats.isSupported()) {
            return false;
        }

        caster.fallDistance = 0;
        if (caster.motionY < stats.getSpeed()) {
            caster.motionY += stats.getAcceleration();
        }
        return true;
    }

    private LevitationMovement() {}
}
