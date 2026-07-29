package org.fentanylsolutions.uraltezauber.api.spell.casting;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import net.minecraft.util.Vec3;

import org.junit.Test;

public class SpellRayTraceTest {

    @Test
    public void retainsNormalizedTrajectoryAndComputesEndPoint() {
        SpellRayTrace trace = new SpellRayTrace(
            Vec3.createVectorHelper(1, 2, 3),
            Vec3.createVectorHelper(0, 0, 1),
            null,
            10);

        assertEquals(1, trace.getEnd().xCoord, 0);
        assertEquals(2, trace.getEnd().yCoord, 0);
        assertEquals(13, trace.getEnd().zCoord, 0);
        assertEquals(10, trace.getDistance(), 0);
    }

    @Test
    public void rejectsInvalidDistances() {
        Vec3 origin = Vec3.createVectorHelper(0, 0, 0);
        Vec3 direction = Vec3.createVectorHelper(0, 0, 1);

        assertThrows(IllegalArgumentException.class, () -> new SpellRayTrace(origin, direction, null, -1));
        assertThrows(IllegalArgumentException.class, () -> new SpellRayTrace(origin, direction, null, Double.NaN));
    }

    @Test
    public void rejectsNonNormalizedDirections() {
        Vec3 origin = Vec3.createVectorHelper(0, 0, 0);

        assertThrows(
            IllegalArgumentException.class,
            () -> new SpellRayTrace(origin, Vec3.createVectorHelper(0, 0, 2), null, 1));
    }
}
