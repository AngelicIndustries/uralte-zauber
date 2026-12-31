package industries.angelic.uraltezauber.common.entity;

import java.util.Objects;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.projectile.EntitySnowball;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import cpw.mods.fml.common.registry.IThrowableEntity;
import industries.angelic.uraltezauber.api.ownership.ISpellOwned;
import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import io.netty.buffer.ByteBuf;

/**
 * Vanilla snowball behavior with persistent spell ownership and protection
 * checks.
 */
public final class EntitySpellSnowball extends EntitySnowball
    implements ISpellOwned, IEntityAdditionalSpawnData, IThrowableEntity {

    private static final String OWNER_MOST_KEY = "ownerMost";
    private static final String OWNER_LEAST_KEY = "ownerLeast";
    private static final String DAMAGE_MULTIPLIER_KEY = "damageMultiplier";

    private UUID ownerId;
    private Entity ownerEntity;
    private float damageMultiplier = 1;

    public EntitySpellSnowball(World world) {
        super(world);
        ownerId = getUniqueID();
    }

    public EntitySpellSnowball(World world, EntityLivingBase caster, float damageMultiplier) {
        super(world, caster);
        ownerId = caster.getUniqueID();
        ownerEntity = caster;
        this.damageMultiplier = requireNonNegativeFinite(damageMultiplier);
    }

    public EntitySpellSnowball(World world, EntityLivingBase thrower, OwnerIdentity owner, float damageMultiplier) {
        super(world, thrower);
        ownerId = Objects.requireNonNull(owner, "owner")
            .getId();
        ownerEntity = owner.getEntity();
        this.damageMultiplier = requireNonNegativeFinite(damageMultiplier);
    }

    public EntitySpellSnowball(World world, OwnerIdentity owner, float damageMultiplier) {
        super(world);
        ownerId = Objects.requireNonNull(owner, "owner")
            .getId();
        ownerEntity = owner.getEntity();
        this.damageMultiplier = requireNonNegativeFinite(damageMultiplier);
    }

    /** Pulled down each tick as the flight its marker follows. */
    @Override
    protected float getGravityVelocity() {
        return (float) ProjectileFlight.THROWN.gravity;
    }

    @Override
    protected void onImpact(MovingObjectPosition impact) {
        if (!worldObj.isRemote && impact.entityHit != null && SpellDamage.canAffect(this, impact.entityHit)) {
            impact.entityHit.attackEntityFrom(
                DamageSource.causeThrownDamage(this, getThrower()),
                calculateImpactDamage(impact.entityHit, damageMultiplier));
        }

        for (int index = 0; index < 8; index++) {
            worldObj.spawnParticle("snowballpoof", posX, posY, posZ, 0, 0, 0);
        }
        if (!worldObj.isRemote) {
            setDead();
        }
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

    @Override
    public EntityLivingBase getThrower() {
        Entity owner = getSpellOwnerEntity();
        return owner instanceof EntityLivingBase ? (EntityLivingBase) owner : super.getThrower();
    }

    @Override
    public void setThrower(Entity entity) {
        if (entity != null) {
            ownerId = entity.getUniqueID();
            ownerEntity = entity;
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setLong(OWNER_MOST_KEY, ownerId.getMostSignificantBits());
        compound.setLong(OWNER_LEAST_KEY, ownerId.getLeastSignificantBits());
        compound.setFloat(DAMAGE_MULTIPLIER_KEY, damageMultiplier);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        UUID loadedOwner = new UUID(compound.getLong(OWNER_MOST_KEY), compound.getLong(OWNER_LEAST_KEY));
        if (loadedOwner.getMostSignificantBits() != 0 || loadedOwner.getLeastSignificantBits() != 0) {
            ownerId = loadedOwner;
        }
        damageMultiplier = requireNonNegativeFinite(compound.getFloat(DAMAGE_MULTIPLIER_KEY));
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        buffer.writeLong(ownerId.getMostSignificantBits());
        buffer.writeLong(ownerId.getLeastSignificantBits());
        buffer.writeFloat(damageMultiplier);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        ownerId = new UUID(buffer.readLong(), buffer.readLong());
        damageMultiplier = requireNonNegativeFinite(buffer.readFloat());
    }

    float getDamageMultiplier() {
        return damageMultiplier;
    }

    static float calculateImpactDamage(Entity target, float multiplier) {
        return target instanceof EntityBlaze ? 3 * multiplier : 0;
    }

    private static float requireNonNegativeFinite(float value) {
        if (value < 0 || Float.isNaN(value) || Float.isInfinite(value)) {
            throw new IllegalArgumentException("damageMultiplier must be a non-negative finite number");
        }
        return value;
    }
}
