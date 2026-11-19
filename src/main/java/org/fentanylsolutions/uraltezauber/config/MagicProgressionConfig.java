package org.fentanylsolutions.uraltezauber.config;

import org.fentanylsolutions.uraltezauber.UralteZauber;

import com.gtnewhorizon.gtnhlib.config.Config;

/**
 * How a mage grows. What they practise during the day settles into growth while they sleep, along one curve per stat:
 * from a new player's value towards a master's, halfway there, counted in multiples, after halfwayDays days of full
 * practice, and ever slower after that.
 */
@Config(modid = UralteZauber.MODID, category = "magic_progression", configSubDirectory = UralteZauber.MODID)
@Config.LangKeyPattern(pattern = "%mod.config.%cat.%field")
@Config.Sync
public final class MagicProgressionConfig {

    @Config.Comment({ "Days of full practice that take a stat halfway from a new player's value to a master's, counted",
        "in multiples: with outflux from 10 to 300, to 55. A master's value is never quite reached." })
    @Config.DefaultDouble(30)
    @Config.RangeDouble(min = 0.01, max = 100000)
    public static double halfwayDays = 30;

    @Config.Comment("The outflux practice leads towards, in mana a tick; a new player's is the magic category's.")
    @Config.DefaultDouble(300)
    @Config.RangeDouble(min = 0.01, max = 100000)
    public static double masterOutflux = 300;

    @Config.Comment({ "The influx practice leads towards, in mana a tick. Influx grows with outflux, from the same",
        "practice." })
    @Config.DefaultDouble(3)
    @Config.RangeDouble(min = 0.001, max = 100000)
    public static double masterInflux = 3;

    @Config.Comment("The reserve practice leads towards.")
    @Config.DefaultDouble(3000)
    @Config.RangeDouble(min = 1, max = 1000000)
    public static double masterReserve = 3000;

    @Config.Comment("The affinity in an element its practice leads towards; every affinity starts at 1.")
    @Config.DefaultDouble(2)
    @Config.RangeDouble(min = 1, max = 1000)
    public static double masterAffinity = 2;

    @Config.Comment({ "Load from which a draw practises the channel, outflux and influx, where 1 is the full outflux.",
        "Each draw practises it by its load above this." })
    @Config.DefaultDouble(0.75)
    @Config.RangeDouble(min = 0, max = 1)
    public static double trainingLoad = 0.75;

    @Config.Comment({ "Channel practice a full day holds: the sum of each draw's load above trainingLoad. 5 is twenty",
        "casts at the full outflux." })
    @Config.DefaultDouble(5)
    @Config.RangeDouble(min = 0.001, max = 100000)
    public static double channelPracticePerDay = 5;

    @Config.Comment("Reserve practice a full day holds, in whole reserves drawn.")
    @Config.DefaultDouble(1)
    @Config.RangeDouble(min = 0.001, max = 100000)
    public static double reservePracticePerDay = 1;

    @Config.Comment("An element's affinity practice a full day holds, in whole reserves drawn in that element.")
    @Config.DefaultDouble(1)
    @Config.RangeDouble(min = 0.001, max = 100000)
    public static double affinityPracticePerDay = 1;

    private MagicProgressionConfig() {}
}
