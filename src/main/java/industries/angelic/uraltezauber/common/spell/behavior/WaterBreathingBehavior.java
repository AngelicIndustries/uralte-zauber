package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellEffectStrength;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Official generic buff behavior configured for vanilla Water Breathing. */
public final class WaterBreathingBehavior implements SpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.water_breathing";

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return source != SpellCastSource.NPC && SpellBehaviorEffects.supportsDirectedCast(origin, source);
    }

    @Override
    public boolean cast(SpellCastContext context) {
        EntityLivingBase target = SpellBehaviorTargets.casterOrNearestInOriginBlock(context);
        if (target == null) {
            return false;
        }

        int duration = context.getProfile()
            .scale(BuiltInSpellProperties.EFFECT_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        int amplifier = SpellEffectStrength.applyStandardBonus(
            context.getProfile()
                .base(BuiltInSpellProperties.EFFECT_STRENGTH),
            context.getProfile()
                .getModifiers()
                .get(BuiltInSpellModifiers.POTENCY));

        applyEffect(target, duration, amplifier);
        UralteZauberNetwork.sendSpellEntityEffect(SpellIds.WATER_BREATHING, target);
        float pitch = 1.2F + 0.4F * (context.getWorld().rand.nextFloat() - 0.5F);
        SpellBehaviorEffects.playSound(context, CAST_SOUND, 0.7F, pitch);
        return true;
    }

    static void applyEffect(EntityLivingBase target, int duration, int amplifier) {
        target.addPotionEffect(new PotionEffect(Potion.waterBreathing.id, duration, amplifier, false));
    }
}
