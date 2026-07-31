package org.fentanylsolutions.uraltezauber.common.spell;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PocketFurnaceStatsTest {

    @Test
    public void acceptsBoundedWorldConstructValues() {
        assertTrue(new PocketFurnaceStats(10, 0.75, 5, 600, 60).isSupported());
    }

    @Test
    public void rejectsEmptyFuelAndUnboundedPlacement() {
        assertFalse(new PocketFurnaceStats(10, 0.75, 0, 600, 60).isSupported());
        assertFalse(new PocketFurnaceStats(1025, 0.75, 5, 600, 60).isSupported());
    }
}
