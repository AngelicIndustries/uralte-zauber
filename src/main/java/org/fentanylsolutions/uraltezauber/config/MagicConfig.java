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

    @Config.Comment("Most mana a new player can draw in one go: one cast, or one hit absorbed by a forcefield.")
    @Config.DefaultDouble(30)
    @Config.RangeDouble(min = 1, max = 100000)
    public static double startingThroughput = 30;

    @Config.Comment("Maximum stamina.")
    @Config.DefaultDouble(100)
    @Config.RangeDouble(min = 1, max = 100000)
    public static double maxStamina = 100;

    @Config.Comment("Maximum mental health.")
    @Config.DefaultDouble(100)
    @Config.RangeDouble(min = 1, max = 100000)
    public static double maxMentalHealth = 100;

    @Config.Comment("Reserve refilled each second, per unit of an element's weight where the player stands, before affinity.")
    @Config.DefaultDouble(0.5)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double refillPerSecond = 0.5;

    @Config.Comment("Stamina drained per mana drawn, before the edge and mental-health multipliers.")
    @Config.DefaultDouble(0.5)
    @Config.RangeDouble(min = 0, max = 100)
    public static double staminaPerMana = 0.5;

    @Config.Comment("How much harder a draw at the very edge (all your throughput, or an emptied reserve) drains stamina: 1 + this × edge³.")
    @Config.DefaultDouble(4)
    @Config.RangeDouble(min = 0, max = 100)
    public static double edgeStrain = 4;

    @Config.Comment("At no mental health, stamina drain and instability are multiplied by 1 + this.")
    @Config.DefaultDouble(1.5)
    @Config.RangeDouble(min = 0, max = 100)
    public static double mentalStrain = 1.5;

    @Config.Comment("Stamina paid for each mana a cast needs beyond the reserve or throughput.")
    @Config.DefaultDouble(3)
    @Config.RangeDouble(min = 0, max = 100)
    public static double overdrawStaminaPerMana = 3;

    @Config.Comment("Stamina owed per point of health lost, once stamina has run out.")
    @Config.DefaultDouble(5)
    @Config.RangeDouble(min = 0.1, max = 1000)
    public static double staminaPerHealth = 5;

    @Config.Comment("Seconds without a cast or absorbed hit before stamina regenerates.")
    @Config.DefaultDouble(3)
    @Config.RangeDouble(min = 0, max = 600)
    public static double staminaRegenDelay = 3;

    @Config.Comment("Stamina regenerated each second once it may regenerate.")
    @Config.DefaultDouble(4)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double staminaRegenPerSecond = 4;

    @Config.Comment("Stamina lost per mana a forcefield failed to cover when it shattered, on top of the draw itself.")
    @Config.DefaultDouble(2)
    @Config.RangeDouble(min = 0, max = 100)
    public static double shatterStaminaPerMana = 2;

    @Config.Comment("Force of an attack against a forcefield, per point of its damage.")
    @Config.DefaultDouble(5)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double forcePerDamage = 5;

    @Config.Comment("Force of an explosion against a forcefield, per unit of its size.")
    @Config.DefaultDouble(10)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double forcePerExplosionSize = 10;

    @Config.Comment("Force of a mob shoving against a forcefield, each time it is pushed back.")
    @Config.DefaultDouble(1)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double forcePerShove = 1;

    @Config.Comment("Multiplies every channelled spell's instability. 0 makes casting perfectly stable.")
    @Config.DefaultDouble(1)
    @Config.RangeDouble(min = 0, max = 100)
    public static double instabilityScale = 1;

    @Config.Comment({ "Element weights a biome dictionary type adds to reserve refill, as TYPE=element:weight.",
        "Magic always weighs 1, everywhere." })
    @Config.DefaultStringList({ "HOT=fire:1", "NETHER=fire:2", "COLD=ice:1", "SNOWY=ice:1", "MOUNTAIN=lightning:1",
        "FOREST=earth:1", "JUNGLE=earth:1", "SWAMP=necromancy:1", "SPOOKY=necromancy:1", "DEAD=necromancy:1",
        "MAGICAL=sorcery:1", "END=sorcery:2", "PLAINS=healing:1", "LUSH=healing:1" })
    public static String[] biomeElements = { "HOT=fire:1", "NETHER=fire:2", "COLD=ice:1", "SNOWY=ice:1",
        "MOUNTAIN=lightning:1", "FOREST=earth:1", "JUNGLE=earth:1", "SWAMP=necromancy:1", "SPOOKY=necromancy:1",
        "DEAD=necromancy:1", "MAGICAL=sorcery:1", "END=sorcery:2", "PLAINS=healing:1", "LUSH=healing:1" };

    @Config.Comment("Lightning weight a thunderstorm overhead adds to reserve refill.")
    @Config.DefaultDouble(2)
    @Config.RangeDouble(min = 0, max = 100)
    public static double thunderLightning = 2;

    @Config.Comment("Necromancy weight the night adds to reserve refill.")
    @Config.DefaultDouble(0.5)
    @Config.RangeDouble(min = 0, max = 100)
    public static double nightNecromancy = 0.5;

    @Config.Comment("Healing weight the day adds to reserve refill.")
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
