package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.entity.EntityDarknessOrb;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;

/** Official 1.12 Darkness Orb launch behavior for every directed cast source. */
public final class DarknessOrbBehavior implements SpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.darkness_orb";
    private static final float CAST_SOUND_VOLUME = 0.5F;
    private static final float CAST_SOUND_PITCH = 0.4F;
    private static final float CAST_SOUND_PITCH_VARIATION = 0.2F;
    private static final float INACCURACY = 1;
    private static final double MAX_RANGE = 1024;

    @Override
    public boolean supportsOrigin(SpellCastOrigin origin) {
        return true;
    }

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return SpellBehaviorEffects.supportsDirectedCast(origin, source);
    }

    @Override
    public boolean cast(SpellCastContext context) {
        double damage = context.getProfile()
            .scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY);
        double range = context.getProfile()
            .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
        int effectDuration = context.getProfile()
            .getDefinition()
            .getBaseProperties()
            .require(BuiltInSpellProperties.EFFECT_DURATION);
        int effectStrength = context.getProfile()
            .getDefinition()
            .getBaseProperties()
            .require(BuiltInSpellProperties.EFFECT_STRENGTH);
        if (damage < 0 || damage > Float.MAX_VALUE
            || !Double.isFinite(damage)
            || range <= 0
            || range > MAX_RANGE
            || !Double.isFinite(range)) {
            return false;
        }

        EntityDarknessOrb orb = context.hasCaster()
            ? new EntityDarknessOrb(
                context.getWorld(),
                context.requireCaster(),
                (float) damage,
                effectDuration,
                effectStrength)
            : new EntityDarknessOrb(
                context.getWorld(),
                context.getOwner(),
                context.getX(),
                context.getY(),
                context.getZ(),
                (float) damage,
                effectDuration,
                effectStrength);
        orb.setThrowableHeading(
            context.getDirection().xCoord,
            context.getDirection().yCoord,
            context.getDirection().zCoord,
            calculateLaunchVelocity(range),
            INACCURACY);
        boolean spawned = context.getWorld()
            .spawnEntityInWorld(orb);
        if (spawned) {
            float pitch = CAST_SOUND_PITCH + CAST_SOUND_PITCH_VARIATION * (context.getWorld().rand.nextFloat() - 0.5F);
            SpellBehaviorEffects.playSound(context, CAST_SOUND, CAST_SOUND_VOLUME, pitch);
        }
        return spawned;
    }

    static float calculateLaunchVelocity(double range) {
        if (range <= 0 || !Double.isFinite(range)) {
            throw new IllegalArgumentException("range must be a positive finite number");
        }
        return (float) (range / EntityDarknessOrb.LIFETIME);
    }
}
