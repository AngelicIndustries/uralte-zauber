package org.fentanylsolutions.uraltezauber.common.block;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import net.minecraft.block.material.Material;

import org.junit.Test;

public class BlockCrystalFlowerTest {

    @Test
    public void usesTheOfficialFlowerShapeLightAndCrossedPlantRender() {
        BlockCrystalFlower flower = new BlockCrystalFlower();

        assertEquals(Material.plants, flower.getMaterial());
        assertEquals(7, flower.getLightValue());
        assertEquals(1, flower.getRenderType());
        assertFalse(flower.isOpaqueCube());
        assertFalse(flower.renderAsNormalBlock());
        assertEquals(0.3, flower.getBlockBoundsMinX(), 0.0001);
        assertEquals(0.0, flower.getBlockBoundsMinY(), 0.0001);
        assertEquals(0.3, flower.getBlockBoundsMinZ(), 0.0001);
        assertEquals(0.7, flower.getBlockBoundsMaxX(), 0.0001);
        assertEquals(0.6, flower.getBlockBoundsMaxY(), 0.0001);
        assertEquals(0.7, flower.getBlockBoundsMaxZ(), 0.0001);
    }

    @Test
    public void pottedVariantUsesTheVanillaPotRendererAndOfficialLightLevel() {
        BlockCrystalFlowerPot pot = new BlockCrystalFlowerPot();

        assertEquals(Material.circuits, pot.getMaterial());
        assertEquals(6, pot.getLightValue());
        assertEquals(33, pot.getRenderType());
        assertFalse(pot.isOpaqueCube());
        assertFalse(pot.renderAsNormalBlock());
        assertEquals(0.3125, pot.getBlockBoundsMinX(), 0.0001);
        assertEquals(0.0, pot.getBlockBoundsMinY(), 0.0001);
        assertEquals(0.3125, pot.getBlockBoundsMinZ(), 0.0001);
        assertEquals(0.6875, pot.getBlockBoundsMaxX(), 0.0001);
        assertEquals(0.375, pot.getBlockBoundsMaxY(), 0.0001);
        assertEquals(0.6875, pot.getBlockBoundsMaxZ(), 0.0001);
    }
}
