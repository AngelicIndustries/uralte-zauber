package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.MovingObjectPosition;

import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.casting.RayCasting;
import industries.angelic.uraltezauber.common.effect.ModPotions;
import industries.angelic.uraltezauber.common.item.AmuletEffects;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.protection.SpellMovement;
import industries.angelic.uraltezauber.common.protection.SpellProtections;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellEffectStrength;
import industries.angelic.uraltezauber.common.spell.SpellIds;

public final class ContainmentBehavior extends RaySpellBehavior {

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity entity) {
        if (entity instanceof EntityLivingBase target && ModPotions.containment != null && mayTarget(context, target)) {
            if (context.hasCaster() && AmuletEffects.isAnchored(target)) {
                SpellBehaviorEffects.resisted(context.getCaster());
                return true;
            }
            int duration = context.getProfile()
                .scale(BuiltInSpellProperties.EFFECT_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
            int amplifier = SpellEffectStrength.applyStandardBonus(
                context.getProfile()
                    .base(BuiltInSpellProperties.EFFECT_STRENGTH),
                context.getProfile()
                    .getModifiers()
                    .get(BuiltInSpellModifiers.POTENCY));
            if (duration > 0) target.addPotionEffect(new PotionEffect(ModPotions.containment.id, duration, amplifier));
        }
        return true;
    }

    private static boolean mayTarget(SpellCastContext context, EntityLivingBase target) {
        if (target.worldObj != context.getWorld() || target.worldObj.isRemote) return false;
        // A dispenser retains its placer's identity. Deliberately standing in one's own
        // Containment ray is self-application, not hostile movement against an ally.
        if (context.getSource() == SpellCastSource.DISPENSER && !context.hasCaster()
            && context.getOwner()
                .getId()
                .equals(target.getUniqueID())) {
            return SpellProtections.canMove(context.getOwner(), target);
        }
        return SpellMovement.allowsMovement(context.getOwner(), target);
    }

    @Override
    protected String refuseEntity(SpellCastContext context, SpellRayTrace trace, Entity entity) {
        if (!(entity instanceof EntityLivingBase target) || ModPotions.containment == null) return NOT_A_TARGET;
        return context.getWorld().isRemote || mayTarget(context, target) ? null : NOT_A_TARGET;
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
        UralteZauberNetwork.sendSpellRayEffect(
            SpellIds.CONTAINMENT,
            RayCasting.visualTrace(context.getOrigin(), trace),
            context.getCaster(),
            context.getWorld().provider.dimensionId);
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell.containment", 1, 1);
    }
}
