package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class EntityConjuredArrowTest {

    @Test
    public void isNeverRecoverableAndExpiresAfterOfficialGroundTime() {
        EntityConjuredArrow arrow = new EntityConjuredArrow(null);

        assertEquals(0, arrow.canBePickedUp);
        assertFalse(EntityConjuredArrow.shouldExpireInGround(400));
        assertTrue(EntityConjuredArrow.shouldExpireInGround(401));
    }
}
