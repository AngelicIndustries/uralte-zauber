package org.fentanylsolutions.uraltezauber.api.spell.property;

import net.minecraft.util.ResourceLocation;

import org.junit.Assert;
import org.junit.Test;

public class SpellPropertyRegistryTest {

    @Test
    public void rejectsDuplicateIds() {
        SpellPropertyRegistry registry = new SpellPropertyRegistry();
        registry.register(nonNegativeInteger("test"));

        IllegalArgumentException exception = Assert
            .assertThrows(IllegalArgumentException.class, () -> registry.register(nonNegativeInteger("test")));

        Assert.assertTrue(
            exception.getMessage(),
            exception.getMessage()
                .contains("Duplicate spell property ID"));
    }

    @Test
    public void rejectsRegistrationAfterFreeze() {
        SpellPropertyRegistry registry = new SpellPropertyRegistry();
        registry.freeze();

        Assert.assertThrows(IllegalStateException.class, () -> registry.register(nonNegativeInteger("late")));
    }

    @Test
    public void validatesTypedValues() {
        SpellPropertyKey<Integer> key = nonNegativeInteger("amount");

        SpellProperties properties = SpellProperties.builder()
            .put(key, 4)
            .build();

        Assert.assertEquals(Integer.valueOf(4), properties.require(key));
        Assert.assertThrows(
            IllegalArgumentException.class,
            () -> SpellProperties.builder()
                .put(key, -1));
    }

    private static SpellPropertyKey<Integer> nonNegativeInteger(String path) {
        return new SpellPropertyKey<>(
            new ResourceLocation("test", path),
            Integer.class,
            SpellPropertyCodecs.INTEGER,
            value -> value >= 0,
            "a non-negative integer");
    }
}
