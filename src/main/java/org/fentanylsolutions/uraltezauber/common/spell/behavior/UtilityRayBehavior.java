package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.MovingObjectPosition;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.casting.RayCasting;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.effect.PotionEffectNetworkSync;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellEffectStrength;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

public final class UtilityRayBehavior extends RaySpellBehavior {

    private final boolean reversal;

    public UtilityRayBehavior(boolean reversal) {
        this.reversal = reversal;
    }

    @Override
    protected boolean supportsCasterlessCast() {
        return !reversal;
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        return false;
    }

    @Override
    protected boolean onMiss(SpellCastContext context, SpellRayTrace trace) {
        return true;
    }

    @Override
    protected boolean shouldTreatFailedHitAsMiss(SpellCastContext context, SpellRayTrace trace) {
        return false;
    }

    @Override
    @SuppressWarnings("unchecked")
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity entity) {
        if (!(entity instanceof EntityLivingBase target) || !SpellDamage.canAffect(context.getOwner(), target))
            return true;
        var profile = context.getProfile();
        double potency = profile.getModifiers()
            .get(BuiltInSpellModifiers.POTENCY);
        if (reversal) {
            if (!transferEffects(context, target)) return false;
            EntityLivingBase caster = context.requireCaster();
            UralteZauberNetwork.sendSpellEntityEffect(
                profile.getDefinition()
                    .getId(),
                caster);
        } else {
            if (ModPotions.markOfSacrifice == null) return false;
            int duration = profile
                .scale(BuiltInSpellProperties.EFFECT_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
            int strength = SpellEffectStrength.applyStandardBonus(
                profile.getDefinition()
                    .getBaseProperties()
                    .require(BuiltInSpellProperties.EFFECT_STRENGTH),
                potency);
            target.addPotionEffect(new PotionEffect(ModPotions.markOfSacrifice.id, duration, strength));
        }
        return true;
    }

    @SuppressWarnings("unchecked")
    static boolean transferEffects(SpellCastContext context, EntityLivingBase target) {
        var profile = context.getProfile();
        double potency = profile.getModifiers()
            .get(BuiltInSpellModifiers.POTENCY);
        if (!context.hasCaster()) return false;
        EntityLivingBase caster = context.requireCaster();
        List<PotionEffect> effects = new ArrayList<PotionEffect>(caster.getActivePotionEffects());
        effects.removeIf(
            effect -> Potion.potionTypes[effect.getPotionID()] == null
                || !Potion.potionTypes[effect.getPotionID()].isBadEffect()
                || !target.isPotionApplicable(effect));
        if (effects.isEmpty()) return false;
        Collections.shuffle(effects, context.getWorld().rand);
        int count = transferCount(
            profile.getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.REVERSED_EFFECTS),
            potency);
        for (PotionEffect effect : effects.subList(0, Math.min(effects.size(), count))) {
            PotionEffect copy = new PotionEffect(effect);
            caster.removePotionEffect(effect.getPotionID());
            target.addPotionEffect(copy);
            PotionEffectNetworkSync
                .broadcastRemoved(Potion.potionTypes[effect.getPotionID()], caster, effect.getAmplifier());
            PotionEffectNetworkSync.broadcastApplied(Potion.potionTypes[effect.getPotionID()], target);
        }
        return true;
    }

    static int transferCount(int base, double potency) {
        if (base <= 0) return 0;
        double increment = Math.max(0.001, GameplayConfig.elementalWandPotencyIncreasePerTier);
        return Math.max(1, Math.min(256, base + (int) Math.floor((potency - 1) / increment + 0.5) - 1));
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
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell." + id.getResourcePath(), 0.7F, 1.1F);
    }
}
