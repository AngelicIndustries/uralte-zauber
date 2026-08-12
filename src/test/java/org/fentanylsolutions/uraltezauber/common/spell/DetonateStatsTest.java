package org.fentanylsolutions.uraltezauber.common.spell;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class DetonateStatsTest {

    @Test
    public void officialFalloffReachesZeroAtThreeBlocks() {
        DetonateStats stats = new DetonateStats(12, 3, 1);

        assertEquals(12, stats.damageAtDistance(0), 0);
        assertEquals(8, stats.damageAtDistance(1), 0);
        assertEquals(2, stats.damageAtDistance(2.5), 0);
        assertEquals(0, stats.damageAtDistance(3), 0);
        assertEquals(0, stats.damageAtDistance(4), 0);
    }

    @Test
    public void potencyScalesDamageAfterDistanceFalloff() {
        DetonateStats stats = new DetonateStats(12, 3, 1.5);

        assertEquals(9, stats.damageAtDistance(1.5), 0);
    }

    @Test
    public void acceptsOfficialValuesAndRejectsUnsafeBounds() {
        assertTrue(new DetonateStats(12, 3, 1).isSupported());
        assertFalse(new DetonateStats(Double.NaN, 3, 1).isSupported());
        assertTrue(new DetonateStats(12, 0, 1).isSupported());
        assertFalse(new DetonateStats(12, 65, 1).isSupported());
        assertFalse(new DetonateStats(12, 3, Double.MAX_VALUE).isSupported());
    }
}
