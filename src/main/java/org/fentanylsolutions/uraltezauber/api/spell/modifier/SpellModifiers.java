package org.fentanylsolutions.uraltezauber.api.spell.modifier;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.spell.property.SpellPropertyKey;

/**
 * Immutable collection of multiplicative spell modifiers.
 *
 * <p>
 * A missing channel has the identity value {@code 1}. Independent sources
 * are composed by multiplication, which prevents equipment, effects, commands,
 * and add-ons from silently replacing one another.
 * </p>
 *
 * <p>
 * It may also set numeric properties outright for one cast, as a channelled
 * spell sets what its mana grows. A set value stands in for the property's
 * base, and the multipliers still apply to it.
 * </p>
 */
public final class SpellModifiers {

    private static final SpellModifiers EMPTY = new SpellModifiers(Collections.emptyMap(), Collections.emptyMap());

    private final Map<SpellModifierKey, Double> multipliers;
    private final Map<ResourceLocation, Double> values;

    private SpellModifiers(Map<SpellModifierKey, Double> multipliers, Map<ResourceLocation, Double> values) {
        this.multipliers = Collections.unmodifiableMap(new LinkedHashMap<>(multipliers));
        this.values = Collections.unmodifiableMap(new LinkedHashMap<>(values));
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

    /** The value this cast sets the property to in place of its base, or {@code null} to keep the base. */
    public Double value(SpellPropertyKey<?> property) {
        return values.get(
            Objects.requireNonNull(property, "property")
                .getId());
    }

    /** The properties this cast sets, by ID. */
    public Map<ResourceLocation, Double> values() {
        return values;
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

    /** Both sets of multipliers multiplied together; where both set a property, {@code other}'s value stands. */
    public SpellModifiers combine(SpellModifiers other) {
        Objects.requireNonNull(other, "other");
        if (multipliers.isEmpty() && values.isEmpty()) {
            return other;
        }
        if (other.multipliers.isEmpty() && other.values.isEmpty()) {
            return this;
        }

        Builder builder = builder();
        multipliers.forEach(builder::multiply);
        other.multipliers.forEach(builder::multiply);
        builder.values.putAll(values);
        builder.values.putAll(other.values);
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
        private final Map<ResourceLocation, Double> values = new LinkedHashMap<>();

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

        /** Sets a numeric property for the cast, in place of its base; the multipliers still apply to it. */
        public Builder set(SpellPropertyKey<?> property, double value) {
            Objects.requireNonNull(property, "property");
            if (property.getValueType() != Double.class && property.getValueType() != Integer.class) {
                throw new IllegalArgumentException("Only numeric spell properties can be set: " + property.getId());
            }
            values.put(property.getId(), requireFiniteNonNegative(value, "value of " + property.getId()));
            return this;
        }

        public SpellModifiers build() {
            return multipliers.isEmpty() && values.isEmpty() ? SpellModifiers.empty()
                : new SpellModifiers(multipliers, values);
        }

        private double getCurrent(SpellModifierKey key) {
            Double current = multipliers.get(key);
            return current == null ? 1 : current;
        }
    }
}
