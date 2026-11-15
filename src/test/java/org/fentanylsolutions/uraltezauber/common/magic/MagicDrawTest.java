package org.fentanylsolutions.uraltezauber.common.magic;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class MagicDrawTest {

    private static final double EPSILON = 1.0E-9;
    private static final MagicDraw.Exertion EXERTION = new MagicDraw.Exertion(20, 60, 0.3);

    private static MagicDraw.Result cast(double cost, double affinity, double reserve, double outflow, int ticks) {
        return MagicDraw.cast(cost, affinity, reserve, outflow, ticks, 1, EXERTION);
    }

    @Test
    public void theSameCastIsHardWorkForANoviceAndLightForAnExpert() {
        MagicDraw.Result novice = cast(8, 1, 100, 10, 1);
        assertTrue(novice.covers());
        assertEquals(8, novice.covered(), EPSILON);
        assertEquals(0.8, novice.load(), EPSILON);
        assertEquals(20 * (0.3 * 0.8 + 0.7 * 0.512), novice.staminaDrain(), EPSILON);
        MagicDraw.Result expert = cast(8, 1, 2000, 150, 1);
        assertTrue(expert.staminaDrain() < 0.5);
    }

    @Test
    public void pushingPastTheOutflowHasNoCeiling() {
        assertEquals(20, MagicDraw.exertion(1, EXERTION), EPSILON);
        assertEquals(80, MagicDraw.exertion(2, EXERTION), EPSILON);
        assertEquals(560, MagicDraw.exertion(10, EXERTION), EPSILON);
        MagicDraw.Result result = cast(30, 1, 100, 10, 1);
        assertTrue("past the outflow is still covered by the reserve", result.covers());
        assertEquals(3, result.load(), EPSILON);
        assertEquals(140, result.staminaDrain(), EPSILON);
    }

    @Test
    public void theBodyNeverPaysForMissingMana() {
        MagicDraw.Result result = cast(8, 1, 5, 100, 1);
        assertFalse("a cast beyond the reserve is not covered, and so not cast", result.covers());
        assertEquals(5, result.covered(), EPSILON);
        assertEquals(3, result.shortfall(), EPSILON);
        assertEquals(MagicDraw.exertion(0.08, EXERTION), result.staminaDrain(), EPSILON);
    }

    @Test
    public void aCastDrawnOverMoreTicksIsEasier() {
        MagicDraw.Result spread = cast(16, 1, 100, 10, 10);
        assertEquals(0.16, spread.load(), EPSILON);
        assertEquals(10 * MagicDraw.exertion(0.16, EXERTION), spread.staminaDrain(), EPSILON);
        assertTrue(spread.staminaDrain() < cast(16, 1, 100, 10, 1).staminaDrain() / 4);
    }

    @Test
    public void aBlowIsMetOnlyAsFarAsTheOutflowReaches() {
        MagicDraw.Result held = MagicDraw.block(3, 1, 100, 10, 1, EXERTION, 2);
        assertTrue(held.covers());
        assertEquals(0.3, held.load(), EPSILON);
        MagicDraw.Result broken = MagicDraw.block(14, 1, 100, 10, 1, EXERTION, 2);
        assertFalse(broken.covers());
        assertEquals(10, broken.covered(), EPSILON);
        assertEquals(4, broken.shortfall(), EPSILON);
        assertEquals(20 + 4 * 2, broken.staminaDrain(), EPSILON);
        MagicDraw.Result empty = MagicDraw.block(3, 1, 1, 10, 1, EXERTION, 2);
        assertEquals(1, empty.covered(), EPSILON);
        assertEquals(2, empty.shortfall(), EPSILON);
    }

    @Test
    public void affinityLowersTheNeedAndSoTheLoad() {
        MagicDraw.Result result = cast(50, 2, 100, 30, 1);
        assertEquals(25, result.need(), EPSILON);
        assertEquals(25.0 / 30, result.load(), EPSILON);
    }

    @Test
    public void aWeakAffinityStillReachesSomething() {
        assertEquals(1 / MagicDraw.MIN_AFFINITY, cast(1, 0, 100, 30, 1).need(), EPSILON);
    }

    @Test
    public void pressureBeyondTheInflowIsCountedInInflows() {
        assertEquals(0, MagicDraw.overpressure(0.01, 0.1), EPSILON);
        assertEquals(0, MagicDraw.overpressure(0.1, 0.1), EPSILON);
        assertEquals(2, MagicDraw.overpressure(0.3, 0.1), EPSILON);
    }

    @Test
    public void aStrainedMindMultipliesUpToItsCap() {
        assertEquals(1, MagicDraw.mentalMultiplier(100, 100, 1.5), EPSILON);
        assertEquals(1.375, MagicDraw.mentalMultiplier(50, 100, 1.5), EPSILON);
        assertEquals(2.5, MagicDraw.mentalMultiplier(0, 100, 1.5), EPSILON);
    }

    @Test
    public void instabilityRisesWithStrainAndAStrainedMindAndFallsWithAffinity() {
        // The strain comes weighted: twice a cast's load squared, by default
        assertEquals(0.04, MagicDraw.instability(0.04, 0, 1, 1), EPSILON);
        assertEquals(0.12, MagicDraw.instability(0.04, 2, 1, 1), EPSILON);
        assertEquals(0.06, MagicDraw.instability(0.04, 2, 1, 2), EPSILON);
        assertEquals(0.3, MagicDraw.instability(0.04, 2, 2.5, 1), EPSILON);
        assertEquals(0.36, MagicDraw.instability(0.04, 8, 1, 1), EPSILON);
        assertEquals(1, MagicDraw.instability(0.9, 2, 2.5, 1), EPSILON);
    }

    @Test
    public void fireballDamageGrowsWithTheLogOfItsMana() {
        FireballChannel fireball = new FireballChannel();
        int[] tap = fireball.defaults();
        // An apprentice spell: more than a novice wand's 12 a tick
        assertEquals(16, fireball.baseCost(tap), EPSILON);
        assertEquals(16, fireball.baseCost(fireball.weakest()), EPSILON);
        assertEquals(20, fireball.reach(tap), EPSILON);
        // 5 + 10 ln(mana / 16): every 10 damage more costs e times the mana
        assertEquals(16 * Math.E, fireball.baseCost(new int[] { 10, 0 }), 1.0E-6);
        assertEquals(
            "27",
            fireball.stat(FireballChannel.POWER)
                .value(22));
        assertEquals(144.4, fireball.baseCost(new int[] { 22, 0 }), 0.1);
        assertEquals(290.8, fireball.baseCost(new int[] { 29, 0 }), 0.1);
        // Each 10 blocks of reach costs 2
        assertEquals(
            24,
            fireball.baseCost(
                new int[] { 0, fireball.stat(FireballChannel.REACH)
                    .steps() - 1 }),
            EPSILON);
        assertEquals(
            60,
            fireball.reach(
                new int[] { 0, fireball.stat(FireballChannel.REACH)
                    .steps() - 1 }),
            EPSILON);
        assertEquals(0, fireball.shaping(tap), EPSILON);
        assertEquals(
            1,
            fireball.shaping(
                new int[] { 0, fireball.stat(FireballChannel.REACH)
                    .steps() - 1 }),
            EPSILON);
        assertEquals(0.5, fireball.shaping(new int[] { 10, 0 }), EPSILON);
    }

    @Test
    public void aShapeIsKeptInRange() {
        FireballChannel fireball = new FireballChannel();
        int[] clamped = fireball.clamp(new int[] { 99, -3 });
        assertEquals(
            fireball.stat(FireballChannel.POWER)
                .steps() - 1,
            clamped[FireballChannel.POWER]);
        assertEquals(0, clamped[FireballChannel.REACH]);
        assertEquals(0, fireball.clamp(new int[] { 2 })[FireballChannel.REACH]);
    }

    @Test
    public void aFireballGrowsWithItsDamage() {
        assertEquals(1, FireballChannel.sizeFor(5), EPSILON);
        assertEquals(2, FireballChannel.sizeFor(15), EPSILON);
    }

    @Test
    public void forcefieldIsAnAdvancedSpellKeptUpBySurface() {
        ForcefieldChannel forcefield = new ForcefieldChannel();
        assertEquals(55, forcefield.baseCost(forcefield.defaults()), EPSILON);
        // More in its one tick than an apprentice wand's 40
        assertEquals(45, forcefield.baseCost(forcefield.weakest()), EPSILON);
        assertEquals(1, forcefield.formationTicks());
        assertEquals(4.5, ForcefieldChannel.upkeep(3), EPSILON);
        assertEquals(18, ForcefieldChannel.upkeep(6), EPSILON);
        assertEquals(0, ForcefieldChannel.shaping(3), EPSILON);
        assertEquals(1, ForcefieldChannel.shaping(6), EPSILON);
    }

    @Test
    public void aWideFieldIsThin() {
        assertEquals(2.0 / 3, ForcefieldChannel.thinness(2), EPSILON);
        assertEquals(1, ForcefieldChannel.thinness(3), EPSILON);
        assertEquals(2, ForcefieldChannel.thinness(6), EPSILON);
    }
}
