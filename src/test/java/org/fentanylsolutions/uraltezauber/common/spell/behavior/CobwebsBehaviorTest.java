package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import org.fentanylsolutions.uraltezauber.common.spell.CobwebsStats;
import org.junit.Test;

public class CobwebsBehaviorTest {

    @Test
    public void scansOfficialIntegerLatticeSphereAroundAdjacentHitBlock() {
        Set<String> visited = new HashSet<>();

        int placed = CobwebsBehavior.visitSphere(10, 64, -3, 1.23, (x, y, z) -> {
            visited.add(key(x, y, z));
            return true;
        });

        assertEquals(7, placed);
        assertEquals(7, visited.size());
        assertTrue(visited.contains(key(10, 64, -3)));
        assertTrue(visited.contains(key(11, 64, -3)));
        assertTrue(visited.contains(key(10, 63, -3)));
        assertFalse(visited.contains(key(11, 65, -3)));
    }

    @Test
    public void expandedRadiusMatchesOfficialBlastLevelShape() {
        assertEquals(81, CobwebsBehavior.visitSphere(0, 0, 0, 2.45, (x, y, z) -> true));
    }

    @Test
    public void countsOnlyActuallyPlacedAirCells() {
        assertEquals(1, CobwebsBehavior.visitSphere(0, 0, 0, 1.23, (x, y, z) -> x == 0 && y == 0 && z == 0));
    }

    @Test
    public void rejectsInvalidAndUnboundedRadiiBeforeScanning() {
        AtomicInteger visits = new AtomicInteger();
        CobwebsBehavior.BlockVisitor visitor = (x, y, z) -> {
            visits.incrementAndGet();
            return true;
        };

        assertEquals(0, CobwebsBehavior.visitSphere(0, 0, 0, -1, visitor));
        assertEquals(0, CobwebsBehavior.visitSphere(0, 0, 0, Double.NaN, visitor));
        assertEquals(0, CobwebsBehavior.visitSphere(0, 0, 0, CobwebsStats.MAX_EFFECT_RADIUS + 1, visitor));
        assertEquals(0, visits.get());
    }

    private static String key(int x, int y, int z) {
        return x + ":" + y + ":" + z;
    }
}
