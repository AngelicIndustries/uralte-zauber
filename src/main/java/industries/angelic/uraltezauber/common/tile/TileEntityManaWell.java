package industries.angelic.uraltezauber.common.tile;

import net.minecraft.init.Blocks;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.common.magic.MagicEnvironment;
import industries.angelic.uraltezauber.config.MagicConfig;

/** All visitors draw from the same pool. Only the land supplies it. */
public final class TileEntityManaWell extends TileEntityManaSource {

    public TileEntityManaWell() {
        super(MagicConfig.manaWellCapacity);
    }

    @Override
    public int stage() {
        return (int) Math.ceil(fraction() * 64);
    }

    @Override
    protected void depleted() {
        // The core stays in place and recovers.
    }

    @Override
    public void updateEntity() {
        if (worldObj.isRemote || remaining >= capacity || worldObj.getTotalWorldTime() % 20 != 0) return;
        double recovery = recoveryPerSecond();
        if (recovery > 0) change(remaining + recovery);
    }

    public double recoveryPerSecond() {
        double pressure = 0;
        for (double weight : MagicEnvironment.weights(worldObj, xCoord, yCoord, zCoord)) pressure += weight;
        return pressure * MagicConfig.pressurePerWeight * (hasFoundation(worldObj, xCoord, yCoord, zCoord) ? 2 : 1);
    }

    /** A chiseled corner at each point of a three by three stone brick foundation. */
    public static boolean hasFoundation(World world, int x, int y, int z) {
        if (!world.checkChunksExist(x - 1, y - 1, z - 1, x + 1, y - 1, z + 1)) return false;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            if (world.getBlock(x + dx, y - 1, z + dz) != Blocks.stonebrick) return false;
            if (dx != 0 && dz != 0 && world.getBlockMetadata(x + dx, y - 1, z + dz) != 3) return false;
        }
        return true;
    }
}
