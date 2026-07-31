package org.fentanylsolutions.uraltezauber.common.block;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.Test;

public class TransportationCirclesTest {

    @Test
    public void completeRingRequiresEightStonesAndTwoClearCentreBlocks() {
        TestLookup lookup = completeRing(10, 64, -20);

        assertTrue(TransportationCircles.isComplete(lookup, 10, 64, -20));

        lookup.blocking.add(key(10, 64, -20));
        assertFalse(TransportationCircles.isComplete(lookup, 10, 64, -20));
        lookup.blocking.clear();

        lookup.blocking.add(key(10, 65, -20));
        assertFalse(TransportationCircles.isComplete(lookup, 10, 64, -20));
        lookup.blocking.clear();

        lookup.stones.remove(key(9, 64, -21));
        assertFalse(TransportationCircles.isComplete(lookup, 10, 64, -20));
    }

    @Test
    public void activationFindsTheCentreAdjacentToTheClickedStone() {
        TestLookup lookup = completeRing(10, 64, -20);

        TransportationCircles.Center centre = TransportationCircles.findComplete(lookup, 9, 64, -21);

        assertNotNull(centre);
        assertEquals(10, centre.x);
        assertEquals(64, centre.y);
        assertEquals(-20, centre.z);
    }

    @Test
    public void incompleteRingChoosesTheNearbyCentreWithMostStones() {
        TestLookup lookup = new TestLookup();
        addRingStone(lookup, 20, 70, 30, -1, -1);
        addRingStone(lookup, 20, 70, 30, 0, -1);
        addRingStone(lookup, 20, 70, 30, 1, -1);
        addRingStone(lookup, 20, 70, 30, -1, 0);
        addRingStone(lookup, 20, 70, 30, 1, 0);

        TransportationCircles.Center centre = TransportationCircles.findMostLikely(lookup, 19, 70, 29);

        assertNotNull(centre);
        assertEquals(20, centre.x);
        assertEquals(70, centre.y);
        assertEquals(30, centre.z);
    }

    @Test
    public void noNearbyStonesHasNoPreviewCentre() {
        assertNull(TransportationCircles.findMostLikely(new TestLookup(), 0, 64, 0));
    }

    private static TestLookup completeRing(int centreX, int y, int centreZ) {
        TestLookup lookup = new TestLookup();
        for (int xOffset = -1; xOffset <= 1; xOffset++) {
            for (int zOffset = -1; zOffset <= 1; zOffset++) {
                if (xOffset != 0 || zOffset != 0) {
                    addRingStone(lookup, centreX, y, centreZ, xOffset, zOffset);
                }
            }
        }
        return lookup;
    }

    private static void addRingStone(TestLookup lookup, int centreX, int y, int centreZ, int xOffset, int zOffset) {
        lookup.stones.add(key(centreX + xOffset, y, centreZ + zOffset));
    }

    private static String key(int x, int y, int z) {
        return x + ":" + y + ":" + z;
    }

    private static final class TestLookup implements TransportationCircles.CellLookup {

        private final Set<String> stones = new HashSet<>();
        private final Set<String> blocking = new HashSet<>();

        @Override
        public boolean isTransportationStone(int x, int y, int z) {
            return stones.contains(key(x, y, z));
        }

        @Override
        public boolean blocksMovement(int x, int y, int z) {
            return blocking.contains(key(x, y, z));
        }
    }
}
