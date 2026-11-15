package org.fentanylsolutions.uraltezauber.config;

import org.fentanylsolutions.uraltezauber.UralteZauber;

import com.gtnewhorizon.gtnhlib.config.Config;

/**
 * The big knobs of the magic: each multiplies a whole family of its numbers at once, on top of what the other magic
 * categories set, and takes effect at once, for every mage. At 1 they leave every number as set.
 */
@Config(modid = UralteZauber.MODID, category = "magic_knobs", configSubDirectory = UralteZauber.MODID)
@Config.LangKeyPattern(pattern = "%mod.config.%cat.%field")
@Config.Sync
public final class MagicKnobsConfig {

    @Config.Comment({ "Multiplies the mana of every channelled spell: each step of a Fireball, and a Forcefield's",
        "raising, upkeep and blows. What a spell does stays the same; only its price changes." })
    @Config.DefaultDouble(1)
    @Config.RangeDouble(min = 0.01, max = 100)
    public static double spellCost = 1;

    @Config.Comment({ "Multiplies every stamina cost: of drawing mana, of pressure beyond the influx, and of a",
        "shattered field's shortfall. What health pays once stamina runs out follows." })
    @Config.DefaultDouble(1)
    @Config.RangeDouble(min = 0.01, max = 100)
    public static double staminaCost = 1;

    @Config.Comment({ "Multiplies the health exhaustion takes for each stamina owed once stamina has run out: at 1,",
        "a point per 5 stamina. 0 makes exhaustion cost no health." })
    @Config.DefaultDouble(1)
    @Config.RangeDouble(min = 0, max = 100)
    public static double healthCost = 1;

    @Config.Comment("Multiplies every wand's conductivity, the mana a tick it lets through: at 1, 12, 40, 120 and 300.")
    @Config.DefaultDouble(1)
    @Config.RangeDouble(min = 0.01, max = 100)
    public static double wandConductivity = 1;

    @Config.Comment({ "Multiplies how far past its conductivity a wand is pushed before it combusts rather than only",
        "choking: at 1, 1.5 times its conductivity. It never falls below the conductivity itself." })
    @Config.DefaultDouble(1)
    @Config.RangeDouble(min = 0.01, max = 100)
    public static double wandBurst = 1;

    @Config.Comment({
        "Multiplies every mage's outflux: a new player's, every stage's ceiling and preset, and what each",
        "mage has trained to." })
    @Config.DefaultDouble(1)
    @Config.RangeDouble(min = 0.01, max = 100)
    public static double outflux = 1;

    @Config.Comment({ "Multiplies every mage's influx: a new player's, every stage's ceiling and preset, and what each",
        "mage has trained to." })
    @Config.DefaultDouble(1)
    @Config.RangeDouble(min = 0.01, max = 100)
    public static double influx = 1;

    @Config.Comment({
        "Multiplies every mage's reserve: a new player's, every stage's ceiling and preset, and what each",
        "mage has trained to. The mana in it scales along, so it stays as full as it was." })
    @Config.DefaultDouble(1)
    @Config.RangeDouble(min = 0.01, max = 100)
    public static double reserve = 1;

    @Config.Comment("Multiplies every spell's chance to misfire. 0 makes casting perfectly stable.")
    @Config.DefaultDouble(1)
    @Config.RangeDouble(min = 0, max = 100)
    public static double misfires = 1;

    private MagicKnobsConfig() {}
}
