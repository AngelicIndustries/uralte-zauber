package org.fentanylsolutions.uraltezauber.client.entity;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class EntityLightningArcFX extends Entity {

    private static final int LIFETIME = 3;
    private static final int FULL_BRIGHTNESS = 0xF000F0;

    private final Entity target;
    private final Vec3 fixedEnd;
    private final long visualSeed;

    public EntityLightningArcFX(World world, Vec3 origin, Vec3 end, Entity target) {
        super(world);
        this.target = target;
        fixedEnd = copy(end);
        visualSeed = rand.nextLong();
        ignoreFrustumCheck = true;
        setSize(0, 0);
        setPosition(origin.xCoord, origin.yCoord, origin.zCoord);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (ticksExisted >= LIFETIME) {
            setDead();
        }
    }

    public Vec3 getRenderEnd(float partialTicks) {
        if (target == null || target.isDead) {
            return copy(fixedEnd);
        }
        return Vec3.createVectorHelper(
            target.prevPosX + (target.posX - target.prevPosX) * partialTicks,
            target.prevPosY + (target.posY - target.prevPosY) * partialTicks + target.height / 2,
            target.prevPosZ + (target.posZ - target.prevPosZ) * partialTicks);
    }

    public long getVisualSeed() {
        return visualSeed;
    }

    @Override
    public boolean isInRangeToRenderDist(double distance) {
        return true;
    }

    @Override
    public int getBrightnessForRender(float partialTicks) {
        return FULL_BRIGHTNESS;
    }

    @Override
    protected void entityInit() {}

    @Override
    protected void readEntityFromNBT(NBTTagCompound compound) {}

    @Override
    protected void writeEntityToNBT(NBTTagCompound compound) {}

    private static Vec3 copy(Vec3 vector) {
        return Vec3.createVectorHelper(vector.xCoord, vector.yCoord, vector.zCoord);
    }
}
