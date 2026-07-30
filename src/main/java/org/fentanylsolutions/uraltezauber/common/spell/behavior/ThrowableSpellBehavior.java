package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;

/**
 * Shared official-style launch physics for spells backed by throwable
 * projectiles.
 */
abstract class ThrowableSpellBehavior<T extends EntityThrowable> implements SpellBehavior {

    private static final double LAUNCH_Y_OFFSET = 0.1;
    private static final double GRAVITY = 0.03;
    private static final double MAX_RANGE = 1024;

    private final String castSound;
    private final float soundVolume;
    private final float soundPitch;
    private final float soundPitchVariation;

    protected ThrowableSpellBehavior(String castSound, float soundVolume, float soundPitch, float soundPitchVariation) {
        this.castSound = castSound;
        this.soundVolume = soundVolume;
        this.soundPitch = soundPitch;
        this.soundPitchVariation = soundPitchVariation;
    }

    @Override
    public final boolean cast(SpellCastContext context) {
        double range = context.getProfile()
            .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
        if (range <= 0 || range > MAX_RANGE || !isValid(context)) {
            return false;
        }

        EntityLivingBase caster = context.getCaster();
        T projectile = createProjectile(context);
        Vec3 look = caster.getLookVec();
        projectile
            .setThrowableHeading(look.xCoord, look.yCoord, look.zCoord, calculateLaunchVelocity(range, caster), 1);
        boolean spawned = context.getWorld()
            .spawnEntityInWorld(projectile);
        if (spawned) {
            float pitch = soundPitch + soundPitchVariation * (context.getWorld().rand.nextFloat() - 0.5F);
            context.getWorld()
                .playSoundAtEntity(caster, castSound, soundVolume, pitch);
        }
        return spawned;
    }

    protected boolean isValid(SpellCastContext context) {
        return true;
    }

    protected abstract T createProjectile(SpellCastContext context);

    static float calculateLaunchVelocity(double range, EntityLivingBase caster) {
        if (range <= 0 || !Double.isFinite(range)) {
            throw new IllegalArgumentException("range must be a positive finite number");
        }
        double launchHeight = caster.getEyeHeight() - LAUNCH_Y_OFFSET;
        return (float) (range / Math.sqrt(2 * launchHeight / GRAVITY));
    }
}
