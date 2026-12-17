package industries.angelic.uraltezauber.config;

import com.gtnewhorizon.gtnhlib.config.Config;

import industries.angelic.uraltezauber.UralteZauber;

@Config(modid = UralteZauber.MODID, category = "worldgen", configSubDirectory = UralteZauber.MODID)
@Config.LangKeyPattern(pattern = "%mod.config.%cat.%field")
@Config.Sync
public final class WorldgenConfig {

    @Config.Comment("Try one wizard tower per square of this many Overworld chunks on a side. Zero disables towers.")
    @Config.DefaultInt(16)
    @Config.RangeInt(min = 0, max = 1024)
    public static int wizardTowerSpacing = 16;

    @Config.Comment("Percentage of villages that can roll a single neutral wizard tower in their building pool. Zero disables village towers.")
    @Config.DefaultInt(35)
    @Config.RangeInt(min = 0, max = 100)
    public static int villageTowerChance = 35;

    @Config.Comment("Attempt a mana well in one out of this many Overworld chunks. Zero disables generation.")
    @Config.DefaultInt(96)
    @Config.RangeInt(min = 0, max = 1000000)
    public static int manaWellChance = 96;

    @Config.Comment("Generate crystal ore in newly generated chunks.")
    @Config.DefaultBoolean(true)
    public static boolean generateCrystalOre = true;

    @Config.Comment("Dimension IDs in which crystal ore may generate.")
    @Config.DefaultIntList({ 0 })
    public static int[] crystalOreDimensions = { 0 };

    @Config.Comment("Crystal ore generation attempts per chunk.")
    @Config.DefaultInt(7)
    @Config.RangeInt(min = 0, max = 128)
    public static int crystalOreVeinsPerChunk = 7;

    @Config.Comment("Maximum number of crystal ore blocks in each generation attempt.")
    @Config.DefaultInt(5)
    @Config.RangeInt(min = 1, max = 64)
    public static int crystalOreVeinSize = 5;

    @Config.Comment("Lowest Y level at which crystal ore generation may start.")
    @Config.DefaultInt(5)
    @Config.RangeInt(min = 0, max = 255)
    public static int crystalOreMinimumY = 5;

    @Config.Comment("Exclusive upper Y bound for crystal ore generation. The official default generates through Y 29.")
    @Config.DefaultInt(30)
    @Config.RangeInt(min = 1, max = 256)
    public static int crystalOreMaximumY = 30;

    @Config.Comment("Generate crystal flowers in newly generated chunks.")
    @Config.DefaultBoolean(true)
    public static boolean generateCrystalFlowers = true;

    @Config.Comment("Dimension IDs in which crystal flowers may generate. Biome overrides never enable dimensions.")
    @Config.DefaultIntList({ 0 })
    public static int[] crystalFlowerDimensions = { 0 };

    @Config.Comment("Default number of crystal flower patch attempts per chunk.")
    @Config.DefaultInt(2)
    @Config.RangeInt(min = 0, max = 128)
    public static int crystalFlowerPatchesPerChunk = 2;

    @Config.Comment("Default number of placement attempts in each crystal flower patch.")
    @Config.DefaultInt(20)
    @Config.RangeInt(min = 0, max = 256)
    public static int crystalFlowerAttemptsPerPatch = 20;

    @Config.Comment("Default lowest Y level at which crystal flower generation may start.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 255)
    public static int crystalFlowerMinimumY = 0;

    @Config.Comment("Default exclusive upper Y bound for crystal flower generation.")
    @Config.DefaultInt(256)
    @Config.RangeInt(min = 1, max = 256)
    public static int crystalFlowerMaximumY = 256;

    @Config.Comment({ "Optional per-biome crystal flower generation overrides.",
        "Syntax: dim=0;biome=type:FOREST;patches=4;attempts=24;minY=48;maxY=128",
        "Biome selectors: id:4, name:Forest, type:FOREST, a bare biome ID/name, or *.",
        "patches, attempts, minY, and maxY are optional and inherit the defaults above.",
        "More specific selectors win (*, then type, then name, then ID); later entries win ties." })
    @Config.DefaultStringList({})
    public static String[] crystalFlowerBiomeOverrides = {};

    @Config.Comment("Allow bonemeal used on grass to occasionally grow a crystal flower nearby.")
    @Config.DefaultBoolean(true)
    public static boolean bonemealGrowsCrystalFlowers = true;

    @Config.Comment("Dungeon spellbooks. Relative chest loot weight. Set to zero to disable.")
    @Config.DefaultInt(4)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int dungeonBookWeight = 4;

    @Config.Comment("Mineshaft spellbooks. Relative chest loot weight. Set to zero to disable.")
    @Config.DefaultInt(1)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int mineshaftBookWeight = 1;

    @Config.Comment("Mineshaft ruined spellbooks. Relative chest loot weight. Set to zero to disable.")
    @Config.DefaultInt(4)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int mineshaftRuinedBookWeight = 4;

    @Config.Comment("Desert and jungle temple spellbooks. Relative chest loot weight. Set to zero to disable.")
    @Config.DefaultInt(4)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int templeBookWeight = 4;

    @Config.Comment("Stronghold corridor and crossing spellbooks. Relative chest loot weight. Set to zero to disable.")
    @Config.DefaultInt(4)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int strongholdBookWeight = 4;

    @Config.Comment("Stronghold library spellbooks. Relative chest loot weight. Set to zero to disable.")
    @Config.DefaultInt(10)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int libraryBookWeight = 10;

    @Config.Comment("One in this many Roguelike Dungeons can host a wizard trial on floor three or deeper. Zero disables new trials.")
    @Config.DefaultInt(3)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int wizardTrialRarity = 3;

    private WorldgenConfig() {}
}
