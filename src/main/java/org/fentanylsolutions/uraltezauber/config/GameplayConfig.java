package org.fentanylsolutions.uraltezauber.config;

import org.fentanylsolutions.uraltezauber.UralteZauber;

import com.gtnewhorizon.gtnhlib.config.Config;

@Config(modid = UralteZauber.MODID, category = "gameplay", configSubDirectory = UralteZauber.MODID)
@Config.LangKeyPattern(pattern = "%mod.config.%cat.%field")
@Config.Sync
public final class GameplayConfig {

    @Config.Comment("Require players to discover a spell before its name and details are revealed.")
    @Config.DefaultBoolean(true)
    public static boolean enableSpellDiscovery = true;

    @Config.Comment("Chance that casting an undiscovered wand spell consumes mana and triggers a negative forfeit.")
    @Config.DefaultDouble(0.2)
    @Config.RangeDouble(min = 0, max = 1)
    public static double unknownSpellForfeitChance = 0.2;

    @Config.Comment("Allow spells to damage their caster and entities considered allied to their caster.")
    @Config.DefaultBoolean(false)
    public static boolean allowFriendlyFire = false;

    @Config.Comment("Allow player-cast movement spells to displace other players. PvP and protection rules still apply.")
    @Config.DefaultBoolean(true)
    public static boolean playersMoveEachOther = true;

    @Config.Comment("Allow Telekinesis to disarm whitelisted living entities. PvP, alliance, and protection rules apply.")
    @Config.DefaultBoolean(true)
    public static boolean allowTelekineticDisarmament = true;

    @Config.Comment({ "Living entities Telekinesis may disarm.",
        "Entries may be 1.7 entity names or fully qualified Java class names. Class names include subclasses." })
    @Config.DefaultStringList({ "Player", "Zombie", "PigZombie", "Skeleton", "VillagerGolem", "Enderman" })
    public static String[] telekinesisDisarmWhitelist = { "Player", "Zombie", "PigZombie", "Skeleton", "VillagerGolem",
        "Enderman" };

    @Config.Comment({ "Additional living entities immune to withering magic.",
        "Entries may be 1.7 entity names or fully qualified Java class names. Class names include subclasses.",
        "Vanilla withers and wither skeletons are always immune." })
    @Config.DefaultStringList({})
    public static String[] witherImmuneEntities = {};

    @Config.Comment({ "Additional living entities immune to poison magic.",
        "Entries may be 1.7 entity names or fully qualified Java class names. Class names include subclasses.",
        "Spiders and entities with the undead creature attribute are always immune." })
    @Config.DefaultStringList({})
    public static String[] poisonImmuneEntities = {};

    @Config.Comment({ "Additional living entities immune to Mind Control.",
        "Entries may be 1.7 entity names or fully qualified Java class names. Class names include subclasses.",
        "Players, NPCs, and bosses are always immune." })
    @Config.DefaultStringList({})
    public static String[] mindControlTargetBlacklist = {};

    @Config.Comment("Allow spells cast by players to place, break, or transform blocks.")
    @Config.DefaultBoolean(true)
    public static boolean playerBlockDamage = true;

    @Config.Comment("Allow spells cast by dispensers and other position-only sources to damage or place blocks.")
    @Config.DefaultBoolean(true)
    public static boolean dispenserBlockDamage = true;

    @Config.Comment({ "Maximum path nodes Clairvoyance may examine during one cast.",
        "Higher values can solve more complicated routes but spend more time on the server tick." })
    @Config.DefaultInt(5000)
    @Config.RangeInt(min = 200, max = 50000)
    public static int clairvoyancePathNodeBudget = 5000;

    @Config.Comment("Replace vanilla Blaze and Ghast fireballs with Wizardry-style magic fireballs.")
    @Config.DefaultBoolean(true)
    @Config.RequiresWorldRestart
    public static boolean replaceVanillaFireballs = true;

    @Config.Comment({ "Forge fluid registry names which produce a steam burst when entered by a magic fireball.",
        "This audiovisual effect does not destroy or otherwise alter the projectile." })
    @Config.DefaultStringList({ "water" })
    public static String[] fireballReactionFluids = { "water" };

    @Config.Comment({ "Registry names which Pocket Furnace must never smelt.",
        "Use modid:item or modid:item:metadata. Vanilla entries may omit the minecraft namespace." })
    @Config.DefaultStringList({ "minecraft:cobblestone", "minecraft:netherrack" })
    public static String[] pocketFurnaceItemBlacklist = { "minecraft:cobblestone", "minecraft:netherrack" };

    @Config.Comment({ "Registry names which Imbue Weapon may treat as swords.",
        "Use modid:item or modid:item:metadata. Vanilla entries may omit the minecraft namespace." })
    @Config.DefaultStringList({ "minecraft:wooden_sword", "minecraft:stone_sword", "minecraft:iron_sword",
        "minecraft:golden_sword", "minecraft:diamond_sword", "uraltezauber:spectral_sword" })
    public static String[] imbueWeaponSwordWhitelist = { "minecraft:wooden_sword", "minecraft:stone_sword",
        "minecraft:iron_sword", "minecraft:golden_sword", "minecraft:diamond_sword", "uraltezauber:spectral_sword" };

    @Config.Comment({ "Registry names which Imbue Weapon may treat as bows.",
        "Use modid:item or modid:item:metadata. Vanilla entries may omit the minecraft namespace." })
    @Config.DefaultStringList({ "minecraft:bow", "uraltezauber:spectral_bow" })
    public static String[] imbueWeaponBowWhitelist = { "minecraft:bow", "uraltezauber:spectral_bow" };

    @Config.Comment("Numeric enchantment ID reserved for Imbue Weapon's temporary sword bonus.")
    @Config.DefaultInt(180)
    @Config.RangeInt(min = 63, max = 255)
    @Config.RequiresMcRestart
    public static int magicSwordEnchantmentId = 180;

    @Config.Comment("Numeric enchantment ID reserved for Imbue Weapon's temporary bow bonus.")
    @Config.DefaultInt(181)
    @Config.RangeInt(min = 63, max = 255)
    @Config.RequiresMcRestart
    public static int magicBowEnchantmentId = 181;

    @Config.Comment("Numeric enchantment ID reserved for Flaming Weapon's temporary fire effect.")
    @Config.DefaultInt(182)
    @Config.RangeInt(min = 63, max = 255)
    @Config.RequiresMcRestart
    public static int flamingWeaponEnchantmentId = 182;

    @Config.Comment("Numeric enchantment ID reserved for Freezing Weapon's temporary frost effect.")
    @Config.DefaultInt(183)
    @Config.RangeInt(min = 63, max = 255)
    @Config.RequiresMcRestart
    public static int freezingWeaponEnchantmentId = 183;

    @Config.Comment("Enable the Ancient Compass transportation charm and its four remembered destinations.")
    @Config.DefaultBoolean(true)
    public static boolean enableAncientCompass = true;

    @Config.Comment("Enable Elevinia's Everburning Lantern and permanent, wand-dispellable Light sources.")
    @Config.DefaultBoolean(true)
    public static boolean enableEverburningLantern = true;

    @Config.Comment("Numeric potion ID reserved for the Frostbite effect.")
    @Config.DefaultInt(180)
    @Config.RangeInt(min = 24, max = 255)
    @Config.RequiresMcRestart
    public static int frostPotionId = 180;

    @Config.Comment("Numeric potion ID reserved for the Mind Trick effect.")
    @Config.DefaultInt(181)
    @Config.RangeInt(min = 24, max = 255)
    @Config.RequiresMcRestart
    public static int mindTrickPotionId = 181;

    @Config.Comment("Numeric potion ID reserved for the Fear effect.")
    @Config.DefaultInt(182)
    @Config.RangeInt(min = 24, max = 255)
    @Config.RequiresMcRestart
    public static int fearPotionId = 182;

    @Config.Comment("Numeric potion ID reserved for the Sixth Sense effect.")
    @Config.DefaultInt(183)
    @Config.RangeInt(min = 24, max = 255)
    @Config.RequiresMcRestart
    public static int sixthSensePotionId = 183;

    @Config.Comment("Numeric potion ID reserved for the Oakflesh effect.")
    @Config.DefaultInt(184)
    @Config.RangeInt(min = 24, max = 255)
    @Config.RequiresMcRestart
    public static int oakfleshPotionId = 184;

    @Config.Comment("Numeric potion ID reserved for the Fireskin effect.")
    @Config.DefaultInt(185)
    @Config.RangeInt(min = 24, max = 255)
    @Config.RequiresMcRestart
    public static int fireskinPotionId = 185;

    @Config.Comment("Numeric potion ID reserved for the Ice Shroud effect.")
    @Config.DefaultInt(186)
    @Config.RangeInt(min = 24, max = 255)
    @Config.RequiresMcRestart
    public static int iceShroudPotionId = 186;

    @Config.Comment("Numeric potion ID reserved for the Static Aura effect.")
    @Config.DefaultInt(187)
    @Config.RangeInt(min = 24, max = 255)
    @Config.RequiresMcRestart
    public static int staticAuraPotionId = 187;

    @Config.Comment("Numeric potion ID reserved for the Mind Control effect.")
    @Config.DefaultInt(188)
    @Config.RangeInt(min = 24, max = 255)
    @Config.RequiresMcRestart
    public static int mindControlPotionId = 188;

    @Config.Comment("Numeric potion ID reserved for the Decay effect.")
    @Config.DefaultInt(189)
    @Config.RangeInt(min = 24, max = 255)
    @Config.RequiresMcRestart
    public static int decayPotionId = 189;

    @Config.Comment("Numeric potion ID reserved for the Curse of Soulbinding effect.")
    @Config.DefaultInt(190)
    @Config.RangeInt(min = 24, max = 255)
    @Config.RequiresMcRestart
    public static int soulbindingPotionId = 190;

    @Config.Comment("Allow creative players to bypass Arcane Locks. Creative operators can always bypass them.")
    @Config.DefaultBoolean(true)
    public static boolean creativeBypassesArcaneLock = true;

    @Config.Comment("Whether Oakflesh and later flesh spells apply their official movement penalty.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean fleshSpellsCauseSlowness = true;

    @Config.Comment("Armor points granted per level of Oakflesh.")
    @Config.DefaultDouble(3)
    @Config.RangeDouble(min = 0, max = 20)
    public static double oakfleshArmorBonus = 3;

    @Config.Comment("Fraction of base maximum health granted per level of Oakflesh. 0.2 means 20 percent.")
    @Config.DefaultDouble(0.2)
    @Config.RangeDouble(min = 0, max = 10)
    @Config.RequiresMcRestart
    public static double oakfleshHealthBonus = 0.2;

    @Config.Comment("Fraction of movement speed removed by each level of Frostbite.")
    @Config.DefaultDouble(0.5)
    @Config.RangeDouble(min = 0, max = 1)
    @Config.RequiresMcRestart
    public static double frostSlownessPerLevel = 0.5;

    @Config.Comment("Treat ServerUtilities team members and allies as spell allies when ServerUtilities is installed.")
    @Config.DefaultBoolean(true)
    public static boolean respectServerUtilitiesTeams = true;

    @Config.Comment("Respect ServerUtilities PvP, safe-spawn, and claim permissions when ServerUtilities is installed.")
    @Config.DefaultBoolean(true)
    public static boolean respectServerUtilitiesClaims = true;

    @Config.Comment("Largest multiplier accepted by the /uzcast command.")
    @Config.DefaultDouble(100)
    @Config.RangeDouble(min = 1, max = 1_000_000)
    public static double maxSpellCommandMultiplier = 100;

    @Config.Comment("Longest positional continuous /uzcast duration in seconds.")
    @Config.DefaultInt(1_000_000)
    @Config.RangeInt(min = 1, max = 1_000_000)
    public static int maxCommandContinuousSpellDurationSeconds = 1_000_000;

    @Config.Comment("Maximum mana stored by a novice wand.")
    @Config.DefaultInt(700)
    @Config.RangeInt(min = 1, max = 1_000_000)
    public static int noviceWandManaCapacity = 700;

    @Config.Comment("Maximum mana stored by an apprentice wand.")
    @Config.DefaultInt(1000)
    @Config.RangeInt(min = 1, max = 1_000_000)
    public static int apprenticeWandManaCapacity = 1000;

    @Config.Comment("Maximum mana stored by an advanced wand.")
    @Config.DefaultInt(1500)
    @Config.RangeInt(min = 1, max = 1_000_000)
    public static int advancedWandManaCapacity = 1500;

    @Config.Comment("Maximum mana stored by a master wand.")
    @Config.DefaultInt(2500)
    @Config.RangeInt(min = 1, max = 1_000_000)
    public static int masterWandManaCapacity = 2500;

    @Config.Comment("Number of spell slots on a wand before attunement upgrades.")
    @Config.DefaultInt(5)
    @Config.RangeInt(min = 1, max = 5)
    public static int baseWandSpellSlots = 5;

    @Config.Comment("Maximum total special upgrades on a novice wand before elemental affinity bonuses.")
    @Config.DefaultInt(3)
    @Config.RangeInt(min = 0, max = 64)
    public static int noviceWandUpgradeLimit = 3;

    @Config.Comment("Maximum total special upgrades on an apprentice wand before elemental affinity bonuses.")
    @Config.DefaultInt(5)
    @Config.RangeInt(min = 0, max = 64)
    public static int apprenticeWandUpgradeLimit = 5;

    @Config.Comment("Maximum total special upgrades on an advanced wand before elemental affinity bonuses.")
    @Config.DefaultInt(7)
    @Config.RangeInt(min = 0, max = 64)
    public static int advancedWandUpgradeLimit = 7;

    @Config.Comment("Maximum total special upgrades on a master wand before elemental affinity bonuses.")
    @Config.DefaultInt(9)
    @Config.RangeInt(min = 0, max = 64)
    public static int masterWandUpgradeLimit = 9;

    @Config.Comment("Extra total special upgrades available to neutral wands.")
    @Config.DefaultInt(3)
    @Config.RangeInt(min = 0, max = 64)
    public static int nonElementalWandUpgradeBonus = 3;

    @Config.Comment("Maximum number of levels of any one special wand upgrade.")
    @Config.DefaultInt(3)
    @Config.RangeInt(min = 1, max = 3)
    public static int maximumWandUpgradeLevel = 3;

    @Config.Comment("Fraction of base mana capacity added by each storage upgrade.")
    @Config.DefaultDouble(0.15)
    @Config.RangeDouble(min = 0, max = 10)
    public static double storageIncreasePerLevel = 0.15;

    @Config.Comment("Fraction of spell range added by each range upgrade.")
    @Config.DefaultDouble(0.25)
    @Config.RangeDouble(min = 0, max = 10)
    public static double rangeIncreasePerLevel = 0.25;

    @Config.Comment("Fraction of spell duration added by each duration upgrade.")
    @Config.DefaultDouble(0.25)
    @Config.RangeDouble(min = 0, max = 10)
    public static double durationIncreasePerLevel = 0.25;

    @Config.Comment("Fraction of spell cooldown removed by each cooldown upgrade.")
    @Config.DefaultDouble(0.15)
    @Config.RangeDouble(min = 0, max = 0.3333333333333333)
    public static double cooldownReductionPerLevel = 0.15;

    @Config.Comment("Fraction of spell area of effect added by each blast upgrade.")
    @Config.DefaultDouble(0.25)
    @Config.RangeDouble(min = 0, max = 10)
    public static double blastIncreasePerLevel = 0.25;

    @Config.Comment("Mana granted per siphon-upgrade level when the wielder kills a living entity.")
    @Config.DefaultInt(5)
    @Config.RangeInt(min = 0, max = 100)
    public static int siphonManaPerLevel = 5;

    @Config.Comment("Ticks between passive mana gains from condenser upgrades.")
    @Config.DefaultInt(50)
    @Config.RangeInt(min = 1, max = 72_000)
    public static int condenserTickInterval = 50;

    @Config.Comment("Multiplier applied to the condenser upgrade level when regenerating mana.")
    @Config.DefaultDouble(1)
    @Config.RangeDouble(min = 0, max = 100)
    public static double condenserAmountMultiplier = 1;

    @Config.Comment("Bonus melee damage provided by each melee-upgrade level.")
    @Config.DefaultDouble(2)
    @Config.RangeDouble(min = 0, max = 100)
    public static double meleeDamagePerLevel = 2;

    @Config.Comment("Mana consumed per melee-upgrade level on a successful wand hit.")
    @Config.DefaultInt(4)
    @Config.RangeInt(min = 0, max = 10_000)
    public static int meleeManaCostPerLevel = 4;

    @Config.Comment("Progression required before a novice wand may be upgraded to apprentice.")
    @Config.DefaultInt(1500)
    @Config.RangeInt(min = 1, max = 1_000_000)
    public static int apprenticeWandProgressionRequirement = 1500;

    @Config.Comment("Progression required before an apprentice wand may be upgraded to advanced.")
    @Config.DefaultInt(3500)
    @Config.RangeInt(min = 1, max = 1_000_000)
    public static int advancedWandProgressionRequirement = 3500;

    @Config.Comment("Progression required before an advanced wand may be upgraded to master.")
    @Config.DefaultInt(6000)
    @Config.RangeInt(min = 1, max = 1_000_000)
    public static int masterWandProgressionRequirement = 6000;

    @Config.Comment("Time in ticks before a recent cast stops reducing repeated-spell wand progression.")
    @Config.DefaultInt(1200)
    @Config.RangeInt(min = 60, max = 72_000)
    public static int recentSpellExpiryTicks = 1200;

    @Config.Comment("Use pre-4.2 wand levelling: tomes do not require progression and readiness feedback is hidden.")
    @Config.DefaultBoolean(false)
    public static boolean legacyWandLevelling = false;

    @Config.Comment("Potency gained per wand tier when an elemental wand casts a spell of its own element.")
    @Config.DefaultDouble(0.15)
    @Config.RangeDouble(min = 0, max = 1)
    public static double elementalWandPotencyIncreasePerTier = 0.15;

    @Config.Comment("Only tick a wand's spell cooldowns while that wand is held.")
    @Config.DefaultBoolean(false)
    public static boolean wandsMustBeHeldToDecrementCooldown = false;

    @Config.Comment("Mana restored by each magic crystal shard consumed in an Arcane Workbench.")
    @Config.DefaultInt(10)
    @Config.RangeInt(min = 1, max = 1_000_000)
    public static int manaPerCrystalShard = 10;

    @Config.Comment("Mana restored by each magic crystal consumed in an Arcane Workbench.")
    @Config.DefaultInt(100)
    @Config.RangeInt(min = 1, max = 1_000_000)
    public static int manaPerMagicCrystal = 100;

    @Config.Comment("Mana restored by each grand magic crystal consumed in an Arcane Workbench.")
    @Config.DefaultInt(400)
    @Config.RangeInt(min = 1, max = 1_000_000)
    public static int manaPerGrandCrystal = 400;

    @Config.Comment("Number of entity-caused hits required to shatter an Ice Statue freeze early.")
    @Config.DefaultInt(3)
    @Config.RangeInt(min = 1, max = 100)
    public static int iceStatueThawHits = 3;

    @Config.Comment("Base Ice Statue duration for bosses, in ticks.")
    @Config.DefaultInt(30)
    @Config.RangeInt(min = 1, max = 1_200)
    public static int iceStatueBossBaseDurationTicks = 30;

    @Config.Comment("Extra boss Ice Statue duration granted per equivalent duration-upgrade level, in ticks.")
    @Config.DefaultInt(5)
    @Config.RangeInt(min = 0, max = 200)
    public static int iceStatueBossDurationPerUpgradeTicks = 5;

    @Config.Comment("Hard cap for boss Ice Statue duration after upgrades, in ticks.")
    @Config.DefaultInt(60)
    @Config.RangeInt(min = 1, max = 2_400)
    public static int iceStatueBossMaximumDurationTicks = 60;

    @Config.Comment("Ticks between automatic cracking sounds and particles on a frozen boss.")
    @Config.DefaultInt(10)
    @Config.RangeInt(min = 1, max = 1_200)
    public static int iceStatueBossFeedbackIntervalTicks = 10;

    private GameplayConfig() {}
}
