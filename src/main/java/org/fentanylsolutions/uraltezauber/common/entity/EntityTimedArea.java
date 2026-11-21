package org.fentanylsolutions.uraltezauber.common.entity;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;

import io.netty.buffer.ByteBuf;

/** Snapshotted area properties and absolute expiry shared by the new stationary constructs. */
public abstract class EntityTimedArea extends EntityMagicConstruct {

    protected double radius = 3;
    protected float power = 1;

    /** An area is magic, not a weight: it does not hold down pressure plates or trip wires it covers. */
    @Override
    public boolean doesEntityNotTriggerPressurePlate() {
        return true;
    }

    protected float healing = 1;
    private long expiresAt;
    private float presentationStartAge = Float.NaN;
    private int presentationStartTick;

    protected EntityTimedArea(World world) {
        super(world);
        ignoreFrustumCheck = true;
    }

    public final void initialize(OwnerIdentity owner, double x, double y, double z, int duration, double radius,
        float power, float healing) {
        if (duration <= 0 || !Double.isFinite(radius)
            || radius <= 0
            || radius > 64
            || !Float.isFinite(power)
            || power < 0
            || !Float.isFinite(healing)
            || healing < 0) throw new IllegalArgumentException("Invalid area construct properties");
        initializeConstruct(owner, duration);
        this.radius = radius;
        this.power = power;
        this.healing = healing;
        expiresAt = worldObj.getTotalWorldTime() + duration;
        presentationStartAge = Float.NaN;
        resize();
        setPosition(x, y, z);
    }

    protected void resize() {
        setSize((float) (radius * 2), 1);
    }

    @Override
    public void setLocationAndAngles(double x, double y, double z, float yaw, float pitch) {
        // Forge's initial spawn uses this method; subsequent tracking uses
        // setPositionAndRotation2. Network coordinates are already the entity
        // position, not its feet, so don't let vanilla add a spherical yOffset.
        super.setLocationAndAngles(x, y - yOffset, z, yaw, pitch);
    }

    public final double getRadius() {
        return radius;
    }

    protected final void shortenLifetime(int ticks) {
        expiresAt -= Math.max(0, ticks);
    }

    /**
     * Ends the area in {@code ticks}, or sooner if it was ending sooner anyway. Counted in whole ticks: a lifetime as
     * long as a sustained field's is past what a {@code float} counts to the tick.
     */
    protected final void expireIn(int ticks) {
        if (worldObj != null) expiresAt = Math.min(expiresAt, worldObj.getTotalWorldTime() + Math.max(0, ticks));
    }

    protected final void prolongLifetime(int ticks) {
        if (ticks <= 0) return;
        extendConstructLifetime(ticks);
        expiresAt += ticks;
    }

    public final float remaining(float partial) {
        return worldObj == null ? 0 : Math.max(0, expiresAt - worldObj.getTotalWorldTime() - partial);
    }

    public final float appearance(float partial) {
        return Math.max(0, Math.min(1, Math.min((ticksExisted + partial) / 10F, remaining(partial) / 10F)));
    }

    /** Reconstruct once from saved expiry, then use local ticks so world-clock packets cannot rewind formation. */
    public final float formationAge(float partial) {
        if (Float.isNaN(presentationStartAge)) {
            presentationStartAge = Math.max(0, initialFormationAge());
            presentationStartTick = ticksExisted;
        }
        return Math.max(0, presentationStartAge + ticksExisted - presentationStartTick + partial);
    }

    protected float initialFormationAge() {
        return getLifetime() - remaining(0);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!worldObj.isRemote && (expiresAt <= 0 || worldObj.getTotalWorldTime() >= expiresAt)) setDead();
    }

    @Override
    protected void writeConstructToNBT(NBTTagCompound nbt) {
        nbt.setDouble("radius", radius);
        nbt.setFloat("power", power);
        nbt.setFloat("healing", healing);
        nbt.setLong("expiresAt", expiresAt);
    }

    @Override
    protected void readConstructFromNBT(NBTTagCompound nbt) {
        readArea(nbt.getDouble("radius"), nbt.getFloat("power"), nbt.getFloat("healing"), nbt.getLong("expiresAt"));
    }

    @Override
    protected void writeConstructSpawnData(ByteBuf buffer) {
        buffer.writeDouble(radius);
        buffer.writeFloat(power);
        buffer.writeFloat(healing);
        buffer.writeLong(expiresAt);
    }

    @Override
    protected void readConstructSpawnData(ByteBuf buffer) {
        readArea(buffer.readDouble(), buffer.readFloat(), buffer.readFloat(), buffer.readLong());
    }

    private void readArea(double radius, float power, float healing, long expiry) {
        if (!Double.isFinite(radius) || radius <= 0
            || radius > 64
            || !Float.isFinite(power)
            || power < 0
            || !Float.isFinite(healing)
            || healing < 0) {
            setDead();
            return;
        }
        this.radius = radius;
        this.power = power;
        this.healing = healing;
        expiresAt = expiry;
        presentationStartAge = Float.NaN;
        resize();
        setPosition(posX, posY, posZ);
    }
}
