package org.fentanylsolutions.uraltezauber.common.entity;

import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.spell.FireSigilStats;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import io.netty.buffer.ByteBuf;

/** Permanent floor trap matching Wizardry 1.12's Fire Sigil mechanics. */
public final class EntityFireSigil extends EntityMagicConstruct {

    private static final String EFFECT_RADIUS_KEY = "effectRadius";
    private static final String DAMAGE_KEY = "damage";
    private static final String BURN_DURATION_KEY = "burnDuration";
    private static final String TRIGGER_SOUND = "uraltezauber:entity.fire_sigil.trigger";
    private static final float HEIGHT = 0.2F;

    private double effectRadius = 1;
    private float damage = 6;
    private int burnDuration = 10;

    public EntityFireSigil(World world) {
        super(world);
        updateSize();
    }

    public EntityFireSigil(World world, OwnerIdentity owner, double x, double y, double z, FireSigilStats stats) {
        this(world);
        initializeConstruct(owner, PERMANENT);
        setStats(stats);
        setPosition(x, y, z);
    }

    EntityFireSigil(World world, OwnerIdentity owner, double effectRadius, float damage, int burnDuration) {
        this(world);
        initializeConstruct(owner, PERMANENT);
        this.effectRadius = requireDouble(effectRadius, EFFECT_RADIUS_KEY);
        this.damage = requireFloat(damage, DAMAGE_KEY);
        this.burnDuration = requireInteger(burnDuration, BURN_DURATION_KEY);
        updateSize();
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (isDead) {
            return;
        }
        if (worldObj.isRemote) {
            spawnAmbientFlame();
        } else {
            triggerFirstValidTarget();
        }
    }

    @SuppressWarnings("unchecked")
    private void triggerFirstValidTarget() {
        AxisAlignedBB area = AxisAlignedBB.getBoundingBox(
            posX - effectRadius,
            posY,
            posZ - effectRadius,
            posX + effectRadius,
            posY + HEIGHT,
            posZ + effectRadius);
        List<EntityLivingBase> targets = worldObj.getEntitiesWithinAABB(EntityLivingBase.class, area);
        double radiusSquared = effectRadius * effectRadius;
        OwnerIdentity owner = getOwnerIdentity();
        for (EntityLivingBase target : targets) {
            double x = target.posX - posX;
            double z = target.posZ - posZ;
            if (x * x + z * z > radiusSquared || getSpellOwnerId().equals(target.getUniqueID())
                || !SpellDamage.canAffect(owner, target)) {
                continue;
            }
            SpellDamage
                .attackIndirectWithoutKnockback(SpellIds.FIRE_SIGIL, this, owner, target, damage, SpellDamageType.FIRE);
            if (burnDuration > 0 && !SpellDamage.isImmune(SpellDamageType.FIRE, target)) {
                target.setFire(burnDuration);
            }
            playSound(TRIGGER_SOUND, 1, 1);
            setDead();
            break;
        }
    }

    private void spawnAmbientFlame() {
        if (rand.nextInt(15) != 0) {
            return;
        }
        double radius = (0.5 + rand.nextDouble() * 0.3) * effectRadius;
        double angle = rand.nextDouble() * Math.PI * 2;
        worldObj.spawnParticle(
            "flame",
            posX + radius * Math.cos(angle),
            posY + 0.1,
            posZ + radius * Math.sin(angle),
            0,
            0,
            0);
    }

    private void setStats(FireSigilStats stats) {
        effectRadius = requireDouble(stats.getEffectRadius(), EFFECT_RADIUS_KEY);
        damage = requireFloat(stats.getDamage(), DAMAGE_KEY);
        burnDuration = requireInteger(stats.getBurnDuration(), BURN_DURATION_KEY);
        updateSize();
    }

    private void updateSize() {
        setSize((float) (effectRadius * 2), HEIGHT);
    }

    @Override
    protected void writeConstructToNBT(NBTTagCompound compound) {
        compound.setDouble(EFFECT_RADIUS_KEY, effectRadius);
        compound.setFloat(DAMAGE_KEY, damage);
        compound.setInteger(BURN_DURATION_KEY, burnDuration);
    }

    @Override
    protected void readConstructFromNBT(NBTTagCompound compound) {
        effectRadius = requireDouble(compound.getDouble(EFFECT_RADIUS_KEY), EFFECT_RADIUS_KEY);
        damage = requireFloat(compound.getFloat(DAMAGE_KEY), DAMAGE_KEY);
        burnDuration = requireInteger(compound.getInteger(BURN_DURATION_KEY), BURN_DURATION_KEY);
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
        effectRadius = requireDouble(buffer.readDouble(), EFFECT_RADIUS_KEY);
        damage = requireFloat(buffer.readFloat(), DAMAGE_KEY);
        burnDuration = requireInteger(buffer.readInt(), BURN_DURATION_KEY);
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

    private static double requireDouble(double value, String name) {
        if (value <= 0 || !Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be a positive finite number");
        }
        return value;
    }

    private static float requireFloat(double value, String name) {
        if (value < 0 || value > Float.MAX_VALUE || !Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be a non-negative finite float");
        }
        return (float) value;
    }

    private static int requireInteger(int value, String name) {
        if (value < 0) {
            throw new IllegalArgumentException(name + " must be non-negative");
        }
        return value;
    }
}
