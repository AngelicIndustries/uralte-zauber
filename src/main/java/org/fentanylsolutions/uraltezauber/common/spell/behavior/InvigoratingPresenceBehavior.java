package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import java.util.Comparator;
import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.ownership.SpellRelations;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellEffectStrength;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

/** Official allied Strength area buff, with documented casterless targeting. */
public final class InvigoratingPresenceBehavior implements SpellBehavior {

    static final double MAX_EFFECT_RADIUS = 128;
    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.invigorating_presence";

    @Override
    public boolean supportsOrigin(SpellCastOrigin origin) {
        return true;
    }

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return SpellBehaviorEffects.supportsDirectedCast(origin, source);
    }

    @Override
    public boolean cast(SpellCastContext context) {
        double radius = context.getProfile()
            .scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        if (!Double.isFinite(radius) || radius < 0 || radius > MAX_EFFECT_RADIUS) {
            return false;
        }

        EntityLivingBase caster = context.getCaster();
        double x = caster == null ? context.getX() : caster.posX;
        double y = caster == null ? context.getY() : caster.posY;
        double z = caster == null ? context.getZ() : caster.posZ;
        int duration = context.getProfile()
            .scale(BuiltInSpellProperties.EFFECT_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        int baseAmplifier = context.getProfile()
            .getDefinition()
            .getBaseProperties()
            .require(BuiltInSpellProperties.EFFECT_STRENGTH);
        int amplifier = SpellEffectStrength.applyStandardBonus(
            baseAmplifier,
            context.getProfile()
                .getModifiers()
                .get(BuiltInSpellModifiers.POTENCY));

        for (EntityLivingBase target : findTargets(context, x, y, z, radius)) {
            applyStrength(target, duration, amplifier);
        }

        UralteZauberNetwork.sendSpellAreaEffect(SpellIds.INVIGORATING_PRESENCE, context.getWorld(), x, y, z, radius);
        float pitch = 1.2F + 0.4F * (context.getWorld().rand.nextFloat() - 0.5F);
        SpellBehaviorEffects.playSound(context, CAST_SOUND, 0.7F, pitch);
        return true;
    }

    @SuppressWarnings("unchecked")
    private static List<EntityLivingBase> findTargets(SpellCastContext context, double x, double y, double z,
        double radius) {
        AxisAlignedBB area = AxisAlignedBB
            .getBoundingBox(x - radius, y - radius, z - radius, x + radius, y + radius, z + radius);
        List<EntityLivingBase> targets = context.getWorld()
            .getEntitiesWithinAABB(EntityLivingBase.class, area);
        double radiusSquared = radius * radius;
        targets.removeIf(
            target -> target.getDistanceSq(x, y, z) > radiusSquared || !canAffect(context.getCaster(), target));
        targets.sort(Comparator.comparingDouble(target -> target.getDistanceSq(x, y, z)));
        return targets;
    }

    static boolean canAffect(EntityLivingBase caster, EntityLivingBase target) {
        return caster == null || target == caster || SpellRelations.isAllied(caster, target);
    }

    static void applyStrength(EntityLivingBase target, int duration, int amplifier) {
        target.addPotionEffect(new PotionEffect(Potion.damageBoost.id, duration, amplifier));
    }
}
