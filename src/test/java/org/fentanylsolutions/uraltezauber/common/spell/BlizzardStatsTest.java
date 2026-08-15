package org.fentanylsolutions.uraltezauber.common.spell;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class BlizzardStatsTest {

    @Test
    public void acceptsOfficialValuesAndRejectsUnsafeBounds() {
        assertTrue(new BlizzardStats(600, 20, 3, 1).isSupported());
        assertFalse(new BlizzardStats(0, 20, 3, 1).isSupported());
        assertFalse(new BlizzardStats(600, 0, 3, 1).isSupported());
        assertFalse(new BlizzardStats(600, 20, 65, 1).isSupported());
        assertFalse(new BlizzardStats(600, 20, 3, Double.NaN).isSupported());
    }
}
