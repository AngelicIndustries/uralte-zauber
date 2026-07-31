package org.fentanylsolutions.uraltezauber.common.minion;

import java.util.Objects;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;

import cpw.mods.fml.common.network.ByteBufUtils;
import io.netty.buffer.ByteBuf;

/**
 * Entity-local owner and lifetime state shared by summoned creature types.
 */
public final class SummonedCreatureData {

    private static final UUID NO_OWNER = new UUID(0, 0);
    private static final String OWNER_MOST_KEY = "uralteZauberOwnerMost";
    private static final String OWNER_LEAST_KEY = "uralteZauberOwnerLeast";
    private static final String OWNER_NAME_KEY = "uralteZauberOwnerName";
    private static final String REMAINING_LIFETIME_KEY = "uralteZauberRemainingLifetime";

    private final Entity host;
    private UUID ownerId;
    private String ownerName = "";
    private EntityLivingBase ownerEntity;
    private int remainingLifetimeTicks;

    public SummonedCreatureData(Entity host) {
        this.host = Objects.requireNonNull(host, "host");
        ownerId = NO_OWNER;
    }

    public void setOwner(EntityLivingBase owner) {
        setOwner(OwnerIdentity.of(Objects.requireNonNull(owner, "owner")));
    }

    public void setOwner(OwnerIdentity owner) {
        Objects.requireNonNull(owner, "owner");
        ownerId = owner.getId();
        ownerEntity = owner.getEntity() instanceof EntityLivingBase living ? living : null;
        ownerName = ownerEntity == null ? "" : ownerEntity.getCommandSenderName();
    }

    public UUID getOwnerId() {
        return Objects.requireNonNull(ownerId, "ownerId");
    }

    public boolean hasOwner() {
        return !NO_OWNER.equals(ownerId);
    }

    public String getOwnerName() {
        EntityLivingBase loadedOwner = getOwnerEntity();
        if (loadedOwner != null) {
            ownerName = loadedOwner.getCommandSenderName();
        }
        return ownerName;
    }

    public EntityLivingBase getOwnerEntity() {
        if (ownerEntity != null && !ownerEntity.isDead && ownerId.equals(ownerEntity.getUniqueID())) {
            return ownerEntity;
        }
        World world = host.worldObj;
        if (world == null) {
            return null;
        }
        Entity player = world.func_152378_a(ownerId);
        if (player instanceof EntityLivingBase living) {
            ownerEntity = living;
            return living;
        }
        for (Object loaded : world.loadedEntityList) {
            if (loaded instanceof EntityLivingBase living && ownerId.equals(living.getUniqueID())) {
                ownerEntity = living;
                return living;
            }
        }
        return null;
    }

    public int getRemainingLifetimeTicks() {
        return remainingLifetimeTicks;
    }

    public void setRemainingLifetimeTicks(int remainingLifetimeTicks) {
        if (remainingLifetimeTicks < 0) {
            throw new IllegalArgumentException("remainingLifetimeTicks must be non-negative");
        }
        this.remainingLifetimeTicks = remainingLifetimeTicks;
    }

    /**
     * Advances a finite lifetime and returns whether the creature expired.
     */
    public boolean tickLifetime() {
        if (remainingLifetimeTicks == 0) {
            return false;
        }
        remainingLifetimeTicks--;
        return remainingLifetimeTicks == 0;
    }

    public void writeToNbt(NBTTagCompound compound) {
        compound.setLong(OWNER_MOST_KEY, getOwnerId().getMostSignificantBits());
        compound.setLong(OWNER_LEAST_KEY, getOwnerId().getLeastSignificantBits());
        compound.setString(OWNER_NAME_KEY, ownerName);
        compound.setInteger(REMAINING_LIFETIME_KEY, remainingLifetimeTicks);
    }

    public void readFromNbt(NBTTagCompound compound) {
        UUID loadedOwner = new UUID(compound.getLong(OWNER_MOST_KEY), compound.getLong(OWNER_LEAST_KEY));
        ownerId = loadedOwner;
        ownerName = compound.getString(OWNER_NAME_KEY);
        ownerEntity = null;
        setRemainingLifetimeTicks(Math.max(0, compound.getInteger(REMAINING_LIFETIME_KEY)));
    }

    public void writeSpawnData(ByteBuf buffer) {
        buffer.writeLong(getOwnerId().getMostSignificantBits());
        buffer.writeLong(getOwnerId().getLeastSignificantBits());
        ByteBufUtils.writeUTF8String(buffer, ownerName);
        buffer.writeInt(remainingLifetimeTicks);
    }

    public void readSpawnData(ByteBuf buffer) {
        ownerId = new UUID(buffer.readLong(), buffer.readLong());
        ownerName = ByteBufUtils.readUTF8String(buffer);
        ownerEntity = null;
        setRemainingLifetimeTicks(buffer.readInt());
    }
}
