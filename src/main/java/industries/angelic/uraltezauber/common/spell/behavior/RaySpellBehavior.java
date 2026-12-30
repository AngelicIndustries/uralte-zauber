package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MovingObjectPosition;

import industries.angelic.uraltezauber.api.spell.ResolvedSpellProfile;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.common.casting.RayCasting;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.PricedSpell;
import industries.angelic.uraltezauber.common.ownership.SpellOwnership;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;

/**
 * Shared dispatch and success semantics for instantaneous ray spells. A ray strikes the moment it is cast, so a cast
 * knows before any mana is drawn whether its line holds anything it can act on: one that holds nothing is refused for
 * free, and its marker shows grey beforehand.
 */
public abstract class RaySpellBehavior implements SpellBehavior, PricedSpell, AimedSpell {

    /** A ray that strikes nothing, or nothing it acts on. */
    protected static final String NOTHING_IN_REACH = "message.uraltezauber.cast.nothing_in_reach";
    /** A ray that strikes a creature it can't act on, such as an ally. */
    protected static final String NOT_A_TARGET = "message.uraltezauber.cast.not_a_target";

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

        SpellRayTrace trace = trace(context, range);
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

    /** The ray a cast in this context traces, out to {@code range}: the same on either side. */
    final SpellRayTrace trace(SpellCastContext context, double range) {
        return blocksOnly(context)
            ? RayCasting.traceBlocks(context.getOrigin(), range, hitLiquids(), ignoreUncollidables())
            : RayCasting.trace(
                context.getOrigin(),
                range,
                hitLiquids(),
                ignoreUncollidables(),
                aimAssist(),
                ignoreLivingEntities());
    }

    /** The context a wand cast by {@code caster} at this notch would have, for looking ahead on either side. */
    protected static SpellCastContext lookAhead(EntityPlayer caster, SpellDefinition definition, ChannelProfile profile,
        int notch) {
        return lookAhead(caster, definition, profile, notch, 1);
    }

    /** As {@link #lookAhead}, the caster {@code partial} of the way through the tick. */
    static SpellCastContext lookAhead(EntityPlayer caster, SpellDefinition definition, ChannelProfile profile,
        int notch, float partial) {
        return new SpellCastContext(
            SpellCastOrigin.lookAhead(caster, SpellOwnership.resolve(caster), partial),
            ResolvedSpellProfile.resolve(definition, profile.modifiers(notch)),
            SpellCastSource.WAND);
    }

    /** What a wand cast now would strike, traced as the cast traces it; null with no reach. */
    @Override
    public final SpellRayTrace aim(EntityPlayer caster, SpellDefinition definition, ChannelProfile profile, int notch,
        float partial) {
        SpellCastContext context = lookAhead(caster, definition, profile, notch, partial);
        double range = context.getProfile()
            .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
        return range > 0 && Double.isFinite(range) ? trace(context, range) : null;
    }

    /** Nothing it acts on in its line: refused, and nothing drawn for it. */
    @Override
    public Price price(EntityPlayer caster, SpellDefinition definition, ChannelProfile profile, int notch) {
        SpellCastContext context = lookAhead(caster, definition, profile, notch);
        double range = context.getProfile()
            .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
        if (range <= 0 || !Double.isFinite(range)) return Price.DIAL;
        SpellRayTrace trace = trace(context, range);
        MovingObjectPosition hit = trace.getHit();
        String refusal;
        if (hit == null || hit.typeOfHit == MovingObjectPosition.MovingObjectType.MISS)
            refusal = refuseMiss(context, trace);
        else if (hit.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY)
            refusal = refuseEntity(context, trace, hit.entityHit);
        else refusal = refuseBlock(context, trace, hit);
        return refusal == null ? Price.DIAL : Price.refused(refusal);
    }

    /** Why a cast striking nothing would come to nothing, as a message key; null for a ray that still acts. */
    protected String refuseMiss(SpellCastContext context, SpellRayTrace trace) {
        return NOTHING_IN_REACH;
    }

    /**
     * Why a cast striking {@code target} would come to nothing, as a message key; null when it would act on it. By
     * default a ray acts on a living creature it may affect. Only the server knows whom an owner may affect: the client
     * allows any creature, and the server decides.
     */
    protected String refuseEntity(SpellCastContext context, SpellRayTrace trace, Entity target) {
        if (!(target instanceof EntityLivingBase living)) return NOT_A_TARGET;
        return context.getWorld().isRemote || SpellDamage.canAffect(context.getOwner(), living) ? null : NOT_A_TARGET;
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
