package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.util.MovingObjectPosition;

import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.common.casting.RayCasting;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;

/**
 * Shared dispatch and success semantics for instantaneous ray spells.
 */
public abstract class RaySpellBehavior implements SpellBehavior {

    protected static final String NOTHING_IN_REACH = "message.uraltezauber.cast.nothing_in_reach";

    @Override
    public final boolean supportsOrigin(SpellCastOrigin origin) {
        return true;
    }

    @Override
    public final boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        if (source == SpellCastSource.NPC && !supportsNpcCast()) {
            return false;
        }
        if (!origin.hasCaster() && !supportsCasterlessCast()) {
            return false;
        }
        return origin.hasCaster() || source == SpellCastSource.DISPENSER
            || source == SpellCastSource.COMMAND
            || source == SpellCastSource.OTHER;
    }

    @Override
    public final boolean cast(SpellCastContext context) {
        double range = context.getProfile()
            .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
        if (range <= 0) {
            return false;
        }

        SpellRayTrace trace = blocksOnly(context)
            ? RayCasting.traceBlocks(context.getOrigin(), range, hitLiquids(), ignoreUncollidables())
            : RayCasting.trace(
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
        if (!succeeded && shouldTreatFailedHitAsMiss(context, trace)) {
            succeeded = onMiss(context, trace);
        }
        if (succeeded) {
            afterSuccessfulCast(context, trace);
        }
        return succeeded;
    }

    /** Why a cast striking this block would come to nothing, as a message key; null when it would act on it. */
    protected String refuseBlock(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        return NOTHING_IN_REACH;
    }

    protected abstract boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target);

    protected abstract boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit);

    protected boolean onMiss(SpellCastContext context, SpellRayTrace trace) {
        return false;
    }

    /** Whether a rejected concrete target should use this spell's miss behavior. */
    protected boolean shouldTreatFailedHitAsMiss(SpellCastContext context, SpellRayTrace trace) {
        return true;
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

    /** Uses Wizardry's block-only ray, allowing all entities to be targeted through. */
    protected boolean blocksOnly(SpellCastContext context) {
        return blocksOnly();
    }

    protected boolean blocksOnly() {
        return false;
    }

    protected boolean supportsNpcCast() {
        return true;
    }

    /** Whether position-only dispensers, commands, and other origins may cast this ray. */
    protected boolean supportsCasterlessCast() {
        return true;
    }

    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {}
}
