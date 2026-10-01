package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.entity.Entity;

import org.fentanylsolutions.uraltezauber.common.effect.PotionParalysis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Ignore mouse deltas without snapping the camera to yaw zero or changing the saved pose. */
@Mixin(Entity.class)
public abstract class MixinEntityParalysisLook {

    @Inject(method = "setAngles", at = @At("HEAD"), cancellable = true)
    private void uraltezauber$blockMouseLook(float yaw, float pitch, CallbackInfo callback) {
        if (PotionParalysis.active((Entity) (Object) this)) callback.cancel();
    }
}
