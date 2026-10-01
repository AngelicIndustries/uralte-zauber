package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.util.MovingObjectPosition;

import org.fentanylsolutions.uraltezauber.api.spell.casting.ContinuousSpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.ContinuousSpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.casting.RayCasting;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;

/**
 * Shared dispatch and success semantics for continuously cast ray spells.
 */
public abstract class ContinuousRaySpellBehavior implements ContinuousSpellBehavior {

    @Override
    public final boolean supportsOrigin(SpellCastOrigin origin) {
        return supportsCastingOrigin(origin);
    }

    @Override
    public final boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return supportsCastingOrigin(origin) && (origin.hasCaster() || source == SpellCastSource.DISPENSER
            || source == SpellCastSource.COMMAND
            || source == SpellCastSource.OTHER);
    }

    @Override
    public final boolean castTick(ContinuousSpellCastContext context) {
        if (!supportsCast(context.getOrigin(), context.getSource())) return false;
        double range = context.getProfile()
            .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
        if (range <= 0) {
            return false;
        }

        SpellRayTrace trace = RayCasting.trace(
            context.getOrigin(),
            range,
            hitLiquids(),
            ignoreUncollidables(),
            aimAssist(),
            ignoreLivingEntities());
        MovingObjectPosition hit = trace.getHit();
        boolean succeeded;
        if (hit == null || hit.typeOfHit == MovingObjectPosition.MovingObjectType.MISS) {
            succeeded = onMiss(context, trace);
        } else if (hit.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY) {
            succeeded = onEntityHit(context, trace, hit.entityHit);
        } else {
            succeeded = onBlockHit(context, trace, hit);
        }
        if (!succeeded) {
            succeeded = onMiss(context, trace);
        }
        if (succeeded) {
            afterSuccessfulTick(context, trace);
        }
        return succeeded;
    }

    protected boolean supportsCastingOrigin(SpellCastOrigin origin) {
        return true;
    }

    protected abstract boolean onEntityHit(ContinuousSpellCastContext context, SpellRayTrace trace, Entity target);

    protected abstract boolean onBlockHit(ContinuousSpellCastContext context, SpellRayTrace trace,
        MovingObjectPosition hit);

    protected boolean onMiss(ContinuousSpellCastContext context, SpellRayTrace trace) {
        return false;
    }

    protected boolean hitLiquids() {
        return false;
    }

    protected boolean ignoreUncollidables() {
        return true;
    }

    protected float aimAssist() {
        return 0;
    }

    protected boolean ignoreLivingEntities() {
        return false;
    }

    protected void afterSuccessfulTick(ContinuousSpellCastContext context, SpellRayTrace trace) {}
}
