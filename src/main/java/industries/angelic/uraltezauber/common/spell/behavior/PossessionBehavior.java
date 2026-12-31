package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.MovingObjectPosition;

import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.casting.RayCasting;
import industries.angelic.uraltezauber.common.magic.CastPayment;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.PricedSpell;
import industries.angelic.uraltezauber.common.magic.SustainedCasts;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.Possession;

/**
 * Possession: the caster leaves their body and steers the creature they look at, for as long as they pay for it. A
 * stronger creature takes more mana to take over.
 */
public final class PossessionBehavior extends RaySpellBehavior implements PricedSpell {

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        if (!(context.getCaster() instanceof EntityPlayerMP) || !(target instanceof EntityLiving))
            industries.angelic.uraltezauber.UralteZauber.LOG.debug(
                "[Possession] unsupported ray target: caster={} target={} distance={}",
                context.getCaster(),
                target,
                trace.getDistance());
        if (!(context.getCaster() instanceof EntityPlayerMP player) || !(target instanceof EntityLiving body)
        // A creature costs by its strength, as one disarmed with Telekinesis does
            || !CastPayment.atLeast(cost(body), "possession")
            || !Possession.start(
                player,
                body,
                context.getProfile()
                    .scale(BuiltInSpellProperties.EFFECT_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR),
                context.getProfile()
                    .base(BuiltInSpellProperties.CRITICAL_HEALTH)
                    .floatValue()))
            return false;
        // Raised as a sustained cast, it lasts while it is paid for
        if (SustainedCasts.raisingPlayer() == player)
            SustainedCasts.claim(player.getUniqueID(), new PossessionPart(player, body));
        return true;
    }

    /** The creature the caster would take over: the one they look at within reach, by its strength. */
    @Override
    public Price price(EntityPlayer caster, industries.angelic.uraltezauber.api.spell.SpellDefinition definition,
        ChannelProfile profile, int notch) {
        MovingObjectPosition hit = RayCasting.traceView(caster, profile.reach(notch), false, true, 0, false)
            .getHit();
        if (hit == null || !(hit.entityHit instanceof EntityLiving body) || !Possession.canPossess(body))
            return Price.refused("message.uraltezauber.possession.no_target");
        return Price.of(cost(body));
    }

    /** A possession, as part of the sustained cast that began it. */
    private static final class PossessionPart implements SustainedCasts.Part {

        private final EntityPlayerMP player;
        private final EntityLiving body;

        private PossessionPart(EntityPlayerMP player, EntityLiving body) {
            this.player = player;
            this.body = body;
        }

        @Override
        public boolean stands() {
            return Possession.body(player) == body;
        }

        @Override
        public void release() {
            if (stands()) Possession.end(player);
        }

        @Override
        public void refresh() {
            Possession.extend(player, body, SustainedCasts.SUSTAINED_TICKS);
        }

        @Override
        public Object subject() {
            return body;
        }
    }

    /**
     * Mana taking over {@code body} needs: so much for each point of its current health, times its Raum affinity and
     * the spell cost knob.
     */
    public static double cost(net.minecraft.entity.EntityLivingBase body) {
        return industries.angelic.uraltezauber.config.MagicConfig.possessionManaPerHealth
            * Math.max(0, body.getHealth())
            * industries.angelic.uraltezauber.common.magic.MobMagic
                .affinity(body, industries.angelic.uraltezauber.common.magic.MagicElement.RAUM)
            * industries.angelic.uraltezauber.config.MagicKnobsConfig.spellCost;
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        industries.angelic.uraltezauber.UralteZauber.LOG.debug(
            "[Possession] ray hit block {},{},{} at distance={} origin={} direction={}",
            hit.blockX,
            hit.blockY,
            hit.blockZ,
            trace.getDistance(),
            trace.getOrigin(),
            trace.getDirection());
        return false;
    }

    @Override
    protected boolean onMiss(SpellCastContext context, SpellRayTrace trace) {
        if (trace.getHit() == null || trace.getHit().typeOfHit == MovingObjectPosition.MovingObjectType.MISS)
            industries.angelic.uraltezauber.UralteZauber.LOG.debug(
                "[Possession] ray missed: range={} origin={} direction={}",
                trace.getDistance(),
                trace.getOrigin(),
                trace.getDirection());
        return false;
    }

    @Override
    protected boolean supportsNpcCast() {
        return false;
    }

    @Override
    protected boolean supportsCasterlessCast() {
        return false;
    }
}
