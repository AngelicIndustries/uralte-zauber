package org.fentanylsolutions.uraltezauber.common.spell;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class FrostSigilStatsTest {

    @Test
    public void acceptsBoundedOfficialProperties() {
        assertTrue(new FrostSigilStats(10, 1, 8, 200, 1).isSupported());
    }

    @Test
    public void rejectsUnboundedPlacementAndNegativeEffects() {
        assertFalse(new FrostSigilStats(1025, 1, 8, 200, 1).isSupported());
        assertFalse(new FrostSigilStats(10, 65, 8, 200, 1).isSupported());
        assertFalse(new FrostSigilStats(10, 1, 8, -1, 1).isSupported());
        assertFalse(new FrostSigilStats(10, 1, 8, 200, -1).isSupported());
    }
}
