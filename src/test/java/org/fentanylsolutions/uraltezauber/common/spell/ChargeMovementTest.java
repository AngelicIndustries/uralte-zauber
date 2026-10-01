package org.fentanylsolutions.uraltezauber.common.spell;

import static org.junit.Assert.*;

import net.minecraft.entity.passive.EntityPig;

import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

public class ChargeMovementTest {

    @Test
    public void serverSnapshotsRejectUnboundedOrInvalidMovement() {
        assertTrue(ChargeMovement.supported(10, 2, 8, 1));
        assertFalse(ChargeMovement.supported(0, 2, 8, 1));
        assertFalse(ChargeMovement.supported(1201, 2, 8, 1));
        assertFalse(ChargeMovement.supported(10, Double.NaN, 8, 1));
        assertFalse(ChargeMovement.supported(10, 4, 8, 1));
        assertFalse(ChargeMovement.supported(10, 2, Double.POSITIVE_INFINITY, 1));
        assertFalse(ChargeMovement.supported(10, 2, 8, -1));
    }

    @Test
    public void dashUsesHorizontalLookComponentsAndLeavesVerticalMotionAlone() {
        var entity = new EntityPig(new SpellTestWorld());
        entity.motionY = 0.2;
        entity.rotationYaw = entity.rotationYawHead = 0;
        entity.rotationPitch = 0;
        ChargeMovement.applyVelocity(entity, 2);
        assertEquals(0, entity.motionX, 0.00001);
        assertEquals(2, entity.motionZ, 0.00001);
        assertEquals(0.2, entity.motionY, 0);
        entity.rotationYaw = entity.rotationYawHead = 90;
        entity.rotationPitch = 60;
        ChargeMovement.applyVelocity(entity, 2);
        assertEquals(-1, entity.motionX, 0.0001);
        assertEquals(0, entity.motionZ, 0.0001);
        assertEquals(0.2, entity.motionY, 0);
    }
}
