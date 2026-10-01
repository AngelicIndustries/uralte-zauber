package org.fentanylsolutions.uraltezauber.common.block;

import static org.junit.Assert.*;

import org.fentanylsolutions.uraltezauber.testutil.BlockSpellTestWorld;
import org.junit.Test;

public class BlockThornsTest {

    private BlockSpellTestWorld planted() {
        var world = new BlockSpellTestWorld();
        world.setBlock(0, 63, 0, BlockSpellTestWorld.STONE, 0, 2);
        world.setBlock(0, 64, 0, ModBlocks.THORNS, 0, 2);
        world.setBlock(0, 65, 0, ModBlocks.THORNS, 8, 3);
        return world;
    }

    @Test
    public void onlyLowerHalfOwnsATileAndNeitherHalfHasLootOrCollision() {
        var world = planted();
        assertNotNull(world.getTileEntity(0, 64, 0));
        assertNull(world.getTileEntity(0, 65, 0));
        assertNull(ModBlocks.THORNS.getCollisionBoundingBoxFromPool(world, 0, 64, 0));
        assertEquals(0, ModBlocks.THORNS.quantityDropped(world.rand));
        assertTrue(ModBlocks.THORNS.canBlockStay(world, 0, 64, 0));
        assertTrue(ModBlocks.THORNS.canBlockStay(world, 0, 65, 0));
    }

    @Test
    public void breakingEitherHalfOrTheSupportRemovesBothHalves() {
        for (int y = 63; y <= 65; y++) {
            var world = planted();
            world.setBlockToAir(0, y, 0);
            assertTrue("lower, broken y=" + y, world.isAirBlock(0, 64, 0));
            assertTrue("upper, broken y=" + y, world.isAirBlock(0, 65, 0));
            assertNull(world.getTileEntity(0, 64, 0));
        }
    }
}
