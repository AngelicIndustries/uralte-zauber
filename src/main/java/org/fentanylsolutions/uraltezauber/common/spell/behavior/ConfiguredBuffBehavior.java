package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import java.util.function.Supplier;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.api.spell.property.SpellPropertyKey;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.SpellEffectStrength;

/** Shared official self/positional buff lifecycle, including multi-effect buffs. */
public final class ConfiguredBuffBehavior implements SpellBehavior {

    @com.github.bsideup.jabel.Desugar
    public record Effect(Supplier<? extends Potion> potion, SpellPropertyKey<Integer> duration,
        SpellPropertyKey<Integer> strength) {}

    private final Effect[] effects;

    public ConfiguredBuffBehavior(Effect... effects) {
        this.effects = effects.clone();
        if (effects.length == 0) throw new IllegalArgumentException("A buff needs at least one effect");
    }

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
        EntityLivingBase target = SpellBehaviorTargets.casterOrNearestInOriginBlock(context);
        if (target == null || !target.isEntityAlive()) return false;
        if (!applyEffects(context, target)) return false;
        var id = context.getProfile()
            .getDefinition()
            .getId();
        UralteZauberNetwork.sendSpellEntityEffect(id, target);
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell." + id.getResourcePath(), 0.7F, 1.2F);
        return true;
    }

    boolean applyEffects(SpellCastContext context, EntityLivingBase target) {
        boolean allPresent = true;
        for (Effect effect : effects) {
            Potion potion = effect.potion()
                .get();
            if (potion == null) return false;
            allPresent &= target.isPotionActive(potion);
        }
        if (context.getSource() == SpellCastSource.NPC && allPresent) return false;
        for (Effect effect : effects) {
            int duration = context.getProfile()
                .scale(effect.duration(), BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
            int amplifier = SpellEffectStrength.applyStandardBonus(
                context.getProfile()
                    .getDefinition()
                    .getBaseProperties()
                    .require(effect.strength()),
                context.getProfile()
                    .getModifiers()
                    .get(BuiltInSpellModifiers.POTENCY));
            target.addPotionEffect(
                new PotionEffect(
                    effect.potion()
                        .get().id,
                    duration,
                    amplifier));
        }
        return true;
    }
}
