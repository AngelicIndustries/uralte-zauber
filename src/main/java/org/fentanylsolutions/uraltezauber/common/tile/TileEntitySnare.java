package org.fentanylsolutions.uraltezauber.common.tile;

import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;

/**
 * Persistent caster and resolved cast values for one snare construct.
 */
public final class TileEntitySnare extends TileEntity {

    private static final String OWNER_MOST = "OwnerMost";
    private static final String OWNER_LEAST = "OwnerLeast";
    private static final String DAMAGE = "Damage";
    private static final String DURATION = "EffectDuration";
    private static final String STRENGTH = "EffectStrength";
    private static final UUID NO_OWNER = new UUID(0, 0);

    private UUID ownerId = NO_OWNER;
    private EntityLivingBase ownerEntity;
    private float damage;
    private int effectDuration;
    private int effectStrength;

    public void initialize(EntityLivingBase caster, float damage, int effectDuration, int effectStrength) {
        if (caster == null) {
            throw new IllegalArgumentException("Invalid snare cast data");
        }
        initialize(OwnerIdentity.of(caster), damage, effectDuration, effectStrength);
    }

    public void initialize(OwnerIdentity owner, float damage, int effectDuration, int effectStrength) {
        if (owner == null || !Float.isFinite(damage) || damage < 0 || effectDuration < 0 || effectStrength < 0) {
            throw new IllegalArgumentException("Invalid snare cast data");
        }
        ownerId = owner.getId();
        ownerEntity = owner.getEntity() instanceof EntityLivingBase living ? living : null;
        this.damage = damage;
        this.effectDuration = effectDuration;
        this.effectStrength = effectStrength;
        markDirty();
    }

    public boolean isInitialized() {
        return !NO_OWNER.equals(ownerId);
    }

    public OwnerIdentity getOwner() {
        EntityLivingBase loaded = getOwnerEntity();
        return loaded == null ? OwnerIdentity.of(ownerId) : OwnerIdentity.of(ownerId, loaded);
    }

    public EntityLivingBase getOwnerEntity() {
        if (ownerEntity != null && !ownerEntity.isDead && ownerId.equals(ownerEntity.getUniqueID())) {
            return ownerEntity;
        }
        if (worldObj == null || NO_OWNER.equals(ownerId)) {
            return null;
        }
        Entity player = worldObj.func_152378_a(ownerId);
        if (player instanceof EntityLivingBase living) {
            ownerEntity = living;
            return living;
        }
        for (Object loaded : worldObj.loadedEntityList) {
            if (loaded instanceof EntityLivingBase living && ownerId.equals(living.getUniqueID())) {
                ownerEntity = living;
                return living;
            }
        }
        return null;
    }

    public float getDamage() {
        return damage;
    }

    public int getEffectDuration() {
        return effectDuration;
    }

    public int getEffectStrength() {
        return effectStrength;
    }

    @Override
    public void writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setLong(OWNER_MOST, ownerId.getMostSignificantBits());
        compound.setLong(OWNER_LEAST, ownerId.getLeastSignificantBits());
        compound.setFloat(DAMAGE, damage);
        compound.setInteger(DURATION, effectDuration);
        compound.setInteger(STRENGTH, effectStrength);
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        ownerId = new UUID(compound.getLong(OWNER_MOST), compound.getLong(OWNER_LEAST));
        ownerEntity = null;
        damage = Math.max(0, compound.getFloat(DAMAGE));
        effectDuration = Math.max(0, compound.getInteger(DURATION));
        effectStrength = Math.max(0, compound.getInteger(STRENGTH));
    }
}
