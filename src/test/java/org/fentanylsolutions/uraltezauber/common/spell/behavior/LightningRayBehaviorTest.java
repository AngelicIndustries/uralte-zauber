package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class LightningRayBehaviorTest {

    @Test
    public void damagesEveryTenCastingTicks() {
        assertFalse(LightningRayBehavior.isDamageTick(1));
        assertFalse(LightningRayBehavior.isDamageTick(9));
        assertTrue(LightningRayBehavior.isDamageTick(10));
        assertTrue(LightningRayBehavior.isDamageTick(20));
    }

    @Test
    public void targetAndFreeArcsUseOfficialCadence() {
        assertFalse(LightningRayBehavior.isTargetArcTick(1));
        assertTrue(LightningRayBehavior.isTargetArcTick(3));
        assertTrue(LightningRayBehavior.isTargetArcTick(6));
        assertFalse(LightningRayBehavior.isFreeArcTick(3));
        assertTrue(LightningRayBehavior.isFreeArcTick(4));
        assertTrue(LightningRayBehavior.isFreeArcTick(8));
    }

    @Test
    public void freeArcStopsAtEightyPercentOfRange() {
        assertEquals(8, LightningRayBehavior.freeArcRange(10), 0);
    }

    @Test
    public void usesOfficialAimAssist() {
        assertEquals(0.6, new LightningRayBehavior().aimAssist(), 0.0001);
    }
}
