package org.fentanylsolutions.uraltezauber.common.tile;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class TileEntityPetrifiedStatueTest {

    @Test
    public void clipsEachCollisionSegmentToTheCapturedMob() {
        assertArrayEquals(
            new float[] { 0.2F, 0, 0.2F, 0.8F, 1, 0.8F },
            TileEntityPetrifiedStatue.segmentBounds(0.6F, 1.8F, 0, 2),
            0.00001F);
        assertArrayEquals(
            new float[] { 0.2F, 0, 0.2F, 0.8F, 0.8F, 0.8F },
            TileEntityPetrifiedStatue.segmentBounds(0.6F, 1.8F, 1, 2),
            0.00001F);
        assertArrayEquals(
            new float[] { 0, 0, 0, 1, 1, 1 },
            TileEntityPetrifiedStatue.segmentBounds(3, 3, 2, 3),
            0.00001F);
    }

    @Test
    public void reproducesOfficialDarknessBreakoutThreshold() {
        assertFalse(TileEntityPetrifiedStatue.shouldCrumble(8, 11));
        assertFalse(TileEntityPetrifiedStatue.shouldCrumble(0, 3));
        assertTrue(TileEntityPetrifiedStatue.shouldCrumble(0, 4));
        assertTrue(TileEntityPetrifiedStatue.shouldCrumble(7, 11));
    }
}
