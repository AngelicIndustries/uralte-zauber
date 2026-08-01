package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import java.util.List;

import net.minecraft.entity.EntityCreature;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.effect.FearEffectHandler;
import org.fentanylsolutions.uraltezauber.common.effect.MindTrickEffectHandler;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellEffectStrength;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

/** Official instantaneous area fear spell. */
public final class IntimidateBehavior implements SpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.intimidate";
    private static final double MAX_EFFECT_RADIUS = 128;

    @Override
    public boolean supportsOrigin(SpellCastOrigin origin) {
        return true;
    }

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        // The official JSON says dispensers are enabled, but the spell class
        // explicitly rejects them; executable behavior takes precedence.
        return source != SpellCastSource.DISPENSER;
    }

    @Override
    public boolean cast(SpellCastContext context) {
        double radius = context.getProfile()
            .scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        if (!Double.isFinite(radius) || radius < 0 || radius > MAX_EFFECT_RADIUS) {
            return false;
        }

        if (context.hasCaster()) {
            applyFear(context, radius);
            UralteZauberNetwork.sendSpellEntityEffect(SpellIds.INTIMIDATE, context.requireCaster());
        } else {
            // Positional commands are allowed by the official definition but
            // cannot fear anything because the effect needs a caster to flee.
            UralteZauberNetwork.sendSpellEntityEffectAt(
                SpellIds.INTIMIDATE,
                context.getX(),
                context.getY(),
                context.getZ(),
                context.getWorld().provider.dimensionId);
        }
        SpellBehaviorEffects.playSound(context, CAST_SOUND, 1, 1);
        return true;
    }

    @SuppressWarnings("unchecked")
    private static void applyFear(SpellCastContext context, double radius) {
        double x = context.requireCaster().posX;
        double y = context.requireCaster().posY;
        double z = context.requireCaster().posZ;
        AxisAlignedBB area = AxisAlignedBB
            .getBoundingBox(x - radius, y - radius, z - radius, x + radius, y + radius, z + radius);
        List<EntityCreature> targets = context.getWorld()
            .getEntitiesWithinAABB(EntityCreature.class, area);
        double radiusSquared = radius * radius;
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

        for (EntityCreature target : targets) {
            if (target == context.requireCaster() || target.getDistanceSq(x, y, z) > radiusSquared
                || !SpellDamage.canAffect(context.getOwner(), target)) {
                continue;
            }
            FearEffectHandler.setSource(
                target,
                context.requireCaster()
                    .getUniqueID());
            MindTrickEffectHandler.clearTargets(target);
            target.addPotionEffect(new PotionEffect(ModPotions.fear.id, duration, amplifier));
        }
    }
}
