package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySmokeBomb;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;

public final class SmokeBombBehavior implements SpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.smoke_bomb";
    private static final double MAX_RANGE = 1024;
    private static final double MAX_BLAST_RADIUS = 64;
    private static final float MAX_BLAST_MULTIPLIER = 16;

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
        double range = context.getProfile()
            .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
        double blastRadius = context.getProfile()
            .scale(BuiltInSpellProperties.BLAST_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        int duration = context.getProfile()
            .scale(BuiltInSpellProperties.EFFECT_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        double blastMultiplier = context.getProfile()
            .getModifiers()
            .get(BuiltInSpellModifiers.BLAST_RADIUS);
        if (range <= 0 || range > MAX_RANGE
            || blastRadius > MAX_BLAST_RADIUS
            || blastMultiplier < 0
            || blastMultiplier > MAX_BLAST_MULTIPLIER
            || !Double.isFinite(blastMultiplier)) {
            return false;
        }

        EntitySmokeBomb bomb = context.hasCaster()
            ? new EntitySmokeBomb(
                context.getWorld(),
                context.requireCaster(),
                range,
                blastRadius,
                (float) blastMultiplier,
                duration)
            : new EntitySmokeBomb(
                context.getWorld(),
                context.getOwner(),
                context.getX(),
                context.getY(),
                context.getZ(),
                context.getDirection(),
                range,
                blastRadius,
                (float) blastMultiplier,
                duration);
        boolean spawned = context.getWorld()
            .spawnEntityInWorld(bomb);
        if (spawned) {
            float pitch = 0.4F / (context.getWorld().rand.nextFloat() * 0.4F + 0.8F);
            SpellBehaviorEffects.playSound(context, CAST_SOUND, 0.5F, pitch);
        }
        return spawned;
    }
}
