package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.MovingObjectPosition;

import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.common.casting.RayCasting;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.effect.ModPotions;
import industries.angelic.uraltezauber.common.effect.PotionPermanentCurse;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellEffectStrength;

public final class PermanentCurseBehavior extends RaySpellBehavior {

    private final boolean undeath;

    public PermanentCurseBehavior(boolean undeath) {
        this.undeath = undeath;
    }

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        var potion = potion();
        if (potion != null && target instanceof EntityLivingBase living
            && living.isEntityAlive()
            && SpellDamage.canAffect(context.getOwner(), target)) {
            PotionEffect effect = curse(context, potion);
            if (living.isPotionApplicable(effect)) living.addPotionEffect(effect);
            else SpellBehaviorEffects.resisted(context.getCaster());
        }
        return true;
    }

    private Potion potion() {
        return undeath ? ModPotions.curseOfUndeath : ModPotions.curseOfEnfeeblement;
    }

    private static PotionEffect curse(SpellCastContext context, Potion potion) {
        return PotionPermanentCurse.effect(
            potion,
            SpellEffectStrength.applyStandardBonus(
                context.getProfile()
                    .base(BuiltInSpellProperties.EFFECT_STRENGTH),
                context.getProfile()
                    .getModifiers()
                    .get(BuiltInSpellModifiers.POTENCY)));
    }

    /** A living creature it may affect, that can take the curse and doesn't bear it as strongly already. */
    @Override
    protected String refuseEntity(SpellCastContext context, SpellRayTrace trace, Entity target) {
        var potion = potion();
        if (potion == null || !(target instanceof EntityLivingBase living) || !living.isEntityAlive())
            return NOT_A_TARGET;
        String refusal = super.refuseEntity(context, trace, target);
        if (refusal != null) return refusal;
        PotionEffect curse = curse(context, potion);
        PotionEffect borne = living.getActivePotionEffect(potion);
        return borne != null && borne.getAmplifier() >= curse.getAmplifier()
            ? "message.uraltezauber.cast.already_affected"
            : null;
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        return false;
    }

    @Override
    protected boolean shouldTreatFailedHitAsMiss(SpellCastContext context, SpellRayTrace trace) {
        return false;
    }

    @Override
    protected boolean onMiss(SpellCastContext context, SpellRayTrace trace) {
        return true;
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        var id = context.getProfile()
            .getDefinition()
            .getId();
        UralteZauberNetwork.sendSpellRayEffect(
            id,
            RayCasting.visualTrace(context.getOrigin(), trace),
            context.getCaster(),
            context.getWorld().provider.dimensionId);
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell." + id.getResourcePath(), 1, 1.1F);
    }
}
