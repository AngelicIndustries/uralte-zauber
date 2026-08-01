package org.fentanylsolutions.uraltezauber.common.spell;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class LightningSigilStatsTest {

    @Test
    public void acceptsBoundedOfficialProperties() {
        assertTrue(new LightningSigilStats(10, 1, 6, 1, 3, 4).isSupported());
    }

    @Test
    public void rejectsUnboundedPlacementAndChainProperties() {
        assertFalse(new LightningSigilStats(1025, 1, 6, 1, 3, 4).isSupported());
        assertFalse(new LightningSigilStats(10, 65, 6, 1, 3, 4).isSupported());
        assertFalse(new LightningSigilStats(10, 1, 6, 65, 3, 4).isSupported());
        assertFalse(new LightningSigilStats(10, 1, 6, 1, 65, 4).isSupported());
        assertFalse(new LightningSigilStats(10, 1, -1, 1, 3, 4).isSupported());
        assertFalse(new LightningSigilStats(10, 1, 6, 1, 3, -1).isSupported());
    }
}
