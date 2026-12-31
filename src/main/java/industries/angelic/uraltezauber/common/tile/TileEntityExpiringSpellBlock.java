package industries.angelic.uraltezauber.common.tile;

import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;

import industries.angelic.uraltezauber.common.magic.SustainedCasts;
import industries.angelic.uraltezauber.config.MagicConfig;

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
    private static final String SUSTAINED_BY_TAG = "sustainedBy";

    private long createdAt;
    private long expiresAt;
    private boolean initialized;
    /** The caster of the sustained cast that keeps this block, or {@code null} for one that lasts its lifetime. */
    private UUID sustainedBy;

    public final void initialize(int lifetimeTicks) {
        if (worldObj == null) {
            throw new IllegalStateException("Spell block must belong to a world before it is initialized");
        }
        // Made by a sustained cast, it stays while its caster pays for it
        EntityPlayerMP raiser = SustainedCasts.raisingPlayer();
        if (raiser != null && lifetimeTicks != PERMANENT
            && !worldObj.isRemote
            && SustainedCasts.claimAny(new SustainedPart())) {
            sustainedBy = raiser.getUniqueID();
            lifetimeTicks = PERMANENT;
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

    /** Puts off a timed block's end to {@code ticks} from now, if that is later; a permanent one is left be. */
    public final void renew(int ticks) {
        if (!initialized || isPermanent() || worldObj == null || ticks <= 0) return;
        long until = saturatedAdd(worldObj.getTotalWorldTime(), ticks);
        if (until <= expiresAt) return;
        expiresAt = until;
        markDirty();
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
        // Left by a sustained cast its caster no longer pays for, as after a restart
        if (sustainedBy != null && worldObj.getTotalWorldTime() % SustainedCasts.INTERVAL == 0
            && !SustainedCasts.holds(sustainedBy, this)) expireNow();
        if (!initialized || isExpiredAt(worldObj.getTotalWorldTime())) {
            removeExpiredBlock();
        }
    }

    /** Ends a sustained block now, as its lifetime would have. */
    private void expireNow() {
        sustainedBy = null;
        expiresAt = worldObj.getTotalWorldTime();
        markDirty();
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    /** This block, as a part of the sustained cast that made it. */
    private final class SustainedPart implements SustainedCasts.Part {

        @Override
        public boolean stands() {
            return !isInvalid() && worldObj.getTileEntity(xCoord, yCoord, zCoord) == TileEntityExpiringSpellBlock.this;
        }

        @Override
        public void release() {
            if (stands()) expireNow();
        }

        @Override
        public boolean inReach(EntityPlayer caster) {
            double tether = MagicConfig.sustainedTetherBlocks;
            return caster.worldObj == worldObj
                && caster.getDistanceSq(xCoord + .5, yCoord + .5, zCoord + .5) <= tether * tether;
        }

        @Override
        public Object subject() {
            return TileEntityExpiringSpellBlock.this;
        }

        @Override
        public boolean placed() {
            return true;
        }

        @Override
        public Object shown() {
            return TileEntityExpiringSpellBlock.this;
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
            if (sustainedBy != null) compound.setString(SUSTAINED_BY_TAG, sustainedBy.toString());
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
        sustainedBy = compound.hasKey(SUSTAINED_BY_TAG, 8) ? UUID.fromString(compound.getString(SUSTAINED_BY_TAG))
            : null;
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
