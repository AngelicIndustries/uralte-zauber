package org.fentanylsolutions.uraltezauber.common.world;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.fentanylsolutions.uraltezauber.config.WorldgenConfig;
import org.junit.Test;

public class CrystalOreWorldGeneratorTest {

    @Test
    public void dimensionWhitelistIsExactAndNullSafe() {
        int[] oldDimensions = WorldgenConfig.crystalOreDimensions;
        try {
            WorldgenConfig.crystalOreDimensions = new int[] { -1, 0, 7 };
            assertTrue(CrystalOreWorldGenerator.isDimensionEnabled(-1));
            assertTrue(CrystalOreWorldGenerator.isDimensionEnabled(0));
            assertTrue(CrystalOreWorldGenerator.isDimensionEnabled(7));
            assertFalse(CrystalOreWorldGenerator.isDimensionEnabled(1));

            WorldgenConfig.crystalOreDimensions = null;
            assertFalse(CrystalOreWorldGenerator.isDimensionEnabled(0));
        } finally {
            WorldgenConfig.crystalOreDimensions = oldDimensions;
        }
    }

    @Test
    public void crossedHeightBoundsAlwaysLeaveOneValidLevel() {
        int oldMinimum = WorldgenConfig.crystalOreMinimumY;
        int oldMaximum = WorldgenConfig.crystalOreMaximumY;
        try {
            WorldgenConfig.crystalOreMinimumY = 200;
            WorldgenConfig.crystalOreMaximumY = 10;
            assertEquals(200, CrystalOreWorldGenerator.normalizedMinimumY());
            assertEquals(201, CrystalOreWorldGenerator.normalizedMaximumY());

            WorldgenConfig.crystalOreMinimumY = 999;
            WorldgenConfig.crystalOreMaximumY = -1;
            assertEquals(255, CrystalOreWorldGenerator.normalizedMinimumY());
            assertEquals(256, CrystalOreWorldGenerator.normalizedMaximumY());
        } finally {
            WorldgenConfig.crystalOreMinimumY = oldMinimum;
            WorldgenConfig.crystalOreMaximumY = oldMaximum;
        }
    }
}
