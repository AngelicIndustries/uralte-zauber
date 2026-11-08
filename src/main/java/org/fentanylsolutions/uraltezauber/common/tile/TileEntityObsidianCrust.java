package org.fentanylsolutions.uraltezauber.common.tile;

import net.minecraft.init.Blocks;

import org.fentanylsolutions.uraltezauber.common.block.ModBlocks;

/** Keeps an obsidian crust's time; when it is up, the crust melts back into lava. */
public final class TileEntityObsidianCrust extends TileEntityExpiringSpellBlock {

    @Override
    protected void removeExpiredBlock() {
        if (worldObj.getBlock(xCoord, yCoord, zCoord) == ModBlocks.OBSIDIAN_CRUST)
            worldObj.setBlock(xCoord, yCoord, zCoord, Blocks.lava, 0, 3);
    }
}
