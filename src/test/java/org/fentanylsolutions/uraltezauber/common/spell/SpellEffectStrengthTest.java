package org.fentanylsolutions.uraltezauber.common.spell;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

public class SpellEffectStrengthTest {

    @Test
    public void matchesOfficialStandardPotencyThresholds() {
        assertEquals(0, SpellEffectStrength.standardBonusAmplifier(1));
        assertEquals(0, SpellEffectStrength.standardBonusAmplifier(1.3));
        assertEquals(1, SpellEffectStrength.standardBonusAmplifier(1.45));
        assertEquals(2, SpellEffectStrength.standardBonusAmplifier(1.8));
    }

    @Test
    public void appliesBonusWithoutProducingAnInvalidAmplifier() {
        assertEquals(1, SpellEffectStrength.applyStandardBonus(1, 1));
        assertEquals(2, SpellEffectStrength.applyStandardBonus(1, 1.45));
        assertEquals(0, SpellEffectStrength.applyStandardBonus(1, 0));
    }

    @Test
    public void rejectsInvalidInputs() {
        assertThrows(IllegalArgumentException.class, () -> SpellEffectStrength.standardBonusAmplifier(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> SpellEffectStrength.standardBonusAmplifier(-1));
        assertThrows(IllegalArgumentException.class, () -> SpellEffectStrength.applyStandardBonus(-1, 1));
    }
}
