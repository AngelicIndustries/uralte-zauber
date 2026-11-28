package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.MovingObjectPosition;

import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.Possession;

public final class PossessionBehavior extends RaySpellBehavior {

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        if (!(context.getCaster() instanceof EntityPlayerMP) || !(target instanceof EntityLiving))
            industries.angelic.uraltezauber.UralteZauber.LOG.debug(
                "[Possession] unsupported ray target: caster={} target={} distance={}",
                context.getCaster(),
                target,
                trace.getDistance());
        return context.getCaster() instanceof EntityPlayerMP player && target instanceof EntityLiving body
            && Possession.start(
                player,
                body,
                context.getProfile()
                    .scale(BuiltInSpellProperties.EFFECT_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR),
                context.getProfile()
                    .base(BuiltInSpellProperties.CRITICAL_HEALTH)
                    .floatValue());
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
