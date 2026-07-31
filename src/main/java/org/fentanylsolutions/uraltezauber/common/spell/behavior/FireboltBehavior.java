package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.entity.EntityFirebolt;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;

/** Official six-tick, no-gravity Firebolt launch behavior. */
public final class FireboltBehavior implements SpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.firebolt";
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
        int burnDuration = context.getProfile()
            .getDefinition()
            .getBaseProperties()
            .require(BuiltInSpellProperties.BURN_DURATION);
        if (damage > Float.MAX_VALUE || range <= 0 || range > MAX_RANGE || !Double.isFinite(range)) {
            return false;
        }

        EntityFirebolt firebolt = context.hasCaster()
            ? new EntityFirebolt(context.getWorld(), context.requireCaster(), (float) damage, burnDuration)
            : new EntityFirebolt(
                context.getWorld(),
                context.getOwner(),
                context.getX(),
                context.getY(),
                context.getZ(),
                (float) damage,
                burnDuration);
        firebolt.setThrowableHeading(
            context.getDirection().xCoord,
            context.getDirection().yCoord,
            context.getDirection().zCoord,
            calculateLaunchVelocity(range),
            INACCURACY);
        boolean spawned = context.getWorld()
            .spawnEntityInWorld(firebolt);
        if (spawned) {
            SpellBehaviorEffects.playSound(context, CAST_SOUND, 1, 1);
        }
        return spawned;
    }

    static float calculateLaunchVelocity(double range) {
        if (range <= 0 || !Double.isFinite(range)) {
            throw new IllegalArgumentException("range must be a positive finite number");
        }
        return (float) (range / EntityFirebolt.LIFETIME);
    }
}
