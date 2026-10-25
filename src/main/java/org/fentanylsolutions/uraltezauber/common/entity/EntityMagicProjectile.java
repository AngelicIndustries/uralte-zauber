package org.fentanylsolutions.uraltezauber.common.entity;

import java.util.Objects;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.ISpellOwned;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import cpw.mods.fml.common.registry.IThrowableEntity;
import io.netty.buffer.ByteBuf;

/**
 * Shared persistent ownership and lifetime plumbing for non-arrow spell
 * projectiles.
 */
public abstract class EntityMagicProjectile extends EntityThrowable
    implements ISpellOwned, IEntityAdditionalSpawnData, IThrowableEntity {

    private static final String OWNER_MOST_KEY = "ownerMost";
    private static final String OWNER_LEAST_KEY = "ownerLeast";

    private UUID ownerId;
    private Entity ownerEntity;
    private EntityLivingBase launchBody;
    private final SeekingRingGuidance ringGuidance = new SeekingRingGuidance(this);

    /** Physical muzzle owner, separate from the player identity used for damage and protection attribution. */
    public final void setLaunchBody(EntityLivingBase body) {
        launchBody = body;
    }

    public final EntityLivingBase getLaunchBody() {
        return ticksExisted < 5 ? launchBody : null;
    }

    protected EntityMagicProjectile(World world) {
        super(world);
        ownerId = getUniqueID();
    }

    protected EntityMagicProjectile(World world, EntityLivingBase caster) {
        super(world, caster);
        setOwner(OwnerIdentity.of(caster));
    }

    protected EntityMagicProjectile(World world, OwnerIdentity owner, double x, double y, double z) {
        super(world, x, y, z);
        setOwner(owner);
    }

    @Override
    public void onUpdate() {
        ringGuidance.tick(getSpellOwnerEntity());
        super.onUpdate();
        int lifetime = getLifetime();
        if (!isDead && lifetime >= 0 && ticksExisted > lifetime) {
            setDead();
        }
    }

    protected int getLifetime() {
        return -1;
    }

    protected final void setOwner(OwnerIdentity owner) {
        Objects.requireNonNull(owner, "owner");
        ownerId = owner.getId();
        ownerEntity = owner.getEntity();
    }

    @Override
    public UUID getSpellOwnerId() {
        return Objects.requireNonNull(ownerId, "ownerId");
    }

    @Override
    public Entity getSpellOwnerEntity() {
        if (ownerId.equals(getUniqueID())) {
            return null;
        }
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

    @Override
    public EntityLivingBase getThrower() {
        Entity owner = getSpellOwnerEntity();
        return owner instanceof EntityLivingBase ? (EntityLivingBase) owner : super.getThrower();
    }

    @Override
    public void setThrower(Entity entity) {
        if (entity != null) {
            setOwner(OwnerIdentity.of(entity));
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setLong(OWNER_MOST_KEY, ownerId.getMostSignificantBits());
        compound.setLong(OWNER_LEAST_KEY, ownerId.getLeastSignificantBits());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        UUID loadedOwner = new UUID(compound.getLong(OWNER_MOST_KEY), compound.getLong(OWNER_LEAST_KEY));
        if (loadedOwner.getMostSignificantBits() != 0 || loadedOwner.getLeastSignificantBits() != 0) {
            ownerId = loadedOwner;
        }
        ownerEntity = null;
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        buffer.writeLong(ownerId.getMostSignificantBits());
        buffer.writeLong(ownerId.getLeastSignificantBits());
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        ownerId = new UUID(buffer.readLong(), buffer.readLong());
        ownerEntity = null;
    }

    protected static float requireNonNegativeFinite(float value, String name) {
        if (value < 0 || Float.isNaN(value) || Float.isInfinite(value)) {
            throw new IllegalArgumentException(name + " must be a non-negative finite number");
        }
        return value;
    }
}
