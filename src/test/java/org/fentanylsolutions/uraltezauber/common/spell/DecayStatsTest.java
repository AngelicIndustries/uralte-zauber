package org.fentanylsolutions.uraltezauber.common.spell;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class DecayStatsTest {

    @Test
    public void acceptsOfficialValuesAndRejectsUnsafeBounds() {
        assertTrue(new DecayStats(400, 400, 5, 2, 6).isSupported());
        assertTrue(new DecayStats(400, 400, 0, 0, 0).isSupported());
        assertFalse(new DecayStats(0, 400, 5, 2, 6).isSupported());
        assertFalse(new DecayStats(400, 0, 5, 2, 6).isSupported());
        assertFalse(new DecayStats(400, 400, 257, 2, 6).isSupported());
        assertFalse(new DecayStats(400, 400, 5, 65, 6).isSupported());
        assertFalse(new DecayStats(400, 400, 5, 2, 129).isSupported());
    }
}
