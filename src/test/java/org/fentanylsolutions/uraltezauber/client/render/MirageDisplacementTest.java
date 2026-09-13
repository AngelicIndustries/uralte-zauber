package org.fentanylsolutions.uraltezauber.client.render;

import static org.junit.Assert.*;

import org.junit.Test;

public class MirageDisplacementTest {

    @Test
    public void offsetStaysStableForAnEvenThreeSecondInterval() {
        assertEquals(MirageDisplacement.sample(7, 0), MirageDisplacement.sample(7, 59));
        assertNotEquals(MirageDisplacement.sample(7, 59), MirageDisplacement.sample(7, 60));
        assertEquals(MirageDisplacement.sample(7, 60), MirageDisplacement.sample(7, 119));
        assertNotEquals(MirageDisplacement.sample(7, 119), MirageDisplacement.sample(7, 120));
    }

    @Test
    public void displacementAlwaysStaysInsideThreeBlocksAndDiffersBetweenEntities() {
        for (int i = 0; i < 500; i++) {
            var offset = MirageDisplacement.sample(42, i * 47);
            assertTrue(Math.abs(offset.x()) <= 3);
            assertEquals(0, offset.y(), 0); // Height comes from terrain, never a random airborne offset.
            assertTrue(Math.abs(offset.z()) <= 3);
            assertTrue(Math.hypot(offset.x(), offset.z()) <= 3.000001);
        }
        assertNotEquals(MirageDisplacement.sample(1, 5), MirageDisplacement.sample(2, 5));
    }
}
