package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.entity.EntityIceball;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;

public final class IceballBehavior implements SpellBehavior {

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
        double damage = context.getProfile()
            .scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY);
        if (!Double.isFinite(range) || range <= 0
            || range > 128
            || !Double.isFinite(damage)
            || damage > Float.MAX_VALUE) return false;
        EntityIceball ball = context.hasCaster() ? new EntityIceball(context.getWorld(), context.requireCaster())
            : new EntityIceball(context.getWorld(), context.getOwner(), context.getX(), context.getY(), context.getZ());
        var properties = context.getProfile()
            .getDefinition()
            .getBaseProperties();
        ball.configure(
            (float) damage,
            properties.require(BuiltInSpellProperties.EFFECT_DURATION),
            properties.require(BuiltInSpellProperties.EFFECT_STRENGTH),
            context.getDirection(),
            range);
        if (!context.getWorld()
            .spawnEntityInWorld(ball)) return false;
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell.iceball", 1, 1.4F);
        return true;
    }
}
