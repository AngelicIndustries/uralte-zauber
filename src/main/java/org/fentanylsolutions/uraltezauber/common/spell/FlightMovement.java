package org.fentanylsolutions.uraltezauber.common.spell;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;

/** Same bounded look-driven acceleration on the server and local prediction. */
public final class FlightMovement {

    private FlightMovement() {}

    public static boolean apply(EntityLivingBase caster, ResolvedSpellProfile profile) {
        double speed = profile.scale(BuiltInSpellProperties.SPEED, BuiltInSpellModifiers.POTENCY);
        double acceleration = profile.scale(BuiltInSpellProperties.ACCELERATION, BuiltInSpellModifiers.POTENCY);
        if (!supported(speed, acceleration)) return false;
        if (caster.isInWater() || caster.handleLavaMovement()) return true;
        Vec3 look = caster.getLookVec();
        if ((Math.abs(caster.motionX) < speed || caster.motionX * look.xCoord < 0)
            && (Math.abs(caster.motionZ) < speed || caster.motionZ * look.zCoord < 0)) {
            caster.motionX += look.xCoord * acceleration;
            caster.motionZ += look.zCoord * acceleration;
        }
        if (Math.abs(caster.motionY) < speed || caster.motionY * look.yCoord < 0)
            caster.motionY += look.yCoord * acceleration + 0.075;
        caster.fallDistance = 0;
        return true;
    }

    public static boolean supported(double speed, double acceleration) {
        return Double.isFinite(speed) && speed >= 0
            && speed <= 4
            && Double.isFinite(acceleration)
            && acceleration >= 0
            && acceleration <= 2;
    }
}
