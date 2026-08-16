package org.fentanylsolutions.uraltezauber.common.spell;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ChainLightningStatsTest {

    @Test
    public void acceptsOfficialValuesAndRejectsUnsafeTopology() {
        assertTrue(new ChainLightningStats(10, 8, 6, 10, 5, 5, 5, 2).isSupported());
        assertFalse(new ChainLightningStats(Double.NaN, 8, 6, 10, 5, 5, 5, 2).isSupported());
        assertFalse(new ChainLightningStats(10, 8, 6, 0, 5, 5, 5, 2).isSupported());
        assertFalse(new ChainLightningStats(10, 8, 6, 10, 65, 5, 5, 2).isSupported());
        assertFalse(new ChainLightningStats(10, 8, 6, 10, 5, 5, 33, 2).isSupported());
        assertFalse(new ChainLightningStats(10, 8, 6, 10, 5, 5, 5, 17).isSupported());
    }
}
