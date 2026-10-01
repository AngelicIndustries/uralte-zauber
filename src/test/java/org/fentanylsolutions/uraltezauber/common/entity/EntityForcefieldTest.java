package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.*;

import java.util.Arrays;

import net.minecraft.util.Vec3;

import org.junit.Test;

public class EntityForcefieldTest {

    private static Vec3 p(double x, double y, double z) {
        return Vec3.createVectorHelper(x, y, z);
    }

    @Test
    public void rayEntersAtNearSurface() {
        assertEquals(-3, EntityForcefield.intersectSphere(p(-6, 0, 0), p(6, 0, 0), 0, 0, 0, 3).xCoord, 0.000001);
    }

    @Test
    public void rayStartingInsideExitsAtFarSurface() {
        assertEquals(3, EntityForcefield.intersectSphere(p(0, 0, 0), p(6, 0, 0), 0, 0, 0, 3).xCoord, 0.000001);
    }

    @Test
    public void rejectsBoxCornerFalsePositive() {
        assertNull(EntityForcefield.intersectSphere(p(-6, 2.9, 2.9), p(6, 2.9, 2.9), 0, 0, 0, 3));
    }

    @Test
    public void rejectsShortAndDegenerateRays() {
        assertNull(EntityForcefield.intersectSphere(p(-6, 0, 0), p(-4, 0, 0), 0, 0, 0, 3));
        assertNull(EntityForcefield.intersectSphere(p(0, 0, 0), p(0, 0, 0), 0, 0, 0, 3));
    }

    @Test
    public void boundaryChecksBothDirectionsAndOverlappingFields() {
        EntityForcefield first = new EntityForcefield(null);
        first.setPosition(0, 0, 0);
        EntityForcefield second = new EntityForcefield(null);
        second.setPosition(2, 0, 0);
        var fields = Arrays.asList(first, second);
        assertTrue(ForcefieldEventHandler.crosses(fields, p(0, 0, 0), p(8, 0, 0)));
        assertTrue(ForcefieldEventHandler.crosses(fields, p(8, 0, 0), p(0, 0, 0)));
        assertFalse(ForcefieldEventHandler.crosses(fields, p(0, 0, 0), p(1, 0, 0)));
        assertTrue(ForcefieldEventHandler.crosses(fields, p(-2, 0, 0), p(1, 0, 0)));
    }
}
