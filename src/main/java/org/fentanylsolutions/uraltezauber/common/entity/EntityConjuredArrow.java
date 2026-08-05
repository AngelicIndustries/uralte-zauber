package org.fentanylsolutions.uraltezauber.common.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

/** Vanilla arrow physics for Conjure Bow, with no item recovery and bounded persistence after landing. */
public final class EntityConjuredArrow extends EntityArrow {

    public static final int MAX_IN_GROUND_TICKS = 400;

    public EntityConjuredArrow(World world) {
        super(world);
        canBePickedUp = 0;
    }

    public EntityConjuredArrow(World world, EntityLivingBase shooter, float velocity) {
        super(world, shooter, velocity);
        canBePickedUp = 0;
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        canBePickedUp = 0;
    }

    public static boolean shouldExpireInGround(int ticksInGround) {
        return ticksInGround > MAX_IN_GROUND_TICKS;
    }
}
