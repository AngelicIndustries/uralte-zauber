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

    /**
     * A property's value for this cast before any multiplier: what the cast sets it to, else the spell's base. A set
     * whole-number property rounds down.
     */
    public <T> T base(SpellPropertyKey<T> property) {
        Double value = modifiers.value(Objects.requireNonNull(property, "property"));
        T baseValue = definition.getBaseProperties()
            .require(property);
        if (value == null) return baseValue;
        if (property.getValueType() == Integer.class) {
            return property.getValueType()
                .cast(saturatingFloor(value + 1.0E-9));
        }
        return property.getValueType()
            .cast(value);
    }

    private double unscaled(SpellPropertyKey<? extends Number> property) {
        Double value = modifiers.value(property);
        return value != null ? value
            : definition.getBaseProperties()
                .require(property)
                .doubleValue();
    }

    public double scale(SpellPropertyKey<Double> property, SpellModifierKey modifier) {
        double baseValue = unscaled(Objects.requireNonNull(property, "property"));
        double result = baseValue * modifiers.get(Objects.requireNonNull(modifier, "modifier"));
        if (!Double.isFinite(result) || result < 0) {
            throw new ArithmeticException(
                "Resolved spell property is outside the supported range: " + property.getId());
        }
        return result;
    }

    public int scale(SpellPropertyKey<Integer> property, SpellModifierKey modifier, SpellRounding rounding) {
        double baseValue = unscaled(Objects.requireNonNull(property, "property"));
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
