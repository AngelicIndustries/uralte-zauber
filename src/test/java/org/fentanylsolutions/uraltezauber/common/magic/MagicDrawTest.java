package org.fentanylsolutions.uraltezauber.common.magic;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class MagicDrawTest {

    private static final double EPSILON = 1.0E-9;

    private static MagicDraw.Result draw(double cost, double affinity, double reserve, double throughput) {
        return MagicDraw.compute(cost, affinity, reserve, 100, throughput, 1, 0.5, 4);
    }

    @Test
    public void aComfortableDrawIsCoveredAndDrainsGently() {
        MagicDraw.Result result = draw(10, 1, 100, 30);
        assertTrue(result.covers());
        assertEquals(10, result.covered(), EPSILON);
        // The nearer limit is a third of throughput, not a tenth of the reserve
        assertEquals(1.0 / 3, result.edge(), EPSILON);
        assertEquals(10 * 0.5 * (1 + 4 / 27.0), result.staminaDrain(), EPSILON);
    }

    @Test
    public void throughputCapsADrawEvenWithAFullReserve() {
        MagicDraw.Result result = draw(50, 1, 100, 30);
        assertFalse(result.covers());
        assertEquals(30, result.covered(), EPSILON);
        assertEquals(20, result.shortfall(), EPSILON);
        assertEquals(1, result.edge(), EPSILON);
        assertEquals(30 * 0.5 * 5, result.staminaDrain(), EPSILON);
    }

    @Test
    public void anEmptyingReserveIsAnEdgeToo() {
        MagicDraw.Result result = draw(10, 1, 15, 30);
        assertTrue(result.covers());
        assertEquals(0.95, result.edge(), EPSILON);
    }

    @Test
    public void affinityLowersTheNeedAndRaisesTheLimit() {
        MagicDraw.Result result = draw(50, 2, 100, 30);
        assertEquals(25, result.need(), EPSILON);
        assertTrue(result.covers());
        assertEquals(25.0 / 60, result.edge(), EPSILON);
    }

    @Test
    public void aWeakAffinityStillReachesSomething() {
        MagicDraw.Result result = draw(1, 0, 100, 30);
        assertEquals(1 / MagicDraw.MIN_AFFINITY, result.need(), EPSILON);
    }

    @Test
    public void aStrainedMindMultipliesUpToItsCap() {
        assertEquals(1, MagicDraw.mentalMultiplier(100, 100, 1.5), EPSILON);
        assertEquals(1.375, MagicDraw.mentalMultiplier(50, 100, 1.5), EPSILON);
        assertEquals(2.5, MagicDraw.mentalMultiplier(0, 100, 1.5), EPSILON);
    }

    @Test
    public void instabilityRisesWithShapingAndStrainAndFallsWithAffinity() {
        assertEquals(0.04, MagicDraw.instability(0.04, 0, 1, 1), EPSILON);
        assertEquals(0.12, MagicDraw.instability(0.04, 1, 1, 1), EPSILON);
        assertEquals(0.06, MagicDraw.instability(0.04, 1, 1, 2), EPSILON);
        assertEquals(0.3, MagicDraw.instability(0.04, 1, 2.5, 1), EPSILON);
        assertEquals(1, MagicDraw.instability(0.9, 1, 2.5, 1), EPSILON);
    }

    @Test
    public void fireballCostsMoreForPowerThanReach() {
        FireballChannel fireball = new FireballChannel();
        int[] tap = fireball.defaults();
        assertEquals(10, fireball.baseCost(tap), EPSILON);
        double power = fireball.baseCost(new int[] { FireballChannel.POWER_STEPS - 1, FireballChannel.DEFAULT_REACH })
            - 10;
        double reach = fireball.baseCost(new int[] { 0, FireballChannel.REACH_STEPS - 1 }) - 10;
        assertEquals(40, power, EPSILON);
        assertEquals(12, reach, EPSILON);
        assertEquals(0, fireball.shaping(tap), EPSILON);
        assertEquals(1, fireball.shaping(new int[] { 0, FireballChannel.REACH_STEPS - 1 }), EPSILON);
        assertEquals(20, fireball.reach(tap), EPSILON);
    }

    @Test
    public void aShapeIsKeptInRange() {
        FireballChannel fireball = new FireballChannel();
        int[] clamped = fireball.clamp(new int[] { 99, -3 });
        assertEquals(FireballChannel.POWER_STEPS - 1, clamped[FireballChannel.POWER]);
        assertEquals(0, clamped[FireballChannel.REACH]);
        assertEquals(FireballChannel.DEFAULT_REACH, fireball.clamp(new int[] { 2 })[FireballChannel.REACH]);
    }

    @Test
    public void aFireballGrowsWithItsDamage() {
        assertEquals(1, FireballChannel.sizeFor(5), EPSILON);
        assertEquals(2, FireballChannel.sizeFor(15), EPSILON);
    }

    @Test
    public void forcefieldUpkeepGrowsWithItsSurface() {
        assertEquals(1.8, ForcefieldChannel.upkeep(3), EPSILON);
        assertEquals(7.2, ForcefieldChannel.upkeep(6), EPSILON);
        assertEquals(0, ForcefieldChannel.shaping(3), EPSILON);
        assertEquals(1, ForcefieldChannel.shaping(6), EPSILON);
    }
}
