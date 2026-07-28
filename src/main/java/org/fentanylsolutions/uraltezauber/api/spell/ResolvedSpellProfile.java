package org.fentanylsolutions.uraltezauber.api.spell;

import java.util.Objects;

import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifierKey;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.api.spell.property.SpellPropertyKey;

/**
 * Authoritative numerical view of a spell definition for one cast.
 *
 * <p>
 * The profile keeps the original definition and immutable modifier set
 * together so every casting path uses the same cost, timing, and property
 * calculations.
 * </p>
 */
public final class ResolvedSpellProfile {

    private static final double COST_ROUNDING_EPSILON = 0.1;

    private final SpellDefinition definition;
    private final SpellModifiers modifiers;

    private ResolvedSpellProfile(SpellDefinition definition, SpellModifiers modifiers) {
        this.definition = Objects.requireNonNull(definition, "definition");
        this.modifiers = Objects.requireNonNull(modifiers, "modifiers");
    }

    public static ResolvedSpellProfile resolve(SpellDefinition definition, SpellModifiers modifiers) {
        return new ResolvedSpellProfile(definition, modifiers);
    }

    public SpellDefinition getDefinition() {
        return definition;
    }

    public SpellModifiers getModifiers() {
        return modifiers;
    }

    public int getManaCost() {
        return saturatingFloor(
            definition.getManaCost() * modifiers.get(BuiltInSpellModifiers.MANA_COST) + COST_ROUNDING_EPSILON);
    }

    public int getChargeUpTicks() {
        return saturatingFloor(definition.getChargeUpTicks() * modifiers.get(BuiltInSpellModifiers.CHARGE_UP));
    }

    public int getCooldownTicks() {
        return saturatingFloor(definition.getCooldownTicks() * modifiers.get(BuiltInSpellModifiers.COOLDOWN));
    }

    public int getProgression() {
        return saturatingFloor(definition.getManaCost() * modifiers.get(BuiltInSpellModifiers.PROGRESSION));
    }

    public double scale(SpellPropertyKey<Double> property, SpellModifierKey modifier) {
        double baseValue = definition.getBaseProperties()
            .require(Objects.requireNonNull(property, "property"));
        double result = baseValue * modifiers.get(Objects.requireNonNull(modifier, "modifier"));
        if (!Double.isFinite(result) || result < 0) {
            throw new ArithmeticException(
                "Resolved spell property is outside the supported range: " + property.getId());
        }
        return result;
    }

    public int scale(SpellPropertyKey<Integer> property, SpellModifierKey modifier, SpellRounding rounding) {
        int baseValue = definition.getBaseProperties()
            .require(Objects.requireNonNull(property, "property"));
        double result = baseValue * modifiers.get(Objects.requireNonNull(modifier, "modifier"));
        return saturatingRound(result, Objects.requireNonNull(rounding, "rounding"));
    }

    private static int saturatingFloor(double value) {
        return saturatingRound(value, SpellRounding.FLOOR);
    }

    private static int saturatingRound(double value, SpellRounding rounding) {
        if (Double.isNaN(value) || value < 0) {
            throw new ArithmeticException("Resolved spell value must be non-negative");
        }
        if (value >= Integer.MAX_VALUE) {
            return Integer.MAX_VALUE;
        }
        return (int) rounding.apply(value);
    }
}
