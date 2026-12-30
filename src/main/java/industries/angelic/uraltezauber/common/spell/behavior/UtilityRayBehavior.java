package industries.angelic.uraltezauber.common.spell.behavior;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.MovingObjectPosition;

import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.casting.RayCasting;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.effect.HarmfulEffects;
import industries.angelic.uraltezauber.common.effect.ModPotions;
import industries.angelic.uraltezauber.common.effect.PotionEffectNetworkSync;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellEffectStrength;
import industries.angelic.uraltezauber.config.GameplayConfig;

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
            int strength = SpellEffectStrength
                .applyStandardBonus(profile.base(BuiltInSpellProperties.EFFECT_STRENGTH), potency);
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
        List<PotionEffect> effects = transferable(caster, target);
        if (effects.isEmpty()) return false;
        Collections.shuffle(effects, context.getWorld().rand);
        int count = transferCount(profile.base(BuiltInSpellProperties.REVERSED_EFFECTS), potency);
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

    /** The caster's harmful effects that {@code target} can take. */
    @SuppressWarnings("unchecked")
    private static List<PotionEffect> transferable(EntityLivingBase caster, EntityLivingBase target) {
        List<PotionEffect> effects = new ArrayList<PotionEffect>(caster.getActivePotionEffects());
        effects.removeIf(effect -> !HarmfulEffects.harmful(effect.getPotionID()) || !target.isPotionApplicable(effect));
        return effects;
    }

    /**
     * A living creature it may affect: Reversal one that can take an ailment of the caster's, Mark of Sacrifice any.
     */
    @Override
    protected String refuseEntity(SpellCastContext context, SpellRayTrace trace, Entity target) {
        String refusal = super.refuseEntity(context, trace, target);
        if (refusal != null) return refusal;
        if (!reversal) return ModPotions.markOfSacrifice == null ? NOT_A_TARGET : null;
        return context.hasCaster() && !transferable(context.requireCaster(), (EntityLivingBase) target).isEmpty() ? null
            : "message.uraltezauber.cast.no_ailment";
    }

    static int transferCount(int base, double potency) {
        if (base <= 0) return 0;
        double increment = Math.max(0.001, GameplayConfig.elementalWandPotencyIncreasePerTier);
        // A tiered wand's first tier only makes up for the old base's one; the dial's base counts in full
        int tiers = (int) Math.floor((potency - 1) / increment + 0.5);
        return Math.max(1, Math.min(256, base + tiers - (tiers > 0 ? 1 : 0)));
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
