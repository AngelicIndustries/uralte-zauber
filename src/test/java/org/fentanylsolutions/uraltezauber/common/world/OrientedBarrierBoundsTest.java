package org.fentanylsolutions.uraltezauber.common.world;

import static org.junit.Assert.*;

import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;

import org.junit.Test;

public class OrientedBarrierBoundsTest {

    @Test
    public void diagonalPanelDoesNotHitItsEmptyBroadPhaseCorners() {
        var box = new OrientedBarrierBounds(0, 0, 0, 2, 1, 0.2, 45);
        var corner = Vec3.createVectorHelper(0.7, 0.5, -0.7);
        assertTrue(corner.xCoord < box.maxX && corner.zCoord > box.minZ);
        assertFalse(box.isVecInside(corner));
        assertNull(
            box.calculateIntercept(Vec3.createVectorHelper(0.7, -1, -0.7), Vec3.createVectorHelper(0.7, 2, -0.7)));
        var hit = box.calculateIntercept(Vec3.createVectorHelper(0, 0.5, -2), Vec3.createVectorHelper(0, 0.5, 2));
        assertNotNull(hit);
        assertEquals(-Math.sqrt(2) * 0.1, hit.hitVec.zCoord, 0.000001);
        assertTrue(box.expand(0.3, 0.3, 0.3) instanceof OrientedBarrierBounds);
    }

    @Test
    public void axesStopAtThePanelButAllowMovingAwayFromContact() {
        var box = new OrientedBarrierBounds(0, 0, 0, 2, 1, 0.2, 0);
        var actor = AxisAlignedBB.getBoundingBox(-0.25, 0.1, -1, 0.25, 0.9, -0.5);
        assertEquals(0.4, box.calculateZOffset(actor, 1), 0.000001);
        var touching = AxisAlignedBB.getBoundingBox(-0.25, 0.1, -0.6, 0.25, 0.9, -0.1);
        assertEquals(-1, box.calculateZOffset(touching, -1), 0);
        assertEquals(0, box.calculateZOffset(touching, 1), 0.000001);
        var above = AxisAlignedBB.getBoundingBox(-0.25, 2, -0.25, 0.25, 3, 0.25);
        assertEquals(-1, box.calculateYOffset(above, -3), 0);
    }

    @Test
    public void diagonalMovementUsesNarrowPhaseAndCopiedBoundsKeepOrientation() {
        var box = new OrientedBarrierBounds(0, 0, 0, 2, 1, 0.2, 45);
        var corner = AxisAlignedBB.getBoundingBox(0.65, 0.1, -0.75, 0.75, 0.9, -0.65);
        assertFalse(box.intersectsWith(corner));
        assertEquals(0.1, box.calculateXOffset(corner, 0.1), 0);
        double clipped = box.calculateXOffset(corner, -2);
        assertTrue(clipped < 0 && clipped > -2);
        var moved = box.copy()
            .offset(10, 5, 20);
        assertTrue(moved.isVecInside(Vec3.createVectorHelper(10, 5.5, 20)));
        assertFalse(moved.isVecInside(Vec3.createVectorHelper(10.7, 5.5, 19.3)));
        assertTrue(box.isVecInside(Vec3.createVectorHelper(0, 0.5, 0)));
    }
}
