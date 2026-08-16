package org.fentanylsolutions.uraltezauber.client.entity;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class EntityLightningArcFXTest {

    @Test
    public void matchesOriginalPostIncrementParticleLifetime() {
        assertFalse(EntityLightningArcFX.hasExpired(0));
        assertFalse(EntityLightningArcFX.hasExpired(3));
        assertTrue(EntityLightningArcFX.hasExpired(4));
    }
}
