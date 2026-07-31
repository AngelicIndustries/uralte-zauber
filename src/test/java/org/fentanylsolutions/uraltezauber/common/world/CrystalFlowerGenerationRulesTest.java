package org.fentanylsolutions.uraltezauber.common.world;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.biome.BiomeGenBase;

import org.fentanylsolutions.uraltezauber.common.world.CrystalFlowerGenerationRules.ParsedRules;
import org.fentanylsolutions.uraltezauber.common.world.CrystalFlowerGenerationRules.Settings;
import org.fentanylsolutions.uraltezauber.config.WorldgenConfig;
import org.junit.Test;

public class CrystalFlowerGenerationRulesTest {

    private static final Settings DEFAULTS = Settings.normalized(2, 20, 0, 256);

    @Test
    public void supportsWildcardDictionaryNameAndIdSelectorsBySpecificity() {
        ParsedRules rules = CrystalFlowerGenerationRules.parse(
            new String[] { "dim=0;biome=*;patches=3", "dim=0;biome=type:FOREST;patches=4",
                "dim=0;biome=name:Forest;patches=5", "dim=0;biome=id:4;patches=6" },
            message -> {});

        assertEquals(6, rules.resolve(0, BiomeGenBase.forest, DEFAULTS).patches);
        assertEquals(4, rules.resolve(0, BiomeGenBase.forestHills, DEFAULTS).patches);
        assertEquals(3, rules.resolve(0, BiomeGenBase.plains, DEFAULTS).patches);
    }

    @Test
    public void missingValuesInheritGlobalDefaults() {
        ParsedRules rules = CrystalFlowerGenerationRules
            .parse(new String[] { "dim=0;biome=Plains;minY=48;maxY=129" }, message -> {});

        Settings settings = rules.resolve(0, BiomeGenBase.plains, DEFAULTS);
        assertEquals(2, settings.patches);
        assertEquals(20, settings.attempts);
        assertEquals(48, settings.minimumY);
        assertEquals(129, settings.maximumY);
    }

    @Test
    public void laterRulesWinTiesWithoutCombiningPartialOverrides() {
        ParsedRules rules = CrystalFlowerGenerationRules.parse(
            new String[] { "dim=0;biome=type:FOREST;patches=8;attempts=40", "dim=0;biome=type:FOREST;minY=32" },
            message -> {});

        Settings settings = rules.resolve(0, BiomeGenBase.forest, DEFAULTS);
        assertEquals(2, settings.patches);
        assertEquals(20, settings.attempts);
        assertEquals(32, settings.minimumY);
        assertEquals(256, settings.maximumY);
    }

    @Test
    public void malformedRulesAreReportedAndSkipped() {
        List<String> warnings = new ArrayList<>();
        ParsedRules rules = CrystalFlowerGenerationRules.parse(
            new String[] { "dim=0;biome=type:NOT_A_REAL_TYPE;patches=12", "dim=0;biome=Plains;maxY=0",
                "dim=0;biome=Plains;attempts=7" },
            warnings::add);

        assertEquals(2, warnings.size());
        assertEquals(7, rules.resolve(0, BiomeGenBase.plains, DEFAULTS).attempts);
    }

    @Test
    public void dimensionWhitelistIsIndependentOfBiomeRules() {
        int[] originalDimensions = WorldgenConfig.crystalFlowerDimensions;
        try {
            WorldgenConfig.crystalFlowerDimensions = new int[] { 0, 7 };
            assertTrue(CrystalFlowerGenerationRules.isDimensionEnabled(0));
            assertTrue(CrystalFlowerGenerationRules.isDimensionEnabled(7));
            assertFalse(CrystalFlowerGenerationRules.isDimensionEnabled(-1));

            WorldgenConfig.crystalFlowerDimensions = null;
            assertFalse(CrystalFlowerGenerationRules.isDimensionEnabled(0));
        } finally {
            WorldgenConfig.crystalFlowerDimensions = originalDimensions;
        }
    }

    @Test
    public void zeroDensityDisablesNaturalAndBonemealFlowers() {
        int[] originalDimensions = WorldgenConfig.crystalFlowerDimensions;
        String[] originalOverrides = WorldgenConfig.crystalFlowerBiomeOverrides;
        try {
            WorldgenConfig.crystalFlowerDimensions = new int[] { 0 };
            WorldgenConfig.crystalFlowerBiomeOverrides = new String[] { "dim=0;biome=Plains;patches=0",
                "dim=0;biome=Forest;attempts=0" };

            assertFalse(CrystalFlowerGenerationRules.allowsFlowers(0, BiomeGenBase.plains));
            assertFalse(CrystalFlowerGenerationRules.allowsFlowers(0, BiomeGenBase.forest));
            assertTrue(CrystalFlowerGenerationRules.allowsFlowers(0, BiomeGenBase.desert));
            assertFalse(CrystalFlowerGenerationRules.allowsFlowers(-1, BiomeGenBase.desert));
        } finally {
            WorldgenConfig.crystalFlowerDimensions = originalDimensions;
            WorldgenConfig.crystalFlowerBiomeOverrides = originalOverrides;
        }
    }
}
