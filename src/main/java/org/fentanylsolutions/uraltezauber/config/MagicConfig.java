package org.fentanylsolutions.uraltezauber.config;

import org.fentanylsolutions.uraltezauber.UralteZauber;

import com.gtnewhorizon.gtnhlib.config.Config;

/** Tuning for the channelled magic prototype: Fireball and Forcefield draw on the caster's own reserve. */
@Config(modid = UralteZauber.MODID, category = "magic", configSubDirectory = UralteZauber.MODID)
@Config.LangKeyPattern(pattern = "%mod.config.%cat.%field")
@Config.Sync
public final class MagicConfig {

    @Config.Comment("Reserve capacity a new player starts with.")
    @Config.DefaultDouble(100)
    @Config.RangeDouble(min = 1, max = 100000)
    public static double startingReserve = 100;

    @Config.Comment({
        "Outflux of a new player: the most mana a tick they can push out. A cast needing more each tick cannot",
        "be cast. Spells' tiers follow from it: novice spells need at most 12, apprentice 40, advanced",
        "120, as their wands let through." })
    @Config.DefaultDouble(10)
    @Config.RangeDouble(min = 0.01, max = 100000)
    public static double startingOutflux = 10;

    @Config.Comment({
        "Influx of a new player, in mana a tick: the most they take in from the land and other sources each",
        "tick. Pressure beyond it strains them." })
    @Config.DefaultDouble(0.1)
    @Config.RangeDouble(min = 0.001, max = 100000)
    public static double startingInflux = 0.1;

    @Config.Comment("Maximum stamina.")
    @Config.DefaultDouble(100)
    @Config.RangeDouble(min = 1, max = 100000)
    public static double maxStamina = 100;

    @Config.Comment("Maximum composure.")
    @Config.DefaultDouble(100)
    @Config.RangeDouble(min = 1, max = 100000)
    public static double maxComposure = 100;

    @Config.Comment({
        "Mana a second the land presses into a mage for each unit of an element's weight where they stand,",
        "before affinity. Lys weighs 1 everywhere, so ordinary land gives about 0.1 to 0.3 a second." })
    @Config.DefaultDouble(0.08)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double pressurePerWeight = 0.08;

    @Config.Comment({ "Stamina a draw costs for each full outflux's worth of mana it takes: every draw costs in",
        "proportion, so a cast using half the outflux costs half of it. What stamina cannot pay, health does." })
    @Config.DefaultDouble(20)
    @Config.RangeDouble(min = 0, max = 10000)
    public static double staminaPerOutflux = 20;

    @Config.Comment({ "How much strain raises a spell's chance to misfire: chance = base × (1 + this × strain), where",
        "a cast's strain is its load squared, 1 at the full outflux." })
    @Config.DefaultDouble(2)
    @Config.RangeDouble(min = 0, max = 100)
    public static double instabilityPerStrain = 2;

    @Config.Comment("A surging misfire's stamina drain, as a multiple of the draw's own.")
    @Config.DefaultDouble(3)
    @Config.RangeDouble(min = 1, max = 100)
    public static double surgeStaminaMultiplier = 3;

    @Config.Comment("At no composure, stamina drain and instability are multiplied by 1 + this.")
    @Config.DefaultDouble(1.5)
    @Config.RangeDouble(min = 0, max = 100)
    public static double composureStrain = 1.5;

    @Config.Comment("Stamina owed per point of health lost, once stamina has run out.")
    @Config.DefaultDouble(5)
    @Config.RangeDouble(min = 0.1, max = 1000)
    public static double staminaPerHealth = 5;

    @Config.Comment("Seconds without a cast, absorbed hit or overpressure before stamina regenerates.")
    @Config.DefaultDouble(3)
    @Config.RangeDouble(min = 0, max = 600)
    public static double staminaRegenDelay = 3;

    @Config.Comment("Stamina regenerated each second once it may regenerate.")
    @Config.DefaultDouble(2.5)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double staminaRegenPerSecond = 2.5;

    @Config.Comment("Stamina lost each second for each influx's worth of pressure beyond what a mage can take in.")
    @Config.DefaultDouble(10)
    @Config.RangeDouble(min = 0, max = 10000)
    public static double overpressureStamina = 10;

    @Config.Comment({
        "Conductivity of a novice wand: the most mana a tick it lets through. A spell needing more each tick",
        "never forms: its mana is lost, and the wand chokes, or pushed far enough, combusts." })
    @Config.DefaultDouble(12)
    @Config.RangeDouble(min = 0.01, max = 100000)
    public static double noviceWandConductivity = 12;

    @Config.Comment("Conductivity of an apprentice wand, in mana a tick.")
    @Config.DefaultDouble(40)
    @Config.RangeDouble(min = 0.01, max = 100000)
    public static double apprenticeWandConductivity = 40;

    @Config.Comment("Conductivity of an advanced wand, in mana a tick.")
    @Config.DefaultDouble(120)
    @Config.RangeDouble(min = 0.01, max = 100000)
    public static double advancedWandConductivity = 120;

    @Config.Comment("Conductivity of a master wand, in mana a tick.")
    @Config.DefaultDouble(300)
    @Config.RangeDouble(min = 0.01, max = 100000)
    public static double masterWandConductivity = 300;

    @Config.Comment({ "How many times its conductivity a cast may need before the wand, rather than only smoking and",
        "choking, combusts and sets its wielder alight. Either way the spell never forms and its mana is lost." })
    @Config.DefaultDouble(1.5)
    @Config.RangeDouble(min = 1, max = 100)
    public static double wandCombustsAt = 1.5;

    @Config.Comment("Seconds a combusting wand sets its wielder on fire for.")
    @Config.DefaultInt(5)
    @Config.RangeInt(min = 0, max = 60)
    public static int wandCombustionFireSeconds = 5;

    @Config.Comment({ "Element weights a biome dictionary type adds to the pressure on a mage, as TYPE=element:weight,",
        "with the elements eldorn, quell, wald, raum, lys and nebel. Lys always weighs 1, everywhere; players cannot",
        "take in nebel." })
    @Config.DefaultStringList({ "HOT=eldorn:1", "NETHER=eldorn:2", "MOUNTAIN=eldorn:1", "COLD=quell:1", "SNOWY=quell:1",
        "OCEAN=quell:1", "RIVER=quell:1", "WET=quell:1", "FOREST=wald:1", "JUNGLE=wald:1", "LUSH=wald:1",
        "MAGICAL=raum:1", "END=raum:2", "PLAINS=lys:1", "SWAMP=nebel:1", "SPOOKY=nebel:1", "DEAD=nebel:1" })
    public static String[] biomeElements = { "HOT=eldorn:1", "NETHER=eldorn:2", "MOUNTAIN=eldorn:1", "COLD=quell:1",
        "SNOWY=quell:1", "OCEAN=quell:1", "RIVER=quell:1", "WET=quell:1", "FOREST=wald:1", "JUNGLE=wald:1",
        "LUSH=wald:1", "MAGICAL=raum:1", "END=raum:2", "PLAINS=lys:1", "SWAMP=nebel:1", "SPOOKY=nebel:1",
        "DEAD=nebel:1" };

    @Config.Comment("Eldorn weight a thunderstorm overhead adds.")
    @Config.DefaultDouble(2)
    @Config.RangeDouble(min = 0, max = 100)
    public static double thunderEldorn = 2;

    @Config.Comment("Nebel weight the night adds.")
    @Config.DefaultDouble(0.5)
    @Config.RangeDouble(min = 0, max = 100)
    public static double nightNebel = 0.5;

    @Config.Comment("Lys weight the day adds.")
    @Config.DefaultDouble(0.5)
    @Config.RangeDouble(min = 0, max = 100)
    public static double dayLys = 0.5;

    @Config.Comment("Composure lost when another player dies within 16 blocks.")
    @Config.DefaultDouble(15)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double nearbyDeathComposureLoss = 15;

    @Config.Comment("Composure lost every 30 seconds spent in near darkness (light 3 or less) below Y 40.")
    @Config.DefaultDouble(1)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double darknessComposureLoss = 1;

    @Config.Comment("Composure lost per point of magic damage taken.")
    @Config.DefaultDouble(1)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double magicHitComposureLoss = 1;

    @Config.Comment("Composure restored by harvesting a fully grown crop, at most 5 times a minute.")
    @Config.DefaultDouble(1)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double harvestComposureGain = 1;

    @Config.Comment("Composure restored every 30 seconds while a record you can hear plays within 12 blocks.")
    @Config.DefaultDouble(1)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double musicComposureGain = 1;

    @Config.Comment("Seconds a record counts as playing after it is put in a jukebox.")
    @Config.DefaultInt(180)
    @Config.RangeInt(min = 1, max = 3600)
    public static int recordSeconds = 180;

    @Config.Comment("Composure restored by petting an animal (sneak and right-click it empty-handed), once per animal every 5 minutes.")
    @Config.DefaultDouble(2)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double pettingComposureGain = 2;

    private MagicConfig() {}
}
