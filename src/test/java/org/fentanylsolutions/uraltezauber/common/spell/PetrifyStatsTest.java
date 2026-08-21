package org.fentanylsolutions.uraltezauber.common.spell;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PetrifyStatsTest {

    @Test
    public void acceptsOfficialDurationAndRejectsUnsafeValues() {
        assertTrue(PetrifyStats.isSupported(900));
        assertTrue(PetrifyStats.isSupported(PetrifyStats.MAXIMUM_DURATION_TICKS));
        assertFalse(PetrifyStats.isSupported(0));
        assertFalse(PetrifyStats.isSupported(-1));
        assertFalse(PetrifyStats.isSupported(PetrifyStats.MAXIMUM_DURATION_TICKS + 1));
    }
}
