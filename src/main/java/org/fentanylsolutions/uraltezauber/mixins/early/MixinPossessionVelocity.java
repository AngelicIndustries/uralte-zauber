package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;

import org.fentanylsolutions.uraltezauber.client.particle.PossessionPrediction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class MixinPossessionVelocity {

    @Inject(method = "setVelocity", at = @At("HEAD"), cancellable = true)
    private void uraltezauber$velocityComesFromAcknowledgedSnapshot(double x, double y, double z, CallbackInfo ci) {
        if ((Object) this instanceof EntityLivingBase living && PossessionPrediction.controls(living)) ci.cancel();
    }
}
