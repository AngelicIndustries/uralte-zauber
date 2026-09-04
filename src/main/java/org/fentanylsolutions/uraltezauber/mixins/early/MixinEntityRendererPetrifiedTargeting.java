package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;

import org.fentanylsolutions.uraltezauber.common.statue.FrozenEntityState;
import org.fentanylsolutions.uraltezauber.common.statue.MultipartEntitySupport;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

/** Lets the breakable Petrify anchor win mouse targeting without weakening the live entity's collision. */
@Mixin(EntityRenderer.class)
public abstract class MixinEntityRendererPetrifiedTargeting {

    @WrapOperation(
        method = "getMouseOver",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;canBeCollidedWith()Z"))
    private boolean uraltezauber$targetPetrifiedAnchor(Entity entity, Operation<Boolean> original) {
        EntityLivingBase owner = MultipartEntitySupport.resolveLivingOwner(entity);
        return (owner == null || !FrozenEntityState.isPetrified(owner)) && original.call(entity);
    }
}
