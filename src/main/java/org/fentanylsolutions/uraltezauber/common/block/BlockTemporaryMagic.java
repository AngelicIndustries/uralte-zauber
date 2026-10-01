package org.fentanylsolutions.uraltezauber.common.block;

import java.util.Random;

import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.common.tile.TileEntityExpiringSpellBlock;

/** Solid, drop-free conjured blocks with save-safe absolute expiry. */
public final class BlockTemporaryMagic extends BlockContainer {

    BlockTemporaryMagic(boolean spectral) {
        super(spectral ? Material.glass : Material.ice);
        setBlockName("uraltezauber." + (spectral ? "spectral_block" : "dry_frosted_ice"));
        setBlockTextureName(spectral ? "uraltezauber:spectral_block" : "minecraft:ice");
        setHardness(spectral ? -1 : 0.5F);
        setResistance(spectral ? 6000000 : 0.5F);
        setLightOpacity(0);
        if (spectral) setLightLevel(0.5F);
        else slipperiness = 0.98F;
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileEntityExpiringSpellBlock();
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public int getRenderBlockPass() {
        return 1;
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
