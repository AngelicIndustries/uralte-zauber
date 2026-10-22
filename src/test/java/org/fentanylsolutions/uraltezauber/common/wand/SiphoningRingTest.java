package org.fentanylsolutions.uraltezauber.common.wand;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class SiphoningRingTest {

    @Test
    public void bonusTruncatesAfterOneThirtyPercentMultiplierAndSaturates() {
        assertEquals(5, WandUpgradeEventHandler.siphonAmount(5, false));
        assertEquals(6, WandUpgradeEventHandler.siphonAmount(5, true));
        assertEquals(11, WandUpgradeEventHandler.siphonAmount(9, true));
        assertEquals(13, WandUpgradeEventHandler.siphonAmount(10, true));
        assertEquals(0, WandUpgradeEventHandler.siphonAmount(0, true));
        assertEquals(Integer.MAX_VALUE, WandUpgradeEventHandler.siphonAmount(Integer.MAX_VALUE, true));
    }
}
