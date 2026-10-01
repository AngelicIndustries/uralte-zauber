package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;

import org.fentanylsolutions.uraltezauber.api.spell.casting.ContinuousSpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

/** Continuous three-tier chain; shares the accepted ray's cadence and exact wand-tip tether. */
public final class LightningWebBehavior extends LightningRayBehavior {

    public LightningWebBehavior() {
        super(SpellIds.LIGHTNING_WEB, BuiltInSpellProperties.PRIMARY_DAMAGE);
    }

    @Override
    protected boolean onEntityHit(ContinuousSpellCastContext context, SpellRayTrace trace, Entity target) {
        if (isDamageTick(context.getCastingTick())) {
            ChainLightningBehavior.applyChain(
                new SpellCastContext(context.getOrigin(), context.getProfile(), context.getSource()),
                target,
                true);
        }
        return true;
    }
}
