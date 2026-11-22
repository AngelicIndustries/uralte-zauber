package org.fentanylsolutions.uraltezauber.api.spell.property;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public final class SpellProperties {

    private static final SpellProperties EMPTY = new SpellProperties(Collections.emptyMap());

    private final Map<SpellPropertyKey<?>, Object> values;

    private SpellProperties(Map<SpellPropertyKey<?>, Object> values) {
        this.values = Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }

    public static SpellProperties empty() {
        return EMPTY;
    }

    public static Builder builder() {
        return new Builder();
    }

    public boolean contains(SpellPropertyKey<?> key) {
        return values.containsKey(key);
    }

    /** The key of the property with this ID, or {@code null} when the spell has none. */
    public SpellPropertyKey<?> key(net.minecraft.util.ResourceLocation id) {
        for (SpellPropertyKey<?> key : values.keySet()) if (key.getId()
            .equals(id)) return key;
        return null;
    }

    public boolean containsId(net.minecraft.util.ResourceLocation id) {
        return key(id) != null;
    }

    public <T> T require(SpellPropertyKey<T> key) {
        T value = get(key);
        if (value == null) {
            throw new IllegalStateException("Missing required spell property: " + key.getId());
        }
        return value;
    }

    public <T> T getOrDefault(SpellPropertyKey<T> key, T fallback) {
        T value = get(key);
        return value == null ? fallback : value;
    }

    public Map<SpellPropertyKey<?>, Object> asMap() {
        return values;
    }

    private <T> T get(SpellPropertyKey<T> key) {
        Object value = values.get(Objects.requireNonNull(key, "key"));
        return value == null ? null
            : key.getValueType()
                .cast(value);
    }

    public static final class Builder {

        private final Map<SpellPropertyKey<?>, Object> values = new LinkedHashMap<>();

        public <T> Builder put(SpellPropertyKey<T> key, T value) {
            Objects.requireNonNull(key, "key")
                .validate(value);
            Object previous = values.putIfAbsent(key, value);
            if (previous != null) {
                throw new IllegalArgumentException("Duplicate spell property value: " + key.getId());
            }
            return this;
        }

        public SpellProperties build() {
            return values.isEmpty() ? SpellProperties.empty() : new SpellProperties(values);
        }
    }
}
