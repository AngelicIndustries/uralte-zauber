package org.fentanylsolutions.uraltezauber.common.tile;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;

/**
 * Minimal save/load-safe lifetime state for temporary spell blocks.
 *
 * <p>
 * Finite lifetimes use the world's monotonic total time, so unloaded spell
 * blocks cannot accumulate indefinitely. A lifetime of {@code -1} is an
 * explicit permanent state rather than a magic uninitialised value.
 * </p>
 */
public class TileEntityExpiringSpellBlock extends TileEntity {

    public static final int PERMANENT = -1;

    private static final int DATA_VERSION = 1;
    private static final String VERSION_TAG = "v";
    private static final String CREATED_AT_TAG = "createdAt";
    private static final String EXPIRES_AT_TAG = "expiresAt";

    private long createdAt;
    private long expiresAt;
    private boolean initialized;

    public final void initialize(int lifetimeTicks) {
        if (worldObj == null) {
            throw new IllegalStateException("Spell block must belong to a world before it is initialized");
        }
        initializeAt(worldObj.getTotalWorldTime(), lifetimeTicks);
        markDirty();
        if (!worldObj.isRemote) {
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    final void initializeAt(long worldTime, int lifetimeTicks) {
        if (worldTime < 0 || lifetimeTicks == 0 || lifetimeTicks < PERMANENT) {
            throw new IllegalArgumentException("Spell block lifetime must be positive or permanent");
        }
        createdAt = worldTime;
        expiresAt = lifetimeTicks == PERMANENT ? PERMANENT : saturatedAdd(worldTime, lifetimeTicks);
        initialized = true;
    }

    public final boolean isInitialized() {
        return initialized;
    }

    public final boolean isPermanent() {
        return initialized && expiresAt == PERMANENT;
    }

    public final int getLifetimeTicks() {
        if (!initialized) {
            return 0;
        }
        if (isPermanent()) {
            return PERMANENT;
        }
        return saturatedInt(expiresAt - createdAt);
    }

    public final float getAgeTicks(float partialTicks) {
        if (!initialized || worldObj == null) {
            return 0;
        }
        return Math.max(0, worldObj.getTotalWorldTime() - createdAt + partialTicks);
    }

    public final float getRemainingTicks(float partialTicks) {
        if (!initialized) {
            return 0;
        }
        if (isPermanent()) {
            return Float.POSITIVE_INFINITY;
        }
        if (worldObj == null) {
            return getLifetimeTicks();
        }
        return Math.max(0, expiresAt - worldObj.getTotalWorldTime() - partialTicks);
    }

    final boolean isExpiredAt(long worldTime) {
        return initialized && !isPermanent() && worldTime >= expiresAt;
    }

    @Override
    public void updateEntity() {
        if (worldObj == null || worldObj.isRemote) {
            return;
        }
        if (!initialized || isExpiredAt(worldObj.getTotalWorldTime())) {
            removeExpiredBlock();
        }
    }

    /** Removes this temporary block once its saved lifetime has elapsed. */
    protected void removeExpiredBlock() {
        worldObj.setBlockToAir(xCoord, yCoord, zCoord);
    }

    @Override
    public void writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        if (initialized) {
            compound.setInteger(VERSION_TAG, DATA_VERSION);
            compound.setLong(CREATED_AT_TAG, createdAt);
            compound.setLong(EXPIRES_AT_TAG, expiresAt);
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        initialized = compound.getInteger(VERSION_TAG) == DATA_VERSION && compound.hasKey(CREATED_AT_TAG)
            && compound.hasKey(EXPIRES_AT_TAG);
        if (!initialized) {
            createdAt = 0;
            expiresAt = 0;
            return;
        }
        createdAt = Math.max(0, compound.getLong(CREATED_AT_TAG));
        expiresAt = compound.getLong(EXPIRES_AT_TAG);
        if (expiresAt != PERMANENT && expiresAt <= createdAt) {
            initialized = false;
            createdAt = 0;
            expiresAt = 0;
        }
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound compound = new NBTTagCompound();
        writeToNBT(compound);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, compound);
    }

    @Override
    public void onDataPacket(NetworkManager network, S35PacketUpdateTileEntity packet) {
        readFromNBT(packet.func_148857_g());
    }

    private static long saturatedAdd(long left, int right) {
        return left > Long.MAX_VALUE - right ? Long.MAX_VALUE : left + right;
    }

    private static int saturatedInt(long value) {
        return value >= Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) Math.max(0, value);
    }
}
