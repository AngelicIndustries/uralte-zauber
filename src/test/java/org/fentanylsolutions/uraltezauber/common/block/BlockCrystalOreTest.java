package org.fentanylsolutions.uraltezauber.common.block;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.Random;

import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.junit.Test;

public class BlockCrystalOreTest {

    @Test
    public void dropsNeutralCrystalsWithOfficialBaseRange() {
        BlockCrystalOre ore = new BlockCrystalOre();
        Random random = new Random(0x4352595354414cL);

        assertSame(ModItems.MAGIC_CRYSTAL, ore.getItemDropped(0, random, 0));
        for (int sample = 0; sample < 100; sample++) {
            int quantity = ore.quantityDroppedWithBonus(0, random);
            assertTrue(quantity >= 1);
            assertTrue(quantity <= 3);
        }
    }

    @Test
    public void fortuneUsesTheOfficialVanillaOreMultiplier() {
        BlockCrystalOre ore = new BlockCrystalOre();
        Random random = new Random(0x464f5254554e45L);

        for (int fortune = 1; fortune <= 5; fortune++) {
            for (int sample = 0; sample < 100; sample++) {
                int quantity = ore.quantityDroppedWithBonus(fortune, random);
                assertTrue(quantity >= 1);
                assertTrue(quantity <= 3 * (fortune + 1));
            }
        }
    }

    @Test
    public void requiresAnIronLevelPickaxe() {
        BlockCrystalOre ore = new BlockCrystalOre();

        assertEquals("pickaxe", ore.getHarvestTool(0));
        assertEquals(2, ore.getHarvestLevel(0));
    }
}
