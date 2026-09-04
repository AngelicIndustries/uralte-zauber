package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.entity.EntityLivingBase;

import org.fentanylsolutions.uraltezauber.common.statue.FrozenEntityInterpolationAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Exposes vanilla's queued remote-entity interpolation so stasis cannot release a stale movement burst. */
@Mixin(EntityLivingBase.class)
public abstract class MixinEntityLivingBaseFrozenInterpolation implements FrozenEntityInterpolationAccess {

    @Shadow
    protected int newPosRotationIncrements;

    @Shadow
    protected double newPosX;

    @Shadow
    protected double newPosY;

    @Shadow
    protected double newPosZ;

    @Shadow
    protected double newRotationYaw;

    @Shadow
    protected double newRotationPitch;

    @Override
    public int uraltezauber$getPendingInterpolationSteps() {
        return newPosRotationIncrements;
    }

    @Override
    public double uraltezauber$getPendingX() {
        return newPosX;
    }

    @Override
    public double uraltezauber$getPendingY() {
        return newPosY;
    }

    @Override
    public double uraltezauber$getPendingZ() {
        return newPosZ;
    }

    @Override
    public double uraltezauber$getPendingYaw() {
        return newRotationYaw;
    }

    @Override
    public double uraltezauber$getPendingPitch() {
        return newRotationPitch;
    }

    @Override
    public void uraltezauber$clearPendingInterpolation(double x, double y, double z, float yaw, float pitch) {
        newPosRotationIncrements = 0;
        newPosX = x;
        newPosY = y;
        newPosZ = z;
        newRotationYaw = yaw;
        newRotationPitch = pitch;
    }
}
