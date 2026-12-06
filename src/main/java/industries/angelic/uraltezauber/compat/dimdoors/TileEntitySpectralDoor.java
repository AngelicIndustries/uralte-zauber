package industries.angelic.uraltezauber.compat.dimdoors;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.DimensionManager;

import org.dimdev.dimdoors.api.DimDoorsLinks;
import org.dimdev.dimdoors.tileentities.TileEntityDimDoor;
import org.dimdev.dimdoors.util.Point4D;

import industries.angelic.uraltezauber.common.magic.SustainedCasts;

/**
 * A spectral door's portal. Its upper half keeps the door's time, against world time so that it also runs out while
 * unloaded, and then removes the door: its own link is closed, while a borrowed rift's link gets its rift back.
 */
public final class TileEntitySpectralDoor extends TileEntityDimDoor {

    private long expiresAt = -1;
    /** The caster of the sustained cast that holds this door open, or {@code null} for one that keeps its time. */
    private java.util.UUID sustainedBy;
    private boolean borrowed;
    private boolean paired;
    private int partnerDimension;
    private int partnerX;
    private int partnerY;
    private int partnerZ;

    /** The spectral door whose upper half stands at a point, if it is loaded. */
    static TileEntitySpectralDoor at(Point4D point) {
        World world = point == null ? null : DimensionManager.getWorld(point.getDimension());
        return world != null
            && world.getTileEntity(point.getX(), point.getY(), point.getZ()) instanceof TileEntitySpectralDoor door
                ? door
                : null;
    }

    /** Starts the door's time; {@code borrowed} if it stands on a rift, whose link it uses. */
    void initialize(long expiresAt, boolean borrowed) {
        // Opened by a sustained cast, it stays open while its caster pays for it
        net.minecraft.entity.player.EntityPlayerMP raiser = SustainedCasts.raisingPlayer();
        if (raiser != null && SustainedCasts.claimAny(new SustainedPart())) {
            sustainedBy = raiser.getUniqueID();
            expiresAt = Long.MAX_VALUE / 4;
        }
        this.expiresAt = expiresAt;
        this.borrowed = borrowed;
        // The door itself is the far end's pair; Dimensional Doors must never build another one
        hasGennedPair = true;
        markDirty();
    }

    /** Makes this, the far end of a safe exit, last exactly as long as the door it leads back to. */
    void pairWith(TileEntitySpectralDoor near) {
        initialize(near == null ? worldObj.getTotalWorldTime() : near.expiresAt, false);
        if (near == null) return;
        setPartner(near.worldObj.provider.dimensionId, near.xCoord, near.yCoord, near.zCoord);
        near.setPartner(worldObj.provider.dimensionId, xCoord, yCoord, zCoord);
    }

    boolean isBorrowed() {
        return borrowed;
    }

    long remainingTicks() {
        return expiresAt - worldObj.getTotalWorldTime();
    }

    long expiresAt() {
        return expiresAt;
    }

    /** Ends this door and the far end of its safe exit now. */
    void dispel() {
        TileEntitySpectralDoor partner = paired ? at(new Point4D(partnerX, partnerY, partnerZ, partnerDimension))
            : null;
        vanish();
        if (partner != null) partner.vanish();
    }

    private void setPartner(int dimension, int x, int y, int z) {
        paired = true;
        partnerDimension = dimension;
        partnerX = x;
        partnerY = y;
        partnerZ = z;
        markDirty();
    }

    @Override
    public boolean canUpdate() {
        return true;
    }

    @Override
    public void updateEntity() {
        if (worldObj.isRemote || (getBlockMetadata() & 8) == 0) return;
        // Left by a sustained cast its caster no longer pays for, as after a restart
        if (sustainedBy != null && worldObj.getTotalWorldTime() % SustainedCasts.INTERVAL == 0
            && !SustainedCasts.holds(sustainedBy, this)) {
            dispel();
            return;
        }
        // A door nobody conjured, such as one set by a command, has no time at all
        if (expiresAt < 0 || worldObj.getTotalWorldTime() >= expiresAt) vanish();
    }

    /** This door, as a part of the sustained cast that opened it: it stays open wherever its caster goes. */
    private final class SustainedPart implements SustainedCasts.Part {

        @Override
        public boolean stands() {
            return !isInvalid() && worldObj.getTileEntity(xCoord, yCoord, zCoord) == TileEntitySpectralDoor.this;
        }

        @Override
        public void release() {
            if (stands()) dispel();
        }

        @Override
        public Object subject() {
            return TileEntitySpectralDoor.this;
        }

        @Override
        public boolean placed() {
            return true;
        }

        @Override
        public Object shown() {
            return TileEntitySpectralDoor.this;
        }
    }

    private void vanish() {
        World world = worldObj;
        int x = xCoord, y = yCoord, z = zCoord;
        if (world.getTileEntity(x, y, z) != this) return;
        // The far end's link goes too, even if its chunk isn't loaded to remove its door yet
        if (paired) DimDoorsLinks.close(partnerDimension, partnerX, partnerY, partnerZ);
        if (borrowed) DimDoorsLinks.restoreRift(world, x, y, z);
        else {
            DimDoorsLinks.close(world, x, y, z);
            world.setBlockToAir(x, y, z);
        }
        if (world.getBlock(x, y - 1, z) instanceof SpectralDoor) world.setBlockToAir(x, y - 1, z);
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        expiresAt = nbt.hasKey("uzExpiresAt") ? nbt.getLong("uzExpiresAt") : -1;
        borrowed = nbt.getBoolean("uzBorrowed");
        sustainedBy = nbt.hasKey("uzSustainedBy", 8) ? java.util.UUID.fromString(nbt.getString("uzSustainedBy")) : null;
        paired = nbt.hasKey("uzPartner");
        if (paired) {
            int[] partner = nbt.getIntArray("uzPartner");
            partnerDimension = partner[0];
            partnerX = partner[1];
            partnerY = partner[2];
            partnerZ = partner[3];
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        nbt.setLong("uzExpiresAt", expiresAt);
        nbt.setBoolean("uzBorrowed", borrowed);
        if (sustainedBy != null) nbt.setString("uzSustainedBy", sustainedBy.toString());
        if (paired) nbt.setIntArray("uzPartner", new int[] { partnerDimension, partnerX, partnerY, partnerZ });
    }
}
