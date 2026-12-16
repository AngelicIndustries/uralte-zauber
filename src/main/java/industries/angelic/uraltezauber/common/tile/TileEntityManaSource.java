package industries.angelic.uraltezauber.common.tile;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;

/** Server-owned supply shared by all mages drawing at this position. */
public abstract class TileEntityManaSource extends TileEntity {

    protected double capacity, remaining;

    protected TileEntityManaSource(double capacity) {
        remaining = this.capacity = capacity;
    }

    public double remaining() {
        return remaining;
    }

    public double capacity() {
        return capacity;
    }

    public double fraction() {
        return remaining / capacity;
    }

    /** Only send a block update when the visible level changes. */
    public abstract int stage();

    public double draw(double limit) {
        if (worldObj.isRemote || !(limit > 0) || remaining <= 0) return 0;
        double taken = Math.min(remaining, limit);
        change(remaining - taken);
        return taken;
    }

    protected void change(double value) {
        int previous = stage();
        remaining = value < 1e-9 ? 0 : Math.min(capacity, value);
        markDirty();
        if (remaining == 0) depleted();
        if (!isInvalid() && stage() != previous) worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    protected abstract void depleted();

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setDouble("capacity", capacity);
        tag.setDouble("remaining", remaining);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        double stored = tag.getDouble("capacity");
        if (Double.isFinite(stored) && stored > 0) capacity = stored;
        double amount = tag.getDouble("remaining");
        remaining = Double.isFinite(amount) ? Math.max(0, Math.min(capacity, amount)) : 0;
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound tag = new NBTTagCompound();
        writeToNBT(tag);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, tag);
    }

    @Override
    public void onDataPacket(NetworkManager manager, S35PacketUpdateTileEntity packet) {
        readFromNBT(packet.func_148857_g());
    }
}
