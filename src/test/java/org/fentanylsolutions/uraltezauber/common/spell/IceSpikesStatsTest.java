package org.fentanylsolutions.uraltezauber.common.spell;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class IceSpikesStatsTest {

    @Test
    public void acceptsOfficialValuesAndRejectsUnsafeBounds() {
        assertTrue(new IceSpikesStats(20, 2.5, 18, 5, 100, 0).isSupported());
        assertFalse(new IceSpikesStats(0, 2.5, 18, 5, 100, 0).isSupported());
        assertFalse(new IceSpikesStats(20, 65, 18, 5, 100, 0).isSupported());
        assertFalse(new IceSpikesStats(20, 2.5, 257, 5, 100, 0).isSupported());
        assertFalse(new IceSpikesStats(20, 2.5, 18, Double.NaN, 100, 0).isSupported());
        assertFalse(new IceSpikesStats(20, 2.5, 18, 5, -1, 0).isSupported());
    }
}
