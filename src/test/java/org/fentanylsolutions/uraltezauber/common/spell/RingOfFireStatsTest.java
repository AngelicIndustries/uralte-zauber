package org.fentanylsolutions.uraltezauber.common.spell;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class RingOfFireStatsTest {

    @Test
    public void acceptsOfficialValuesAndRejectsUnsafeBounds() {
        assertTrue(new RingOfFireStats(600, 2.5, 1, 10).isSupported());
        assertFalse(new RingOfFireStats(0, 2.5, 1, 10).isSupported());
        assertFalse(new RingOfFireStats(600, 65, 1, 10).isSupported());
        assertFalse(new RingOfFireStats(600, 2.5, Double.NaN, 10).isSupported());
        assertFalse(new RingOfFireStats(600, 2.5, 1, -1).isSupported());
    }
}
