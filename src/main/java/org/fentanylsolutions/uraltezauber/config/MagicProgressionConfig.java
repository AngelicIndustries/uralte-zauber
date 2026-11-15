package org.fentanylsolutions.uraltezauber.config;

import org.fentanylsolutions.uraltezauber.UralteZauber;

import com.gtnewhorizon.gtnhlib.config.Config;

/**
 * How a mage grows. What they strain during the day settles into growth while they sleep, a share of the way towards
 * the ceilings of their stage. Each stage breakthrough opens the next stage's ceilings and leans the mage: their
 * outflux or their influx higher, or their reserve deeper, and their element on the globe.
 */
@Config(modid = UralteZauber.MODID, category = "magic_progression", configSubDirectory = UralteZauber.MODID)
@Config.LangKeyPattern(pattern = "%mod.config.%cat.%field")
@Config.Sync
public final class MagicProgressionConfig {

    @Config.Comment("Most outflux a novice can train to, in mana a tick: what a novice wand carries.")
    @Config.DefaultDouble(12)
    @Config.RangeDouble(min = 0.01, max = 100000)
    public static double noviceOutfluxCeiling = 12;

    @Config.Comment("Most influx a novice can train to, in mana a tick.")
    @Config.DefaultDouble(0.12)
    @Config.RangeDouble(min = 0.001, max = 100000)
    public static double noviceInfluxCeiling = 0.12;

    @Config.Comment("Most outflux an apprentice can train to, in mana a tick: what an apprentice wand carries.")
    @Config.DefaultDouble(40)
    @Config.RangeDouble(min = 0.01, max = 100000)
    public static double apprenticeOutfluxCeiling = 40;

    @Config.Comment("Most influx an apprentice can train to, in mana a tick.")
    @Config.DefaultDouble(0.4)
    @Config.RangeDouble(min = 0.001, max = 100000)
    public static double apprenticeInfluxCeiling = 0.4;

    @Config.Comment("Most outflux an advanced mage can train to, in mana a tick: what an advanced wand carries.")
    @Config.DefaultDouble(120)
    @Config.RangeDouble(min = 0.01, max = 100000)
    public static double advancedOutfluxCeiling = 120;

    @Config.Comment("Most influx an advanced mage can train to, in mana a tick.")
    @Config.DefaultDouble(1.2)
    @Config.RangeDouble(min = 0.001, max = 100000)
    public static double advancedInfluxCeiling = 1.2;

    @Config.Comment("Most outflux a master can train to, in mana a tick: what a master wand carries.")
    @Config.DefaultDouble(300)
    @Config.RangeDouble(min = 0.01, max = 100000)
    public static double masterOutfluxCeiling = 300;

    @Config.Comment("Most influx a master can train to, in mana a tick.")
    @Config.DefaultDouble(3)
    @Config.RangeDouble(min = 0.001, max = 100000)
    public static double masterInfluxCeiling = 3;

    @Config.Comment("Largest reserve a novice can train to, before Reservoir foci.")
    @Config.DefaultDouble(150)
    @Config.RangeDouble(min = 1, max = 100000)
    public static double noviceReserveCeiling = 150;

    @Config.Comment("Largest reserve an apprentice can train to, before Reservoir foci.")
    @Config.DefaultDouble(500)
    @Config.RangeDouble(min = 1, max = 100000)
    public static double apprenticeReserveCeiling = 500;

    @Config.Comment("Largest reserve an advanced mage can train to, before Reservoir foci.")
    @Config.DefaultDouble(1500)
    @Config.RangeDouble(min = 1, max = 100000)
    public static double advancedReserveCeiling = 1500;

    @Config.Comment("Largest reserve a master can train to, before Reservoir foci.")
    @Config.DefaultDouble(3000)
    @Config.RangeDouble(min = 1, max = 100000)
    public static double masterReserveCeiling = 3000;

    @Config.Comment({
        "Share a Reservoir focus adds to every reserve ceiling: 0.5 makes it half again as deep, two make it",
        "twice." })
    @Config.DefaultDouble(0.5)
    @Config.RangeDouble(min = 0, max = 100)
    public static double reservoirShare = 0.5;

    @Config.Comment({
        "What each Projective focus multiplies every outflux ceiling by, and each Receptive focus divides", "it by." })
    @Config.DefaultDouble(1.15)
    @Config.RangeDouble(min = 1, max = 10)
    public static double outfluxFocusFactor = 1.15;

    @Config.Comment("What each Receptive focus multiplies every influx ceiling by, and each Projective focus divides it by.")
    @Config.DefaultDouble(1.5)
    @Config.RangeDouble(min = 1, max = 10)
    public static double influxFocusFactor = 1.5;

    @Config.Comment({ "Share of a day's outflux training that also trains influx, and of its influx training that also",
        "trains outflux: they are two ends of one channel." })
    @Config.DefaultDouble(0.25)
    @Config.RangeDouble(min = 0, max = 1)
    public static double crossTraining = 0.25;

    @Config.Comment("Affinity ceiling a novice has in elements neither leaned towards nor away from, and in Lys without a Lys focus.")
    @Config.DefaultDouble(1)
    @Config.RangeDouble(min = 0.05, max = 1000)
    public static double noviceAffinityBase = 1;

    @Config.Comment("Affinity ceiling an apprentice has in elements neither leaned towards nor away from, and in Lys without a Lys focus.")
    @Config.DefaultDouble(1.1)
    @Config.RangeDouble(min = 0.05, max = 1000)
    public static double apprenticeAffinityBase = 1.1;

    @Config.Comment("Affinity ceiling an advanced mage has in elements neither leaned towards nor away from, and in Lys without a Lys focus.")
    @Config.DefaultDouble(1.3)
    @Config.RangeDouble(min = 0.05, max = 1000)
    public static double advancedAffinityBase = 1.3;

    @Config.Comment("Affinity ceiling a master has in elements neither leaned towards nor away from, and in Lys without a Lys focus.")
    @Config.DefaultDouble(1.9)
    @Config.RangeDouble(min = 0.05, max = 1000)
    public static double masterAffinityBase = 1.9;

    @Config.Comment({
        "How far novice's affinity ceilings rise in the element they lean towards, and fall in its rival,",
        "the further they lean." })
    @Config.DefaultDouble(0)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double noviceAffinitySpread = 0;

    @Config.Comment({
        "How far apprentice's affinity ceilings rise in the element they lean towards, and fall in its rival,",
        "the further they lean." })
    @Config.DefaultDouble(0.15)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double apprenticeAffinitySpread = 0.15;

    @Config.Comment({
        "How far advanced mage's affinity ceilings rise in the element they lean towards, and fall in its rival,",
        "the further they lean." })
    @Config.DefaultDouble(0.3)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double advancedAffinitySpread = 0.3;

    @Config.Comment({
        "How far master's affinity ceilings rise in the element they lean towards, and fall in its rival,",
        "the further they lean." })
    @Config.DefaultDouble(0.1)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double masterAffinitySpread = 0.1;

    @Config.Comment({ "Share of the way to its ceiling a stat grows in a night after a full day's training of it. Less",
        "training grows it less; near the ceiling, every night grows it less." })
    @Config.DefaultDouble(0.15)
    @Config.RangeDouble(min = 0, max = 1)
    public static double nightlyShare = 0.15;

    @Config.Comment({ "Load from which a draw trains outflux, where 1 is the full outflux. Each draw trains it by",
        "its load above this." })
    @Config.DefaultDouble(0.75)
    @Config.RangeDouble(min = 0, max = 100)
    public static double trainingLoad = 0.75;

    @Config.Comment({ "Outflux training a full day holds: the sum of each draw's load above trainingLoad. 5 is",
        "twenty casts at the full outflux." })
    @Config.DefaultDouble(5)
    @Config.RangeDouble(min = 0.001, max = 100000)
    public static double outfluxTrainingPerDay = 5;

    @Config.Comment({ "Influx training a full day holds, in ticks of taking in all the influx allows (or more",
        "pressing in): only strong places and sources train it." })
    @Config.DefaultDouble(600)
    @Config.RangeDouble(min = 0.001, max = 1000000)
    public static double influxTrainingPerDay = 600;

    @Config.Comment("Reserve training a full day holds, in whole reserves drawn.")
    @Config.DefaultDouble(1)
    @Config.RangeDouble(min = 0.001, max = 100000)
    public static double reserveTrainingPerDay = 1;

    @Config.Comment("An element's affinity training a full day holds, in whole reserves drawn in that element.")
    @Config.DefaultDouble(1)
    @Config.RangeDouble(min = 0.001, max = 100000)
    public static double affinityTrainingPerDay = 1;

    private MagicProgressionConfig() {}
}
