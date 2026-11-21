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

    @Config.Comment("How many times the last each notch of the channelling dial takes in mana: 1.25 is a quarter more.")
    @Config.DefaultDouble(1.25)
    @Config.RangeDouble(min = 1.05, max = 3)
    public static double manaNotch = 1.25;

    @Config.Comment("Light Bolt as a channelled spell: its damage, then its reach, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.magicmissile")
    public static final SpellTuning magicMissile = new SpellTuning(8, 3, 2, 20, 18, 12.6, 42).misfires(0.01, 1, 0, 0);

    @Config.Comment("Thunderbolt as a channelled spell: its damage, then its knockback, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.thunderbolt")
    public static final SpellTuning thunderbolt = new SpellTuning(12, 3, 2, 20, 0.2, 0.14, 1);

    @Config.Comment("Freeze as a channelled spell: its damage, then the seconds of Frost it inflicts, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.freeze")
    public static final SpellTuning freeze = new SpellTuning(8, 3, 2, 20, 10, 7, 30);

    @Config.Comment("Dart as a channelled spell: its damage, then the seconds of Weakness it inflicts, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.dart")
    public static final SpellTuning dart = new SpellTuning(8, 4, 2, 20, 10, 7, 30);

    @Config.Comment("Arc as a channelled spell: its damage, then its reach, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.arc")
    public static final SpellTuning arc = new SpellTuning(8, 3, 2, 20, 8, 5.6, 16);

    @Config.Comment("Ignite as a channelled spell: its burning seconds, then its reach, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.ignite")
    public static final SpellTuning ignite = new SpellTuning(8, 10, 7, 30, 10, 7, 22);

    @Config.Comment("Smoke Bomb as a channelled spell: its cloud's radius, then the seconds of Blindness, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.smokebomb")
    public static final SpellTuning smokeBomb = new SpellTuning(12, 3, 2, 6, 6, 4.2, 14);

    @Config.Comment("Snare as a channelled spell: its damage, then the seconds it roots, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.snare")
    public static final SpellTuning snare = new SpellTuning(12, 6, 2, 20, 5, 3.5, 10);

    @Config.Comment({
        "Mine as a channelled spell: its blast, one block, which mana does not widen, then its tool level",
        "(whole levels: wood, stone, iron, diamond), and how it misfires." })
    @Config.LangKey("uraltezauber.config.magic.mine")
    public static final SpellTuning mine = new SpellTuning(8, 0, 0, 0, 0, 1, 3);

    @Config.Comment("Leap as a channelled spell: its strength, a multiple of the plain leap, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.leap")
    public static final SpellTuning leap = new SpellTuning(12, 1, 0.7, 2);

    @Config.Comment("Snowball as a channelled spell: nothing grows, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.snowball")
    public static final SpellTuning snowball = new SpellTuning(1.6, 1, 0, 0);

    @Config.Comment("Conjure Block as a channelled spell: its block's lifetime in seconds, then its reach, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.conjureblock")
    public static final SpellTuning conjureBlock = new SpellTuning(12, 45, 31, 135, 10, 7, 22);

    @Config.Comment("Light as a channelled spell: its seconds, then its reach, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.light")
    public static final SpellTuning light = new SpellTuning(8, 30, 21, 90, 4, 2.8, 12);

    @Config.Comment("Muffle as a channelled spell: its seconds, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.muffle")
    public static final SpellTuning muffle = new SpellTuning(8, 30, 21, 90);

    @Config.Comment("Heal as a channelled spell: the health it restores, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.heal")
    public static final SpellTuning heal = new SpellTuning(8, 4, 2, 20);

    @Config.Comment("Ward as a channelled spell: its seconds, then its level (whole levels: Ward I to III), and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.ward")
    public static final SpellTuning ward = new SpellTuning(8, 30, 21, 90, 1, 1, 3);

    @Config.Comment("Evade as a channelled spell: nothing grows, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.evade")
    public static final SpellTuning evade = new SpellTuning(8, 1, 0, 0);

    @Config.Comment("Mind Trick as a channelled spell: its seconds, then its reach, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.mindtrick")
    public static final SpellTuning mindTrick = new SpellTuning(12, 15, 10, 45, 8, 5.6, 16);

    @Config.Comment("Summon Zombie as a channelled spell: its zombies' lifetime in seconds, then how many (whole zombies), and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.summonzombie")
    public static final SpellTuning summonZombie = new SpellTuning(12, 30, 21, 90, 1, 1, 3);

    @Config.Comment("Telekinesis as a channelled spell: what reach and disarming cost, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.telekinesis")
    public static final Telekinesis telekinesis = new Telekinesis();

    @Config.Comment("Fireball as a channelled spell: how its damage and reach grow with the mana, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.fireball")
    public static final Fireball fireball = new Fireball();

    @Config.Comment("Forcefield as a channelled spell: raising and keeping it, what blows cost it, and how it misfires.")
    @Config.LangKey("uraltezauber.config.magic.forcefield")
    public static final Forcefield forcefield = new Forcefield();

    /**
     * A channelled spell's numbers, a subcategory of the magic category: the mana of its weakest form, and for each of
     * its one or two properties its value there, what it gains for each doubling of the mana, and its cap; then how it
     * misfires. Each field's default is what the spell sets it to.
     */
    public static final class SpellTuning {

        @Config.Comment("Mana the weakest form takes in its one tick.")
        @Config.RangeDouble(min = 0.01, max = 100000)
        public double weakestMana;

        @Config.Comment("The first property at the weakest form.")
        @Config.RangeDouble(min = 0, max = 100000)
        public double mainBase;

        @Config.Comment("What the first property gains for each doubling of the mana; 0 for a property that stays.")
        @Config.RangeDouble(min = 0, max = 100000)
        public double mainPerDoubling;

        @Config.Comment("The most the first property reaches; 0 for no cap.")
        @Config.RangeDouble(min = 0, max = 100000)
        public double mainCap;

        @Config.Comment("The second property at the weakest form, for a spell that has one.")
        @Config.RangeDouble(min = 0, max = 100000)
        public double secondBase;

        @Config.Comment("What the second property gains for each doubling of the mana.")
        @Config.RangeDouble(min = 0, max = 100000)
        public double secondPerDoubling;

        @Config.Comment("The most the second property reaches; 0 for no cap.")
        @Config.RangeDouble(min = 0, max = 100000)
        public double secondCap;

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

        @Config.Comment("Share of a damaging or healing spell's first property a backfire turns on its caster.")
        @Config.RangeDouble(min = 0, max = 10)
        public double backfireShare = 0.3;

        SpellTuning(double weakestMana, double mainBase, double mainPerDoubling, double mainCap, double secondBase,
            double secondPerDoubling, double secondCap) {
            this.weakestMana = weakestMana;
            this.mainBase = mainBase;
            this.mainPerDoubling = mainPerDoubling;
            this.mainCap = mainCap;
            this.secondBase = secondBase;
            this.secondPerDoubling = secondPerDoubling;
            this.secondCap = secondCap;
        }

        SpellTuning(double weakestMana, double mainBase, double mainPerDoubling, double mainCap) {
            this(weakestMana, mainBase, mainPerDoubling, mainCap, 0, 0, 0);
        }

        /** Misfires other than the shared ones. */
        SpellTuning misfires(double instability, double fizzleWeight, double backfireWeight, double surgeWeight) {
            this.instability = instability;
            this.fizzleWeight = fizzleWeight;
            this.backfireWeight = backfireWeight;
            this.surgeWeight = surgeWeight;
            return this;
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

        @Config.Comment("Blocks of reach each doubling of the mana adds: at 7, 8 blocks for 8 mana, 32 for about 85.")
        @Config.DefaultDouble(7)
        @Config.RangeDouble(min = 0, max = 1000)
        public double rangePerDoubling = 7;

        @Config.Comment("Longest reach Telekinesis grows to, in blocks.")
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

        @Config.Comment("Damage of the weakest Fireball.")
        @Config.DefaultDouble(5)
        @Config.RangeDouble(min = 0, max = 1000)
        public double baseDamage = 5;

        @Config.Comment({
            "Damage each doubling of the mana adds: at 7, 5 for 16 mana, about 27 for 150 and 34 for 300.",
            "It grows with the log of the mana, ever less for each mana more." })
        @Config.DefaultDouble(7)
        @Config.RangeDouble(min = 0, max = 1000)
        public double damagePerDoubling = 7;

        @Config.Comment("Highest damage a Fireball reaches.")
        @Config.DefaultDouble(50)
        @Config.RangeDouble(min = 0, max = 1000)
        public double maxDamage = 50;

        @Config.Comment("Range of the weakest Fireball, in blocks.")
        @Config.DefaultDouble(20)
        @Config.RangeDouble(min = 1, max = 1000)
        public double baseRange = 20;

        @Config.Comment("Blocks of range each doubling of the mana adds.")
        @Config.DefaultDouble(14)
        @Config.RangeDouble(min = 0, max = 1000)
        public double rangePerDoubling = 14;

        @Config.Comment("Longest range a Fireball reaches, in blocks.")
        @Config.DefaultDouble(60)
        @Config.RangeDouble(min = 1, max = 1000)
        public double maxRange = 60;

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
            "Mana raising the smallest field costs in its one tick. It sets the spell's tier: an apprentice",
            "wand lets 40 through." })
        @Config.DefaultDouble(45)
        @Config.RangeDouble(min = 0.01, max = 100000)
        public double weakestMana = 45;

        @Config.Comment("Blocks of radius each doubling of the mana adds: at 4.4, 2 blocks for 45 mana, 6 for about 85.")
        @Config.DefaultDouble(4.4)
        @Config.RangeDouble(min = 0, max = 100)
        public double radiusPerDoubling = 4.4;

        @Config.Comment("Mana a field costs each second it stands, per block of its radius squared.")
        @Config.DefaultDouble(0.5)
        @Config.RangeDouble(min = 0, max = 1000)
        public double upkeepPerRadiusSquared = 0.5;

        @Config.Comment("Radius of the smallest field, in blocks.")
        @Config.DefaultDouble(2)
        @Config.RangeDouble(min = 1, max = 32)
        public double minRadius = 2;

        @Config.Comment("Largest radius a field grows to, in blocks.")
        @Config.DefaultDouble(6)
        @Config.RangeDouble(min = 1, max = 32)
        public double maxRadius = 6;

        @Config.Comment({
            "Radius at which a field pays for blows what the next settings say. A field of another radius",
            "pays radius / this times as much: a wider field is thinner." })
        @Config.DefaultDouble(3)
        @Config.RangeDouble(min = 1, max = 32)
        public double referenceRadius = 3;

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
