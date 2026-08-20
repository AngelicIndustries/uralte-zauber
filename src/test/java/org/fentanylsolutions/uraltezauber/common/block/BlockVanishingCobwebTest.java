package org.fentanylsolutions.uraltezauber.common.block;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.Random;

import org.fentanylsolutions.uraltezauber.common.tile.TileEntityVanishingCobweb;
import org.junit.Test;

public class BlockVanishingCobwebTest {

    @Test
    public void usesVanillaCobwebGeometryWithoutDrops() {
        BlockVanishingCobweb block = new BlockVanishingCobweb();

        assertEquals(1, block.getRenderType());
        assertFalse(block.isOpaqueCube());
        assertFalse(block.renderAsNormalBlock());
        assertNull(block.getCollisionBoundingBoxFromPool(null, 0, 0, 0));
        assertNull(block.getItemDropped(0, new Random(0), 0));
        assertEquals(0, block.quantityDropped(new Random(0)));
        assertTrue(block.createNewTileEntity(null, 0) instanceof TileEntityVanishingCobweb);
    }
}
