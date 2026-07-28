package org.fentanylsolutions.uraltezauber.api.spell.modifier;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable collection of multiplicative spell modifiers.
 *
 * <p>
 * A missing channel has the identity value {@code 1}. Independent sources
 * are composed by multiplication, which prevents equipment, effects, commands,
 * and add-ons from silently replacing one another.
 * </p>
 */
public final class SpellModifiers {

    private static final SpellModifiers EMPTY = new SpellModifiers(Collections.emptyMap());

    private final Map<SpellModifierKey, Double> multipliers;

    private SpellModifiers(Map<SpellModifierKey, Double> multipliers) {
        this.multipliers = Collections.unmodifiableMap(new LinkedHashMap<>(multipliers));
    }

    public static SpellModifiers empty() {
        return EMPTY;
    }

    public static Builder builder() {
        return new Builder();
    }

    public double get(SpellModifierKey key) {
        Double multiplier = multipliers.get(Objects.requireNonNull(key, "key"));
        return multiplier == null ? 1 : multiplier;
    }

    /**
     * Scales this channel's distance from its identity value.
     *
     * <p>
     * For example, amplifying {@code 1.25} by {@code 2} produces
     * {@code 1.5}, while amplifying {@code 0.8} by {@code 2} produces
     * {@code 0.6}.
     * </p>
     */
    public double getAmplified(SpellModifierKey key, double scalar) {
        requireFiniteNonNegative(scalar, "scalar");
        double result = (get(key) - 1) * scalar + 1;
        return requireFiniteNonNegative(result, "amplified modifier");
    }

    public SpellModifiers combine(SpellModifiers other) {
        Objects.requireNonNull(other, "other");
        if (multipliers.isEmpty()) {
            return other;
        }
        if (other.multipliers.isEmpty()) {
            return this;
        }

        Builder builder = builder();
        multipliers.forEach(builder::multiply);
        other.multipliers.forEach(builder::multiply);
        return builder.build();
    }

    public Map<SpellModifierKey, Double> asMap() {
        return multipliers;
    }

    private static double requireFiniteNonNegative(double value, String name) {
        if (!Double.isFinite(value) || value < 0) {
            throw new IllegalArgumentException(name + " must be a non-negative finite number");
        }
        return value;
    }

    public static final class Builder {

        private final Map<SpellModifierKey, Double> multipliers = new LinkedHashMap<>();

        /**
         * Multiplies a contribution into the selected modifier channel.
         */
        public Builder multiply(SpellModifierKey key, double multiplier) {
            Objects.requireNonNull(key, "key");
            requireFiniteNonNegative(multiplier, "multiplier");
            double combined = getCurrent(key) * multiplier;
            requireFiniteNonNegative(combined, "combined modifier");
            if (combined == 1) {
                multipliers.remove(key);
            } else {
                multipliers.put(key, combined);
            }
            return this;
        }

        public SpellModifiers build() {
            return multipliers.isEmpty() ? SpellModifiers.empty() : new SpellModifiers(multipliers);
        }

        private double getCurrent(SpellModifierKey key) {
            Double current = multipliers.get(key);
            return current == null ? 1 : current;
        }
    }
}
