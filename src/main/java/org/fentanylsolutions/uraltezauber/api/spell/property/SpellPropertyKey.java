package org.fentanylsolutions.uraltezauber.api.spell.property;

import java.util.Objects;
import java.util.function.Predicate;

import net.minecraft.util.ResourceLocation;

public final class SpellPropertyKey<T> {

    private final ResourceLocation id;
    private final Class<T> valueType;
    private final SpellPropertyCodec<T> codec;
    private final Predicate<T> validator;
    private final String validationDescription;

    public SpellPropertyKey(ResourceLocation id, Class<T> valueType, SpellPropertyCodec<T> codec,
        Predicate<T> validator, String validationDescription) {
        this.id = Objects.requireNonNull(id, "id");
        this.valueType = Objects.requireNonNull(valueType, "valueType");
        this.codec = Objects.requireNonNull(codec, "codec");
        this.validator = Objects.requireNonNull(validator, "validator");
        this.validationDescription = Objects.requireNonNull(validationDescription, "validationDescription");
    }

    public ResourceLocation getId() {
        return id;
    }

    public Class<T> getValueType() {
        return valueType;
    }

    public SpellPropertyCodec<T> getCodec() {
        return codec;
    }

    public void validate(T value) {
        if (value == null || !valueType.isInstance(value) || !validator.test(value)) {
            throw new IllegalArgumentException(
                "Invalid value for spell property " + id + "; expected " + validationDescription);
        }
    }

    @Override
    public boolean equals(Object object) {
        return object == this || object instanceof SpellPropertyKey<?>other && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return id.toString();
    }
}
