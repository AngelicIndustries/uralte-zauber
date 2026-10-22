package org.fentanylsolutions.uraltezauber.common.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import io.netty.buffer.ByteBuf;

/** Fast, short-lived Apprentice fire projectile matching Wizardry 1.12. */
public final class EntityFirebolt extends EntityMagicProjectile {

    public static final int LIFETIME = 6;

    private static final String DAMAGE_KEY = "damage";
    private static final String BURN_DURATION_KEY = "burnDuration";
    private static final String HIT_SOUND = "uraltezauber:entity.firebolt.hit";
    private static final byte IMPACT_STATUS = 42;

    private float damage = 5;
    private int burnDuration = 5;

    public EntityFirebolt(World world) {
        super(world);
    }

    public EntityFirebolt(World world, EntityLivingBase caster, float damage, int burnDuration) {
        super(world, caster);
        this.damage = requireNonNegativeFinite(damage, DAMAGE_KEY);
        this.burnDuration = requireNonNegative(burnDuration, BURN_DURATION_KEY);
    }

    public EntityFirebolt(World world, OwnerIdentity owner, double x, double y, double z, float damage,
        int burnDuration) {
        super(world, owner, x, y, z);
        this.damage = requireNonNegativeFinite(damage, DAMAGE_KEY);
        this.burnDuration = requireNonNegative(burnDuration, BURN_DURATION_KEY);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!isDead && worldObj.isRemote) {
            UralteZauber.proxy.spawnFireboltTrail(this);
        }
    }

    @Override
    protected float getGravityVelocity() {
        return 0;
    }

    @Override
    protected void onImpact(MovingObjectPosition impact) {
        if (worldObj.isRemote) {
            return;
        }
        if (impact.entityHit != null && SpellDamage.canAffect(this, impact.entityHit)) {
            SpellDamage.attackIndirectProjectile(
                SpellIds.FIREBOLT,
                this,
                this,
                impact.entityHit,
                damage,
                SpellDamageType.FIRE);
            if (burnDuration > 0 && impact.entityHit.isEntityAlive()
                && !SpellDamage.isImmune(SpellDamageType.FIRE, impact.entityHit)) {
                impact.entityHit.setFire(burnDuration);
            }
        }
        playSound(HIT_SOUND, 2, 0.8F + rand.nextFloat() * 0.3F);
        worldObj.setEntityState(this, IMPACT_STATUS);
        setDead();
    }

    @Override
    public void handleHealthUpdate(byte status) {
        if (status == IMPACT_STATUS) {
            UralteZauber.proxy.spawnFireboltImpact(this);
            return;
        }
        super.handleHealthUpdate(status);
    }

    @Override
    protected int getLifetime() {
        return LIFETIME;
    }

    @Override
    public boolean canRenderOnFire() {
        return false;
    }

    public float getSpellDamage() {
        return damage;
    }

    public int getBurnDuration() {
        return burnDuration;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setFloat(DAMAGE_KEY, damage);
        compound.setInteger(BURN_DURATION_KEY, burnDuration);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        damage = requireNonNegativeFinite(compound.getFloat(DAMAGE_KEY), DAMAGE_KEY);
        burnDuration = requireNonNegative(compound.getInteger(BURN_DURATION_KEY), BURN_DURATION_KEY);
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        super.writeSpawnData(buffer);
        buffer.writeFloat(damage);
        buffer.writeInt(burnDuration);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        super.readSpawnData(buffer);
        damage = requireNonNegativeFinite(buffer.readFloat(), DAMAGE_KEY);
        burnDuration = requireNonNegative(buffer.readInt(), BURN_DURATION_KEY);
    }

    private static int requireNonNegative(int value, String name) {
        if (value < 0) {
            throw new IllegalArgumentException(name + " must be non-negative");
        }
        return value;
    }
}
