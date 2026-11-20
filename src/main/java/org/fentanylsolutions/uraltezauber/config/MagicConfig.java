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

    @Config.Comment("Magic Missile as a channelled spell: what each step of damage and reach costs, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.magicmissile")
    public static final MagicMissile magicMissile = new MagicMissile();

    @Config.Comment("Thunderbolt as a channelled spell: what each step of damage and knockback costs, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.thunderbolt")
    public static final Thunderbolt thunderbolt = new Thunderbolt();

    @Config.Comment("Freeze as a channelled spell: what each step of damage and Frost costs, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.freeze")
    public static final Freeze freeze = new Freeze();

    @Config.Comment("Dart as a channelled spell: what each step of damage and Weakness costs, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.dart")
    public static final Dart dart = new Dart();

    @Config.Comment("Arc as a channelled spell: what each step costs, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.arc")
    public static final SpellTuning arc = new SpellTuning(8, 3, 1, 1.4, 17, 8, 2, 4, 1, 1);

    @Config.Comment("Ignite as a channelled spell: what each step costs, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.ignite")
    public static final SpellTuning ignite = new SpellTuning(8, 10, 10 / 3.0, 1.4, 6, 10, 3, 4, 1, 1);

    @Config.Comment("Smoke Bomb as a channelled spell: what each step costs, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.smokebomb")
    public static final SpellTuning smokeBomb = new SpellTuning(12, 3, 1, 1.4, 3, 6, 2, 4, 1, 1);

    @Config.Comment("Snare as a channelled spell: what each step costs, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.snare")
    public static final SpellTuning snare = new SpellTuning(12, 6, 1, 1.4, 14, 5, 1, 5, 1, 1);

    @Config.Comment("Mine as a channelled spell: what each step costs, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.mine")
    public static final SpellTuning mine = new SpellTuning(8, 0, 1, 1.4, 3, 0, 1, 3, 8, 2);

    @Config.Comment("Leap as a channelled spell: what each step costs, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.leap")
    public static final SpellTuning leap = new SpellTuning(12, 1, 1 / 3.0, 1.4, 3, 0, 0, 0, 0, 1);

    @Config.Comment("Snowball as a channelled spell: what each step costs, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.snowball")
    public static final SpellTuning snowball = new SpellTuning(1.6, 1, 0, 1.4, 0, 0, 0, 0, 0, 1);

    @Config.Comment("Conjure Block as a channelled spell: what each step costs, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.conjureblock")
    public static final SpellTuning conjureBlock = new SpellTuning(12, 45, 15, 1.4, 6, 10, 3, 4, 1, 1);

    @Config.Comment("Light as a channelled spell: what each step costs, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.light")
    public static final SpellTuning light = new SpellTuning(8, 30, 10, 1.4, 6, 4, 2, 4, 1, 1);

    @Config.Comment("Muffle as a channelled spell: what each step costs, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.muffle")
    public static final SpellTuning muffle = new SpellTuning(8, 30, 10, 1.4, 6, 0, 0, 0, 0, 1);

    @Config.Comment("Heal as a channelled spell: what each step costs, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.heal")
    public static final SpellTuning heal = new SpellTuning(8, 4, 1, 1.4, 16, 0, 0, 0, 0, 1);

    @Config.Comment("Ward as a channelled spell: what each step costs, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.ward")
    public static final SpellTuning ward = new SpellTuning(8, 30, 10, 1.4, 6, 0, 0, 0, 0, 1);

    @Config.Comment("Evade as a channelled spell: what each step costs, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.evade")
    public static final SpellTuning evade = new SpellTuning(8, 1, 0, 1.4, 0, 0, 0, 0, 0, 1);

    @Config.Comment("Mind Trick as a channelled spell: what each step costs, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.mindtrick")
    public static final SpellTuning mindTrick = new SpellTuning(12, 15, 5, 1.4, 6, 8, 2, 4, 1, 1);

    @Config.Comment("Summon Zombie as a channelled spell: what each step costs, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.summonzombie")
    public static final SpellTuning summonZombie = new SpellTuning(12, 30, 10, 1.4, 6, 1, 1, 2, 12, 2);

    @Config.Comment("Telekinesis as a channelled spell: what reach and disarming cost, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.telekinesis")
    public static final Telekinesis telekinesis = new Telekinesis();

    @Config.Comment("Fireball as a channelled spell: what each step of power and reach costs, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.fireball")
    public static final Fireball fireball = new Fireball();

    @Config.Comment("Forcefield as a channelled spell: raising and keeping it, what blows cost it, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.forcefield")
    public static final Forcefield forcefield = new Forcefield();

    /** Magic Missile's tuning, a subcategory of the magic category: {@code MagicConfig.magicMissile}. */
    public static final class MagicMissile {

        @Config.Comment({ "Mana the weakest Magic Missile needs in its one tick: within a new player's outflux, and a",
            "novice wand's 12." })
        @Config.DefaultDouble(8)
        @Config.RangeDouble(min = 0.01, max = 100000)
        public double weakestMana = 8;

        @Config.Comment("Damage of the weakest Magic Missile. Each step of damage adds a point.")
        @Config.DefaultDouble(3)
        @Config.RangeDouble(min = 0, max = 1000)
        public double baseDamage = 3;

        @Config.Comment({ "Damage gained each time the mana poured into damage is multiplied by e (about 2.7):",
            "damage = baseDamage + this × ln(mana / weakestMana). At 3, each point costs about 1.4 times the last." })
        @Config.DefaultDouble(3)
        @Config.RangeDouble(min = 0.01, max = 1000)
        public double damagePerEFold = 3;

        @Config.Comment("Highest damage a Magic Missile can be tuned to.")
        @Config.DefaultDouble(20)
        @Config.RangeDouble(min = 0, max = 1000)
        public double maxDamage = 20;

        @Config.Comment("Range of the weakest Magic Missile, in blocks.")
        @Config.DefaultDouble(18)
        @Config.RangeDouble(min = 1, max = 1000)
        public double baseRange = 18;

        @Config.Comment("Blocks of range each step of reach adds.")
        @Config.DefaultDouble(6)
        @Config.RangeDouble(min = 0, max = 1000)
        public double rangePerStep = 6;

        @Config.Comment("Steps of reach above the weakest Magic Missile's.")
        @Config.DefaultInt(4)
        @Config.RangeInt(min = 0, max = 50)
        public int reachSteps = 4;

        @Config.Comment("Mana each step of reach costs.")
        @Config.DefaultDouble(1)
        @Config.RangeDouble(min = 0, max = 1000)
        public double manaPerReachStep = 1;

        @Config.Comment("Base chance a Magic Missile misfires, before strain, composure and affinity.")
        @Config.DefaultDouble(0.01)
        @Config.RangeDouble(min = 0, max = 1)
        public double instability = 0.01;

        @Config.Comment("Relative odds that a misfire fizzles: the mana is spent and nothing flies.")
        @Config.DefaultDouble(1)
        @Config.RangeDouble(min = 0, max = 100)
        public double fizzleWeight = 1;

        @Config.Comment("Relative odds that a misfire backfires, the missile striking its caster.")
        @Config.DefaultDouble(0)
        @Config.RangeDouble(min = 0, max = 100)
        public double backfireWeight = 0;

        @Config.Comment("Relative odds that a misfire surges: the missile flies, but strains its caster harder.")
        @Config.DefaultDouble(0)
        @Config.RangeDouble(min = 0, max = 100)
        public double surgeWeight = 0;

        @Config.Comment("Share of the missile's damage a backfire deals its caster.")
        @Config.DefaultDouble(0.3)
        @Config.RangeDouble(min = 0, max = 10)
        public double backfireDamageShare = 0.3;

        MagicMissile() {}
    }

    /** Thunderbolt's tuning, a subcategory of the magic category: {@code MagicConfig.thunderbolt}. */
    public static final class Thunderbolt {

        @Config.Comment("Mana the weakest Thunderbolt needs in its one tick: its old cost times 1.6 would be 16, held to a novice wand's 12.")
        @Config.DefaultDouble(12)
        @Config.RangeDouble(min = 0.01, max = 100000)
        public double weakestMana = 12;

        @Config.Comment("Damage of the weakest Thunderbolt. Each step of damage adds a point.")
        @Config.DefaultDouble(3)
        @Config.RangeDouble(min = 0, max = 1000)
        public double baseDamage = 3;

        @Config.Comment({ "Damage gained each time the mana poured into damage is multiplied by e (about 2.7):",
            "damage = baseDamage + this × ln(mana / weakestMana). At 3, each point costs about 1.4 times the last." })
        @Config.DefaultDouble(3)
        @Config.RangeDouble(min = 0.01, max = 1000)
        public double damagePerEFold = 3;

        @Config.Comment("Highest damage a Thunderbolt can be tuned to.")
        @Config.DefaultDouble(20)
        @Config.RangeDouble(min = 0, max = 1000)
        public double maxDamage = 20;

        @Config.Comment("Knockback of the weakest Thunderbolt.")
        @Config.DefaultDouble(0.2)
        @Config.RangeDouble(min = 0, max = 100)
        public double baseKnockback = 0.2;

        @Config.Comment("Knockback each step of knockback adds.")
        @Config.DefaultDouble(0.2)
        @Config.RangeDouble(min = 0, max = 100)
        public double knockbackPerStep = 0.2;

        @Config.Comment("Steps of knockback above the weakest Thunderbolt's.")
        @Config.DefaultInt(4)
        @Config.RangeInt(min = 0, max = 50)
        public int knockbackSteps = 4;

        @Config.Comment("Mana each step of knockback costs.")
        @Config.DefaultDouble(1)
        @Config.RangeDouble(min = 0, max = 1000)
        public double manaPerKnockbackStep = 1;

        @Config.Comment("Share of the bolt's damage a backfire shocks its caster with.")
        @Config.DefaultDouble(0.3)
        @Config.RangeDouble(min = 0, max = 10)
        public double backfireDamageShare = 0.3;

        @Config.Comment("Base chance a Thunderbolt misfires, before strain, composure and affinity.")
        @Config.DefaultDouble(0.02)
        @Config.RangeDouble(min = 0, max = 1)
        public double instability = 0.02;

        @Config.Comment("Relative odds that a misfire fizzles: the mana is spent and nothing is cast.")
        @Config.DefaultDouble(0.4)
        @Config.RangeDouble(min = 0, max = 100)
        public double fizzleWeight = 0.4;

        @Config.Comment("Relative odds that a misfire backfires: the bolt shocks its caster.")
        @Config.DefaultDouble(0.3)
        @Config.RangeDouble(min = 0, max = 100)
        public double backfireWeight = 0.3;

        @Config.Comment("Relative odds that a misfire surges: the spell is cast, but strains its caster harder.")
        @Config.DefaultDouble(0.3)
        @Config.RangeDouble(min = 0, max = 100)
        public double surgeWeight = 0.3;

        Thunderbolt() {}
    }

    /** Freeze's tuning, a subcategory of the magic category: {@code MagicConfig.freeze}. */
    public static final class Freeze {

        @Config.Comment("Mana the weakest Freeze needs in its one tick: within a new player's outflux.")
        @Config.DefaultDouble(8)
        @Config.RangeDouble(min = 0.01, max = 100000)
        public double weakestMana = 8;

        @Config.Comment("Damage of the weakest Freeze. Each step of damage adds a point.")
        @Config.DefaultDouble(3)
        @Config.RangeDouble(min = 0, max = 1000)
        public double baseDamage = 3;

        @Config.Comment({ "Damage gained each time the mana poured into damage is multiplied by e (about 2.7):",
            "damage = baseDamage + this × ln(mana / weakestMana). At 3, each point costs about 1.4 times the last." })
        @Config.DefaultDouble(3)
        @Config.RangeDouble(min = 0.01, max = 1000)
        public double damagePerEFold = 3;

        @Config.Comment("Highest damage a Freeze can be tuned to.")
        @Config.DefaultDouble(20)
        @Config.RangeDouble(min = 0, max = 1000)
        public double maxDamage = 20;

        @Config.Comment("Seconds of Frost the weakest Freeze leaves.")
        @Config.DefaultDouble(10)
        @Config.RangeDouble(min = 0, max = 10000)
        public double baseFrostSeconds = 10;

        @Config.Comment("Seconds of Frost each step of duration adds.")
        @Config.DefaultDouble(5)
        @Config.RangeDouble(min = 0, max = 10000)
        public double frostSecondsPerStep = 5;

        @Config.Comment("Steps of duration above the weakest Freeze's.")
        @Config.DefaultInt(4)
        @Config.RangeInt(min = 0, max = 50)
        public int frostSteps = 4;

        @Config.Comment("Mana each step of duration costs.")
        @Config.DefaultDouble(1)
        @Config.RangeDouble(min = 0, max = 1000)
        public double manaPerFrostStep = 1;

        @Config.Comment("Base chance a Freeze misfires, before strain, composure and affinity.")
        @Config.DefaultDouble(0.02)
        @Config.RangeDouble(min = 0, max = 1)
        public double instability = 0.02;

        @Config.Comment("Relative odds that a misfire fizzles: the mana is spent and nothing is cast.")
        @Config.DefaultDouble(0.4)
        @Config.RangeDouble(min = 0, max = 100)
        public double fizzleWeight = 0.4;

        @Config.Comment("Relative odds that a misfire backfires: the cold turns on its caster, frosting them for as long.")
        @Config.DefaultDouble(0.3)
        @Config.RangeDouble(min = 0, max = 100)
        public double backfireWeight = 0.3;

        @Config.Comment("Relative odds that a misfire surges: the spell is cast, but strains its caster harder.")
        @Config.DefaultDouble(0.3)
        @Config.RangeDouble(min = 0, max = 100)
        public double surgeWeight = 0.3;

        Freeze() {}
    }

    /** Dart's tuning, a subcategory of the magic category: {@code MagicConfig.dart}. */
    public static final class Dart {

        @Config.Comment("Mana the weakest Dart needs in its one tick: within a new player's outflux.")
        @Config.DefaultDouble(8)
        @Config.RangeDouble(min = 0.01, max = 100000)
        public double weakestMana = 8;

        @Config.Comment("Damage of the weakest Dart. Each step of damage adds a point.")
        @Config.DefaultDouble(4)
        @Config.RangeDouble(min = 0, max = 1000)
        public double baseDamage = 4;

        @Config.Comment({ "Damage gained each time the mana poured into damage is multiplied by e (about 2.7):",
            "damage = baseDamage + this × ln(mana / weakestMana). At 3, each point costs about 1.4 times the last." })
        @Config.DefaultDouble(3)
        @Config.RangeDouble(min = 0.01, max = 1000)
        public double damagePerEFold = 3;

        @Config.Comment("Highest damage a Dart can be tuned to.")
        @Config.DefaultDouble(20)
        @Config.RangeDouble(min = 0, max = 1000)
        public double maxDamage = 20;

        @Config.Comment("Seconds of Weakness the weakest Dart leaves.")
        @Config.DefaultDouble(10)
        @Config.RangeDouble(min = 0, max = 10000)
        public double baseWeaknessSeconds = 10;

        @Config.Comment("Seconds of Weakness each step of duration adds.")
        @Config.DefaultDouble(5)
        @Config.RangeDouble(min = 0, max = 10000)
        public double weaknessSecondsPerStep = 5;

        @Config.Comment("Steps of duration above the weakest Dart's.")
        @Config.DefaultInt(4)
        @Config.RangeInt(min = 0, max = 50)
        public int weaknessSteps = 4;

        @Config.Comment("Mana each step of duration costs.")
        @Config.DefaultDouble(1)
        @Config.RangeDouble(min = 0, max = 1000)
        public double manaPerWeaknessStep = 1;

        @Config.Comment("Base chance a Dart misfires, before strain, composure and affinity.")
        @Config.DefaultDouble(0.02)
        @Config.RangeDouble(min = 0, max = 1)
        public double instability = 0.02;

        @Config.Comment("Relative odds that a misfire fizzles: the mana is spent and nothing is cast.")
        @Config.DefaultDouble(0.4)
        @Config.RangeDouble(min = 0, max = 100)
        public double fizzleWeight = 0.4;

        @Config.Comment("Relative odds that a misfire backfires: the dart's poison turns on its caster, weakening them for as long.")
        @Config.DefaultDouble(0.3)
        @Config.RangeDouble(min = 0, max = 100)
        public double backfireWeight = 0.3;

        @Config.Comment("Relative odds that a misfire surges: the spell is cast, but strains its caster harder.")
        @Config.DefaultDouble(0.3)
        @Config.RangeDouble(min = 0, max = 100)
        public double surgeWeight = 0.3;

        Dart() {}
    }

    /**
     * The tuning of a channelled novice spell, a subcategory of the magic category: its weakest form, a main stat and
     * at most one more, and how it misfires. Each field's default is what the spell sets it to.
     */
    public static final class SpellTuning {

        @Config.Comment("Mana the weakest form needs in its one tick.")
        @Config.RangeDouble(min = 0.01, max = 100000)
        public double weakestMana;

        @Config.Comment("The main stat of the weakest form.")
        @Config.RangeDouble(min = 0, max = 100000)
        public double mainBase;

        @Config.Comment("What each step of the main stat adds.")
        @Config.RangeDouble(min = 0, max = 100000)
        public double mainPerStep;

        @Config.Comment("How many times the last each step of the main stat costs: 1.4 is the shared law.")
        @Config.RangeDouble(min = 1, max = 10)
        public double mainStepFactor;

        @Config.Comment("Steps of the main stat above the weakest form's.")
        @Config.RangeInt(min = 0, max = 100)
        public int mainSteps;

        @Config.Comment("The second stat of the weakest form, for a spell that has one.")
        @Config.RangeDouble(min = 0, max = 100000)
        public double secondBase;

        @Config.Comment("What each step of the second stat adds.")
        @Config.RangeDouble(min = 0, max = 100000)
        public double secondPerStep;

        @Config.Comment("Steps of the second stat above the weakest form's; 0 for a spell without one.")
        @Config.RangeInt(min = 0, max = 100)
        public int secondSteps;

        @Config.Comment("Mana the first step of the second stat costs.")
        @Config.RangeDouble(min = 0, max = 100000)
        public double secondMana;

        @Config.Comment("How many times the last each further step of the second stat costs: 1 for the same each step.")
        @Config.RangeDouble(min = 1, max = 10)
        public double secondStepFactor;

        @Config.Comment("Base chance it misfires, before strain, composure and affinity.")
        @Config.RangeDouble(min = 0, max = 1)
        public double instability = 0.02;

        @Config.Comment("Relative odds that a misfire fizzles: the mana is spent and nothing is cast.")
        @Config.RangeDouble(min = 0, max = 100)
        public double fizzleWeight = 0.4;

        @Config.Comment("Relative odds that a misfire backfires, turning the spell on its caster.")
        @Config.RangeDouble(min = 0, max = 100)
        public double backfireWeight = 0.3;

        @Config.Comment("Relative odds that a misfire surges: the spell is cast, but strains its caster harder.")
        @Config.RangeDouble(min = 0, max = 100)
        public double surgeWeight = 0.3;

        @Config.Comment("Share of a damaging or healing spell's main stat a backfire turns on its caster.")
        @Config.RangeDouble(min = 0, max = 10)
        public double backfireShare = 0.3;

        SpellTuning(double weakestMana, double mainBase, double mainPerStep, double mainStepFactor, int mainSteps,
            double secondBase, double secondPerStep, int secondSteps, double secondMana, double secondStepFactor) {
            this.weakestMana = weakestMana;
            this.mainBase = mainBase;
            this.mainPerStep = mainPerStep;
            this.mainStepFactor = mainStepFactor;
            this.mainSteps = mainSteps;
            this.secondBase = secondBase;
            this.secondPerStep = secondPerStep;
            this.secondSteps = secondSteps;
            this.secondMana = secondMana;
            this.secondStepFactor = secondStepFactor;
        }
    }

    /** Telekinesis's tuning, a subcategory of the magic category: {@code MagicConfig.telekinesis}. */
    public static final class Telekinesis {

        @Config.Comment("Mana the shortest Telekinesis needs in its one tick: within a new player's outflux.")
        @Config.DefaultDouble(8)
        @Config.RangeDouble(min = 0.01, max = 100000)
        public double weakestMana = 8;

        @Config.Comment("Reach of the shortest Telekinesis, in blocks.")
        @Config.DefaultDouble(8)
        @Config.RangeDouble(min = 1, max = 1000)
        public double baseRange = 8;

        @Config.Comment("Blocks each step of reach adds.")
        @Config.DefaultDouble(4)
        @Config.RangeDouble(min = 0.1, max = 1000)
        public double rangePerStep = 4;

        @Config.Comment("How many times the last each step of reach costs: at 1.5, 8 mana for 8 blocks, 91 for 32.")
        @Config.DefaultDouble(1.5)
        @Config.RangeDouble(min = 1, max = 10)
        public double rangeStepFactor = 1.5;

        @Config.Comment("Longest reach Telekinesis can be tuned to, in blocks.")
        @Config.DefaultDouble(32)
        @Config.RangeDouble(min = 1, max = 1000)
        public double maxRange = 32;

        @Config.Comment({
            "Mana disarming costs for each point of the target's health, times the target's Raum affinity. The",
            "cast costs the larger of this and its reach; a caster who cannot push that much disarms nothing." })
        @Config.DefaultDouble(0.5)
        @Config.RangeDouble(min = 0, max = 1000)
        public double disarmManaPerHealth = 0.5;

        @Config.Comment("What a target's full exhaustion multiplies the cost of disarming them by.")
        @Config.DefaultDouble(0.5)
        @Config.RangeDouble(min = 0, max = 1)
        public double exhaustedResolve = 0.5;

        @Config.Comment("What a target's lost composure multiplies the cost of disarming them by, at none left.")
        @Config.DefaultDouble(0.5)
        @Config.RangeDouble(min = 0, max = 1)
        public double brokenResolve = 0.5;

        @Config.Comment("Base chance a Telekinesis misfires, before strain, composure and affinity.")
        @Config.DefaultDouble(0.02)
        @Config.RangeDouble(min = 0, max = 1)
        public double instability = 0.02;

        @Config.Comment("Relative odds that a misfire fizzles: the mana is spent and nothing moves.")
        @Config.DefaultDouble(0.4)
        @Config.RangeDouble(min = 0, max = 100)
        public double fizzleWeight = 0.4;

        @Config.Comment("Relative odds that a misfire backfires: its caster's own grip slips, dropping what they hold.")
        @Config.DefaultDouble(0.3)
        @Config.RangeDouble(min = 0, max = 100)
        public double backfireWeight = 0.3;

        @Config.Comment("Relative odds that a misfire surges: the spell is cast, but strains its caster harder.")
        @Config.DefaultDouble(0.3)
        @Config.RangeDouble(min = 0, max = 100)
        public double surgeWeight = 0.3;

        Telekinesis() {}
    }

    /** Fireball's tuning, a subcategory of the magic category: {@code MagicConfig.fireball}. */
    public static final class Fireball {

        @Config.Comment({
            "Mana the weakest Fireball needs in its one tick. It sets the spell's tier: a novice wand lets 12",
            "through, an apprentice wand 40." })
        @Config.DefaultDouble(16)
        @Config.RangeDouble(min = 0.01, max = 100000)
        public double weakestMana = 16;

        @Config.Comment("Damage of the weakest Fireball. Each step of power adds a point.")
        @Config.DefaultDouble(5)
        @Config.RangeDouble(min = 0, max = 1000)
        public double baseDamage = 5;

        @Config.Comment({ "Damage gained each time the mana poured into power is multiplied by e (about 2.7):",
            "damage = baseDamage + this × ln(mana / weakestMana). Higher grows faster; there is no cap." })
        @Config.DefaultDouble(10)
        @Config.RangeDouble(min = 0.01, max = 1000)
        public double damagePerEFold = 10;

        @Config.Comment("Highest damage power can be tuned to.")
        @Config.DefaultDouble(50)
        @Config.RangeDouble(min = 0, max = 1000)
        public double maxDamage = 50;

        @Config.Comment("Range of the weakest Fireball, in blocks.")
        @Config.DefaultDouble(20)
        @Config.RangeDouble(min = 1, max = 1000)
        public double baseRange = 20;

        @Config.Comment("Blocks of range each step of reach adds.")
        @Config.DefaultDouble(10)
        @Config.RangeDouble(min = 0, max = 1000)
        public double rangePerStep = 10;

        @Config.Comment("Steps of reach above the weakest Fireball's.")
        @Config.DefaultInt(4)
        @Config.RangeInt(min = 0, max = 50)
        public int reachSteps = 4;

        @Config.Comment("Mana each step of reach costs.")
        @Config.DefaultDouble(2)
        @Config.RangeDouble(min = 0, max = 1000)
        public double manaPerReachStep = 2;

        @Config.Comment("Base chance a Fireball misfires, before strain, mental health and affinity.")
        @Config.DefaultDouble(0.02)
        @Config.RangeDouble(min = 0, max = 1)
        public double instability = 0.02;

        @Config.Comment("Relative odds that a misfire fizzles: the mana is spent and nothing is cast.")
        @Config.DefaultDouble(0.4)
        @Config.RangeDouble(min = 0, max = 100)
        public double fizzleWeight = 0.4;

        @Config.Comment("Relative odds that a misfire backfires, burning its caster.")
        @Config.DefaultDouble(0.3)
        @Config.RangeDouble(min = 0, max = 100)
        public double backfireWeight = 0.3;

        @Config.Comment("Relative odds that a misfire surges: the Fireball flies, but strains its caster harder.")
        @Config.DefaultDouble(0.3)
        @Config.RangeDouble(min = 0, max = 100)
        public double surgeWeight = 0.3;

        @Config.Comment("Share of the Fireball's damage a backfire deals its caster.")
        @Config.DefaultDouble(0.3)
        @Config.RangeDouble(min = 0, max = 10)
        public double backfireDamageShare = 0.3;

        @Config.Comment("Seconds a backfire sets its caster on fire for.")
        @Config.DefaultInt(3)
        @Config.RangeInt(min = 0, max = 60)
        public int backfireFireSeconds = 3;

        Fireball() {}
    }

    /** Forcefield's tuning, a subcategory of the magic category: {@code MagicConfig.forcefield}. */
    public static final class Forcefield {

        @Config.Comment({
            "Mana raising a field costs in its one tick, before its radius. With raiseManaPerRadius it sets",
            "the spell's tier: an apprentice wand lets 40 through." })
        @Config.DefaultDouble(25)
        @Config.RangeDouble(min = 0, max = 100000)
        public double raiseMana = 25;

        @Config.Comment("Mana raising a field costs for each block of its radius.")
        @Config.DefaultDouble(10)
        @Config.RangeDouble(min = 0, max = 100000)
        public double raiseManaPerRadius = 10;

        @Config.Comment("Mana a field costs each second it stands, per block of its radius squared.")
        @Config.DefaultDouble(0.5)
        @Config.RangeDouble(min = 0, max = 1000)
        public double upkeepPerRadiusSquared = 0.5;

        @Config.Comment("Smallest radius a field can be tuned to, in blocks.")
        @Config.DefaultInt(2)
        @Config.RangeInt(min = 1, max = 32)
        public int minRadius = 2;

        @Config.Comment("Largest radius a field can be tuned to, in blocks.")
        @Config.DefaultInt(6)
        @Config.RangeInt(min = 1, max = 32)
        public int maxRadius = 6;

        @Config.Comment({ "Radius of an untuned field, in blocks. Blows cost a field radius / this times their mana: a",
            "wider field is thinner." })
        @Config.DefaultInt(3)
        @Config.RangeInt(min = 1, max = 32)
        public int defaultRadius = 3;

        @Config.Comment("Mana a field of the default radius pays to stop a blow, per point of its damage.")
        @Config.DefaultDouble(3)
        @Config.RangeDouble(min = 0, max = 1000)
        public double manaPerDamage = 3;

        @Config.Comment({
            "Mana a field of the default radius pays to stop an explosion, per unit of its size: a creeper's",
            "is 3, TNT's 4, a charged creeper's 6." })
        @Config.DefaultDouble(15)
        @Config.RangeDouble(min = 0, max = 1000)
        public double manaPerExplosionSize = 15;

        @Config.Comment("Mana a field of the default radius pays each time it pushes back a mob pressing on it.")
        @Config.DefaultDouble(5)
        @Config.RangeDouble(min = 0, max = 1000)
        public double manaPerShove = 5;

        @Config.Comment("Stamina lost per mana a field failed to cover when it shattered, on top of the draw itself.")
        @Config.DefaultDouble(2)
        @Config.RangeDouble(min = 0, max = 100)
        public double shatterStaminaPerMana = 2;

        @Config.Comment("Damage assumed for a small fireball, as from a blaze or a dispenser's fire charge.")
        @Config.DefaultDouble(5)
        @Config.RangeDouble(min = 0, max = 1000)
        public double smallFireballDamage = 5;

        @Config.Comment("Damage assumed for a ghast's fireball's direct hit; its blast counts as an explosion on top.")
        @Config.DefaultDouble(6)
        @Config.RangeDouble(min = 0, max = 1000)
        public double largeFireballDamage = 6;

        @Config.Comment("Damage assumed for any other fireball, such as a wither skull.")
        @Config.DefaultDouble(8)
        @Config.RangeDouble(min = 0, max = 1000)
        public double otherFireballDamage = 8;

        @Config.Comment("Damage assumed for a thrown thing, such as a snowball, an egg or a potion.")
        @Config.DefaultDouble(1)
        @Config.RangeDouble(min = 0, max = 1000)
        public double thrownDamage = 1;

        @Config.Comment("Damage assumed for any projectile not otherwise known.")
        @Config.DefaultDouble(4)
        @Config.RangeDouble(min = 0, max = 1000)
        public double unknownProjectileDamage = 4;

        @Config.Comment("Blocks past a field's edge its caster can go before it fades.")
        @Config.DefaultDouble(16)
        @Config.RangeDouble(min = 0, max = 1000)
        public double tetherBlocks = 16;

        @Config.Comment("Ticks an unstable field flickers for, letting things through.")
        @Config.DefaultInt(10)
        @Config.RangeInt(min = 0, max = 200)
        public int flickerTicks = 10;

        @Config.Comment("Base chance, each second, a field flickers, and a raising misfires, before strain and affinity.")
        @Config.DefaultDouble(0.03)
        @Config.RangeDouble(min = 0, max = 1)
        public double instability = 0.03;

        @Config.Comment("Relative odds that a misfired raising fizzles: the mana is spent and no field rises.")
        @Config.DefaultDouble(0.5)
        @Config.RangeDouble(min = 0, max = 100)
        public double fizzleWeight = 0.5;

        @Config.Comment("Relative odds that a misfired raising surges: the field rises, but strains its caster harder.")
        @Config.DefaultDouble(0.5)
        @Config.RangeDouble(min = 0, max = 100)
        public double surgeWeight = 0.5;

        Forcefield() {}
    }

    private MagicConfig() {}
}
