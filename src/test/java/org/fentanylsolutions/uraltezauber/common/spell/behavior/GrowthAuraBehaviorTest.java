package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.Test;

public class GrowthAuraBehaviorTest {

    @Test
    public void scansOfficialIntegerLatticeSphereAroundPlayerFeet() {
        Set<String> visited = new HashSet<>();

        int affected = GrowthAuraBehavior.visitSphere(10, 64, -3, 2, (x, y, z) -> {
            visited.add(key(x, y, z));
            return true;
        });

        assertEquals(33, affected);
        assertEquals(33, visited.size());
        assertTrue(visited.contains(key(10, 64, -3)));
        assertTrue(visited.contains(key(12, 64, -3)));
        assertTrue(visited.contains(key(9, 63, -4)));
        assertFalse(visited.contains(key(12, 66, -3)));
    }

    @Test
    public void countsOnlySuccessfulGrowthTargets() {
        int affected = GrowthAuraBehavior.visitSphere(0, 0, 0, 1, (x, y, z) -> x == 0 && y == 0 && z == 0);

        assertEquals(1, affected);
    }

    @Test
    public void rejectsInvalidAndUnboundedRadiiBeforeScanning() {
        AtomicInteger visits = new AtomicInteger();
        GrowthAuraBehavior.BlockVisitor visitor = (x, y, z) -> {
            visits.incrementAndGet();
            return true;
        };

        assertEquals(0, GrowthAuraBehavior.visitSphere(0, 0, 0, -1, visitor));
        assertEquals(0, GrowthAuraBehavior.visitSphere(0, 0, 0, Double.NaN, visitor));
        assertEquals(0, GrowthAuraBehavior.visitSphere(0, 0, 0, GrowthAuraBehavior.MAX_EFFECT_RADIUS + 1, visitor));
        assertEquals(0, visits.get());
    }

    private static String key(int x, int y, int z) {
        return x + ":" + y + ":" + z;
    }
}
