package org.fentanylsolutions.uraltezauber.common.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.protection.SpellMovement;
import org.fentanylsolutions.uraltezauber.common.spell.behavior.EvadeBehavior;
import org.fentanylsolutions.uraltezauber.common.world.OrientedBarrierBounds;

import io.netty.buffer.ByteBuf;

/** The network position is the supporting surface, never the moving buried model origin. */
public final class EntityIceBarrier extends EntityTimedArea {

    private float scale = 1;
    private int delay;
    private boolean extensionSound;
    private OrientedBarrierBounds collisionBounds;

    public EntityIceBarrier(World world) {
        super(world);
        resize();
    }

    public void initializeBarrier(OwnerIdentity owner, double x, double y, double z, int duration, float scale,
        int delay, float yaw) {
        if (!validShape(scale, delay) || duration <= 0 || duration > 72000)
            throw new IllegalArgumentException("Invalid ice barrier");
        this.scale = scale;
        this.delay = delay;
        rotationYaw = prevRotationYaw = yaw;
        initialize(owner, x, y, z, duration + delay, 1, 0, 0);
        updateBounds();
    }

    public static boolean validShape(float scale, int delay) {
        return Float.isFinite(scale) && scale > 0 && scale <= 4 && delay >= 0 && delay <= 100;
    }

    @Override
    protected void resize() {
        setSize(1.8F * Math.max(0.1F, scale), 1.05F * Math.max(0.1F, scale));
        updateBounds();
    }

    @Override
    public void setPosition(double x, double y, double z) {
        super.setPosition(x, y, z);
        updateBounds();
    }

    @Override
    public void setRotation(float yaw, float pitch) {
        super.setRotation(yaw, pitch);
        updateBounds();
    }

    private void updateBounds() {
        double visible = Math.max(0.001, height + extensionOffset(0));
        collisionBounds = new OrientedBarrierBounds(posX, posY, posZ, width, visible, 0.4 * scale, rotationYaw);
        if ((Object) this instanceof org.fentanylsolutions.uraltezauber.mixininterfaces.IOrientedEntityBounds carrier)
            carrier.uraltezauber$setOrientedBounds(collisionBounds);
        else boundingBox.setBounds(
            collisionBounds.minX,
            collisionBounds.minY,
            collisionBounds.minZ,
            collisionBounds.maxX,
            collisionBounds.maxY,
            collisionBounds.maxZ);
    }

    public float getScale() {
        return scale;
    }

    public float extensionOffset(float partial) {
        return extensionOffset(getLifetime() - remaining(partial), remaining(partial), delay, scale);
    }

    public static float extensionOffset(float age, float remaining, int delay, float scale) {
        float offset = -1.5F * scale * (1 - Math.max(0, Math.min(1, (age - delay) / 3)));
        if (remaining < 20) {
            float sink = Math.max(0, 20 - remaining);
            offset -= 0.005F * sink * (sink + 1) * scale;
        }
        return offset;
    }

    @Override
    public boolean canBeCollidedWith() {
        return !isDead && height + extensionOffset(0) > 0.01;
    }

    @Override
    public AxisAlignedBB getBoundingBox() {
        return canBeCollidedWith() ? collisionBounds : null;
    }

    public Vec3 intercept(Vec3 start, Vec3 end) {
        if (!canBeCollidedWith()) return null;
        if (collisionBounds.isVecInside(start)) return start;
        var hit = collisionBounds.calculateIntercept(start, end);
        return hit == null ? null : hit.hitVec;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        updateBounds();
        if (isDead || worldObj.isRemote) return;
        if (!extensionSound && getLifetime() - remaining(0) > delay) {
            extensionSound = true;
            playSound("uraltezauber:entity.ice_barrier.extend", 1, 1.5F);
        }
        if (!canBeCollidedWith()) return;
        // Only an entity caught in the rising panel needs an ejection impulse.
        for (Object object : worldObj.getEntitiesWithinAABBExcludingEntity(this, boundingBox)) {
            if (!(object instanceof EntityLivingBase entity) || !collisionBounds.intersectsWith(entity.boundingBox)
                || !SpellMovement.canMove(getOwnerIdentity(), entity)) continue;
            double yaw = Math.toRadians(rotationYaw), nx = -Math.sin(yaw), nz = Math.cos(yaw);
            double side = Math.signum((entity.posX - posX) * nx + (entity.posZ - posZ) * nz);
            if (side == 0) side = 1;
            entity.addVelocity(nx * side * 0.25, 0, nz * side * 0.25);
            EvadeBehavior.syncVelocity(entity);
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (!worldObj.isRemote) {
            playSound(
                Blocks.ice.stepSound.getBreakSound(),
                (Blocks.ice.stepSound.getVolume() + 1.0F) / 2.0F,
                Blocks.ice.stepSound.getPitch() * 0.8F);
        }
        return false;
    }

    @Override
    public boolean isBurning() {
        return false;
    }

    @Override
    protected void writeConstructToNBT(NBTTagCompound tag) {
        super.writeConstructToNBT(tag);
        tag.setFloat("scale", scale);
        tag.setInteger("delay", delay);
        tag.setBoolean("extended", extensionSound);
    }

    @Override
    protected void readConstructFromNBT(NBTTagCompound tag) {
        super.readConstructFromNBT(tag);
        readShape(tag.getFloat("scale"), tag.getInteger("delay"));
        extensionSound = tag.getBoolean("extended");
    }

    @Override
    protected void writeConstructSpawnData(ByteBuf buffer) {
        super.writeConstructSpawnData(buffer);
        buffer.writeFloat(scale);
        buffer.writeInt(delay);
        buffer.writeFloat(rotationYaw);
    }

    @Override
    protected void readConstructSpawnData(ByteBuf buffer) {
        super.readConstructSpawnData(buffer);
        readShape(buffer.readFloat(), buffer.readInt());
        rotationYaw = prevRotationYaw = buffer.readFloat();
        updateBounds();
    }

    private void readShape(float scale, int delay) {
        if (!validShape(scale, delay)) {
            setDead();
            return;
        }
        this.scale = scale;
        this.delay = delay;
        resize();
    }
}
