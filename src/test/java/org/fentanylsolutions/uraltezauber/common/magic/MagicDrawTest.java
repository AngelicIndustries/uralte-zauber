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

    /** Doublings of the weakest form's mana a cast at this notch takes. */
    private static double doublings(int notch) {
        return notch * Math.log(1.25) / Math.log(2);
    }

    @Test
    public void eachNotchTakesAQuarterMoreAndEachDoublingGrowsAlike() {
        FireballChannel fireball = new FireballChannel();
        // An apprentice spell: more than a novice wand's 12 a tick
        assertEquals(16, fireball.cost(0), EPSILON);
        assertEquals(16 * Math.pow(1.25, 3), fireball.cost(3), 1.0E-9);
        assertEquals(0, ChannelProfile.clamp(-3));
        // 5 damage, and 7 for each doubling of the mana
        assertEquals(5, fireball.value(FireballChannel.DAMAGE, 0), EPSILON);
        assertEquals(5 + 7 * doublings(3), fireball.value(FireballChannel.DAMAGE, 3), 1.0E-9);
        assertEquals(20, fireball.reach(0), EPSILON);
        // Reach stops at 60, damage at 50: past the notch where both have, nothing grows
        assertEquals(60, fireball.reach(20), EPSILON);
        assertEquals(50, fireball.value(FireballChannel.DAMAGE, 30), EPSILON);
        assertEquals(20, fireball.topNotch());
        assertEquals(0, fireball.shaping(0), EPSILON);
        assertEquals(1, fireball.shaping(fireball.topNotch()), EPSILON);
    }

    @Test
    public void aPropertyCountsWholeAndStopsAtItsCap() {
        ChannelProfile.Property levels = ChannelProfile.Property.of("level", () -> 1, () -> 1, () -> 3)
            .whole();
        assertEquals(1, levels.at(0.99), EPSILON);
        assertEquals(2, levels.at(1), EPSILON);
        assertEquals(3, levels.at(9), EPSILON);
        ChannelProfile.Property open = ChannelProfile.Property.of("damage", () -> 3, () -> 2, () -> 0);
        assertEquals(false, open.capped());
        assertEquals(23, open.at(10), EPSILON);
        ChannelProfile.Property fixed = ChannelProfile.Property.fixed("strength", () -> 1);
        assertEquals(false, fixed.grows());
        assertEquals(1, fixed.at(5), EPSILON);
    }

    @Test
    public void aFireballGrowsWithItsDamage() {
        assertEquals(1, FireballChannel.sizeFor(5), EPSILON);
        assertEquals(2, FireballChannel.sizeFor(15), EPSILON);
    }

    @Test
    public void forcefieldIsAnAdvancedSpellKeptUpBySurface() {
        ForcefieldChannel forcefield = new ForcefieldChannel();
        // More in its one tick than an apprentice wand's 40, for the smallest field
        assertEquals(45, forcefield.cost(0), EPSILON);
        assertEquals(2, forcefield.area(0), EPSILON);
        // 4.4 blocks a doubling, to 6
        assertEquals(6, forcefield.area(3), EPSILON);
        assertEquals(1, forcefield.formationTicks());
        assertEquals(4.5, ForcefieldChannel.upkeepFor(3), EPSILON);
        assertEquals(18, ForcefieldChannel.upkeepFor(6), EPSILON);
        assertEquals(0, ForcefieldChannel.shapingFor(2), EPSILON);
        assertEquals(1, ForcefieldChannel.shapingFor(6), EPSILON);
    }

    @Test
    public void aWideFieldIsThin() {
        assertEquals(2.0 / 3, ForcefieldChannel.thinness(2), EPSILON);
        assertEquals(1, ForcefieldChannel.thinness(3), EPSILON);
        assertEquals(2, ForcefieldChannel.thinness(6), EPSILON);
    }

    @Test
    public void telekinesisReachesFurtherForMoreMana() {
        TelekinesisChannel telekinesis = new TelekinesisChannel();
        // 8 blocks for 8 mana; 7 blocks more for each doubling, to 32
        assertEquals(8, telekinesis.cost(0), EPSILON);
        assertEquals(8, telekinesis.reach(0), EPSILON);
        assertEquals(8 + 7 * doublings(3), telekinesis.reach(3), 1.0E-9);
        assertEquals(32, telekinesis.reach(20), EPSILON);
        // A full tank holds firm, an empty one at half
        assertEquals(1, TelekinesisChannel.resolve(1, 0.5), EPSILON);
        assertEquals(0.75, TelekinesisChannel.resolve(0.5, 0.5), EPSILON);
        assertEquals(0.5, TelekinesisChannel.resolve(0, 0.5), EPSILON);
    }

    /** The spells their data channels, as a game loads them. */
    private static java.util.Map<net.minecraft.util.ResourceLocation, DataChannel> dataChannels() {
        java.io.File none = new java.io.File("build/no-spell-overrides");
        org.fentanylsolutions.uraltezauber.api.spell.SpellSnapshot snapshot = new org.fentanylsolutions.uraltezauber.common.spell.SpellDataLoader(
            MagicDrawTest.class.getClassLoader(),
            org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties.createRegistry()).load(none);
        java.util.Map<net.minecraft.util.ResourceLocation, DataChannel> channels = new java.util.HashMap<>();
        for (org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition definition : snapshot.values())
            if (definition.getChannel() != null) channels.put(definition.getId(), new DataChannel(definition));
        return channels;
    }

    @Test
    public void theNoviceSpellsStartWithinANoviceWand() {
        java.util.Map<net.minecraft.util.ResourceLocation, DataChannel> profiles = dataChannels();
        int novice = 0;
        for (DataChannel channel : profiles.values()) {
            if (channel.definition()
                .getTier() != org.fentanylsolutions.uraltezauber.api.spell.SpellTier.NOVICE) continue;
            novice++;
            assertTrue(channel + " costs " + channel.cost(0), channel.cost(0) <= 12 + EPSILON);
        }
        assertEquals(19, novice);
        DataChannel missile = profiles.get(org.fentanylsolutions.uraltezauber.common.spell.SpellIds.MAGIC_MISSILE),
            bolt = profiles.get(org.fentanylsolutions.uraltezauber.common.spell.SpellIds.THUNDERBOLT),
            freeze = profiles.get(org.fentanylsolutions.uraltezauber.common.spell.SpellIds.FREEZE),
            dart = profiles.get(org.fentanylsolutions.uraltezauber.common.spell.SpellIds.DART),
            mine = profiles.get(org.fentanylsolutions.uraltezauber.common.spell.SpellIds.MINE),
            summon = profiles.get(org.fentanylsolutions.uraltezauber.common.spell.SpellIds.SUMMON_ZOMBIE),
            ward = profiles.get(org.fentanylsolutions.uraltezauber.common.spell.SpellIds.WARD),
            light = profiles.get(org.fentanylsolutions.uraltezauber.common.spell.SpellIds.LIGHT),
            snowball = profiles.get(org.fentanylsolutions.uraltezauber.common.spell.SpellIds.SNOWBALL);
        // Light Bolt: 3 damage over 18 blocks for 8 mana, then 2 damage and 12.6 blocks a doubling
        assertEquals(8, missile.cost(0), EPSILON);
        assertEquals(3 + 2 * doublings(4), missile.value(0, 4), 1.0E-9);
        assertEquals(42, missile.reach(30), EPSILON);
        // The cast sets the damage itself, which the bolt reads as its base
        assertEquals(
            3 + 2 * doublings(4),
            org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile
                .resolve(missile.definition(), missile.modifiers(4))
                .scale(
                    org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties.DAMAGE,
                    org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers.POTENCY),
            1.0E-9);
        // Thunderbolt's knockback stops at 1, five times its weakest, shown as a multiple
        assertEquals(12, bolt.cost(0), EPSILON);
        assertEquals(
            1,
            bolt.modifiers(30)
                .value(org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties.KNOCKBACK_STRENGTH),
            EPSILON);
        assertEquals(5, bolt.value(1, 30), EPSILON);
        // Dart hits a point harder than Freeze for the same mana; both inflict 10 seconds at their weakest
        assertEquals(3, freeze.value(0, 0), EPSILON);
        assertEquals(4, dart.value(0, 0), EPSILON);
        assertEquals(10, freeze.value(1, 0), EPSILON);
        assertEquals(
            200,
            freeze.modifiers(0)
                .value(org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties.EFFECT_DURATION),
            EPSILON);
        // Whole steps: a tool level and a zombie for each doubling, up to diamond and three
        assertEquals(0, mine.value(0, 3), EPSILON);
        assertEquals(1, mine.value(0, 4), EPSILON);
        assertEquals(3, mine.value(0, 30), EPSILON);
        assertEquals(3, summon.value(1, 7), EPSILON);
        // The merged Ward: level I at its weakest, II after a doubling, as the status itself reads it
        assertEquals(0, ward.value(1, 0), EPSILON);
        assertEquals(1, ward.value(1, 4), EPSILON);
        assertEquals(
            "II",
            ward.property(1)
                .value(ward.value(1, 4)));
        assertEquals(
            Integer.valueOf(1),
            org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile
                .resolve(ward.definition(), ward.modifiers(4))
                .base(org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties.WARD_STRENGTH));
        // The shared law: a 30 second Light, 21 more a doubling, to 90
        assertEquals(30 + 21 * doublings(2), light.value(0, 2), 1.0E-9);
        assertEquals(90, light.value(0, 30), EPSILON);
        // Nothing to turn the dial for
        assertEquals(false, snowball.tunable());
        assertEquals(0, snowball.topNotch());
        assertEquals(0, snowball.reach(0), EPSILON);
    }

    @Test
    public void aSpellShowsALineForEachThingItGrows() {
        java.util.Map<net.minecraft.util.ResourceLocation, DataChannel> profiles = dataChannels();
        DataChannel bomb = profiles.get(org.fentanylsolutions.uraltezauber.common.spell.SpellIds.POISON_BOMB),
            ward = profiles.get(org.fentanylsolutions.uraltezauber.common.spell.SpellIds.WARD),
            shard = profiles.get(org.fentanylsolutions.uraltezauber.common.spell.SpellIds.ICE_SHARD);
        // Reach, damage (direct and splash), radius, and the poison (its two durations and level)
        java.util.List<ChannelProfile.Row> rows = bomb.rows();
        assertEquals(4, rows.size());
        assertEquals(
            "range",
            bomb.property(
                rows.get(0)
                    .main())
                .key());
        assertEquals(
            "direct_damage",
            bomb.property(
                rows.get(1)
                    .main())
                .key());
        assertEquals(
            2,
            rows.get(1)
                .members().length);
        assertEquals(
            "effect_radius",
            bomb.property(
                rows.get(2)
                    .main())
                .key());
        ChannelProfile.Row poison = rows.get(3);
        assertEquals(
            "direct_effect_duration",
            bomb.property(poison.main())
                .key());
        assertEquals(
            "direct_effect_strength",
            bomb.property(poison.level())
                .key());
        assertEquals(3, poison.members().length);
        // Ward's duration and level make one line; Ice Shard's frost too
        assertEquals(
            1,
            ward.rows()
                .size());
        assertEquals(
            "ward_strength",
            ward.property(
                ward.rows()
                    .get(0)
                    .level())
                .key());
        assertEquals(
            3,
            shard.rows()
                .size());
    }

    @Test
    public void aCountThatGrowsOutOfSightHasNoLine() {
        DataChannel charge = dataChannels().get(org.fentanylsolutions.uraltezauber.common.spell.SpellIds.ICE_CHARGE);
        for (ChannelProfile.Row row : charge.rows()) for (int member : row.members()) assertFalse(
            "ice_shards".equals(
                charge.property(member)
                    .key()));
        // Yet more shards come with more mana
        int shards = -1;
        for (int i = 0; i < charge.propertyCount(); i++) if ("ice_shards".equals(
            charge.property(i)
                .key()))
            shards = i;
        assertTrue(charge.value(shards, 8) > charge.value(shards, 0));
    }
}
