package org.fentanylsolutions.uraltezauber.common.entity;

import java.util.Objects;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.ownership.ISpellOwned;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import cpw.mods.fml.common.registry.IThrowableEntity;
import io.netty.buffer.ByteBuf;

public final class EntityMagicMissile extends EntityThrowable
    implements ISpellOwned, IEntityAdditionalSpawnData, IThrowableEntity {

    private static final String OWNER_MOST_KEY = "ownerMost";
    private static final String OWNER_LEAST_KEY = "ownerLeast";
    private static final String DAMAGE_KEY = "damage";
    private static final String MAX_DISTANCE_KEY = "maxDistance";
    private static final String DISTANCE_KEY = "distance";
    private static final String HIT_SOUND = "uraltezauber:entity.magic_missile.hit";

    private UUID ownerId;
    private Entity ownerEntity;
    private final SeekingRingGuidance ringGuidance = new SeekingRingGuidance(this);
    private float damage;
    private double maxDistance = 1;
    private double distanceTraveled;

    public EntityMagicMissile(World world) {
        super(world);
        ownerId = getUniqueID();
    }

    public EntityMagicMissile(World world, EntityLivingBase caster, float damage, double maxDistance) {
        super(world, caster);
        ownerId = caster.getUniqueID();
        ownerEntity = caster;
        this.damage = requireNonNegativeFinite(damage, "damage");
        this.maxDistance = requirePositiveFinite(maxDistance, "maxDistance");
        Vec3 look = caster.getLookVec();
        setThrowableHeading(look.xCoord, look.yCoord, look.zCoord, func_70182_d(), 0);
    }

    public EntityMagicMissile(World world, OwnerIdentity owner, double x, double y, double z, Vec3 direction,
        float damage, double maxDistance, float inaccuracy) {
        super(world);
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(direction, "direction");
        ownerId = owner.getId();
        ownerEntity = owner.getEntity();
        this.damage = requireNonNegativeFinite(damage, "damage");
        this.maxDistance = requirePositiveFinite(maxDistance, "maxDistance");
        setPosition(x, y, z);
        setThrowableHeading(
            direction.xCoord,
            direction.yCoord,
            direction.zCoord,
            func_70182_d(),
            requireNonNegativeFinite(inaccuracy, "inaccuracy"));
    }

    @Override
    public void onUpdate() {
        ringGuidance.tick(getSpellOwnerEntity());
        double previousX = posX;
        double previousY = posY;
        double previousZ = posZ;
        super.onUpdate();
        if (isDead) {
            return;
        }

        double deltaX = posX - previousX;
        double deltaY = posY - previousY;
        double deltaZ = posZ - previousZ;
        distanceTraveled += MathHelper.sqrt_double(deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ);
        if (!worldObj.isRemote && distanceTraveled >= maxDistance) {
            setDead();
        } else if (worldObj.isRemote) {
            UralteZauber.proxy.spawnMagicMissileTrail(this);
        }
    }

    @Override
    protected float getGravityVelocity() {
        return 0;
    }

    @Override
    protected void onImpact(MovingObjectPosition impact) {
        if (!worldObj.isRemote) {
            if (impact.entityHit != null) {
                playSound(HIT_SOUND, 1, 1.2F / (rand.nextFloat() * 0.2F + 0.9F));
                SpellDamage.attackIndirect(
                    SpellIds.MAGIC_MISSILE,
                    this,
                    this,
                    impact.entityHit,
                    damage,
                    SpellDamageType.MAGIC);
            }
            setDead();
        } else {
            UralteZauber.proxy.spawnMagicMissileImpact(this, impact);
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
        compound.setFloat(DAMAGE_KEY, damage);
        compound.setDouble(MAX_DISTANCE_KEY, maxDistance);
        compound.setDouble(DISTANCE_KEY, distanceTraveled);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        UUID loadedOwner = new UUID(compound.getLong(OWNER_MOST_KEY), compound.getLong(OWNER_LEAST_KEY));
        if (loadedOwner.getMostSignificantBits() != 0 || loadedOwner.getLeastSignificantBits() != 0) {
            ownerId = loadedOwner;
        }
        damage = requireNonNegativeFinite(compound.getFloat(DAMAGE_KEY), DAMAGE_KEY);
        maxDistance = requirePositiveFinite(compound.getDouble(MAX_DISTANCE_KEY), MAX_DISTANCE_KEY);
        distanceTraveled = requireNonNegativeFinite(compound.getDouble(DISTANCE_KEY), DISTANCE_KEY);
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        buffer.writeLong(ownerId.getMostSignificantBits());
        buffer.writeLong(ownerId.getLeastSignificantBits());
        buffer.writeFloat(damage);
        buffer.writeDouble(maxDistance);
        buffer.writeDouble(distanceTraveled);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        ownerId = new UUID(buffer.readLong(), buffer.readLong());
        damage = requireNonNegativeFinite(buffer.readFloat(), DAMAGE_KEY);
        maxDistance = requirePositiveFinite(buffer.readDouble(), MAX_DISTANCE_KEY);
        distanceTraveled = requireNonNegativeFinite(buffer.readDouble(), DISTANCE_KEY);
    }

    float getSpellDamage() {
        return damage;
    }

    double getMaxDistance() {
        return maxDistance;
    }

    double getDistanceTraveled() {
        return distanceTraveled;
    }

    private static float requireNonNegativeFinite(float value, String name) {
        if (value < 0 || Float.isNaN(value) || Float.isInfinite(value)) {
            throw new IllegalArgumentException(name + " must be a non-negative finite number");
        }
        return value;
    }

    private static double requirePositiveFinite(double value, String name) {
        if (value <= 0 || Double.isNaN(value) || Double.isInfinite(value)) {
            throw new IllegalArgumentException(name + " must be a positive finite number");
        }
        return value;
    }

    private static double requireNonNegativeFinite(double value, String name) {
        if (value < 0 || Double.isNaN(value) || Double.isInfinite(value)) {
            throw new IllegalArgumentException(name + " must be a non-negative finite number");
        }
        return value;
    }
}
