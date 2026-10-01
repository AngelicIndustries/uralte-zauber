package org.fentanylsolutions.uraltezauber.common.entity;

import net.minecraft.world.World;

/** One protected ballistic ice shard per tick from a fixed elevated volume. */
public final class EntityHailstorm extends EntityTimedArea {

    private int frostDuration;
    private int frostStrength;

    public void setFrost(int duration, int strength) {
        frostDuration = Math.max(0, duration);
        frostStrength = Math.max(0, Math.min(255, strength));
    }

    public EntityHailstorm(World world) {
        super(world);
        resize();
    }

    @Override
    protected void resize() {
        setSize((float) (radius * 2), 5);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (isDead || worldObj.isRemote) return;
        EntityIceShard shard = new EntityIceShard(worldObj, getOwnerIdentity(), power, frostDuration, frostStrength);
        shard.setPosition(
            posX + (rand.nextDouble() - 0.5) * width,
            posY + rand.nextDouble() * height,
            posZ + (rand.nextDouble() - 0.5) * width);
        double angle = Math.toRadians(rotationYaw + 90);
        shard.motionX = Math.cos(angle);
        shard.motionY = -0.6;
        shard.motionZ = Math.sin(angle);
        shard.rotationYaw = rotationYaw;
        shard.rotationPitch = -31;
        worldObj.spawnEntityInWorld(shard);
    }

    @Override
    protected void writeConstructToNBT(net.minecraft.nbt.NBTTagCompound nbt) {
        super.writeConstructToNBT(nbt);
        nbt.setInteger("frostDuration", frostDuration);
        nbt.setInteger("frostStrength", frostStrength);
    }

    @Override
    protected void readConstructFromNBT(net.minecraft.nbt.NBTTagCompound nbt) {
        super.readConstructFromNBT(nbt);
        setFrost(nbt.getInteger("frostDuration"), nbt.getInteger("frostStrength"));
    }

    @Override
    protected void writeConstructSpawnData(io.netty.buffer.ByteBuf buffer) {
        super.writeConstructSpawnData(buffer);
        buffer.writeInt(frostDuration);
        buffer.writeInt(frostStrength);
    }

    @Override
    protected void readConstructSpawnData(io.netty.buffer.ByteBuf buffer) {
        super.readConstructSpawnData(buffer);
        setFrost(buffer.readInt(), buffer.readInt());
    }
}
