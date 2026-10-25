package org.fentanylsolutions.uraltezauber.client.render;

import static org.junit.Assert.*;

import org.junit.Test;

public class HammerImpactShakeTest {

    @Test
    public void referencePulseAlternatesSmoothlyAndEndsWithoutResidualTilt() {
        assertEquals(-3, HammerImpactShake.pitchAtAge(0), 0);
        assertEquals(0, HammerImpactShake.pitchAtAge(.5F), 0);
        assertEquals(3, HammerImpactShake.pitchAtAge(1), 0);
        assertEquals(-2.5F, HammerImpactShake.pitchAtAge(2), 0);
        assertEquals(.5F, HammerImpactShake.pitchAtAge(11), 0);
        assertEquals(0, HammerImpactShake.pitchAtAge(12), 0);
        assertEquals(0, HammerImpactShake.pitchAtAge(100), 0);
        for (float age = 0; age <= 12; age += .125F) {
            assertTrue(Math.abs(HammerImpactShake.pitchAtAge(age)) <= 3);
        }
    }
}
