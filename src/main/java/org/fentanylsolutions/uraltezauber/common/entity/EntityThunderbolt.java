package org.fentanylsolutions.uraltezauber.common.entity;

import java.util.Objects;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MovingObjectPosition;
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

/**
 * Invisible, short-lived projectile used by the official 1.12 Thunderbolt
 * spell.
 */
public final class EntityThunderbolt extends EntityThrowable
    implements ISpellOwned, IEntityAdditionalSpawnData, IThrowableEntity {

    public static final int LIFETIME = 8;

    private static final String OWNER_MOST_KEY = "ownerMost";
    private static final String OWNER_LEAST_KEY = "ownerLeast";
    private static final String DAMAGE_KEY = "damage";
    private static final String KNOCKBACK_KEY = "knockbackStrength";
    private static final String HIT_SOUND = "fireworks.largeBlast";
    private static final double LAUNCH_Y_OFFSET = 0.1;

    private UUID ownerId;
    private Entity ownerEntity;
    private final SeekingRingGuidance ringGuidance = new SeekingRingGuidance(this);
    private float damage;
    private float knockbackStrength;

    public EntityThunderbolt(World world) {
        super(world);
        ownerId = getUniqueID();
    }

    public EntityThunderbolt(World world, EntityLivingBase caster, float damage, float knockbackStrength) {
        super(world, caster);
        ownerId = caster.getUniqueID();
        ownerEntity = caster;
        this.damage = requireNonNegativeFinite(damage, DAMAGE_KEY);
        this.knockbackStrength = requireNonNegativeFinite(knockbackStrength, KNOCKBACK_KEY);
        setPosition(caster.posX, caster.posY + caster.getEyeHeight() - LAUNCH_Y_OFFSET, caster.posZ);
    }

    public EntityThunderbolt(World world, OwnerIdentity owner, double x, double y, double z, float damage,
        float knockbackStrength) {
        super(world);
        ownerId = Objects.requireNonNull(owner, "owner")
            .getId();
        ownerEntity = owner.getEntity();
        this.damage = requireNonNegativeFinite(damage, DAMAGE_KEY);
        this.knockbackStrength = requireNonNegativeFinite(knockbackStrength, KNOCKBACK_KEY);
        setPosition(x, y, z);
    }

    @Override
    public void onUpdate() {
        ringGuidance.tick(getSpellOwnerEntity());
        super.onUpdate();
        if (isDead) {
            return;
        }
        if (ticksExisted > LIFETIME) {
            setDead();
        } else if (worldObj.isRemote) {
            UralteZauber.proxy.spawnThunderboltTrail(this);
        }
    }

    @Override
    protected float getGravityVelocity() {
        return 0;
    }

    @Override
    public boolean canRenderOnFire() {
        return false;
    }

    @Override
    protected void onImpact(MovingObjectPosition impact) {
        if (!worldObj.isRemote) {
            if (impact.entityHit != null && SpellDamage
                .attackIndirect(SpellIds.THUNDERBOLT, this, this, impact.entityHit, damage, SpellDamageType.SHOCK)) {
                impact.entityHit
                    .addVelocity(motionX * knockbackStrength, motionY * knockbackStrength, motionZ * knockbackStrength);
            }
            playSound(HIT_SOUND, 1.4F, 0.5F + rand.nextFloat() * 0.1F);
            setDead();
        } else {
            UralteZauber.proxy.spawnThunderboltImpact(this);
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
        compound.setFloat(KNOCKBACK_KEY, knockbackStrength);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        UUID loadedOwner = new UUID(compound.getLong(OWNER_MOST_KEY), compound.getLong(OWNER_LEAST_KEY));
        if (loadedOwner.getMostSignificantBits() != 0 || loadedOwner.getLeastSignificantBits() != 0) {
            ownerId = loadedOwner;
        }
        damage = requireNonNegativeFinite(compound.getFloat(DAMAGE_KEY), DAMAGE_KEY);
        knockbackStrength = requireNonNegativeFinite(compound.getFloat(KNOCKBACK_KEY), KNOCKBACK_KEY);
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        buffer.writeLong(ownerId.getMostSignificantBits());
        buffer.writeLong(ownerId.getLeastSignificantBits());
        buffer.writeFloat(damage);
        buffer.writeFloat(knockbackStrength);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        ownerId = new UUID(buffer.readLong(), buffer.readLong());
        damage = requireNonNegativeFinite(buffer.readFloat(), DAMAGE_KEY);
        knockbackStrength = requireNonNegativeFinite(buffer.readFloat(), KNOCKBACK_KEY);
    }

    float getSpellDamage() {
        return damage;
    }

    float getKnockbackStrength() {
        return knockbackStrength;
    }

    private static float requireNonNegativeFinite(float value, String name) {
        if (value < 0 || Float.isNaN(value) || Float.isInfinite(value)) {
            throw new IllegalArgumentException(name + " must be a non-negative finite number");
        }
        return value;
    }
}
