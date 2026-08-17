package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.PotionEffect;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellEffectStrength;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

/** Official generic self-buff behavior configured for Static Aura. */
public final class StaticAuraBehavior implements SpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.static_aura";

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return SpellBehaviorEffects.supportsDirectedCast(origin, source);
    }

    @Override
    public boolean cast(SpellCastContext context) {
        EntityLivingBase target = SpellBehaviorTargets.casterOrNearestInOriginBlock(context);
        if (target == null
            || context.getSource() == SpellCastSource.NPC && target.isPotionActive(ModPotions.staticAura)) {
            return false;
        }

        int duration = context.getProfile()
            .scale(BuiltInSpellProperties.STATIC_AURA_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        int amplifier = SpellEffectStrength.applyStandardBonus(
            context.getProfile()
                .getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.STATIC_AURA_STRENGTH),
            context.getProfile()
                .getModifiers()
                .get(BuiltInSpellModifiers.POTENCY));

        applyEffect(target, duration, amplifier);
        UralteZauberNetwork.sendSpellEntityEffect(SpellIds.STATIC_AURA, target);
        float pitch = 1.6F + 0.4F * (context.getWorld().rand.nextFloat() - 0.5F);
        SpellBehaviorEffects.playSound(context, CAST_SOUND, 1, pitch);
        return true;
    }

    static void applyEffect(EntityLivingBase target, int duration, int amplifier) {
        target.addPotionEffect(new PotionEffect(ModPotions.staticAura.id, duration, amplifier, false));
    }
}
