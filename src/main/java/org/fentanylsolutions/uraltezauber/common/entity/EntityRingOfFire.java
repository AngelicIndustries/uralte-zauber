package org.fentanylsolutions.uraltezauber.common.entity;

import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.spell.RingOfFireStats;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import io.netty.buffer.ByteBuf;

/** Floor-bound damaging construct created by Ring of Fire. */
public final class EntityRingOfFire extends EntityMagicConstruct {

    private static final String EFFECT_RADIUS_KEY = "effectRadius";
    private static final String DAMAGE_KEY = "damage";
    private static final String BURN_DURATION_KEY = "burnDuration";
    private static final String AMBIENT_SOUND = "uraltezauber:entity.fire_ring.ambient";
    private static final float HEIGHT = 1;
    private static final int DAMAGE_INTERVAL_TICKS = 5;
    private static final int AMBIENT_SOUND_INTERVAL_TICKS = 40;

    private double effectRadius = 2.5;
    private float damage = 1;
    private int burnDuration = 10;

    public EntityRingOfFire(World world) {
        super(world);
        updateSize();
    }

    public EntityRingOfFire(World world, OwnerIdentity owner, double x, double y, double z, RingOfFireStats stats) {
        this(world);
        initializeConstruct(owner, stats.getDuration());
        effectRadius = requirePositiveFinite(stats.getEffectRadius(), EFFECT_RADIUS_KEY);
        damage = requireNonNegativeFiniteFloat(stats.getDamage(), DAMAGE_KEY);
        burnDuration = requireNonNegative(stats.getBurnDuration(), BURN_DURATION_KEY);
        updateSize();
        setPosition(x, y, z);
    }

    EntityRingOfFire(World world, OwnerIdentity owner, int lifetime, double effectRadius, float damage,
        int burnDuration) {
        this(world);
        initializeConstruct(owner, lifetime);
        this.effectRadius = requirePositiveFinite(effectRadius, EFFECT_RADIUS_KEY);
        this.damage = requireNonNegativeFiniteFloat(damage, DAMAGE_KEY);
        this.burnDuration = requireNonNegative(burnDuration, BURN_DURATION_KEY);
        updateSize();
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (isDead || worldObj.isRemote) {
            return;
        }
        if (ticksExisted % AMBIENT_SOUND_INTERVAL_TICKS == 1) {
            worldObj.playSoundEffect(posX, posY, posZ, AMBIENT_SOUND, 4, 0.7F);
        }
        if (ticksExisted % DAMAGE_INTERVAL_TICKS == 0) {
            affectTargets();
        }
    }

    @SuppressWarnings("unchecked")
    private void affectTargets() {
        AxisAlignedBB area = AxisAlignedBB.getBoundingBox(
            posX - effectRadius,
            posY,
            posZ - effectRadius,
            posX + effectRadius,
            posY + HEIGHT,
            posZ + effectRadius);
        List<EntityLivingBase> targets = worldObj.getEntitiesWithinAABB(EntityLivingBase.class, area);
        OwnerIdentity owner = getOwnerIdentity();
        for (EntityLivingBase target : targets) {
            if (!isWithinCylinder(target, posX, posZ, effectRadius)) {
                continue;
            }
            affectTarget(owner, target);
        }
    }

    boolean affectTarget(OwnerIdentity owner, EntityLivingBase target) {
        if (!target.isEntityAlive() || getSpellOwnerId().equals(target.getUniqueID())
            || !SpellDamage.canAffect(owner, target)
            || SpellDamage.isImmune(SpellDamageType.FIRE, target)) {
            return false;
        }
        if (burnDuration > 0) {
            target.setFire(burnDuration);
        }
        SpellDamage
            .attackIndirectWithoutKnockback(SpellIds.RING_OF_FIRE, this, owner, target, damage, SpellDamageType.FIRE);
        return true;
    }

    static boolean isWithinCylinder(EntityLivingBase target, double x, double z, double radius) {
        double deltaX = target.posX - x;
        double deltaZ = target.posZ - z;
        return deltaX * deltaX + deltaZ * deltaZ <= radius * radius;
    }

    @Override
    protected void writeConstructToNBT(NBTTagCompound compound) {
        compound.setDouble(EFFECT_RADIUS_KEY, effectRadius);
        compound.setFloat(DAMAGE_KEY, damage);
        compound.setInteger(BURN_DURATION_KEY, burnDuration);
    }

    @Override
    protected void readConstructFromNBT(NBTTagCompound compound) {
        effectRadius = requirePositiveFinite(compound.getDouble(EFFECT_RADIUS_KEY), EFFECT_RADIUS_KEY);
        damage = requireNonNegativeFiniteFloat(compound.getFloat(DAMAGE_KEY), DAMAGE_KEY);
        burnDuration = requireNonNegative(compound.getInteger(BURN_DURATION_KEY), BURN_DURATION_KEY);
        updateSize();
    }

    @Override
    protected void writeConstructSpawnData(ByteBuf buffer) {
        buffer.writeDouble(effectRadius);
        buffer.writeFloat(damage);
        buffer.writeInt(burnDuration);
    }

    @Override
    protected void readConstructSpawnData(ByteBuf buffer) {
        effectRadius = requirePositiveFinite(buffer.readDouble(), EFFECT_RADIUS_KEY);
        damage = requireNonNegativeFiniteFloat(buffer.readFloat(), DAMAGE_KEY);
        burnDuration = requireNonNegative(buffer.readInt(), BURN_DURATION_KEY);
        updateSize();
    }

    public double getEffectRadius() {
        return effectRadius;
    }

    public float getDamage() {
        return damage;
    }

    public int getBurnDuration() {
        return burnDuration;
    }

    private void updateSize() {
        setSize((float) (effectRadius * 2), HEIGHT);
    }

    private static double requirePositiveFinite(double value, String name) {
        if (value <= 0 || !Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be a positive finite number");
        }
        return value;
    }

    private static float requireNonNegativeFiniteFloat(double value, String name) {
        if (value < 0 || value > Float.MAX_VALUE || !Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be a non-negative finite float");
        }
        return (float) value;
    }

    private static int requireNonNegative(int value, String name) {
        if (value < 0) {
            throw new IllegalArgumentException(name + " must be non-negative");
        }
        return value;
    }
}
