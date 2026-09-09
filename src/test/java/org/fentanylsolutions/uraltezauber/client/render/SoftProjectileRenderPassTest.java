package org.fentanylsolutions.uraltezauber.client.render;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;

import org.junit.Test;

public class SoftProjectileRenderPassTest {

    @Test
    public void opaqueDepthIsEstablishedBeforeSoftProjectilesRegardlessOfDistance() {
        for (double cutoutDistance : new double[] { 0, 1, 100, 10000 }) {
            for (double softDistance : new double[] { 0, 1, 100, 10000 }) {
                assertTrue(SoftProjectileRenderPass.compareDrawOrder(true, cutoutDistance, false, softDistance) < 0);
                assertTrue(SoftProjectileRenderPass.compareDrawOrder(false, softDistance, true, cutoutDistance) > 0);
            }
        }
    }

    @Test
    public void existingSoftBackToFrontOrderIsUnchanged() {
        assertTrue(SoftProjectileRenderPass.compareDrawOrder(false, 100, false, 10) < 0);
        assertTrue(SoftProjectileRenderPass.compareDrawOrder(false, 10, false, 100) > 0);
        assertEquals(0, SoftProjectileRenderPass.compareDrawOrder(false, 10, false, 10));
    }

    @Test
    public void mixedBatchSortIsConsistentAcrossMaterialBoundaries() {
        Entry[] entries = { new Entry(false, 5), new Entry(true, 1), new Entry(false, 100), new Entry(true, 25),
            new Entry(false, 25) };
        Entry[] original = entries.clone();
        Arrays.sort(
            entries,
            (a, b) -> SoftProjectileRenderPass.compareDrawOrder(a.cutout, a.distance, b.cutout, b.distance));
        assertSame(original[3], entries[0]);
        assertSame(original[1], entries[1]);
        assertSame(original[2], entries[2]);
        assertSame(original[4], entries[3]);
        assertSame(original[0], entries[4]);
    }

    private static final class Entry {

        private final boolean cutout;
        private final double distance;

        private Entry(boolean cutout, double distance) {
            this.cutout = cutout;
            this.distance = distance;
        }
    }
}
