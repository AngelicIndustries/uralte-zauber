package org.fentanylsolutions.uraltezauber.common.casting;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

public class SpellCastingTest {

    @Test
    public void distributesOfficialContinuousCostAcrossHalfSeconds() {
        assertEquals(3, SpellCasting.distributedManaCost(5, 0));
        assertEquals(0, SpellCasting.distributedManaCost(5, 1));
        assertEquals(2, SpellCasting.distributedManaCost(5, 10));
        assertEquals(3, SpellCasting.distributedManaCost(5, 20));
        assertEquals(2, SpellCasting.distributedManaCost(5, 30));
    }

    @Test
    public void evenContinuousCostSplitsWithoutRemainder() {
        assertEquals(2, SpellCasting.distributedManaCost(4, 0));
        assertEquals(2, SpellCasting.distributedManaCost(4, 10));
    }

    @Test
    public void rejectsInvalidContinuousCostInputs() {
        assertThrows(IllegalArgumentException.class, () -> SpellCasting.distributedManaCost(-1, 0));
        assertThrows(IllegalArgumentException.class, () -> SpellCasting.distributedManaCost(1, -1));
    }
}
