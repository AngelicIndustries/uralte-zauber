package industries.angelic.uraltezauber.common.tile;

import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;

import industries.angelic.uraltezauber.common.block.ModBlocks;
import industries.angelic.uraltezauber.config.GameplayConfig;

/** Shared by everyone drawing from this block, including a crystal still in the rock. */
public final class TileEntityRawCrystal extends TileEntityManaSource {

    public TileEntityRawCrystal() {
        this(1);
    }

    public TileEntityRawCrystal(int crystals) {
        super((double) crystals * GameplayConfig.manaPerMagicCrystal);
    }

    @Override
    public boolean canUpdate() {
        return false;
    }

    /** Ten depletion stages, shown as cracks on stone and wilting on flowers. */
    @Override
    public int stage() {
        return remaining >= capacity ? -1 : Math.min(9, (int) ((capacity - remaining) * 10 / capacity));
    }

    @Override
    public void onDataPacket(NetworkManager manager, S35PacketUpdateTileEntity packet) {
        super.onDataPacket(manager, packet);
        // Flower geometry is part of the chunk mesh.
        if (getBlockType() == ModBlocks.CRYSTAL_FLOWER)
            worldObj.markBlockRangeForRenderUpdate(xCoord, yCoord, zCoord, xCoord, yCoord, zCoord);
    }

    @Override
    protected void depleted() {
        if (getBlockType() == ModBlocks.CRYSTAL_FLOWER) worldObj.setBlockToAir(xCoord, yCoord, zCoord);
        else worldObj.func_147480_a(xCoord, yCoord, zCoord, false);
    }
}
