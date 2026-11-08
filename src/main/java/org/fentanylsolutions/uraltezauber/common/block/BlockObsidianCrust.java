package org.fentanylsolutions.uraltezauber.common.block;

import java.util.Random;

import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.common.tile.TileEntityObsidianCrust;

/**
 * Lava that Frost Step hardened under a Nether Ice Core's wearer. It melts back into lava when its time is up or it is
 * broken, and drops nothing.
 */
public final class BlockObsidianCrust extends BlockContainer {

    BlockObsidianCrust() {
        super(Material.rock);
        setBlockName("uraltezauber.obsidian_crust");
        setBlockTextureName("minecraft:obsidian");
        setHardness(2F);
        setResistance(10F);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileEntityObsidianCrust();
    }

    @Override
    public void harvestBlock(World world, EntityPlayer player, int x, int y, int z, int metadata) {
        if (!world.isRemote && world.isAirBlock(x, y, z)) world.setBlock(x, y, z, Blocks.lava, 0, 3);
    }

    @Override
    public Item getItemDropped(int metadata, Random random, int fortune) {
        return null;
    }

    @Override
    public int quantityDropped(Random random) {
        return 0;
    }

    @Override
    protected boolean canSilkHarvest() {
        return false;
    }

    @Override
    public int getMobilityFlag() {
        return 2;
    }
}
