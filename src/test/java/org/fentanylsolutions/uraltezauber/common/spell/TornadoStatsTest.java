package org.fentanylsolutions.uraltezauber.common.spell;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class TornadoStatsTest {

    @Test
    public void acceptsOfficialValuesAndRejectsUnsafeBounds() {
        assertTrue(new TornadoStats(200, 0.33, 4, 1, 0.2).isSupported());
        assertFalse(new TornadoStats(0, 0.33, 4, 1, 0.2).isSupported());
        assertFalse(new TornadoStats(200, Double.NaN, 4, 1, 0.2).isSupported());
        assertFalse(new TornadoStats(200, 0.33, 65, 1, 0.2).isSupported());
        assertFalse(new TornadoStats(200, 0.33, 4, Double.NaN, 0.2).isSupported());
        assertFalse(new TornadoStats(200, 0.33, 4, 1, 17).isSupported());
    }
}
