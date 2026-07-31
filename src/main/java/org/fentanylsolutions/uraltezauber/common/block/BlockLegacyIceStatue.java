package org.fentanylsolutions.uraltezauber.common.block;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.common.tile.TileEntityIceStatue;

/** Hidden migration placeholder for worlds created by the pre-release block-statue implementation. */
final class BlockLegacyIceStatue extends BlockContainer {

    BlockLegacyIceStatue() {
        super(Material.ice);
        setBlockName("uraltezauber.ice_statue");
        setHardness(0.5F);
        setStepSound(Block.soundTypeGlass);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileEntityIceStatue();
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block oldBlock, int oldMetadata) {
        TileEntity tile = world.getTileEntity(x, y, z);
        if (!world.isRemote && tile instanceof TileEntityIceStatue statue) {
            statue.migrateImmediately();
        }
        super.breakBlock(world, x, y, z, oldBlock, oldMetadata);
    }

    @Override
    public Item getItemDropped(int metadata, Random random, int fortune) {
        return null;
    }

    @Override
    public int quantityDropped(Random random) {
        return 0;
    }
}
