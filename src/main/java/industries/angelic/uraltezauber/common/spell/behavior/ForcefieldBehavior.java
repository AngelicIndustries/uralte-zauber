package industries.angelic.uraltezauber.common.spell.behavior;

import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.entity.EntityForcefield;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;

public final class ForcefieldBehavior implements SpellBehavior {

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return SpellBehaviorEffects.supportsDirectedCast(origin, source);
    }

    @Override
    public boolean cast(SpellCastContext context) {
        double radius = context.getProfile()
            .scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        int duration = context.getProfile()
            .scale(BuiltInSpellProperties.DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        if (!Double.isFinite(radius) || radius <= 0 || radius > 32 || duration <= 0) return false;
        EntityForcefield field = new EntityForcefield(context.getWorld());
        field.initialize(
            context.getOwner(),
            context.hasCaster() ? context.requireCaster().posX : context.getX(),
            context.hasCaster() ? context.requireCaster().boundingBox.minY : context.getY(),
            context.hasCaster() ? context.requireCaster().posZ : context.getZ(),
            duration,
            radius,
            0,
            0);
        if (!context.getWorld()
            .getEntitiesWithinAABB(EntityForcefield.class, field.boundingBox)
            .isEmpty()
            || !context.getWorld()
                .spawnEntityInWorld(field))
            return false;
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell.forcefield", 1, 1);
        return true;
    }
}
