package industries.angelic.uraltezauber.config;

import com.gtnewhorizon.gtnhlib.config.Config;

import industries.angelic.uraltezauber.UralteZauber;

@Config(modid = UralteZauber.MODID, category = "gameplay", configSubDirectory = UralteZauber.MODID)
@Config.LangKeyPattern(pattern = "%mod.config.%cat.%field")
@Config.Sync
public final class GameplayConfig {

    @Config.Comment("Allow Speed Time to advance the day/night clock. Total world time and saved expiries are not rewritten.")
    @Config.DefaultBoolean(true)
    public static boolean worldTimeManipulation = true;
    @Config.Comment("Allow Slow Time to affect other players, subject to PvP, alliance and protection rules. Occupied vehicles are exempt.")
    @Config.DefaultBoolean(true)
    public static boolean slowTimeAffectsPlayers = true;
    @Config.Comment("World-wide extra entity/tile/random-block update budget for Speed Time each server tick.")
    @Config.DefaultInt(4096)
    @Config.RangeInt(min = 64, max = 32768)
    public static int timeAccelerationTickBudget = 4096;
    @Config.Comment("Numeric potion ID reserved for Slow Time.")
    @Config.DefaultInt(207)
    @Config.RangeInt(min = 24, max = 65535)
    @Config.RequiresMcRestart
    public static int slowTimePotionId = 207;

    @Config.Comment("Allow Phase Step to pass through unbreakable blocks.")
    @Config.DefaultBoolean(false)
    public static boolean teleportThroughUnbreakableBlocks = false;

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

    @Config.Comment({
        "Blocks that refuse a right click from a player holding a conjured item, so it can't be put on display.",
        "Entries are block registry names, such as BiblioCraft:BiblioSwordPedestal; one ending in * matches every name",
        "it begins. A display block missing here still hands a conjured item straight back." })
    @Config.DefaultStringList({ "BiblioCraft:BiblioSwordPedestal", "BiblioCraft:BiblioRack", "BiblioCraft:BiblioCase",
        "BiblioCraft:BiblioShelf", "BiblioCraft:BiblioLabel", "BiblioCraft:BiblioTable", "antiquities:pedestal",
        "antiquities:rack*", "antiquities:shelf*", "antiquities:table*", "antiquities:pile", "antiquities:jar*" })
    public static String[] conjuredItemDisplayBlocks = { "BiblioCraft:BiblioSwordPedestal", "BiblioCraft:BiblioRack",
        "BiblioCraft:BiblioCase", "BiblioCraft:BiblioShelf", "BiblioCraft:BiblioLabel", "BiblioCraft:BiblioTable",
        "antiquities:pedestal", "antiquities:rack*", "antiquities:shelf*", "antiquities:table*", "antiquities:pile",
        "antiquities:jar*" };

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

    @Config.Comment("Cleanse Rift also closes the rifts within 6 blocks of the one it is cast at, as a Rift Remover does.")
    @Config.DefaultBoolean(false)
    public static boolean cleanseRiftClosesNearby = false;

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

    @Config.Comment("Enable Tome of the Diligent: wands gain progression 50% faster from your spells.")
    @Config.DefaultBoolean(true)
    public static boolean enableTomeOfTheDiligent = true;

    @Config.Comment("Enable Icarus Medallion: you move at nearly full speed while charging or channelling a spell.")
    @Config.DefaultBoolean(true)
    public static boolean enableIcarusMedallion = true;

    @Config.Comment("Enable Metallurgist's Mark: pocket Furnace casts itself from a wand on your hotbar once you carry a full batch to smelt.")
    @Config.DefaultBoolean(true)
    public static boolean enableMetallurgistsMark = true;

    @Config.Comment("Enable Nether Ice Core: frost Step also hardens lava beneath you into a crust of obsidian.")
    @Config.DefaultBoolean(true)
    public static boolean enableNetherIceCore = true;

    @Config.Comment("Enable Bottled Thundercloud: rain called by Invoke Weather always comes as a thunderstorm.")
    @Config.DefaultBoolean(true)
    public static boolean enableBottledThundercloud = true;

    @Config.Comment("Enable Obsidian Zombie Head: your summoned creatures have 25% more health.")
    @Config.DefaultBoolean(true)
    public static boolean enableObsidianZombieHead = true;

    @Config.Comment("Enable Talisman of Transformation: your summoned zombies rise as husks and your summoned skeletons as strays. Needs Et Futurum Requiem.")
    @Config.DefaultBoolean(true)
    public static boolean enableTalismanOfTransformation = true;

    @Config.Comment("Enable Cursed Helm: your summoned zombies and skeletons wear leather caps that keep the sun off them.")
    @Config.DefaultBoolean(true)
    public static boolean enableCursedHelm = true;

    @Config.Comment("Enable Demonic Seal: when your wand lacks the mana for a spell, it is paid with hunger instead: one food point for every 5 mana. Spells you channel still need mana.")
    @Config.DefaultBoolean(true)
    public static boolean enableDemonicSeal = true;

    @Config.Comment("Enable Emerald Beetle Wing: flight and Glide are much faster.")
    @Config.DefaultBoolean(true)
    public static boolean enableEmeraldBeetleWing = true;

    @Config.Comment("How much faster Flight and Glide are with the Emerald Beetle Wing equipped, as a multiplier.")
    @Config.DefaultDouble(1.8)
    @Config.RangeDouble(min = 1, max = 4)
    public static double emeraldBeetleWingSpeed = 1.8;

    @Config.Comment("Enable Crystal Flower Charm: growth Aura has a 35% chance to grow each plant to full size at once.")
    @Config.DefaultBoolean(true)
    public static boolean enableCrystalFlowerCharm = true;

    @Config.Comment("Enable Enchanted Twine: hold sneak while grappling to pay out the line and let yourself down slowly.")
    @Config.DefaultBoolean(true)
    public static boolean enableEnchantedTwine = true;

    @Config.Comment("Enable Moonstone Orb: blocks broken by Mine drop themselves, as with Silk Touch.")
    @Config.DefaultBoolean(true)
    public static boolean enableMoonstoneOrb = true;

    @Config.Comment("Enable Dire Wolf Pelt: sixth Sense marks hostile mobs and players with shapes of their own.")
    @Config.DefaultBoolean(true)
    public static boolean enableDireWolfPelt = true;

    @Config.Comment("Enable Peculiar Pocketwatch: slow Time stops time entirely around you.")
    @Config.DefaultBoolean(true)
    public static boolean enablePeculiarPocketwatch = true;

    @Config.Comment("Enable Void Opal: black Hole tears nearby blocks loose and swallows them.")
    @Config.DefaultBoolean(true)
    public static boolean enableVoidOpal = true;

    @Config.Comment({
        "Blocks a Void Opal's black hole never swallows, besides tile entities, liquids and unbreakable blocks.",
        "Use modid:block or modid:block:metadata. Vanilla entries may omit the minecraft namespace.",
        "Blocks next to a listed block are spared too, so that it keeps what it stands on or hangs from." })
    @Config.DefaultStringList({})
    public static String[] voidOpalBlockBlacklist = {};

    @Config.Comment("Enable Spectral Tether: blink, Phase Step and Transportation bring the animal or vehicle you ride along.")
    @Config.DefaultBoolean(true)
    public static boolean enableSpectralTether = true;

    @Config.Comment("Enable Bottomless Provisions: satiety or Replenish Hunger casts itself from a wand on your hotbar when you are hungry enough for it.")
    @Config.DefaultBoolean(true)
    public static boolean enableBottomlessProvisions = true;

    @Config.Comment("Enable the Ring of Condensing: each equipped ring restores 1 mana to every hotbar wand every 150 ticks.")
    @Config.DefaultBoolean(true)
    public static boolean enableRingOfCondensing = true;

    @Config.Comment("Enable the Ring of Siphoning and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableRingOfSiphoning = true;

    @Config.Comment("Enable the Ring of the Battlemage and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableRingOfTheBattlemage = true;

    @Config.Comment("Enable the Ring of Combustion and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableRingOfCombustion = true;

    @Config.Comment("Enable the Ring of Fiery Touch and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableRingOfFieryTouch = true;

    @Config.Comment("Enable the Ring of the Desert Sun and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableRingOfTheDesertSun = true;

    @Config.Comment("Enable the Ring of Searing Embers and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableRingOfSearingEmbers = true;

    @Config.Comment("Enable the Ring of Volthraa and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableRingOfVolthraa = true;

    @Config.Comment("Enable the Ring of Icy Touch and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableRingOfIcyTouch = true;

    @Config.Comment("Enable the Ring of Glaciation and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableRingOfGlaciation = true;

    @Config.Comment("Enable the Ring of Arcane Frost and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableRingOfArcaneFrost = true;

    @Config.Comment("Enable Ring of Shattering and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableRingOfShattering = true;

    @Config.Comment("Enable Ring of Chaining and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableRingOfChaining = true;

    @Config.Comment("Enable Ring of the Gathering Storm and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableRingOfTheGatheringStorm = true;

    @Config.Comment("Enable Ring of Attraction and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableRingOfAttraction = true;

    @Config.Comment("Enable Ring of Thalek the Almighty and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableRingOfThalekTheAlmighty = true;

    @Config.Comment("Enable Lokenzen's Ring and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableLokenzensRing = true;

    @Config.Comment("Enable Soulwalker's Ring and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableSoulwalkersRing = true;

    @Config.Comment("Enable Ring of Leeching and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableRingOfLeeching = true;

    @Config.Comment("Enable Ring of Necrotic Touch and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableRingOfNecroticTouch = true;

    @Config.Comment("Enable Ring of the Psychic and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableRingOfThePsychic = true;

    @Config.Comment("Enable Serpentine Ring and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableSerpentineRing = true;

    @Config.Comment("Enable Ring of Venomous Touch and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableRingOfVenomousTouch = true;

    @Config.Comment("Enable Dryad's Ring and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableDryadsRing = true;

    @Config.Comment("Enable Ring of the Howling Wolf and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableRingOfTheHowlingWolf = true;

    @Config.Comment("Enable Evoker's Ring and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableEvokersRing = true;

    @Config.Comment("Enable Ring of Extraction and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableRingOfExtraction = true;

    @Config.Comment("Enable Ring of the Perfectionist and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableRingOfThePerfectionist = true;

    @Config.Comment("Enable Blockwrangler's Ring and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableBlockwranglersRing = true;

    @Config.Comment("Enable Conjurer's Ring and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableConjurersRing = true;

    @Config.Comment("Enable Ring of the Defender and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableRingOfTheDefender = true;

    @Config.Comment("Enable Paladin's Ring and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enablePaladinsRing = true;

    @Config.Comment("Enable Ring of Interdiction and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableRingOfInterdiction = true;

    @Config.Comment("Enable Amulet of Arcane Defense and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableAmuletOfArcaneDefense = true;

    @Config.Comment("Enable Amulet of Warding and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableAmuletOfWarding = true;

    @Config.Comment("Enable Amulet of Wisdom and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableAmuletOfWisdom = true;

    @Config.Comment("Enable Flamefast Amulet and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableFlamefastAmulet = true;

    @Config.Comment("Enable Amulet of Cloaking Flame and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableAmuletOfCloakingFlame = true;

    @Config.Comment("Enable Permafrost Amulet and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enablePermafrostAmulet = true;

    @Config.Comment("Enable Frostbound Amulet and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableFrostboundAmulet = true;

    @Config.Comment("Enable Amulet of Esundor and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableAmuletOfEsundor = true;

    @Config.Comment("Enable Amulet of Potential and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableAmuletOfPotential = true;

    @Config.Comment("Enable Amulet of Channeling and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableAmuletOfChanneling = true;

    @Config.Comment("Enable Amulet of the Lich and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableAmuletOfTheLich = true;

    @Config.Comment("Enable Wither Pearl Amulet and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableWitherPearlAmulet = true;

    @Config.Comment("Enable Windfeather Amulet and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableWindfeatherAmulet = true;

    @Config.Comment("Enable Enderbound Amulet and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableEnderboundAmulet = true;

    @Config.Comment("Enable Amulet of Anchoring and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableAmuletOfAnchoring = true;

    @Config.Comment("Enable Amulet of Recovery and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableAmuletOfRecovery = true;

    @Config.Comment("Enable Amulet of Transience and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableAmuletOfTransience = true;

    @Config.Comment("Enable Amulet of the Immortal and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableAmuletOfTheImmortal = true;

    @Config.Comment("Enable Hyeleth's Amulet and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableHyelethsAmulet = true;

    @Config.Comment("Enable Amulet of Vitality and its equipped effect.")
    @Config.DefaultBoolean(true)
    public static boolean enableAmuletOfVitality = true;

    @Config.Comment("Numeric potion ID reserved for the Frostbite effect.")
    @Config.DefaultInt(180)
    @Config.RangeInt(min = 24, max = 65535)
    @Config.RequiresMcRestart
    public static int frostPotionId = 180;

    @Config.Comment("Numeric potion ID reserved for the Mind Trick effect.")
    @Config.DefaultInt(181)
    @Config.RangeInt(min = 24, max = 65535)
    @Config.RequiresMcRestart
    public static int mindTrickPotionId = 181;

    @Config.Comment("Numeric potion ID reserved for the Fear effect.")
    @Config.DefaultInt(182)
    @Config.RangeInt(min = 24, max = 65535)
    @Config.RequiresMcRestart
    public static int fearPotionId = 182;

    @Config.Comment("Numeric potion ID reserved for the Sixth Sense effect.")
    @Config.DefaultInt(183)
    @Config.RangeInt(min = 24, max = 65535)
    @Config.RequiresMcRestart
    public static int sixthSensePotionId = 183;

    @Config.Comment("Numeric potion ID reserved for the Oakflesh effect.")
    @Config.DefaultInt(184)
    @Config.RangeInt(min = 24, max = 65535)
    @Config.RequiresMcRestart
    public static int oakfleshPotionId = 184;

    @Config.Comment("Numeric potion ID reserved for the Fireskin effect.")
    @Config.DefaultInt(185)
    @Config.RangeInt(min = 24, max = 65535)
    @Config.RequiresMcRestart
    public static int fireskinPotionId = 185;

    @Config.Comment("Numeric potion ID reserved for the Ice Shroud effect.")
    @Config.DefaultInt(186)
    @Config.RangeInt(min = 24, max = 65535)
    @Config.RequiresMcRestart
    public static int iceShroudPotionId = 186;

    @Config.Comment("Numeric potion ID reserved for the Static Aura effect.")
    @Config.DefaultInt(187)
    @Config.RangeInt(min = 24, max = 65535)
    @Config.RequiresMcRestart
    public static int staticAuraPotionId = 187;

    @Config.Comment("Numeric potion ID reserved for the Mind Control effect.")
    @Config.DefaultInt(188)
    @Config.RangeInt(min = 24, max = 65535)
    @Config.RequiresMcRestart
    public static int mindControlPotionId = 188;

    @Config.Comment("Numeric potion ID reserved for the Decay effect.")
    @Config.DefaultInt(189)
    @Config.RangeInt(min = 24, max = 65535)
    @Config.RequiresMcRestart
    public static int decayPotionId = 189;

    @Config.Comment("Numeric potion ID reserved for the Curse of Soulbinding effect.")
    @Config.DefaultInt(190)
    @Config.RangeInt(min = 24, max = 65535)
    @Config.RequiresMcRestart
    public static int soulbindingPotionId = 190;

    @Config.Comment("Numeric potion ID reserved for Ironflesh.")
    @Config.DefaultInt(191)
    @Config.RangeInt(min = 24, max = 65535)
    @Config.RequiresMcRestart
    public static int ironfleshPotionId = 191;

    @Config.Comment("Numeric potion ID reserved for Transience.")
    @Config.DefaultInt(192)
    @Config.RangeInt(min = 24, max = 65535)
    @Config.RequiresMcRestart
    public static int transiencePotionId = 192;

    @Config.Comment("Numeric potion ID reserved for Arcane Jammer.")
    @Config.DefaultInt(193)
    @Config.RangeInt(min = 24, max = 65535)
    @Config.RequiresMcRestart
    public static int arcaneJammerPotionId = 193;

    @Config.Comment("Numeric potion ID reserved for Diamondflesh.")
    @Config.DefaultInt(194)
    @Config.RangeInt(min = 24, max = 65535)
    @Config.RequiresMcRestart
    public static int diamondfleshPotionId = 194;

    @Config.Comment("Numeric potion ID reserved for Font of Mana.")
    @Config.DefaultInt(195)
    @Config.RangeInt(min = 24, max = 65535)
    @Config.RequiresMcRestart
    public static int fontOfManaPotionId = 195;

    @Config.Comment("Extra Divination ores, as mod:block or mod:block:metadata. Vanilla ores and OreDictionary ore entries are detected automatically.")
    @Config.DefaultStringList({})
    public static String[] divinationOreWhitelist = {};

    @Config.Comment("Numeric potion ID reserved for Muffle.")
    @Config.DefaultInt(196)
    @Config.RangeInt(min = 24, max = 65535)
    @Config.RequiresMcRestart
    public static int mufflePotionId = 196;

    @Config.Comment("Numeric potion ID reserved for Ward.")
    @Config.DefaultInt(197)
    @Config.RangeInt(min = 24, max = 65535)
    @Config.RequiresMcRestart
    public static int wardPotionId = 197;

    @Config.Comment("Numeric potion ID reserved for Empowerment.")
    @Config.DefaultInt(198)
    @Config.RangeInt(min = 24, max = 65535)
    @Config.RequiresMcRestart
    public static int empowermentPotionId = 198;

    @Config.Comment("Numeric potion ID reserved for Mark of Sacrifice.")
    @Config.DefaultInt(199)
    @Config.RangeInt(min = 24, max = 65535)
    @Config.RequiresMcRestart
    public static int markOfSacrificePotionId = 199;

    @Config.Comment("Numeric potion ID reserved for Frost Step.")
    @Config.DefaultInt(200)
    @Config.RangeInt(min = 24, max = 65535)
    @Config.RequiresMcRestart
    public static int frostStepPotionId = 200;

    @Config.Comment("Numeric potion ID reserved for Paralysis.")
    @Config.DefaultInt(201)
    @Config.RangeInt(min = 24, max = 65535)
    @Config.RequiresMcRestart
    public static int paralysisPotionId = 201;

    @Config.Comment("Numeric potion ID reserved for Shulker Bullet's Levitation status.")
    @Config.DefaultInt(202)
    @Config.RangeInt(min = 24, max = 65535)
    @Config.RequiresMcRestart
    public static int bulletLevitationPotionId = 202;

    @Config.Comment("Numeric potion ID reserved for Curse of Undeath.")
    @Config.DefaultInt(203)
    @Config.RangeInt(min = 24, max = 65535)
    @Config.RequiresMcRestart
    public static int undeathPotionId = 203;

    @Config.Comment("Numeric potion ID reserved for Curse of Enfeeblement.")
    @Config.DefaultInt(204)
    @Config.RangeInt(min = 24, max = 65535)
    @Config.RequiresMcRestart
    public static int enfeeblementPotionId = 204;

    @Config.Comment("Numeric potion ID reserved for Containment.")
    @Config.DefaultInt(205)
    @Config.RangeInt(min = 24, max = 65535)
    @Config.RequiresMcRestart
    public static int containmentPotionId = 205;

    @Config.Comment("Numeric potion ID reserved for Mirage.")
    @Config.DefaultInt(206)
    @Config.RangeInt(min = 24, max = 65535)
    @Config.RequiresMcRestart
    public static int miragePotionId = 206;

    @Config.Comment("Allow creative players to bypass Arcane Locks. Creative operators can always bypass them.")
    @Config.DefaultBoolean(true)
    public static boolean creativeBypassesArcaneLock = true;

    @Config.Comment("Armor points per Diamondflesh level. Includes three points adapted from 1.12 toughness, absent in 1.7's armor formula.")
    @Config.DefaultDouble(7)
    @Config.RangeDouble(min = 0, max = 20)
    public static double diamondfleshArmorBonus = 7;

    @Config.Comment("Maximum loaded summoned silverfish per owner when reproducing after kills. Initial casts are unchanged.")
    @Config.DefaultInt(128)
    @Config.RangeInt(min = 20, max = 1024)
    public static int silverfishSwarmPopulationLimit = 128;

    @Config.Comment("Armor points granted per level of Ironflesh.")
    @Config.DefaultDouble(4)
    @Config.RangeDouble(min = 0, max = 20)
    public static double ironfleshArmorBonus = 4;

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

    @Config.Comment("Mana-cost reduction per charged, worn wizard armour piece matching the spell element. Pieces add together; 0.1 gives 40% for a full set. Equipment is checked when a cast starts.")
    @Config.DefaultDouble(0.1)
    @Config.RangeDouble(min = 0, max = 0.25)
    public static double wizardArmourCostReduction = 0.1;

    @Config.Comment("Mana-cost reduction per charged, worn Sage armour piece matching the spell element. Pieces add together; 0.2 gives 80% for a full set.")
    @Config.DefaultDouble(0.2)
    @Config.RangeDouble(min = 0, max = 0.25)
    public static double sageArmourCostReduction = 0.2;

    @Config.Comment("Mana-cost reduction for non-matching spells with a full charged Sage set of one element. A neutral Sage set discounts all spells. Checked when a cast starts.")
    @Config.DefaultDouble(0.2)
    @Config.RangeDouble(min = 0, max = 1)
    public static double sageArmourSetCostReduction = 0.2;

    @Config.Comment("Mana-cost reduction per charged, worn Battlemage piece matching the spell element. Pieces add together; 0.05 gives 20% for a full set.")
    @Config.DefaultDouble(0.05)
    @Config.RangeDouble(min = 0, max = 0.25)
    public static double battlemageArmourCostReduction = 0.05;

    @Config.Comment("Cooldown reduction per charged, worn Battlemage piece, for every spell element. Pieces add together and compose with wand upgrades when a cast starts.")
    @Config.DefaultDouble(0.05)
    @Config.RangeDouble(min = 0, max = 0.25)
    public static double battlemageArmourCooldownReduction = 0.05;

    @Config.Comment("A full charged Battlemage set of one element refreshes Ward I every second. Its existing Ward expires naturally when the set is removed or depleted.")
    @Config.DefaultBoolean(true)
    public static boolean battlemageArmourWard = true;

    @Config.Comment("Mana-cost reduction per charged, worn Warlock piece matching the spell element. Pieces add together; 0.1 gives 40% for a full set.")
    @Config.DefaultDouble(0.1)
    @Config.RangeDouble(min = 0, max = 0.25)
    public static double warlockArmourCostReduction = 0.1;

    @Config.Comment("Cooldown reduction per charged, worn Warlock piece, for every spell element. Pieces add together and compose with wand upgrades when a cast starts.")
    @Config.DefaultDouble(0.1)
    @Config.RangeDouble(min = 0, max = 0.25)
    public static double warlockArmourCooldownReduction = 0.1;

    @Config.Comment("Movement-speed bonus for a full charged Warlock set of one element, including neutral. 0.2 means +20%; 0 disables it. Removed when the set is broken or depleted.")
    @Config.DefaultDouble(0.2)
    @Config.RangeDouble(min = 0, max = 1)
    public static double warlockArmourSetSpeedBoost = 0.2;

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

    @Config.Comment("Mana restored by each Mana Crystal Shard consumed in an Arcane Workbench.")
    @Config.DefaultInt(10)
    @Config.RangeInt(min = 1, max = 1_000_000)
    public static int manaPerCrystalShard = 10;

    @Config.Comment("Mana in one raw crystal or crystal ore, also used by the Arcane Workbench.")
    @Config.DefaultInt(100)
    @Config.RangeInt(min = 1, max = 1_000_000)
    public static int manaPerMagicCrystal = 100;

    @Config.Comment("Mana restored by each Grand Mana Crystal consumed in an Arcane Workbench.")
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

    @Config.Comment("Dimension IDs in which the crow that brings the Arcane Journal never appears.")
    @Config.DefaultIntList({})
    public static int[] crowDimensionBlacklist = {};

    private GameplayConfig() {}
}
