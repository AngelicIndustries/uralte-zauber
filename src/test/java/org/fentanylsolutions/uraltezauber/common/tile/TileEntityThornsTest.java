package org.fentanylsolutions.uraltezauber.common.tile;

import static org.junit.Assert.*;

import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.block.ModBlocks;
import org.fentanylsolutions.uraltezauber.testutil.BlockSpellTestWorld;
import org.junit.Test;

public class TileEntityThornsTest {

    static {
        TileEntity.addMapping(TileEntityThorns.class, "uraltezauber_test:thorns");
    }

    @Test
    public void growthAndAbsoluteExpiryUpdateTheEntirePlant() {
        var world = new BlockSpellTestWorld();
        world.time = 100;
        world.setBlock(0, 63, 0, BlockSpellTestWorld.STONE, 0, 2);
        world.setBlock(0, 64, 0, ModBlocks.THORNS, 0, 2);
        world.setBlock(0, 65, 0, ModBlocks.THORNS, 8, 3);
        var tile = (TileEntityThorns) world.getTileEntity(0, 64, 0);
        var id = UUID.randomUUID();
        tile.configure(OwnerIdentity.of(id), 600, 2);
        world.time = 106;
        tile.updateEntity();
        assertEquals(3, world.getBlockMetadata(0, 64, 0));
        assertEquals(11, world.getBlockMetadata(0, 65, 0));
        var tag = new NBTTagCompound();
        tile.writeToNBT(tag);
        var loaded = new TileEntityThorns();
        loaded.setWorldObj(world);
        loaded.readFromNBT(tag);
        assertEquals(594, loaded.getRemainingTicks(0), 0);
        assertEquals(id.getMostSignificantBits(), tag.getLong("ownerMost"));
        assertEquals(2, tag.getFloat("damage"), 0);
        world.time = 700;
        tile.updateEntity();
        assertTrue(world.isAirBlock(0, 64, 0));
        assertTrue(world.isAirBlock(0, 65, 0));
    }

    @Test
    public void animationStagesAreBounded() {
        assertEquals(0, TileEntityThorns.stage(-10));
        assertEquals(0, TileEntityThorns.stage(1));
        assertEquals(1, TileEntityThorns.stage(2));
        assertEquals(7, TileEntityThorns.stage(10000));
    }
}
