package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;

import industries.angelic.uraltezauber.api.damage.SpellDamageType;
import industries.angelic.uraltezauber.api.spell.casting.ContinuousSpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Continuous three-tier chain; shares the accepted ray's cadence and exact wand-tip tether. */
public final class LightningWebBehavior extends LightningRayBehavior {

    public LightningWebBehavior() {
        super(SpellIds.LIGHTNING_WEB, BuiltInSpellProperties.PRIMARY_DAMAGE);
    }

    @Override
    protected boolean onEntityHit(ContinuousSpellCastContext context, SpellRayTrace trace, Entity target) {
        if (context.getCastingTick() == 1 && target instanceof EntityLivingBase living
            && SpellDamage.isImmune(SpellDamageType.SHOCK, living)) SpellBehaviorEffects.resisted(context.getCaster());
        if (isDamageTick(context.getCastingTick())) {
            ChainLightningBehavior.applyChain(
                new SpellCastContext(context.getOrigin(), context.getProfile(), context.getSource()),
                target,
                true);
        }
        return true;
    }
}
