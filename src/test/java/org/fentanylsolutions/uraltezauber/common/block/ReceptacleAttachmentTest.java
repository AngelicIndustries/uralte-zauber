package org.fentanylsolutions.uraltezauber.common.block;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.uraltezauber.common.tile.TileEntityReceptacle;
import org.fentanylsolutions.uraltezauber.testutil.BlockSpellTestWorld;
import org.junit.Test;

public class ReceptacleAttachmentTest {

    @Test
    public void cupsAttachToAllFourAltarFacesWithoutGroundAndKeepTheirMountOnUpdates() {
        for (int side = 2; side <= 5; side++) {
            BlockSpellTestWorld world = new BlockSpellTestWorld();
            ForgeDirection face = ForgeDirection.getOrientation(side);
            int x = face.offsetX, z = face.offsetZ;
            world.setBlock(0, 64, 0, ModBlocks.IMBUEMENT_ALTAR, 0, 2);
            assertTrue(ModBlocks.RECEPTACLE.canPlaceBlockOnSide(world, x, 64, z, side));
            assertFalse(ModBlocks.RECEPTACLE.canPlaceBlockOnSide(world, x, 64, z, 1));
            int metadata = ModBlocks.RECEPTACLE.onBlockPlaced(world, x, 64, z, side, .5F, .5F, .5F, 0);
            assertEquals(side, metadata);
            world.setBlock(x, 64, z, ModBlocks.RECEPTACLE, metadata, 2);
            ModBlocks.RECEPTACLE.onNeighborBlockChange(world, x, 64, z, ModBlocks.IMBUEMENT_ALTAR);
            assertSame(ModBlocks.RECEPTACLE, world.getBlock(x, 64, z));
            TileEntityReceptacle cup = (TileEntityReceptacle) world.getTileEntity(x, 64, z);
            assertEquals(face, cup.attachmentFace());
            assertEquals(x + .5 - face.offsetX * .1875, cup.flameX(), 1e-9);
            assertEquals(64.625, cup.flameY(), 1e-9);
            assertEquals(z + .5 - face.offsetZ * .1875, cup.flameZ(), 1e-9);
            var box = ModBlocks.RECEPTACLE.getCollisionBoundingBoxFromPool(world, x, 64, z);
            assertTrue(cup.flameX() >= box.minX && cup.flameX() <= box.maxX);
            assertTrue(cup.flameZ() >= box.minZ && cup.flameZ() <= box.maxZ);
            world.setBlockToAir(0, 64, 0);
            assertTrue(world.isAirBlock(x, 64, z));
        }
    }

    @Test
    public void floorMountsStillWorkAndOrdinarySolidWallsAlsoSupportCups() {
        BlockSpellTestWorld world = new BlockSpellTestWorld();
        world.setBlock(0, 63, 0, BlockSpellTestWorld.STONE, 0, 2);
        assertTrue(ModBlocks.RECEPTACLE.canPlaceBlockOnSide(world, 0, 64, 0, 1));
        assertFalse(ModBlocks.RECEPTACLE.canPlaceBlockOnSide(world, 0, 64, 0, 0));
        assertEquals(0, ModBlocks.RECEPTACLE.onBlockPlaced(world, 0, 64, 0, 1, .5F, 1, .5F, 0));
        world.setBlock(0, 64, 0, ModBlocks.RECEPTACLE, 0, 2);
        ModBlocks.RECEPTACLE.onNeighborBlockChange(world, 0, 64, 0, BlockSpellTestWorld.STONE);
        assertSame(ModBlocks.RECEPTACLE, world.getBlock(0, 64, 0));
        world.setBlock(3, 64, 0, BlockSpellTestWorld.STONE, 0, 2);
        assertTrue(ModBlocks.RECEPTACLE.canPlaceBlockOnSide(world, 4, 64, 0, 5));
        world.setBlockToAir(0, 63, 0);
        assertTrue(world.isAirBlock(0, 64, 0));
    }
}
