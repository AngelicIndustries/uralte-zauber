package industries.angelic.uraltezauber.common.tile;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;

import industries.angelic.uraltezauber.config.GameplayConfig;

/** Shared by everyone drawing from this block, including a crystal still in the rock. */
public final class TileEntityRawCrystal extends TileEntity {

    private double capacity, remaining;

    public TileEntityRawCrystal() {
        this(1);
    }

    public TileEntityRawCrystal(int crystals) {
        remaining = capacity = (double) crystals * GameplayConfig.manaPerMagicCrystal;
    }

    @Override
    public boolean canUpdate() {
        return false;
    }

    public double remaining() {
        return remaining;
    }

    /** Vanilla's ten crack textures. An untouched crystal has no overlay. */
    public int stage() {
        return remaining >= capacity ? -1 : Math.min(9, (int) ((capacity - remaining) * 10 / capacity));
    }

    public double draw(double limit) {
        double taken = Math.min(remaining, limit);
        if (taken <= 0 || worldObj.isRemote) return 0;
        int previous = stage();
        remaining -= taken;
        if (remaining < 1e-9) {
            remaining = 0;
            worldObj.func_147480_a(xCoord, yCoord, zCoord, false);
        } else {
            markDirty();
            if (stage() != previous) worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
        return taken;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setDouble("capacity", capacity);
        tag.setDouble("remaining", remaining);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        if (tag.hasKey("capacity")) capacity = tag.getDouble("capacity");
        remaining = tag.getDouble("remaining");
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
