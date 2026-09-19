package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.entity.EntityLivingBase;

import org.fentanylsolutions.uraltezauber.client.particle.PossessionPrediction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

/** Owner predicts movement; native observer interpolation must not overwrite that physics. */
@Mixin(EntityLivingBase.class)
public abstract class MixinPossessionMovement {

    @Shadow
    protected int newPosRotationIncrements;

    @WrapOperation(
        method = "onLivingUpdate",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityLivingBase;isClientWorld()Z", ordinal = 0))
    private boolean uraltezauber$noObserverVelocityDamping(EntityLivingBase entity, Operation<Boolean> original) {
        // Only the first check controls observer damping. The later AI check must remain server-only.
        return PossessionPrediction.controls(entity) || original.call(entity);
    }

    @Inject(method = "onLivingUpdate", at = @At("HEAD"))
    private void uraltezauber$noObserverInterpolation(CallbackInfo ci) {
        if (PossessionPrediction.controls((EntityLivingBase) (Object) this)) newPosRotationIncrements = 0;
    }

    @Inject(method = "setPositionAndRotation2", at = @At("HEAD"), cancellable = true)
    private void uraltezauber$ignoreCoarseTracking(double x, double y, double z, float yaw, float pitch, int increments,
        CallbackInfo ci) {
        if (PossessionPrediction.controls((EntityLivingBase) (Object) this)) ci.cancel();
    }
}
