package org.fentanylsolutions.uraltezauber.common.tile;

import org.fentanylsolutions.uraltezauber.common.block.ModBlocks;

/** Expiring Cobwebs block which uses the official break-particle disappearance. */
public final class TileEntityVanishingCobweb extends TileEntityExpiringSpellBlock {

    @Override
    protected void removeExpiredBlock() {
        if (worldObj.getBlock(xCoord, yCoord, zCoord) == ModBlocks.VANISHING_COBWEB) {
            worldObj.func_147480_a(xCoord, yCoord, zCoord, false);
        } else {
            super.removeExpiredBlock();
        }
    }
}
