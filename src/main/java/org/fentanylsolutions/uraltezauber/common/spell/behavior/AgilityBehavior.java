package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellEffectStrength;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

/** Official generic buff behavior configured for Agility's two effects. */
public final class AgilityBehavior implements SpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.agility";

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return SpellBehaviorEffects.supportsDirectedCast(origin, source);
    }

    @Override
    public boolean cast(SpellCastContext context) {
        EntityLivingBase target = SpellBehaviorTargets.casterOrNearestInOriginBlock(context);
        if (target == null || (context.getSource() == SpellCastSource.NPC && hasAllEffects(target))) {
            return false;
        }

        int speedDuration = context.getProfile()
            .scale(BuiltInSpellProperties.SPEED_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        int jumpDuration = context.getProfile()
            .scale(BuiltInSpellProperties.JUMP_BOOST_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        double potency = context.getProfile()
            .getModifiers()
            .get(BuiltInSpellModifiers.POTENCY);
        int speedAmplifier = SpellEffectStrength.applyStandardBonus(
            context.getProfile()
                .getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.SPEED_STRENGTH),
            potency);
        int jumpAmplifier = SpellEffectStrength.applyStandardBonus(
            context.getProfile()
                .getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.JUMP_BOOST_STRENGTH),
            potency);

        applyEffects(target, speedDuration, speedAmplifier, jumpDuration, jumpAmplifier);
        UralteZauberNetwork.sendSpellEntityEffect(SpellIds.AGILITY, target);
        float pitch = 1.2F + 0.4F * (context.getWorld().rand.nextFloat() - 0.5F);
        SpellBehaviorEffects.playSound(context, CAST_SOUND, 0.7F, pitch);
        return true;
    }

    static boolean hasAllEffects(EntityLivingBase target) {
        return target.isPotionActive(Potion.moveSpeed) && target.isPotionActive(Potion.jump);
    }

    static void applyEffects(EntityLivingBase target, int speedDuration, int speedAmplifier, int jumpDuration,
        int jumpAmplifier) {
        target.addPotionEffect(new PotionEffect(Potion.moveSpeed.id, speedDuration, speedAmplifier, false));
        target.addPotionEffect(new PotionEffect(Potion.jump.id, jumpDuration, jumpAmplifier, false));
    }
}
