package org.fentanylsolutions.uraltezauber.common.entity;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.spell.IceSpikesStats;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import io.netty.buffer.ByteBuf;

/** One surface-oriented, staggered spike in an Ice Spikes cluster. */
public final class EntityIceSpike extends EntityMagicConstruct {

    private static final String FACING_KEY = "facing";
    private static final String DAMAGE_KEY = "damage";
    private static final String EFFECT_DURATION_KEY = "effectDuration";
    private static final String EFFECT_STRENGTH_KEY = "effectStrength";
    private static final String EXTEND_SOUND = "uraltezauber:entity.ice_spike.extend";
    private static final float THICKNESS = 0.5F;
    private static final float LENGTH = 1;

    private ForgeDirection facing = ForgeDirection.UP;
    private float damage = 5;
    private int effectDuration = 100;
    private int effectStrength;

    public EntityIceSpike(World world) {
        super(world);
        setSize(THICKNESS, LENGTH);
        updateGeometry(0);
    }

    public EntityIceSpike(World world, OwnerIdentity owner, double x, double y, double z, ForgeDirection facing,
        int lifetime, IceSpikesStats stats) {
        this(world);
        initializeConstruct(owner, lifetime);
        this.facing = requireFacing(facing);
        damage = requireNonNegativeFiniteFloat(stats.getDamage(), DAMAGE_KEY);
        effectDuration = requireNonNegative(stats.getEffectDuration(), EFFECT_DURATION_KEY);
        effectStrength = requireNonNegative(stats.getEffectStrength(), EFFECT_STRENGTH_KEY);
        setPosition(x, y, z);
        updateGeometry(0);
    }

    EntityIceSpike(World world, OwnerIdentity owner, int lifetime, ForgeDirection facing, float damage,
        int effectDuration, int effectStrength) {
        this(world);
        initializeConstruct(owner, lifetime);
        this.facing = requireFacing(facing);
        this.damage = requireNonNegativeFiniteFloat(damage, DAMAGE_KEY);
        this.effectDuration = requireNonNegative(effectDuration, EFFECT_DURATION_KEY);
        this.effectStrength = requireNonNegative(effectStrength, EFFECT_STRENGTH_KEY);
        updateGeometry(0);
    }

    @Override
    public void onUpdate() {
        int ageBeforeUpdate = ticksExisted;
        updateGeometry(extensionOffsetForCompletedUpdates(ageBeforeUpdate + 1));
        if (!worldObj.isRemote) {
            if (getLifetime() - ageBeforeUpdate == 30) {
                worldObj.playSoundAtEntity(this, EXTEND_SOUND, 1, 2.5F);
            }
            affectTargets();
        }
        super.onUpdate();
    }

    @SuppressWarnings("unchecked")
    private void affectTargets() {
        List<Entity> entities = worldObj.getEntitiesWithinAABBExcludingEntity(this, boundingBox);
        for (Entity entity : entities) {
            if (entity instanceof EntityLivingBase living && living.deathTime <= 0) {
                affectTarget(living);
            }
        }
    }

    boolean affectTarget(EntityLivingBase target) {
        boolean damaged = SpellDamage
            .attackIndirect(SpellIds.ICE_SPIKES, this, getOwnerIdentity(), target, damage, SpellDamageType.FROST);
        if (damaged && effectDuration > 0 && ModPotions.frost != null) {
            target.addPotionEffect(new PotionEffect(ModPotions.frost.id, effectDuration, effectStrength));
        }
        return damaged;
    }

    /** Smooth render offset corresponding to the original server-side stepped motion. */
    public double getExtensionOffset(float partialTicks) {
        double current = extensionOffsetForCompletedUpdates(ticksExisted);
        double next = extensionOffsetForCompletedUpdates(ticksExisted + 1);
        return current + (next - current) * partialTicks;
    }

    static double extensionOffsetForCompletedUpdates(int completedUpdates, int lifetime) {
        if (completedUpdates <= 0) {
            return 0;
        }
        double offset = 0;
        int extensionStart = lifetime - 27;
        int extensionEnd = lifetime - 25;
        int lastProcessedAge = completedUpdates - 1;
        int extensionTicks = Math.max(0, Math.min(lastProcessedAge, extensionEnd) - Math.max(0, extensionStart) + 1);
        offset += extensionTicks * 0.25;

        int retractionStart = lifetime - 14;
        int firstRetractionAge = Math.max(0, retractionStart);
        int lastRetractionAge = Math.min(lastProcessedAge, lifetime);
        if (lastRetractionAge >= firstRetractionAge) {
            int firstStep = firstRetractionAge - (lifetime - 15);
            int lastStep = lastRetractionAge - (lifetime - 15);
            int count = lastStep - firstStep + 1;
            offset -= 0.01 * count * (firstStep + lastStep) / 2;
        }
        return offset;
    }

    private double extensionOffsetForCompletedUpdates(int completedUpdates) {
        return extensionOffsetForCompletedUpdates(completedUpdates, getLifetime());
    }

    private void updateGeometry(double extensionOffset) {
        double x = posX + facing.offsetX * extensionOffset;
        double y = posY + facing.offsetY * extensionOffset;
        double z = posZ + facing.offsetZ * extensionOffset;
        double halfThickness = THICKNESS / 2;
        AxisAlignedBB bounds = switch (facing) {
            case UP -> AxisAlignedBB.getBoundingBox(
                x - halfThickness,
                y,
                z - halfThickness,
                x + halfThickness,
                y + LENGTH,
                z + halfThickness);
            case DOWN -> AxisAlignedBB.getBoundingBox(
                x - halfThickness,
                y - LENGTH,
                z - halfThickness,
                x + halfThickness,
                y,
                z + halfThickness);
            case EAST -> AxisAlignedBB.getBoundingBox(
                x,
                y - halfThickness,
                z - halfThickness,
                x + LENGTH,
                y + halfThickness,
                z + halfThickness);
            case WEST -> AxisAlignedBB.getBoundingBox(
                x - LENGTH,
                y - halfThickness,
                z - halfThickness,
                x,
                y + halfThickness,
                z + halfThickness);
            case SOUTH -> AxisAlignedBB.getBoundingBox(
                x - halfThickness,
                y - halfThickness,
                z,
                x + halfThickness,
                y + halfThickness,
                z + LENGTH);
            case NORTH -> AxisAlignedBB.getBoundingBox(
                x - halfThickness,
                y - halfThickness,
                z - LENGTH,
                x + halfThickness,
                y + halfThickness,
                z);
            default -> throw new IllegalStateException("Invalid ice spike facing: " + facing);
        };
        boundingBox.setBounds(bounds.minX, bounds.minY, bounds.minZ, bounds.maxX, bounds.maxY, bounds.maxZ);
    }

    @Override
    protected void writeConstructToNBT(NBTTagCompound compound) {
        compound.setByte(FACING_KEY, (byte) facing.ordinal());
        compound.setFloat(DAMAGE_KEY, damage);
        compound.setInteger(EFFECT_DURATION_KEY, effectDuration);
        compound.setInteger(EFFECT_STRENGTH_KEY, effectStrength);
    }

    @Override
    protected void readConstructFromNBT(NBTTagCompound compound) {
        facing = requireFacing(ForgeDirection.getOrientation(compound.getByte(FACING_KEY)));
        damage = requireNonNegativeFiniteFloat(compound.getFloat(DAMAGE_KEY), DAMAGE_KEY);
        effectDuration = requireNonNegative(compound.getInteger(EFFECT_DURATION_KEY), EFFECT_DURATION_KEY);
        effectStrength = requireNonNegative(compound.getInteger(EFFECT_STRENGTH_KEY), EFFECT_STRENGTH_KEY);
        updateGeometry(extensionOffsetForCompletedUpdates(ticksExisted));
    }

    @Override
    protected void writeConstructSpawnData(ByteBuf buffer) {
        buffer.writeByte(facing.ordinal());
        buffer.writeFloat(damage);
        buffer.writeInt(effectDuration);
        buffer.writeInt(effectStrength);
    }

    @Override
    protected void readConstructSpawnData(ByteBuf buffer) {
        facing = requireFacing(ForgeDirection.getOrientation(buffer.readUnsignedByte()));
        damage = requireNonNegativeFiniteFloat(buffer.readFloat(), DAMAGE_KEY);
        effectDuration = requireNonNegative(buffer.readInt(), EFFECT_DURATION_KEY);
        effectStrength = requireNonNegative(buffer.readInt(), EFFECT_STRENGTH_KEY);
        updateGeometry(extensionOffsetForCompletedUpdates(ticksExisted));
    }

    @Override
    public int getBrightnessForRender(float partialTicks) {
        return 0xF000F0;
    }

    public ForgeDirection getFacing() {
        return facing;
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

    private static ForgeDirection requireFacing(ForgeDirection direction) {
        if (direction == null || direction == ForgeDirection.UNKNOWN) {
            throw new IllegalArgumentException("Ice spike facing must be a cardinal direction");
        }
        return direction;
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
