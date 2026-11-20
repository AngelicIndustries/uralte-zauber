package org.fentanylsolutions.uraltezauber.common.magic;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class MagicDrawTest {

    private static final double EPSILON = 1.0E-9;

    private static MagicDraw.Result cast(double cost, double reserve, double outflux, int ticks) {
        return MagicDraw.cast(cost, reserve, outflux, ticks, 1, 20);
    }

    @Test
    public void staminaIsProportionalToTheShareOfOutfluxDrawn() {
        MagicDraw.Result full = cast(10, 100, 10, 1);
        assertEquals(1, full.load(), EPSILON);
        assertEquals(20, full.staminaDrain(), EPSILON);
        MagicDraw.Result half = cast(5, 100, 10, 1);
        assertEquals(0.5, half.load(), EPSILON);
        assertEquals(10, half.staminaDrain(), EPSILON);
        // The same spell is light work for a wider mage
        assertEquals(20 * 8 / 150.0, cast(8, 2000, 150, 1).staminaDrain(), EPSILON);
    }

    @Test
    public void nothingBeyondTheOutfluxFits() {
        assertTrue(cast(10, 100, 10, 1).fits());
        assertFalse(cast(10.5, 100, 10, 1).fits());
        // Spread over ten ticks, a hundred mana is ten a tick
        assertTrue(cast(100, 100, 10, 10).fits());
    }

    @Test
    public void spreadingADrawCostsTheSameStamina() {
        MagicDraw.Result spread = cast(16, 100, 10, 10);
        assertEquals(0.16, spread.load(), EPSILON);
        assertEquals(20 * 1.6, spread.staminaDrain(), EPSILON);
    }

    @Test
    public void theBodyNeverPaysForMissingMana() {
        MagicDraw.Result result = cast(8, 5, 100, 1);
        assertFalse("a cast beyond the reserve is not covered, and so not cast", result.covers());
        assertEquals(5, result.covered(), EPSILON);
        assertEquals(3, result.shortfall(), EPSILON);
    }

    @Test
    public void aBlowIsMetOnlyAsFarAsTheOutfluxReaches() {
        MagicDraw.Result held = MagicDraw.block(3, 100, 10, 1, 20, 2);
        assertTrue(held.covers());
        assertEquals(6, held.staminaDrain(), EPSILON);
        MagicDraw.Result broken = MagicDraw.block(14, 100, 10, 1, 20, 2);
        assertFalse(broken.covers());
        assertEquals(10, broken.covered(), EPSILON);
        assertEquals(4, broken.shortfall(), EPSILON);
        assertEquals(20 + 4 * 2, broken.staminaDrain(), EPSILON);
        MagicDraw.Result empty = MagicDraw.block(3, 1, 10, 1, 20, 2);
        assertEquals(1, empty.covered(), EPSILON);
        assertEquals(2, empty.shortfall(), EPSILON);
    }

    @Test
    public void pressureBeyondTheInfluxIsCountedInInfluxes() {
        assertEquals(0, MagicDraw.overpressure(0.01, 0.1), EPSILON);
        assertEquals(0, MagicDraw.overpressure(0.1, 0.1), EPSILON);
        assertEquals(2, MagicDraw.overpressure(0.3, 0.1), EPSILON);
    }

    @Test
    public void aStrainedMindMultipliesUpToItsCap() {
        assertEquals(1, MagicDraw.composureMultiplier(100, 100, 1.5), EPSILON);
        assertEquals(1.375, MagicDraw.composureMultiplier(50, 100, 1.5), EPSILON);
        assertEquals(2.5, MagicDraw.composureMultiplier(0, 100, 1.5), EPSILON);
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
        assertEquals(16, fireball.cost(tap), EPSILON);
        assertEquals(16, fireball.cost(fireball.weakest()), EPSILON);
        assertEquals(20, fireball.reach(tap), EPSILON);
        // 5 + 10 ln(mana / 16): every 10 damage more costs e times the mana
        assertEquals(16 * Math.E, fireball.cost(new int[] { 10, 0 }), 1.0E-6);
        assertEquals(
            "27",
            fireball.stat(FireballChannel.POWER)
                .value(22));
        assertEquals(144.4, fireball.cost(new int[] { 22, 0 }), 0.1);
        assertEquals(290.8, fireball.cost(new int[] { 29, 0 }), 0.1);
        // Each 10 blocks of reach costs 2
        assertEquals(
            24,
            fireball.cost(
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
        assertEquals(55, forcefield.cost(forcefield.defaults()), EPSILON);
        // More in its one tick than an apprentice wand's 40
        assertEquals(45, forcefield.cost(forcefield.weakest()), EPSILON);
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

    @Test
    public void magicMissileStaysAStarter() {
        MagicMissileChannel missile = new MagicMissileChannel();
        // 8 mana at its weakest, within a new player's outflux of 10
        assertEquals(8, missile.cost(missile.weakest()), EPSILON);
        // Each point of damage costs about 1.4 times the last: 5 damage for 16 mana, as the weakest Fireball
        assertEquals(8 * Math.exp(1 / 3.0), missile.cost(new int[] { 1, 0 }), 1.0E-9);
        assertEquals(5, MagicMissileChannel.damage(2), EPSILON);
        assertEquals(15.6, missile.cost(new int[] { 2, 0 }), 0.05);
        // Reach: 6 blocks a step for 1 mana, to 42
        assertEquals(42, MagicMissileChannel.range(4), EPSILON);
        assertEquals(12, missile.cost(new int[] { 0, 4 }), EPSILON);
    }

    @Test
    public void thunderboltShovesHarderForMoreMana() {
        ThunderboltChannel bolt = new ThunderboltChannel();
        // Its old cost times 1.6 would be 16: held to a novice wand's 12
        assertEquals(12, bolt.cost(bolt.weakest()), EPSILON);
        assertEquals(12 * Math.exp(1 / 3.0), bolt.cost(new int[] { 1, 0 }), 1.0E-9);
        assertEquals(1.0, ThunderboltChannel.knockback(4), EPSILON);
        assertEquals(16, bolt.cost(new int[] { 0, 4 }), EPSILON);
        assertEquals(
            5,
            bolt.modifiers(new int[] { 0, 4 })
                .get(org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers.KNOCKBACK),
            EPSILON);
    }

    @Test
    public void freezeAndDartLastLongerForMoreMana() {
        FreezeChannel freeze = new FreezeChannel();
        DartChannel dart = new DartChannel();
        assertEquals(8, freeze.cost(freeze.weakest()), EPSILON);
        assertEquals(8, dart.cost(dart.weakest()), EPSILON);
        // Dart hits a point harder than Freeze for the same mana
        assertEquals(3, FreezeChannel.damage(0), EPSILON);
        assertEquals(4, DartChannel.damage(0), EPSILON);
        // 10 seconds and 5 more a step, up to 30, for 1 mana each
        assertEquals(30, FreezeChannel.seconds(4), EPSILON);
        assertEquals(12, freeze.cost(new int[] { 0, 4 }), EPSILON);
        assertEquals(
            3,
            freeze.modifiers(new int[] { 0, 4 })
                .get(org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers.DURATION),
            EPSILON);
        assertEquals(
            2,
            dart.modifiers(new int[] { 0, 2 })
                .get(org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers.DURATION),
            EPSILON);
    }

    @Test
    public void telekinesisReachesFurtherAtRisingCost() {
        TelekinesisChannel telekinesis = new TelekinesisChannel();
        // 8 blocks for 8 mana; each step 4 blocks more for 1.5 times the last, to 32 blocks for 91
        assertEquals(8, telekinesis.cost(telekinesis.weakest()), EPSILON);
        assertEquals(12, telekinesis.cost(new int[] { 1 }), EPSILON);
        assertEquals(7, TelekinesisChannel.reachSteps());
        assertEquals(32, TelekinesisChannel.range(6), EPSILON);
        assertEquals(8 * Math.pow(1.5, 6), telekinesis.cost(new int[] { 6 }), 1.0E-9);
        // A full tank holds firm, an empty one at half
        assertEquals(1, TelekinesisChannel.resolve(1, 0.5), EPSILON);
        assertEquals(0.75, TelekinesisChannel.resolve(0.5, 0.5), EPSILON);
        assertEquals(0.5, TelekinesisChannel.resolve(0, 0.5), EPSILON);
    }

    @Test
    public void theNoviceBatchStartsWithinANoviceWand() {
        java.util.Map<net.minecraft.util.ResourceLocation, ChannelProfile> profiles = new java.util.HashMap<>();
        NoviceChannels.register(profiles);
        assertEquals(15, profiles.size());
        for (java.util.Map.Entry<net.minecraft.util.ResourceLocation, ChannelProfile> entry : profiles.entrySet()) {
            ChannelProfile profile = entry.getValue();
            double weakest = profile.cost(profile.weakest());
            org.junit.Assert.assertTrue(entry.getKey() + " costs " + weakest, weakest <= 12 + EPSILON);
        }
        ChannelProfile mine = profiles.get(org.fentanylsolutions.uraltezauber.common.spell.SpellIds.MINE),
            summon = profiles.get(org.fentanylsolutions.uraltezauber.common.spell.SpellIds.SUMMON_ZOMBIE),
            heal = profiles.get(org.fentanylsolutions.uraltezauber.common.spell.SpellIds.HEAL),
            light = profiles.get(org.fentanylsolutions.uraltezauber.common.spell.SpellIds.LIGHT);
        // Tool levels double: stone +8, iron +16 more, diamond +32 more
        assertEquals(8 + 8, mine.cost(new int[] { 0, 1 }), EPSILON);
        assertEquals(8 + 56, mine.cost(new int[] { 0, 3 }), EPSILON);
        // A second zombie for 12 more, a third for 24 more
        assertEquals(12 + 36, summon.cost(new int[] { 0, 2 }), EPSILON);
        // Only damage and healing climb to the sweet spot
        assertEquals(0, heal.sweetSpotStat());
        assertEquals(-1, light.sweetSpotStat());
        // The shared law: a 30 s Light, +10 s a step at 1.4 times the mana
        assertEquals(8 * 1.4 * 1.4, light.cost(new int[] { 2, 0 }), 1.0E-9);
        assertEquals(
            2,
            light.modifiers(new int[] { 3, 0 })
                .get(org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers.DURATION),
            EPSILON);
    }
}
