package org.fentanylsolutions.uraltezauber.api.spell.modifier;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;

import net.minecraft.util.ResourceLocation;

import org.junit.Test;

public class SpellModifiersTest {

    private static final SpellModifierKey TEST_KEY = new SpellModifierKey(new ResourceLocation("uraltezauber", "test"));

    @Test
    public void emptySetUsesIdentityValues() {
        assertEquals(
            1,
            SpellModifiers.empty()
                .get(TEST_KEY),
            0);
        assertSame(
            SpellModifiers.empty(),
            SpellModifiers.builder()
                .build());
    }

    @Test
    public void contributionsAndIndependentSetsComposeMultiplicatively() {
        SpellModifiers equipment = SpellModifiers.builder()
            .multiply(TEST_KEY, 1.5)
            .multiply(TEST_KEY, 2)
            .build();
        SpellModifiers effect = SpellModifiers.builder()
            .multiply(new SpellModifierKey(new ResourceLocation("uraltezauber", "test")), 0.5)
            .build();

        SpellModifiers combined = equipment.combine(effect);

        assertEquals(3, equipment.get(TEST_KEY), 0);
        assertEquals(1.5, combined.get(TEST_KEY), 0);
        assertEquals(1.5, combined.getAmplified(TEST_KEY, 1), 0);
        assertEquals(2, combined.getAmplified(TEST_KEY, 2), 0);
    }

    @Test
    public void identityContributionsAreNotStored() {
        SpellModifiers modifiers = SpellModifiers.builder()
            .multiply(TEST_KEY, 2)
            .multiply(TEST_KEY, 0.5)
            .build();

        assertFalse(
            modifiers.asMap()
                .containsKey(TEST_KEY));
        assertSame(SpellModifiers.empty(), modifiers);
    }

    @Test
    public void invalidOrOverflowingContributionsAreRejected() {
        assertThrows(
            IllegalArgumentException.class,
            () -> SpellModifiers.builder()
                .multiply(TEST_KEY, -1));
        assertThrows(
            IllegalArgumentException.class,
            () -> SpellModifiers.builder()
                .multiply(TEST_KEY, Double.NaN));
        assertThrows(
            IllegalArgumentException.class,
            () -> SpellModifiers.builder()
                .multiply(TEST_KEY, Double.POSITIVE_INFINITY));
        assertThrows(
            IllegalArgumentException.class,
            () -> SpellModifiers.builder()
                .multiply(TEST_KEY, Double.MAX_VALUE)
                .multiply(TEST_KEY, 2));
    }

    @Test
    public void amplifiedModifiersCannotCrossBelowZero() {
        SpellModifiers reduction = SpellModifiers.builder()
            .multiply(TEST_KEY, 0.25)
            .build();

        assertThrows(IllegalArgumentException.class, () -> reduction.getAmplified(TEST_KEY, 2));
    }
}
