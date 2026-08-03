package org.fentanylsolutions.uraltezauber.common.spell;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class SixthSenseStatsTest {

    @Test
    public void encodesOfficialRangeUpgradeLevelsInPotionAmplifier() {
        assertEquals(0, SixthSenseStats.amplifierForMultiplier(1, 0.25));
        assertEquals(1, SixthSenseStats.amplifierForMultiplier(1.25, 0.25));
        assertEquals(3, SixthSenseStats.amplifierForMultiplier(1.75, 0.25));
        assertEquals(25, SixthSenseStats.radiusForAmplifier(20, 1, 0.25), 0);
        assertEquals(35, SixthSenseStats.radiusForAmplifier(20, 3, 0.25), 0);
    }

    @Test
    public void rejectsInvalidAndNetworkUnsafeUpgradeLevels() {
        assertEquals(-1, SixthSenseStats.amplifierForMultiplier(0.5, 0.25));
        assertEquals(-1, SixthSenseStats.amplifierForMultiplier(33, 0.25));
        assertEquals(-1, SixthSenseStats.amplifierForMultiplier(2, 0));
    }
}
