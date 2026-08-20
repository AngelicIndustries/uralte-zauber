package org.fentanylsolutions.uraltezauber.common.spell;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CobwebsStatsTest {

    @Test
    public void reproducesOfficialBlastUpgradeRadiusCurve() {
        assertEquals(1.23, CobwebsStats.resolveRadius(1.23, 1, 0.25), 0.000001);
        assertEquals(2.45, CobwebsStats.resolveRadius(1.23, 1.25, 0.25), 0.000001);
        assertEquals(4.035, CobwebsStats.resolveRadius(1.23, 1.5, 0.25), 0.000001);
        assertEquals(5.985, CobwebsStats.resolveRadius(1.23, 1.75, 0.25), 0.000001);
    }

    @Test
    public void handlesDisabledBlastScalingWithoutDividingByZero() {
        assertEquals(1.23, CobwebsStats.resolveRadius(1.23, 1, 0), 0);
        assertTrue(Double.isNaN(CobwebsStats.resolveRadius(1.23, 1.25, 0)));
    }

    @Test
    public void acceptsOfficialValuesAndRejectsUnsafeBounds() {
        assertTrue(new CobwebsStats(1.23, 400).isSupported());
        assertFalse(new CobwebsStats(CobwebsStats.MAX_EFFECT_RADIUS + 1, 400).isSupported());
        assertFalse(new CobwebsStats(Double.NaN, 400).isSupported());
        assertFalse(new CobwebsStats(1.23, 0).isSupported());
    }
}
