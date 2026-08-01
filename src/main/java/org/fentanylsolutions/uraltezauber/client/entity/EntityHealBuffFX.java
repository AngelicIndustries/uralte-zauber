package org.fentanylsolutions.uraltezauber.client.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class EntityHealBuffFX extends Entity {

    public static final int LIFETIME = 15;
    private static final int FULL_BRIGHTNESS = 0xF000F0;
    private static final double RISE_SPEED = 0.162;

    private final EntityLivingBase target;
    private final boolean mirrored;
    private final int customColor;

    public EntityHealBuffFX(World world, EntityLivingBase target) {
        this(world, target, -1);
    }

    public EntityHealBuffFX(World world, EntityLivingBase target, int customColor) {
        super(world);
        this.target = target;
        this.customColor = customColor;
        mirrored = rand.nextBoolean();
        ignoreFrustumCheck = true;
        setSize(0, 0);
        setPosition(target.posX, target.boundingBox.minY, target.posZ);
    }

    public EntityHealBuffFX(World world, double x, double y, double z, int customColor) {
        super(world);
        target = null;
        this.customColor = customColor;
        mirrored = rand.nextBoolean();
        ignoreFrustumCheck = true;
        setSize(0, 0);
        setPosition(x, y, z);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (ticksExisted >= LIFETIME) {
            setDead();
            return;
        }
        if (target != null && target.isEntityAlive()) {
            setPosition(target.posX, target.boundingBox.minY + ticksExisted * RISE_SPEED, target.posZ);
        } else {
            setPosition(posX, posY + RISE_SPEED, posZ);
        }
    }

    public boolean isMirrored() {
        return mirrored;
    }

    public int getCustomColor() {
        return customColor;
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
}
