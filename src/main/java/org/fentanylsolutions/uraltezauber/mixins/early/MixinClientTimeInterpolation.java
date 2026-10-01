package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.entity.Entity;

import org.fentanylsolutions.uraltezauber.common.spell.TimeDilation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

/** Shared tracking interception also covers entities overriding vanilla's position setter. */
@Mixin(NetHandlerPlayClient.class)
public abstract class MixinClientTimeInterpolation {

    @WrapOperation(
        method = { "handleEntityMovement", "handleEntityTeleport" },
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;setPositionAndRotation2(DDDFFI)V"))
    private void uraltezauber$interpolateSlowMotion(Entity entity, double x, double y, double z, float yaw, float pitch,
        int increments, Operation<Void> original) {
        if (!TimeDilation.receiveTrackedPosition(entity, x, y, z, yaw, pitch))
            original.call(entity, x, y, z, yaw, pitch, increments);
    }
}
