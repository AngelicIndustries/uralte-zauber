package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.MovingObjectPosition;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.Possession;

public final class PossessionBehavior extends RaySpellBehavior {

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        if (!(context.getCaster() instanceof EntityPlayerMP) || !(target instanceof EntityLiving))
            org.fentanylsolutions.uraltezauber.UralteZauber.LOG.debug(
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
                    .getDefinition()
                    .getBaseProperties()
                    .require(BuiltInSpellProperties.CRITICAL_HEALTH)
                    .floatValue());
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        org.fentanylsolutions.uraltezauber.UralteZauber.LOG.debug(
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
            org.fentanylsolutions.uraltezauber.UralteZauber.LOG.debug(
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
