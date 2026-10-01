package org.fentanylsolutions.uraltezauber.common.entity;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.protection.SpellBlockDamage;

import io.netty.buffer.ByteBuf;

/** Falling magical rock; no falling-block placement or item drop on impact. */
public final class EntityMeteor extends EntityMagicConstruct {

    private float blastStrength = 2;

    public EntityMeteor(World world) {
        super(world);
        noClip = false;
        setSize(0.98F, 0.98F);
        ignoreFrustumCheck = true;
    }

    public EntityMeteor(World world, OwnerIdentity owner, double x, double y, double z, float blastStrength) {
        this(world);
        initializeConstruct(owner, 300);
        if (!Float.isFinite(blastStrength) || blastStrength < 0 || blastStrength > 32)
            throw new IllegalArgumentException("Invalid meteor blast strength");
        this.blastStrength = blastStrength;
        setPosition(x, y, z);
        motionY = -1;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (isDead) return;
        prevPosX = posX;
        prevPosY = posY;
        prevPosZ = posZ;
        motionY -= 0.1;
        moveEntity(motionX, motionY, motionZ);
        motionX *= 0.98;
        motionY *= 0.98;
        motionZ *= 0.98;
        if (worldObj.isRemote) {
            for (int i = 0; i < 8; i++) worldObj.spawnParticle(
                "flame",
                posX + (rand.nextDouble() - 0.5),
                posY + rand.nextDouble(),
                posZ + (rand.nextDouble() - 0.5),
                0,
                0.1,
                0);
            if (ticksExisted % 16 == 1) playSound("uraltezauber:entity.meteor.falling", 3, 1);
        } else if (onGround || isCollided) {
            boolean terrain = SpellBlockDamage.isAllowed(getOwnerIdentity(), worldObj);
            worldObj.newExplosion(this, posX, posY, posZ, blastStrength, terrain, terrain);
            setDead();
        }
        if (posY < -64 || ticksExisted > 300) setDead();
    }

    @Override
    protected void fall(float distance) {}

    @Override
    public boolean canRenderOnFire() {
        return false;
    }

    @Override
    protected void writeConstructToNBT(NBTTagCompound nbt) {
        nbt.setFloat("blastStrength", blastStrength);
    }

    @Override
    protected void readConstructFromNBT(NBTTagCompound nbt) {
        setBlast(nbt.getFloat("blastStrength"));
    }

    @Override
    protected void writeConstructSpawnData(ByteBuf buffer) {
        buffer.writeFloat(blastStrength);
    }

    @Override
    protected void readConstructSpawnData(ByteBuf buffer) {
        setBlast(buffer.readFloat());
    }

    private void setBlast(float strength) {
        if (!Float.isFinite(strength) || strength < 0 || strength > 32) setDead();
        else blastStrength = strength;
    }
}
