package industries.angelic.uraltezauber.common.entity;

import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import io.netty.buffer.ByteBuf;

/** Shared permanent floor-trap lifecycle, targeting, and resolved state. */
public abstract class EntitySigil extends EntityMagicConstruct {

    private static final String EFFECT_RADIUS_KEY = "effectRadius";
    private static final String DAMAGE_KEY = "damage";
    private static final float HEIGHT = 0.2F;

    private double effectRadius = 1;
    private float damage;

    protected EntitySigil(World world) {
        super(world);
        updateSize();
    }

    protected final void initializeSigil(OwnerIdentity owner, double effectRadius, float damage) {
        initializeConstruct(owner, PERMANENT);
        this.effectRadius = requirePositiveDouble(effectRadius, EFFECT_RADIUS_KEY);
        this.damage = requireNonNegativeFloat(damage, DAMAGE_KEY);
        updateSize();
    }

    @Override
    public final void onUpdate() {
        super.onUpdate();
        if (isDead) {
            return;
        }
        if (worldObj.isRemote) {
            spawnAmbientParticle();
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
            if (affectTarget(owner, target)) {
                playSound(getTriggerSound(), 1, 1);
                setDead();
                break;
            }
        }
    }

    /** The path from the floor to the centre of the victim at the instant the trap springs. */
    public final SpellRayTrace strikeTo(EntityLivingBase target) {
        Vec3 origin = Vec3.createVectorHelper(posX, posY, posZ);
        Vec3 offset = Vec3.createVectorHelper(
            target.posX - posX,
            Math.max(.1, target.boundingBox.minY + target.height * .5 - posY),
            target.posZ - posZ);
        return new SpellRayTrace(origin, offset.normalize(), null, offset.lengthVector());
    }

    /** @return whether the trap successfully triggered and should be consumed. */
    protected abstract boolean affectTarget(OwnerIdentity owner, EntityLivingBase target);

    protected abstract void spawnAmbientParticle();

    protected abstract String getTriggerSound();

    @Override
    protected final void writeConstructToNBT(NBTTagCompound compound) {
        compound.setDouble(EFFECT_RADIUS_KEY, effectRadius);
        compound.setFloat(DAMAGE_KEY, damage);
        writeSigilToNBT(compound);
    }

    @Override
    protected final void readConstructFromNBT(NBTTagCompound compound) {
        effectRadius = requirePositiveDouble(compound.getDouble(EFFECT_RADIUS_KEY), EFFECT_RADIUS_KEY);
        damage = requireNonNegativeFloat(compound.getFloat(DAMAGE_KEY), DAMAGE_KEY);
        readSigilFromNBT(compound);
        updateSize();
    }

    @Override
    protected final void writeConstructSpawnData(ByteBuf buffer) {
        buffer.writeDouble(effectRadius);
        buffer.writeFloat(damage);
        writeSigilSpawnData(buffer);
    }

    @Override
    protected final void readConstructSpawnData(ByteBuf buffer) {
        effectRadius = requirePositiveDouble(buffer.readDouble(), EFFECT_RADIUS_KEY);
        damage = requireNonNegativeFloat(buffer.readFloat(), DAMAGE_KEY);
        readSigilSpawnData(buffer);
        updateSize();
    }

    protected void writeSigilToNBT(NBTTagCompound compound) {}

    protected void readSigilFromNBT(NBTTagCompound compound) {}

    protected void writeSigilSpawnData(ByteBuf buffer) {}

    protected void readSigilSpawnData(ByteBuf buffer) {}

    public final double getEffectRadius() {
        return effectRadius;
    }

    public final float getDamage() {
        return damage;
    }

    protected final double ambientParticleRadius() {
        return (0.5 + rand.nextDouble() * 0.3) * effectRadius;
    }

    protected final double ambientParticleAngle() {
        return rand.nextDouble() * Math.PI * 2;
    }

    protected static double requirePositiveDouble(double value, String name) {
        if (value <= 0 || !Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be a positive finite number");
        }
        return value;
    }

    protected static float requireNonNegativeFloat(double value, String name) {
        if (value < 0 || value > Float.MAX_VALUE || !Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be a non-negative finite float");
        }
        return (float) value;
    }

    protected static int requireNonNegativeInteger(int value, String name) {
        if (value < 0) {
            throw new IllegalArgumentException(name + " must be non-negative");
        }
        return value;
    }

    private void updateSize() {
        setSize((float) (effectRadius * 2), HEIGHT);
    }
}
