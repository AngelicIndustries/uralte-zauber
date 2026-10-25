package org.fentanylsolutions.uraltezauber.common.entity;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.ISpellOwned;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;

/** Persistent owner and lifetime state shared by stationary magical constructs. */
public abstract class EntityMagicConstruct extends Entity implements ISpellOwned, IEntityAdditionalSpawnData {

    public static final int PERMANENT = -1;

    private static final String OWNER_MOST_KEY = "ownerMost";
    private static final String OWNER_LEAST_KEY = "ownerLeast";
    private static final String LIFETIME_KEY = "lifetime";

    private UUID ownerId;
    private Entity ownerEntity;
    private int lifetime = 600;

    protected EntityMagicConstruct(World world) {
        super(world);
        ownerId = getUniqueID();
        noClip = true;
        setSize(1, 1);
    }

    protected final void initializeConstruct(OwnerIdentity owner, int lifetime) {
        ownerId = Objects.requireNonNull(owner, "owner")
            .getId();
        ownerEntity = owner.getEntity();
        this.lifetime = requireLifetime(lifetime);
    }

    @Override
    protected void entityInit() {}

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!worldObj.isRemote && lifetime != PERMANENT && ticksExisted > lifetime) {
            despawn();
        }
    }

    /**
     * Stationary constructs deliberately intersect the floor and may overlap
     * higher neighbouring terrain. Vanilla's client sync tries to unstick such
     * entities, lifting the whole construct to the highest collision in its
     * bounding box whenever a position packet arrives.
     */
    @Override
    public void setPositionAndRotation2(double x, double y, double z, float yaw, float pitch, int increments) {
        setPosition(x, y, z);
        setRotation(yaw, pitch);
    }

    public void despawn() {
        setDead();
    }

    @Override
    public boolean interactFirst(EntityPlayer player) {
        ItemStack held = player.getHeldItem();
        if (isWandDispellable() && getSpellOwnerId().equals(player.getUniqueID())
            && player.isSneaking()
            && held != null
            && held.getItem() instanceof WandItem) {
            if (!worldObj.isRemote) {
                despawn();
            }
            return true;
        }
        return super.interactFirst(player);
    }

    @Override
    public UUID getSpellOwnerId() {
        return Objects.requireNonNull(ownerId, "ownerId");
    }

    @Override
    public Entity getSpellOwnerEntity() {
        if (ownerEntity != null && !ownerEntity.isDead && ownerId.equals(ownerEntity.getUniqueID())) {
            return ownerEntity;
        }
        if (worldObj == null) {
            return null;
        }
        Entity player = worldObj.func_152378_a(ownerId);
        if (player != null) {
            ownerEntity = player;
            return player;
        }
        for (Object loaded : worldObj.loadedEntityList) {
            if (loaded instanceof Entity entity && ownerId.equals(entity.getUniqueID())) {
                ownerEntity = entity;
                return entity;
            }
        }
        return null;
    }

    public final OwnerIdentity getOwnerIdentity() {
        return OwnerIdentity.of(getSpellOwnerId(), getSpellOwnerEntity());
    }

    public final int getLifetime() {
        return lifetime;
    }

    protected final void extendConstructLifetime(int ticks) {
        if (lifetime != PERMANENT && ticks > 0) lifetime = (int) Math.min(Integer.MAX_VALUE, (long) lifetime + ticks);
    }

    /** Whether the owner may sneak-use a wand to dismiss this construct. */
    public boolean isWandDispellable() {
        return lifetime == PERMANENT;
    }

    /**
     * 1.7 does not mouse-target ordinary stationary entities. This mirrors the
     * official sneak-interaction through the block face beneath a construct.
     */
    @SuppressWarnings("unchecked")
    public static boolean dispelOwnedAt(EntityPlayer player, World world, double x, double y, double z) {
        AxisAlignedBB search = AxisAlignedBB.getBoundingBox(x - 0.1, y - 0.1, z - 0.1, x + 0.1, y + 0.3, z + 0.1);
        EntityMagicConstruct closest = null;
        double closestDistance = Double.MAX_VALUE;
        List<EntityMagicConstruct> constructs = world.getEntitiesWithinAABB(EntityMagicConstruct.class, search);
        for (EntityMagicConstruct construct : constructs) {
            if (!construct.isWandDispellable() || !construct.getSpellOwnerId()
                .equals(player.getUniqueID())) {
                continue;
            }
            AxisAlignedBB bounds = construct.boundingBox.expand(0.05, 0.1, 0.05);
            if (x < bounds.minX || x > bounds.maxX
                || y < bounds.minY
                || y > bounds.maxY
                || z < bounds.minZ
                || z > bounds.maxZ) {
                continue;
            }
            double distance = construct.getDistanceSq(x, y, z);
            if (distance < closestDistance) {
                closest = construct;
                closestDistance = distance;
            }
        }
        if (closest == null) {
            return false;
        }
        if (!world.isRemote) {
            closest.despawn();
        }
        return true;
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound compound) {
        compound.setLong(OWNER_MOST_KEY, ownerId.getMostSignificantBits());
        compound.setLong(OWNER_LEAST_KEY, ownerId.getLeastSignificantBits());
        compound.setInteger(LIFETIME_KEY, lifetime);
        writeConstructToNBT(compound);
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound compound) {
        UUID loadedOwner = new UUID(compound.getLong(OWNER_MOST_KEY), compound.getLong(OWNER_LEAST_KEY));
        if (loadedOwner.getMostSignificantBits() != 0 || loadedOwner.getLeastSignificantBits() != 0) {
            ownerId = loadedOwner;
        }
        lifetime = requireLifetime(compound.getInteger(LIFETIME_KEY));
        readConstructFromNBT(compound);
    }

    @Override
    public final void writeSpawnData(ByteBuf buffer) {
        buffer.writeLong(ownerId.getMostSignificantBits());
        buffer.writeLong(ownerId.getLeastSignificantBits());
        buffer.writeInt(lifetime);
        writeConstructSpawnData(buffer);
    }

    @Override
    public final void readSpawnData(ByteBuf buffer) {
        ownerId = new UUID(buffer.readLong(), buffer.readLong());
        lifetime = requireLifetime(buffer.readInt());
        readConstructSpawnData(buffer);
    }

    protected void writeConstructToNBT(NBTTagCompound compound) {}

    protected void readConstructFromNBT(NBTTagCompound compound) {}

    protected void writeConstructSpawnData(ByteBuf buffer) {}

    protected void readConstructSpawnData(ByteBuf buffer) {}

    @Override
    public boolean canRenderOnFire() {
        return false;
    }

    @Override
    public boolean handleWaterMovement() {
        return false;
    }

    private static int requireLifetime(int value) {
        if (value < PERMANENT) {
            throw new IllegalArgumentException("lifetime must be permanent or non-negative");
        }
        return value;
    }
}
