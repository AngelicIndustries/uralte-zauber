package org.fentanylsolutions.uraltezauber.config;

import org.fentanylsolutions.uraltezauber.UralteZauber;

import com.gtnewhorizon.gtnhlib.config.Config;

@Config(modid = UralteZauber.MODID, category = "worldgen", configSubDirectory = UralteZauber.MODID)
@Config.LangKeyPattern(pattern = "%mod.config.%cat.%field")
@Config.Sync
public final class WorldgenConfig {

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

    private WorldgenConfig() {}
}
