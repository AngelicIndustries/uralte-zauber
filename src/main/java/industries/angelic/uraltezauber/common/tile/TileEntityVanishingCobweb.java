package industries.angelic.uraltezauber.common.tile;

import industries.angelic.uraltezauber.common.block.ModBlocks;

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
