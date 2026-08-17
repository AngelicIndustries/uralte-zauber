package org.fentanylsolutions.uraltezauber.common.spell;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class LightningPulseStatsTest {

    @Test
    public void acceptsOfficialValuesAndRejectsUnsafeAreaOrVelocity() {
        assertTrue(new LightningPulseStats(3, 8, 0.8).isSupported());
        assertFalse(new LightningPulseStats(0, 8, 0.8).isSupported());
        assertFalse(new LightningPulseStats(129, 8, 0.8).isSupported());
        assertFalse(new LightningPulseStats(3, Double.NaN, 0.8).isSupported());
        assertFalse(new LightningPulseStats(3, 8, 65).isSupported());
    }
}
