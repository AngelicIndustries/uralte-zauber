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

    @Config.Comment({ "Mana a tick a new player can channel out: a cast taking more in one tick overdraws, which tires",
        "them steeply. Spells whose weakest form needs more cannot be cast at all. Spells' tiers follow from it: novice",
        "spells need at most 12, apprentice 40, advanced 120, as their wands let through. An apprentice might reach",
        "about 30, an advanced mage 80, an expert 150." })
    @Config.DefaultDouble(10)
    @Config.RangeDouble(min = 0.01, max = 100000)
    public static double startingOutflow = 10;

    @Config.Comment({
        "Mana a tick a new player can take in from the land and other sources. Pressure beyond it strains",
        "them. An expert might reach about 3." })
    @Config.DefaultDouble(0.1)
    @Config.RangeDouble(min = 0.001, max = 100000)
    public static double startingInflow = 0.1;

    @Config.Comment("Maximum stamina.")
    @Config.DefaultDouble(100)
    @Config.RangeDouble(min = 1, max = 100000)
    public static double maxStamina = 100;

    @Config.Comment("Maximum mental health.")
    @Config.DefaultDouble(100)
    @Config.RangeDouble(min = 1, max = 100000)
    public static double maxMentalHealth = 100;

    @Config.Comment({
        "Mana a second the land presses into a mage for each unit of an element's weight where they stand,",
        "before affinity. Magic weighs 1 everywhere, so ordinary land gives about 0.1 to 0.3 a second." })
    @Config.DefaultDouble(0.08)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double pressurePerWeight = 0.08;

    @Config.Comment({ "Stamina a draw costs for each tick it takes all of a mage's outflow. A lighter draw costs much",
        "less: a quarter of it at half the outflow." })
    @Config.DefaultDouble(20)
    @Config.RangeDouble(min = 0, max = 10000)
    public static double exertionAtFullOutflow = 20;

    @Config.Comment({
        "Stamina a draw costs, on top, for each further outflow's worth it takes in one tick. There is no",
        "ceiling: what stamina cannot pay, health does. Neither ever stands in for mana the reserve lacks." })
    @Config.DefaultDouble(60)
    @Config.RangeDouble(min = 0, max = 10000)
    public static double exertionPerExtraOutflow = 60;

    @Config.Comment("At no mental health, stamina drain and instability are multiplied by 1 + this.")
    @Config.DefaultDouble(1.5)
    @Config.RangeDouble(min = 0, max = 100)
    public static double mentalStrain = 1.5;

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

    @Config.Comment("Stamina lost each second for each inflow's worth of pressure beyond what a mage can take in.")
    @Config.DefaultDouble(10)
    @Config.RangeDouble(min = 0, max = 10000)
    public static double overpressureStamina = 10;

    @Config.Comment("Stamina lost per mana a forcefield failed to cover when it shattered, on top of the draw itself.")
    @Config.DefaultDouble(2)
    @Config.RangeDouble(min = 0, max = 100)
    public static double shatterStaminaPerMana = 2;

    @Config.Comment({ "Mana a forcefield of radius 3 pays to stop a blow, per point of its damage. Every blow costs a",
        "field radius / 3 times as much: a wide field is thin, a tight one strong." })
    @Config.DefaultDouble(1)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double manaPerDamage = 1;

    @Config.Comment({ "Mana a forcefield pays to stop an explosion, per unit of its size: a creeper's is 3, TNT's 4, a",
        "charged creeper's 6." })
    @Config.DefaultDouble(15)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double manaPerExplosionSize = 15;

    @Config.Comment("Mana a forcefield pays each time it pushes a mob back, up to four times a second for each.")
    @Config.DefaultDouble(1)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double manaPerShove = 1;

    @Config.Comment({
        "Most mana a tick a novice wand lets through. A cast needing more each tick chokes it: the spell fails",
        "and its mana is spent, and pushed far enough, the wand combusts." })
    @Config.DefaultDouble(12)
    @Config.RangeDouble(min = 0.01, max = 100000)
    public static double noviceWandOutflow = 12;

    @Config.Comment("Most mana a tick an apprentice wand lets through.")
    @Config.DefaultDouble(40)
    @Config.RangeDouble(min = 0.01, max = 100000)
    public static double apprenticeWandOutflow = 40;

    @Config.Comment("Most mana a tick an advanced wand lets through.")
    @Config.DefaultDouble(120)
    @Config.RangeDouble(min = 0.01, max = 100000)
    public static double advancedWandOutflow = 120;

    @Config.Comment("Most mana a tick a master wand lets through.")
    @Config.DefaultDouble(300)
    @Config.RangeDouble(min = 0.01, max = 100000)
    public static double masterWandOutflow = 300;

    @Config.Comment({
        "How many times what a wand lets through a cast may need before the wand, rather than only smoking",
        "and choking, combusts and sets its wielder alight. Either way the spell fails and its mana is spent." })
    @Config.DefaultDouble(1.5)
    @Config.RangeDouble(min = 1, max = 100)
    public static double wandCombustsAt = 1.5;

    @Config.Comment("Seconds a combusting wand sets its wielder on fire for.")
    @Config.DefaultInt(5)
    @Config.RangeInt(min = 0, max = 60)
    public static int wandCombustionFireSeconds = 5;

    @Config.Comment("Multiplies every channelled spell's instability. 0 makes casting perfectly stable.")
    @Config.DefaultDouble(1)
    @Config.RangeDouble(min = 0, max = 100)
    public static double instabilityScale = 1;

    @Config.Comment({ "Element weights a biome dictionary type adds to the pressure on a mage, as TYPE=element:weight.",
        "Magic always weighs 1, everywhere." })
    @Config.DefaultStringList({ "HOT=fire:1", "NETHER=fire:2", "COLD=ice:1", "SNOWY=ice:1", "MOUNTAIN=lightning:1",
        "FOREST=earth:1", "JUNGLE=earth:1", "SWAMP=necromancy:1", "SPOOKY=necromancy:1", "DEAD=necromancy:1",
        "MAGICAL=sorcery:1", "END=sorcery:2", "PLAINS=healing:1", "LUSH=healing:1" })
    public static String[] biomeElements = { "HOT=fire:1", "NETHER=fire:2", "COLD=ice:1", "SNOWY=ice:1",
        "MOUNTAIN=lightning:1", "FOREST=earth:1", "JUNGLE=earth:1", "SWAMP=necromancy:1", "SPOOKY=necromancy:1",
        "DEAD=necromancy:1", "MAGICAL=sorcery:1", "END=sorcery:2", "PLAINS=healing:1", "LUSH=healing:1" };

    @Config.Comment("Lightning weight a thunderstorm overhead adds.")
    @Config.DefaultDouble(2)
    @Config.RangeDouble(min = 0, max = 100)
    public static double thunderLightning = 2;

    @Config.Comment("Necromancy weight the night adds.")
    @Config.DefaultDouble(0.5)
    @Config.RangeDouble(min = 0, max = 100)
    public static double nightNecromancy = 0.5;

    @Config.Comment("Healing weight the day adds.")
    @Config.DefaultDouble(0.5)
    @Config.RangeDouble(min = 0, max = 100)
    public static double dayHealing = 0.5;

    @Config.Comment("Mental health lost when another player dies within 16 blocks.")
    @Config.DefaultDouble(15)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double nearbyDeathMentalLoss = 15;

    @Config.Comment("Mental health lost every 30 seconds spent in near darkness (light 3 or less) below Y 40.")
    @Config.DefaultDouble(1)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double darknessMentalLoss = 1;

    @Config.Comment("Mental health lost per point of magic damage taken.")
    @Config.DefaultDouble(1)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double magicHitMentalLoss = 1;

    @Config.Comment("Mental health restored by harvesting a fully grown crop, at most 5 times a minute.")
    @Config.DefaultDouble(1)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double harvestMentalGain = 1;

    @Config.Comment("Mental health restored every 30 seconds while a record you can hear plays within 12 blocks.")
    @Config.DefaultDouble(1)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double musicMentalGain = 1;

    @Config.Comment("Seconds a record counts as playing after it is put in a jukebox.")
    @Config.DefaultInt(180)
    @Config.RangeInt(min = 1, max = 3600)
    public static int recordSeconds = 180;

    @Config.Comment("Mental health restored by petting an animal (sneak and right-click it empty-handed), once per animal every 5 minutes.")
    @Config.DefaultDouble(2)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double pettingMentalGain = 2;

    private MagicConfig() {}
}
