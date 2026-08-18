package org.fentanylsolutions.uraltezauber.common.effect;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.potion.Potion;

import org.junit.Test;

public class PotionDecayTest {

    @Test
    public void usesVanillaWitherTimingAtEachAmplifier() {
        int id = firstAvailablePotionId();
        try {
            PotionDecay decay = new PotionDecay(id);
            assertTrue(decay.isReady(50, 0));
            assertFalse(decay.isReady(49, 0));
            assertTrue(decay.isReady(24, 1));
            assertFalse(decay.isReady(23, 1));
            assertTrue(decay.isReady(1, 5));
        } finally {
            Potion.potionTypes[id] = null;
        }
    }

    private static int firstAvailablePotionId() {
        for (int id = 24; id < Potion.potionTypes.length; id++) {
            if (Potion.potionTypes[id] == null) {
                return id;
            }
        }
        throw new AssertionError("No available potion ID");
    }
}
