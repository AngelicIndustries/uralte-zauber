package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.util.Vec3;

import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.common.entity.ProjectileFlight;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;

/**
 * Shared official-style launch physics for spells backed by throwable
 * projectiles.
 */
abstract class ThrowableSpellBehavior<T extends EntityThrowable> implements SpellBehavior {

    private static final double LAUNCH_Y_OFFSET = ProjectileFlight.LAUNCH_Y_OFFSET;
    private static final double DISPENSER_LAUNCH_HEIGHT = ProjectileFlight.DISPENSER_LAUNCH_HEIGHT;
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
        Vec3 look = context.getDirection();
        if (caster == null) {
            projectile.setPosition(context.getX(), context.getY(), context.getZ());
            projectile.setThrowableHeading(
                look.xCoord,
                look.yCoord,
                look.zCoord,
                calculateLaunchVelocity(range, DISPENSER_LAUNCH_HEIGHT),
                1);
        } else {
            projectile
                .setThrowableHeading(look.xCoord, look.yCoord, look.zCoord, calculateLaunchVelocity(range, caster), 1);
        }
        boolean spawned = context.getWorld()
            .spawnEntityInWorld(projectile);
        if (spawned) {
            float pitch = soundPitch + soundPitchVariation * (context.getWorld().rand.nextFloat() - 0.5F);
            SpellBehaviorEffects.playSound(context, castSound, soundVolume, pitch);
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
        return calculateLaunchVelocity(range, launchHeight);
    }

    static float calculateLaunchVelocity(double range, double launchHeight) {
        if (range <= 0 || !Double.isFinite(range) || launchHeight <= 0 || !Double.isFinite(launchHeight)) {
            throw new IllegalArgumentException("range and launchHeight must be positive finite numbers");
        }
        return ProjectileFlight.THROWN.launchSpeed(range, launchHeight);
    }
}
